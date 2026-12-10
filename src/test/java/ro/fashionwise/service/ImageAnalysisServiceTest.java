package ro.fashionwise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.fashionwise.dto.ImageAnalysisResult;

/**
 * Teste unitare pentru {@link ImageAnalysisService}: parsarea tolerantă a răspunsului
 * Gemini Vision și comportamentul la lipsa AI-ului.
 */
@ExtendWith(MockitoExtension.class)
class ImageAnalysisServiceTest {

	@Mock
	private GeminiService geminiService;

	@InjectMocks
	private ImageAnalysisService service;

	@Test
	void parsesCleanJsonResponse() {
		ImageAnalysisResult result = ImageAnalysisService.parse(
			"{\"category\":\"Pantaloni\",\"color\":\"Albastru\",\"style\":\"Casual\",\"description\":\"blugi clasici\"}");

		assertThat(result.aiGenerated()).isTrue();
		assertThat(result.category()).isEqualTo("Pantaloni");
		assertThat(result.color()).isEqualTo("Albastru");
		assertThat(result.style()).isEqualTo("Casual");
		assertThat(result.description()).isEqualTo("blugi clasici");
	}

	@Test
	void parsesJsonWrappedInCodeFences() {
		String raw = "Iată rezultatul:\n```json\n"
			+ "{\"category\":\"Rochie\",\"color\":\"Negru\",\"style\":\"Elegant\",\"description\":\"rochie de ocazie\"}"
			+ "\n```\nSucces!";

		ImageAnalysisResult result = ImageAnalysisService.parse(raw);

		assertThat(result.aiGenerated()).isTrue();
		assertThat(result.category()).isEqualTo("Rochie");
	}

	@Test
	void malformedTextFallsBackToUnavailable() {
		assertThat(ImageAnalysisService.parse("Noroc, nu știu ce e în poză").aiGenerated()).isFalse();
		assertThat(ImageAnalysisService.parse("{\"color\":\"Albastru\"}").aiGenerated()).isFalse();
		assertThat(ImageAnalysisService.parse("").aiGenerated()).isFalse();
		assertThat(ImageAnalysisService.parse(null).aiGenerated()).isFalse();
	}

	@Test
	void analyzeUsesUnavailableWhenAiMissing() {
		when(geminiService.tryAnalyzeClothingImage(any(), anyString(), anyString()))
			.thenReturn(Optional.empty());

		ImageAnalysisResult result = service.analyze(new byte[] { 1 }, "image/png");

		assertThat(result.aiGenerated()).isFalse();
		assertThat(result.category()).isNull();
	}

	@Test
	void analyzeSendsPromptRequestingJson() {
		byte[] image = new byte[] { 1, 2, 3 };
		when(geminiService.tryAnalyzeClothingImage(any(), anyString(), anyString()))
			.thenReturn(Optional.empty());

		service.analyze(image, "image/jpeg");

		verify(geminiService).tryAnalyzeClothingImage(image, "image/jpeg", ImageAnalysisService.ANALYSIS_PROMPT);
	}
}
