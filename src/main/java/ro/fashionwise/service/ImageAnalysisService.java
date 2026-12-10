package ro.fashionwise.service;

import java.util.Optional;
import org.springframework.stereotype.Service;
import ro.fashionwise.dto.ImageAnalysisResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Analiza imaginilor articolelor vestimentare prin Google Gemini Vision.
 *
 * <p>Modelul este instrușit să răspundă strict cu un obiect JSON cu câmpurile
 * {@code category}, {@code color}, {@code style}, {@code description}. Răspunsul este
 * curățat de eventualele marcaje de bloc de cod (```) și parsat tolerant: orice eșec
 * de parsare sau lipsă de răspuns conduce la un rezultat gol
 * ({@link ImageAnalysisResult#unavailable()}), niciodată la excepție propagată în UI.</p>
 *
 * <p>Decizie YAGNI: nu se folosesc embeddings sau computer vision local — clientul AI activ
 * (Gemini sau GLM prin OpenCode) extrage atributele, iar compararea cu garderoba se face
 * transparent în {@link SimilarityService}.</p>
 */
@Service
public class ImageAnalysisService {

	private final AiClient aiClient;

	private static final JsonMapper jsonMapper = JsonMapper.builder().build();

	/**
	 * Creează serviciul cu clientul AI activ.
	 *
	 * @param aiClient clientul AI (Gemini sau OpenCode/GLM — ambele multimodale)
	 */
	public ImageAnalysisService(AiClient aiClient) {
		this.aiClient = aiClient;
	}

	/**
	 * Verifică dacă integrarea AI este pregătită (cheie API configurată).
	 *
	 * @return {@code true} dacă analiza de imagini poate rula
	 */
	public boolean isConfigured() {
		return aiClient.isConfigured();
	}

	/**
	 * Instrucțiunea exactă trimisă modelului pentru extragerea atributelor.
	 */
	static final String ANALYSIS_PROMPT = """
		Analizează imaginea unui articol vestimentar. Răspunde EXCLUSIV cu un obiect JSON
		(fără explicații suplimentare, fără blocuri de cod), cu câmpurile:
		{"category":"tipul articolului în română (ex. Pantaloni, Rochie, Jachetă, Tricou)",
		 "color":"culoarea principală în română",
		 "style":"stilul în română (ex. Casual, Elegant, Sport)",
		 "description":"o descriere scurtă în română a articolului"}
		""";

	/**
	 * Analizează imaginea unui articol și extrage tipul, culoarea, stilul și o descriere.
	 *
	 * @param imageBytes conținutul binar al imaginii
	 * @param mimeType   tipul MIME al imaginii
	 * @return rezultatul analizei; dacă AI-ul nu e disponibil sau răspunsul nu poate fi
	 *         interpretat, rezultatul gol ({@code aiGenerated = false})
	 */
	public ImageAnalysisResult analyze(byte[] imageBytes, String mimeType) {
		return aiClient.tryAnalyzeClothingImage(imageBytes, mimeType, ANALYSIS_PROMPT)
			.map(ImageAnalysisService::parse)
			.orElseGet(ImageAnalysisResult::unavailable);
	}

	/**
	 * Parge răspunsul brut al modelului într-un rezultat structurat.
	 *
	 * <p>Strategie: se extrage textul dintre primul „{” și ultimul „}” (astfel sunt
	 * eliminate orice marcaje de cod sau texte însoțitoare), apoi se face parsarea JSON.
	 * Eșecul de parsare nu aruncă excepție — returnează rezultatul gol.</p>
	 *
	 * @param raw răspunsul brut al modelului
	 * @return rezultatul parsat sau {@link ImageAnalysisResult#unavailable()}
	 */
	static ImageAnalysisResult parse(String raw) {
		if (raw == null || raw.isBlank()) {
			return ImageAnalysisResult.unavailable();
		}
		int start = raw.indexOf('{');
		int end = raw.lastIndexOf('}');
		if (start < 0 || end <= start) {
			return ImageAnalysisResult.unavailable();
		}
		try {
			var node = jsonMapper.readTree(raw.substring(start, end + 1));
			String category = textOrNull(node, "category");
			String color = textOrNull(node, "color");
			String style = textOrNull(node, "style");
			String description = textOrNull(node, "description");
			if (category == null) {
				return ImageAnalysisResult.unavailable();
			}
			return new ImageAnalysisResult(category, color, style, description, true);
		} catch (Exception ex) {
			return ImageAnalysisResult.unavailable();
		}
	}

	private static String textOrNull(JsonNode node, String field) {
		JsonNode value = node.get(field);
		return value == null || value.isNull() ? null : value.asText();
	}
}
