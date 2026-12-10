package ro.fashionwise.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import ro.fashionwise.repository.ClothingItemRepository;
import ro.fashionwise.repository.PurchaseRepository;
import ro.fashionwise.repository.WearRecordRepository;
import ro.fashionwise.service.AiClient;
import ro.fashionwise.service.BudgetService;

/**
 * Controller pentru pagina principală (Dashboard): oferă o imagine de ansamblu
 * asupra garderobei, a purtărilor, a cheltuielilor și a stării integrării AI.
 */
@Controller
public class HomeController {

	private final ClothingItemRepository clothingItemRepository;
	private final PurchaseRepository purchaseRepository;
	private final WearRecordRepository wearRecordRepository;
	private final BudgetService budgetService;
	private final AiClient aiClient;

	/**
	 * Creează controller-ul cu dependențele sale.
	 *
	 * @param clothingItemRepository repository-ul pentru articole (numărătoare)
	 * @param purchaseRepository     repository-ul pentru achiziții (sume cheltuite)
	 * @param wearRecordRepository   repository-ul pentru purtări (numărătoare)
	 * @param budgetService          serviciul de buget (rezumatul lunii curente)
	 * @param aiClient               clientul AI activ (status configurare)
	 */
	public HomeController(ClothingItemRepository clothingItemRepository, PurchaseRepository purchaseRepository,
		WearRecordRepository wearRecordRepository, BudgetService budgetService, AiClient aiClient) {
		this.clothingItemRepository = clothingItemRepository;
		this.purchaseRepository = purchaseRepository;
		this.wearRecordRepository = wearRecordRepository;
		this.budgetService = budgetService;
		this.aiClient = aiClient;
	}

	/**
	 * Populează dashboard-ul cu numărul de articole și purtări, cheltuielile
	 * lunare și totale, starea bugetului lunii curente și statusul Gemini AI.
	 *
	 * @param model modelul Thymeleaf
	 * @return numele template-ului paginii principale
	 */
	@GetMapping("/")
	public String index(Model model) {
		YearMonth currentMonth = YearMonth.now();
		LocalDate start = currentMonth.atDay(1);
		LocalDate end = currentMonth.atEndOfMonth();

		BigDecimal totalSpent = purchaseRepository.sumTotalSpent();
		BigDecimal monthlySpent = purchaseRepository.sumSpentBetween(start, end);

		model.addAttribute("itemCount", clothingItemRepository.count());
		model.addAttribute("wearCount", wearRecordRepository.count());
		model.addAttribute("totalSpent", totalSpent);
		model.addAttribute("monthlySpent", monthlySpent);
		model.addAttribute("budgetSummary", budgetService.getSummary(currentMonth.getYear(), currentMonth.getMonthValue()));
		model.addAttribute("aiProvider", aiClient.displayName());
		model.addAttribute("aiConfigured", aiClient.isConfigured());
		return "index";
	}
}
