package ro.fashionwise.service;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import ro.fashionwise.config.OpenCodeProperties;

/**
 * Client AI OpenCode: inferență prin endpoint-ul compatibil OpenAI de la opencode.ai
 * ({@code /inference/openai/v1/chat/completions}), cu model implicit
 * {@code glm-5.3-flash} (multimodal — suportă text și imagini).
 *
 * <p>Activ doar când {@code fashionwise.ai.provider=opencode}; altfel se folosește
 * {@link GeminiService}. Ambele implementează {@link AiClient}, deci restul aplicației
 * nu știe ce provider rulează.</p>
 */
@Service
@ConditionalOnProperty(name = "fashionwise.ai.provider", havingValue = "opencode")
public class OpenCodeService implements AiClient {

	/**
	 * Timeout de conectare la API.
	 */
	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

	/**
	 * Timeout pentru răspunsul complet al modelului.
	 */
	private static final Duration READ_TIMEOUT = Duration.ofSeconds(60);

	private final OpenCodeProperties properties;
	private final RestClient restClient;

	/**
	 * Creează serviciul cu un client REST configurat cu timeout-uri stricte.
	 *
	 * @param properties proprietățile de configurare OpenCode (cheie, model, URL bază)
	 */
	@Autowired
	public OpenCodeService(OpenCodeProperties properties) {
		this(properties, buildRestClient(properties));
	}

	/**
	 * Constructor de test: permite injectarea unui client REST mock-abil.
	 *
	 * @param properties proprietățile de configurare
	 * @param restClient clientul REST de folosit
	 */
	OpenCodeService(OpenCodeProperties properties, RestClient restClient) {
		this.properties = properties;
		this.restClient = restClient;
	}

	private static RestClient buildRestClient(OpenCodeProperties properties) {
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
			HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
		requestFactory.setReadTimeout(READ_TIMEOUT);
		return RestClient.builder()
			.baseUrl(properties.baseUrl())
			.requestFactory(requestFactory)
			.build();
	}

	@Override
	public boolean isConfigured() {
		return properties.isConfigured();
	}

	@Override
	public Optional<String> tryGenerate(String prompt) {
		return tryChat(List.of(Map.of("role", "user", "content", prompt)));
	}

	@Override
	public Optional<String> tryAnalyzeClothingImage(byte[] imageBytes, String mimeType, String prompt) {
		String dataUri = "data:" + mimeType + ";base64," + Base64.getEncoder().encodeToString(imageBytes);
		List<Map<String, Object>> content = List.of(
			Map.of("type", "text", "text", prompt),
			Map.of("type", "image_url", "image_url", Map.of("url", dataUri))
		);
		return tryChat(List.of(Map.of("role", "user", "content", content)));
	}

	/**
	 * Numele afișabil al providerului (include modelul configurat).
	 *
	 * @return ex. „OpenCode / glm-5.3-flash”
	 */
	@Override
	public String displayName() {
		return "OpenCode / " + properties.model();
	}

	/**
	 * Apelează Chat Completions și extrage textul primului răspuns.
	 *
	 * @param messages mesajele conversației (text simplu sau conținut multimodal)
	 * @return textul generat sau {@link Optional#empty()} la orice eroare
	 */
	private Optional<String> tryChat(List<Map<String, Object>> messages) {
		if (!isConfigured()) {
			return Optional.empty();
		}
		try {
			ChatResponse response = restClient.post()
				.uri("/inference/openai/v1/chat/completions")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + properties.apiKey())
				.contentType(MediaType.APPLICATION_JSON)
				.body(Map.of("model", properties.model(), "messages", messages))
				.retrieve()
				.body(ChatResponse.class);

			if (response == null || response.choices() == null || response.choices().isEmpty()
				|| response.choices().getFirst().message() == null) {
				return Optional.empty();
			}
			return Optional.ofNullable(response.choices().getFirst().message().content());
		} catch (RestClientResponseException ex) {
			return Optional.empty();
		} catch (RuntimeException ex) {
			return Optional.empty();
		}
	}

	private record ChatResponse(List<Choice> choices) {
	}

	private record Choice(Message message) {
	}

	private record Message(String content) {
	}
}
