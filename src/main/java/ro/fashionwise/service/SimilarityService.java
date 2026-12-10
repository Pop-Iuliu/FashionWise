package ro.fashionwise.service;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import ro.fashionwise.dto.ImageAnalysisResult;
import ro.fashionwise.dto.SimilarItemMatch;
import ro.fashionwise.model.ClothingItem;

/**
 * Identificarea articolelor similare din garderoba utilizatorului, pe baza atributelor
 * extrase de Gemini Vision dintr-o poză.
 *
 * <p>Scorul de similaritate (0-100) este transparent și ușor de testat:</p>
 * <ul>
 *   <li>categorie potrivită → +50 puncte;</li>
 *   <li>culoare potrivită → +30 puncte;</li>
 *   <li>stil potrivit → +20 puncte.</li>
 * </ul>
 *
 * <p>Compararea ignoră diacriticele și diferențele de majuscule („Cămașă” == „camasa”).
 * Articolele sub pragul minim de scor sunt excluse.</p>
 */
@Service
public class SimilarityService {

	/**
	 * Scorul minim pentru ca o potrivire să fie considerată relevantă.
	 */
	public static final int MIN_SCORE = 50;

	private static final int CATEGORY_SCORE = 50;
	private static final int COLOR_SCORE = 30;
	private static final int STYLE_SCORE = 20;

	private final ClothingItemService clothingItemService;

	/**
	 * Creează serviciul cu serviciul garderobei.
	 *
	 * @param clothingItemService serviciul prin care se obțin articolele utilizatorului
	 */
	public SimilarityService(ClothingItemService clothingItemService) {
		this.clothingItemService = clothingItemService;
	}

	/**
	 * Caută în garderoba utilizatorului curent articolele similare cu rezultatul analizei
	 * de imagine, sortate descrescător după scor.
	 *
	 * @param target   atributele extrase din poză
	 * @param minScore scorul minim de similaritate (ex. {@link #MIN_SCORE})
	 * @return lista potrivirilor (poate fi goală)
	 */
	public List<SimilarItemMatch> findSimilarItems(ImageAnalysisResult target, int minScore) {
		return clothingItemService.findAllForCurrentUser().stream()
			.map(item -> match(target, item))
			.filter(match -> match != null && match.similarityScore() >= minScore)
			.sorted(Comparator.comparingInt(SimilarItemMatch::similarityScore).reversed())
			.toList();
	}

	/**
	 * Calculează potrivirea dintre atributele analizate și un articol existent.
	 *
	 * @param target atributele extrase din poză
	 * @param item   articolul existent în garderobă
	 * @return potrivirea (cu scor și atribute potrivite) sau {@code null} dacă scorul e sub prag
	 */
	static SimilarItemMatch match(ImageAnalysisResult target, ClothingItem item) {
		List<String> matched = new ArrayList<>();
		int score = 0;
		if (equalsNormalized(target.category(), item.getCategory())) {
			score += CATEGORY_SCORE;
			matched.add("categorie");
		}
		if (equalsNormalized(target.color(), item.getColor())) {
			score += COLOR_SCORE;
			matched.add("culoare");
		}
		if (equalsNormalized(target.style(), item.getStyle())) {
			score += STYLE_SCORE;
			matched.add("stil");
		}
		return score >= MIN_SCORE ? new SimilarItemMatch(item, score, List.copyOf(matched)) : null;
	}

	/**
	 * Normalizează un text pentru comparație: elimină diacriticele, reduce la minuscule
	 * și taie spațiile.
	 *
	 * @param value textul de normalizat (poate fi {@code null})
	 * @return textul normalizat sau {@code null} pentru valori goale
	 */
	static String normalize(String value) {
		if (value == null || value.isBlank()) {
			return null;
		}
		String decomposed = Normalizer.normalize(value.strip().toLowerCase(Locale.ROOT), Normalizer.Form.NFD);
		return decomposed.replaceAll("\\p{M}+", "");
	}

	private static boolean equalsNormalized(String left, String right) {
		String normalizedLeft = normalize(left);
		String normalizedRight = normalize(right);
		return normalizedLeft != null && normalizedRight != null && normalizedLeft.equals(normalizedRight);
	}
}
