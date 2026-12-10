package ro.fashionwise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.fashionwise.dto.ImageAnalysisResult;
import ro.fashionwise.dto.SimilarItemMatch;
import ro.fashionwise.model.ClothingItem;
import ro.fashionwise.model.Purchase;
import ro.fashionwise.model.User;
import ro.fashionwise.model.WearRecord;

/**
 * Teste unitare pentru {@link SimilarityService}: scorul de similaritate,
 * normalizarea diacriticelor și ordonarea rezultatelor.
 */
@ExtendWith(MockitoExtension.class)
class SimilarityServiceTest {

	@Mock
	private ClothingItemService clothingItemService;

	@InjectMocks
	private SimilarityService service;

	private final ImageAnalysisResult target =
		new ImageAnalysisResult("Pantaloni", "Albastru", "Casual", "blugi albaștri", true);

	private ClothingItem item(String category, String color, String style, int wears) {
		ClothingItem item = new ClothingItem();
		item.setName(category + " " + color);
		item.setCategory(category);
		item.setColor(color);
		item.setStyle(style);
		item.setUser(new User("Elena", "elena@fashionwise.ro"));
		item.setPurchase(new Purchase(new BigDecimal("100"), LocalDate.now(), null));
		for (int k = 0; k < wears; k++) {
			item.getWearRecords().add(new WearRecord(LocalDate.now(), item));
		}
		return item;
	}

	@Test
	void fullMatchScoresHundred() {
		ClothingItem item = item("Pantaloni", "Albastru", "Casual", 2);

		SimilarItemMatch match = SimilarityService.match(target, item);

		assertThat(match.similarityScore()).isEqualTo(100);
		assertThat(match.matchedAttributes()).containsExactly("categorie", "culoare", "stil");
	}

	@Test
	void partialMatchCategoryAndColorScoresEighty() {
		SimilarItemMatch match = SimilarityService.match(target, item("Pantaloni", "albastru", "Elegant", 0));

		assertThat(match.similarityScore()).isEqualTo(80);
		assertThat(match.matchedAttributes()).containsExactly("categorie", "culoare");
	}

	@Test
	void normalizationIgnoresDiacriticsAndCase() {
		ClothingItem item = item("PANTALONI", "ÁLBASTRU", "casual", 0);

		SimilarItemMatch match = SimilarityService.match(target, item);

		assertThat(match.similarityScore()).isEqualTo(100);
	}

	@Test
	void blankTargetAttributesDoNotMatch() {
		ImageAnalysisResult blank = ImageAnalysisResult.unavailable();

		assertThat(SimilarityService.match(blank, item("Pantaloni", "Albastru", "Casual", 0))).isNull();
		assertThat(SimilarityService.normalize("   ")).isNull();
	}

	@Test
	void styleOnlyMatchIsBelowThreshold() {
		assertThat(SimilarityService.match(target, item("Rochie", "Roșu", "Casual", 0))).isNull();
	}

	@Test
	void findSimilarItemsSortsDescendingByScore() {
		ClothingItem full = item("Pantaloni", "Albastru", "Casual", 0);
		ClothingItem partial = item("Pantaloni", "Verde", "Sport", 3);
		when(clothingItemService.findAllForCurrentUser()).thenReturn(List.of(partial, full));

		List<SimilarItemMatch> matches = service.findSimilarItems(target, SimilarityService.MIN_SCORE);

		assertThat(matches).extracting(SimilarItemMatch::similarityScore).containsExactly(100, 50);
	}
}
