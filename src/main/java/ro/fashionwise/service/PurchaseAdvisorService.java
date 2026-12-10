package ro.fashionwise.service;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fashionwise.dto.BudgetSummary;
import ro.fashionwise.dto.PurchaseAdviceRequest;
import ro.fashionwise.dto.PurchaseAdviceResponse;
import ro.fashionwise.model.ClothingItem;

/**
 * Consultantul de achiziții: evaluate „merită să cumpăr?” pentru un articol vizat.
 *
 * <p>Construieste contextul real din aplicație (bugetul rămas luna curentă, câte articole
 * din aceeași categorie deține utilizatorul, câte dintre ele sunt rar purtate), îl trimite
 * către Google Gemini prin {@link GeminiService} și, dacă AI-ul nu este disponibil,
 * folosește un fallback deterministic pe reguli simple (buget + număr de articole similare)
 * — astfel demo-ul și fluxul utilizatorului nu se blochează niciodată.</p>
 */
@Service
public class PurchaseAdvisorService {

	/**
	 * Numărul de articole din aceeași categorie de la care considerăm garderoba „saturată”.
	 */
	private static final long SAME_CATEGORY_SATURATION = 3;

	private final GeminiService geminiService;
	private final BudgetService budgetService;
	private final ClothingItemService clothingItemService;

	/**
	 * Creează serviciul cu dependențele sale.
	 *
	 * @param geminiService        clientul Google Gemini
	 * @param budgetService        serviciul de buget (bugetul rămas luna curentă)
	 * @param clothingItemService  serviciul garderobei (articolele utilizatorului)
	 */
	public PurchaseAdvisorService(GeminiService geminiService, BudgetService budgetService,
		ClothingItemService clothingItemService) {
		this.geminiService = geminiService;
		this.budgetService = budgetService;
		this.clothingItemService = clothingItemService;
	}

	/**
	 * Evaluează o achiziție vizată și returnează recomandarea personalizată.
	 *
	 * <p>Când Google Gemini este configurat și răspunde, explicația vine direct de la model
	 * ({@code source = "gemini"}); altfel se aplică regulile locale deterministe
	 * ({@code source = "fallback"}).</p>
	 *
	 * @param request articolul vizat, cu preț estimat
	 * @return recomandarea cu verdict, explicație, context de buget și de garderobă
	 */
	@Transactional(readOnly = true)
	public PurchaseAdviceResponse evaluate(PurchaseAdviceRequest request) {
		List<ClothingItem> items = clothingItemService.findAllForCurrentUser();
		long sameCategory = items.stream()
			.filter(item -> request.category().equalsIgnoreCase(item.getCategory()))
			.count();
		long rarelyWorn = items.stream()
			.filter(item -> request.category().equalsIgnoreCase(item.getCategory()))
			.filter(item -> item.getWearCount() <= ClothingItem.RARELY_WORN_THRESHOLD)
			.count();

		YearMonth now = YearMonth.now();
		BudgetSummary summary = budgetService.getSummary(now.getYear(), now.getMonthValue());
		BigDecimal remaining = summary.hasBudget() ? summary.remaining() : null;

		return geminiService.tryGenerate(buildPrompt(request, remaining, sameCategory, rarelyWorn))
			.map(text -> new PurchaseAdviceResponse(
				extractVerdict(text), text, remaining, request.estimatedPrice(), sameCategory, rarelyWorn, "gemini"))
			.orElseGet(() -> fallbackAdvice(request, remaining, sameCategory, rarelyWorn));
	}

