package ro.fashionwise.dto;

/**
 * Rezultatul analizei AI (Gemini Vision) a imaginii unui articol vestimentar.
 *
 * @param category    tipul articolului detectat (ex. „Pantaloni”); necompletat dacă analiza a eșuat
 * @param color       culoarea principală detectată (poate fi necompletată)
 * @param style       stilul detectat (poate fi necompletat)
 * @param description descrierea scurtă în română (poate fi necompletată)
 * @param aiGenerated {@code true} dacă atributele au fost extrase cu succes din răspunsul AI
 */
public record ImageAnalysisResult(
	String category,
	String color,
	String style,
	String description,
	boolean aiGenerated
) {
	/**
	 * Rezultatul „analiză indisponibilă”: câmpuri goale și {@code aiGenerated = false}.
	 *
	 * @return un rezultat gol, safe pentru randare
	 */
	public static ImageAnalysisResult unavailable() {
		return new ImageAnalysisResult(null, null, null, null, false);
	}
}
