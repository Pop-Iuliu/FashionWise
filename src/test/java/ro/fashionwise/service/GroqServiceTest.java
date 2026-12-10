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
import ro.fashionwise.config.GroqProperties;

/**
 * Teste de integrare HTTP pentru {@link GroqService} (API compatibil OpenAI de la
 * api.groq.com), cu server REST mock-uit.
 */
class GroqServiceTest {

	private final GroqProperties properties = new GroqProperties(
		"gsk-test-key", "llama-3.3-70b-versatile", "meta-llama/llama-4-scout-17b-16e-instruct", "https://api.groq.com");

	@Test
	void generateUsesChatModelOnGroqEndpoint() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.groq.com");
		MockRestServiceServer server = bindTo(builder).build();
		server.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
			.andExpect(method(HttpMethod.POST))
			.andExpect(header("Authorization", "Bearer gsk-test-key"))
			.andExpect(jsonPath("$.model").value("llama-3.3-70b-versatile"))
			.andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"RECOMANDAT\"}}]}",
				MediaType.APPLICATION_JSON));

		GroqService service = new GroqService(properties, builder.build());

		assertThat(service.tryGenerate("prompt")).hasValueSatisfying(
			text -> assertThat(text).isEqualTo("RECOMANDAT"));
		server.verify();
	}

	@Test
	void imageAnalysisUsesSeparateVisionModel() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.groq.com");
		MockRestServiceServer server = bindTo(builder).build();
		server.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
			.andExpect(jsonPath("$.model").value("meta-llama/llama-4-scout-17b-16e-instruct"))
			.andExpect(jsonPath("$.messages[0].content[1].type").value("image_url"))
			.andRespond(withSuccess("{\"choices\":[{\"message\":{\"content\":\"{\\\"category\\\":\\\"Jachetă\\\"}\"}}]}",
				MediaType.APPLICATION_JSON));

		GroqService service = new GroqService(properties, builder.build());

		assertThat(service.tryAnalyzeClothingImage(new byte[] { 1, 2, 3 }, "image/jpeg", "analizează"))
			.hasValueSatisfying(text -> assertThat(text).contains("Jachetă"));
		server.verify();
	}

	@Test
	void withoutApiKeyNoHttpRequestIsMade() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.groq.com");
		MockRestServiceServer server = bindTo(builder).build();
		GroqService service = new GroqService(
			new GroqProperties(null, "llama-3.3-70b-versatile", null, "https://api.groq.com"), builder.build());

		assertThat(service.isConfigured()).isFalse();
		assertThat(service.tryGenerate("prompt")).isEmpty();
		server.verify();
	}

	@Test
	void httpErrorIsHandledGracefully() {
		RestClient.Builder builder = RestClient.builder().baseUrl("https://api.groq.com");
		MockRestServiceServer server = bindTo(builder).build();
		server.expect(requestTo("https://api.groq.com/openai/v1/chat/completions"))
			.andRespond(withStatus(HttpStatus.FORBIDDEN));

		GroqService service = new GroqService(properties, builder.build());

		assertThat(service.tryGenerate("prompt")).isEmpty();
		assertThat(service.displayName()).isEqualTo("Groq / llama-3.3-70b-versatile");
		server.verify();
	}
}
