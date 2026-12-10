package ro.fashionwise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.MockRestServiceServer.bindTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import ro.fashionwise.config.GeminiProperties;

/**
 * Teste de integrare HTTP pentru {@link GeminiService}, cu server REST mock-uit
 * (fără apeluri reale către Google).
 */
class GeminiServiceTest {

	private final GeminiProperties properties = new GeminiProperties("test-key", "gemini-test", "https://genai.test");

	private static final String RESPONSE_JSON = """
		{"candidates":[{"content":{"parts":[{"text":"VERDICT: RECOMANDAT\\n1. ok"}]}}]}
		""";

	@Test
	void generateReturnsTextFromSuccessfulResponse() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://genai.test");
		MockRestServiceServer server = bindTo(builder).build();
		server.expect(requestTo("https://genai.test/v1beta/models/gemini-test:generateContent"))
			.andExpect(method(HttpMethod.POST))
			.andRespond(withSuccess(RESPONSE_JSON, MediaType.APPLICATION_JSON));

		GeminiService service = new GeminiService(properties, builder.build());

		assertThat(service.generateRecommendation("prompt")).contains("VERDICT: RECOMANDAT");
		server.verify();
	}

	@Test
	void tryGenerateReturnsOptionalWithText() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://genai.test");
		MockRestServiceServer server = bindTo(builder).build();
		server.expect(requestTo("https://genai.test/v1beta/models/gemini-test:generateContent"))
			.andRespond(withSuccess(RESPONSE_JSON, MediaType.APPLICATION_JSON));

		GeminiService service = new GeminiService(properties, builder.build());

		assertThat(service.tryGenerate("prompt")).isPresent();
	}

	@Test
	void withoutApiKeyNoHttpRequestIsMade() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://genai.test");
		MockRestServiceServer server = bindTo(builder).build();
		GeminiService service = new GeminiService(
			new GeminiProperties(null, "gemini-test", "https://genai.test"), builder.build());

		assertThat(service.isConfigured()).isFalse();
		assertThat(service.generateRecommendation("prompt")).contains("nu este disponibil");

		server.verify();
	}

	@Test
	void httpErrorIsHandledGracefully() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://genai.test");
		MockRestServiceServer server = bindTo(builder).build();
		server.expect(requestTo("https://genai.test/v1beta/models/gemini-test:generateContent"))
			.andRespond(withStatus(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS));
		server.expect(requestTo("https://genai.test/v1beta/models/gemini-test:generateContent"))
			.andRespond(withStatus(org.springframework.http.HttpStatus.TOO_MANY_REQUESTS));

		GeminiService service = new GeminiService(properties, builder.build());

		assertThat(service.tryGenerate("prompt")).isEmpty();
		assertThat(service.generateRecommendation("prompt")).contains("nu este disponibil");
	}

	@Test
	void networkFailureIsHandledGracefully() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://genai.test");
		MockRestServiceServer server = bindTo(builder).build();
		server.expect(requestTo("https://genai.test/v1beta/models/gemini-test:generateContent"))
			.andRespond(withException(new IOException("conexiune întreruptă")));

		GeminiService service = new GeminiService(properties, builder.build());

		assertThat(service.tryGenerate("prompt")).isEmpty();
	}

	@Test
	void imageAnalysisSendsImageAndReturnsText() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://genai.test");
		MockRestServiceServer server = bindTo(builder).build();
		server.expect(requestTo("https://genai.test/v1beta/models/gemini-test:generateContent"))
			.andRespond(withSuccess(
				"{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"{\\\"category\\\":\\\"Pantaloni\\\"}\"}]}}]}",
				MediaType.APPLICATION_JSON));

		GeminiService service = new GeminiService(properties, builder.build());

		assertThat(service.tryAnalyzeClothingImage(new byte[] { 1, 2, 3 }, "image/png", "analizează"))
			.hasValueSatisfying(text -> assertThat(text).contains("Pantaloni"));
		assertThat(properties.apiKey()).isEqualTo("test-key");
		assertThat(StandardCharsets.UTF_8).isNotNull();
	}
}