	/**
	 * Construiește promptul structurat trimis modelului, în limba română, cu context real
	 * din baza de date.
	 *
	 * @param request    articolul vizat
	 * @param remaining  bugetul rămas luna curentă ({@code null} dacă nu există buget)
	 * @param sameCategory numărul de articole din aceeași categorie
	 * @param rarelyWorn   câte dintre ele sunt rar purtate
	 * @return promptul complet
	 */
	String buildPrompt(PurchaseAdviceRequest request, BigDecimal remaining, long sameCategory, long rarelyWorn) {
		String budgetText = remaining == null
			? "buget nesetat pentru luna curentă"
			: "buget rămas în luna curentă: " + remaining.toPlainString() + " RON";
		return """
			Ești consultantul de cumpărături al aplicației FashionWise, care încurajează un consum vestimentar responsabil.
			Utilizatorul ia în calcul următoarea achiziție:
			- Denumire: %s
			- Categorie: %s
			- Preț estimat: %s RON
			- Culoare: %s
			- Stil: %s
			- Notițe: %s

			Contextul real al garderobei și al bugetului:
			- %s
			- Numărul de articole din aceeași categorie deja deținute: %d
			- Dintre acestea, rar purtate (cel mult %d purtări): %d

			Răspunde în română, concis, cu exact următorul format:
			VERDICT: RECOMANDAT sau ANALIZEAZĂ sau EVITĂ
			ARGUMENTE:
			1. ...
			2. ...
			3. ...
			PURTĂRI NECESARE: numărul de purtări la care ar trebui să ajungă articolul pentru un cost per purtare rezonabil.
			""".formatted(
			request.name(),
			request.category(),
			request.estimatedPrice() == null ? "n/a" : request.estimatedPrice().toPlainString(),
			blankToDash(request.color()),
			blankToDash(request.style()),
			blankToDash(request.notes()),
			budgetText,
			sameCategory,
			ClothingItem.RARELY_WORN_THRESHOLD,
			rarelyWorn
		);
	}

	/**
	 * Recomandarea deterministă de fallback, pe reguli simple:
	 * prețul depășește bugetul rămas → EVITĂ; garderoba e saturată în acea categorie
	 * sau există articole rare purtate → ANALIZEAZĂ; altfel → RECOMANDAT.
	 *
	 * @param request      articolul vizat
	 * @param remaining    bugetul rămas ({@code null} dacă nu există buget)
	 * @param sameCategory numărul de articole din aceeași categorie
	 * @param rarelyWorn   câte dintre ele sunt rar purtate
	 * @return recomandarea calculată local
	 */
	private PurchaseAdviceResponse fallbackAdvice(PurchaseAdviceRequest request, BigDecimal remaining,
		long sameCategory, long rarelyWorn) {
		String verdict;
		String explanation;
		if (remaining != null && request.estimatedPrice() != null
			&& request.estimatedPrice().compareTo(remaining) > 0) {
			verdict = "EVITĂ";
			explanation = "Prețul estimat (" + request.estimatedPrice().toPlainString()
				+ " RON) depășește bugetul rămas în luna curentă (" + remaining.toPlainString()
				+ " RON). Regula locală: amână achiziția pentru luna următoare sau redu suma.";
		} else if (sameCategory >= SAME_CATEGORY_SATURATION) {
			verdict = "ANALIZEAZĂ";
			explanation = "Ai deja " + sameCategory + " articole din categoria „" + request.category()
				+ "”. Regula locală: verifică ce deții deja înainte de a mai cumpăra una la fel.";
		} else if (rarelyWorn > 0) {
			verdict = "ANALIZEAZĂ";
			explanation = "Dintre cele " + sameCategory + " articole din categoria „" + request.category()
				+ "”, " + rarelyWorn + " sunt rar purtate. Regula locală: poartă-le mai des înainte de o duplicare.";
		} else {
			verdict = "RECOMANDAT";
			explanation = "Nu există semnale de risc: bugetul permite achiziția și garderoba nu este saturată"
				+ " în categoria „" + request.category() + "”. Regula locală aplicată.";
		}
		if (remaining == null) {
			explanation = explanation + " Notă: nu ai buget setat pentru luna curentă, nu se poate verifica impactul financiar.";
		}
		return new PurchaseAdviceResponse(verdict, explanation, remaining, request.estimatedPrice(),
			sameCategory, rarelyWorn, "fallback");
	}

	/**
	 * Extrage verdictul scurt din textul generat de model (linia care începe cu VERDICT:).
	 * Dacă modelul nu respectă formatul, cadem pe „ANALIZEAZĂ”.
	 *
	 * @param aiText răspunsul brut al modelului
	 * @return verdictul detectat (RECOMANDAT / ANALIZEAZĂ / EVITĂ)
	 */
	private String extractVerdict(String aiText) {
		for (String line : aiText.split("\n")) {
			String normalized = line.strip().toUpperCase(Locale.ROOT);
			if (normalized.startsWith("VERDICT")) {
				if (normalized.contains("EVITĂ") || normalized.contains("EVITA")) {
					return "EVITĂ";
				}
				if (normalized.contains("RECOMANDAT")) {
					return "RECOMANDAT";
				}
				return "ANALIZEAZĂ";
			}
		}
		return "ANALIZEAZĂ";
	}

	private String blankToDash(String value) {
		return value == null || value.isBlank() ? "—" : value;
	}
}
