package ro.fashionwise.service;

import java.util.Optional;

/**
 * Abstracția comună a clienților AI ai aplicației. Trei implementări, selectabile prin
 * proprietatea {@code fashionwise.ai.provider}:
 * <ul>
 *   <li>{@code gemini} (implicit) — {@link GeminiService}, Google Gemini API;</li>
 *   <li>{@code opencode} — {@link OpenCodeService}, inferența OpenCode (ex. GLM-5.3-Flash)
 *       prin endpoint-ul compatibil OpenAI;</li>
 *   <li>{@code groq} — {@link GroqService}, inferența Groq (modele Llama) prin endpoint-ul
 *       compatibil OpenAI.</li>
 * </ul>
 *
 * <p>Metodele {@code try*} returnează {@link Optional#empty()} pentru orice problemă
 * (cheie lipsă, eroare HTTP, timeout) — apelantul decide dacă afișează mesaj sau folosește
 * fallback-ul local. Metodele „prietenoase” (implementate implicit) transformă acelea
 * cazuri în mesaje clare, afișabile direct în interfață.</p>
 */
public interface AiClient {

	/**
	 * Verifică dacă integrarea AI este pregătită de utilizare.
	 *
	 * @return {@code true} dacă există o cheie API configurată
	 */
	boolean isConfigured();

	/**
	 * Încearcă să genereze un răspuns text pentru un prompt.
	 *
	 * @param prompt promptul complet trimis modelului
	 * @return textul generat sau {@link Optional#empty()} la eroare
	 */
	Optional<String> tryGenerate(String prompt);

	/**
	 * Încearcă să analizeze o imagine a unui articol vestimentar.
	 *
	 * @param imageBytes conținutul binar al imaginii
	 * @param mimeType   tipul MIME al imaginii (ex. {@code image/jpeg})
	 * @param prompt     instrucțiunea pentru model (ce să extragă din imagine)
	 * @return textul generat (de regulă JSON structurat) sau {@link Optional#empty()} la eroare
	 */
	Optional<String> tryAnalyzeClothingImage(byte[] imageBytes, String mimeType, String prompt);

	/**
	 * Numele afișabil al providerului activ (ex. „Google Gemini”, „OpenCode / glm-5.3-flash”).
	 *
	 * @return numele afișat în interfață
	 */
	default String displayName() {
		return "AI";
	}

	/**
	 * Generează o recomandare text, transformând erorile în mesaje prietenoase.
	 *
	 * @param prompt promptul complet trimis modelului
	 * @return textul generat sau un mesaj descriptiv al problemei apărute
	 */
	default String generateRecommendation(String prompt) {
		return tryGenerate(prompt).orElseGet(() -> "AI nu este disponibil acum (neconfigurat sau erori de rețea). "
			+ "Recomandarea se bazează pe regulile locale ale aplicației.");
	}

	/**
	 * Analizează o imagine, transformând erorile în mesaje prietenoase.
	 *
	 * @param imageBytes conținutul binar al imaginii
	 * @param mimeType   tipul MIME al imaginii
	 * @param prompt     instrucțiunea pentru model
	 * @return textul generat sau un mesaj descriptiv al problemei apărute
	 */
	default String analyzeClothingImage(byte[] imageBytes, String mimeType, String prompt) {
		return tryAnalyzeClothingImage(imageBytes, mimeType, prompt).orElseGet(() ->
			"AI nu este disponibil acum (neconfigurat sau erori de rețea). Analiza imaginii nu a putut fi realizată.");
	}
}
