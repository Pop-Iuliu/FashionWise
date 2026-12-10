package ro.fashionwise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.MockRestServiceServer.bindTo;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.jsonPath;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import ro.fashionwise.config.OpenCodeProperties;

/**
 * Teste de integrare HTTP pentru {@link OpenCodeService} (endpoint-ul de inferență
 * OpenCode, compatibil OpenAI), cu server REST mock-uit.
 */
class OpenCodeServiceTest {

	private final OpenCodeProperties properties =
		new OpenCodeProperties("test-key", "glm-5.3-flash", "https://opencode.ai");

	private static final String RESPONSE_JSON = """
		{"choices":[{"message":{"content":"VERDICT: RECOMANDAT\\n1. ok"}}]}
		""";

	@Test
	void generateReturnsAssistantContent() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://opencode.ai");
		MockRestServiceServer server = bindTo(builder).build();
		server.expect(requestTo("https://opencode.ai/inference/openai/v1/chat/completions"))
			.andExpect(method(HttpMethod.POST))
			.andExpect(header("Authorization", "Bearer test-key"))
			.andExpect(jsonPath("$.model").value("glm-5.3-flash"))
			.andRespond(withSuccess(RESPONSE_JSON, MediaType.APPLICATION_JSON));

		OpenCodeService service = new OpenCodeService(properties, builder.build());

		assertThat(service.tryGenerate("prompt")).hasValueSatisfying(
			text -> assertThat(text).contains("VERDICT: RECOMANDAT"));
		server.verify();
	}

	@Test
	void withoutApiKeyNoHttpRequestIsMade() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://opencode.ai");
		MockRestServiceServer server = bindTo(builder).build();
		OpenCodeService service = new OpenCodeService(
			new OpenCodeProperties("", "glm-5.3-flash", "https://opencode.ai"), builder.build());

		assertThat(service.isConfigured()).isFalse();
		assertThat(service.tryGenerate("prompt")).isEmpty();
		server.verify();
	}

	@Test
	void httpErrorIsHandledGracefully() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://opencode.ai");
		MockRestServiceServer server = bindTo(builder).build();
		server.expect(requestTo("https://opencode.ai/inference/openai/v1/chat/completions"))
			.andRespond(withStatus(HttpStatus.UNAUTHORIZED));
		server.expect(requestTo("https://opencode.ai/inference/openai/v1/chat/completions"))
			.andRespond(withStatus(HttpStatus.UNAUTHORIZED));

		OpenCodeService service = new OpenCodeService(properties, builder.build());

		assertThat(service.tryGenerate("prompt")).isEmpty();
		assertThat(service.generateRecommendation("prompt")).contains("nu este disponibil");
	}

	@Test
	void imageAnalysisSendsDataUriAndReturnsContent() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://opencode.ai");
		MockRestServiceServer server = bindTo(builder).build();
		server.expect(requestTo("https://opencode.ai/inference/openai/v1/chat/completions"))
			.andExpect(jsonPath("$.messages[0].content[0].type").value("text"))
			.andExpect(jsonPath("$.messages[0].content[1].type").value("image_url"))
			.andRespond(withSuccess(
				"{\"choices\":[{\"message\":{\"content\":\"{\\\"category\\\":\\\"Pantaloni\\\"}\"}}]}",
				MediaType.APPLICATION_JSON));

		OpenCodeService service = new OpenCodeService(properties, builder.build());

		assertThat(service.tryAnalyzeClothingImage(new byte[] { 1, 2, 3 }, "image/png", "analizează"))
			.hasValueSatisfying(text -> assertThat(text).contains("Pantaloni"));
		server.verify();
	}
}
