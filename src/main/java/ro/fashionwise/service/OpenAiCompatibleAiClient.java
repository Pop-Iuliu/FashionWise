package ro.fashionwise.service;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;

/**
 * Clasă de bază pentru clienții AI compatibili cu API-ul OpenAI (Chat Completions):
 * OpenCode (opencode.ai) și Groq (api.groq.com) expun ambele acest protocol, deci
 * generarea de text și analiza de imagini sunt implementate o singură dată aici.
 *
 * <p>Comportamentul la erori urmează contractul {@link AiClient}: orice problemă
 * (cheie lipsă, HTTP 4xx/5xx, timeout) → {@link Optional#empty()}, niciodată excepție
 * propagată în UI.</p>
 */
public abstract class OpenAiCompatibleAiClient implements AiClient {

	/**
	 * Timeout de conectare la API.
	 */
	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

	/**
	 * Timeout pentru răspunsul complet al modelului.
	 */
	private static final Duration READ_TIMEOUT = Duration.ofSeconds(60);

	private final String apiKey;
	private final String chatModel;
	private final String visionModel;
	private final RestClient restClient;

	/**
	 * Creează clientul compatibil OpenAI.
	 *
	 * @param apiKey      cheia API (poate fi goală — atunci {@link #isConfigured()} e {@code false})
	 * @param chatModel   modelul folosit pentru generarea de text
	 * @param visionModel modelul folosit pentru analiza imaginilor; {@code null} = același cu chatModel
	 * @param restClient  clientul REST construit cu {@link #buildRestClient(String)} pe baza URL-ului providerului
	 */
	protected OpenAiCompatibleAiClient(String apiKey, String chatModel, String visionModel, RestClient restClient) {
		this.apiKey = apiKey;
		this.chatModel = chatModel;
		this.visionModel = visionModel;
		this.restClient = restClient;
	}

	/**
	 * Construiește un client REST cu timeout-uri stricte pentru baza URL dată.
	 *
	 * @param baseUrl baza URL a API-ului
	 * @return clientul REST configurat
	 */
	protected static RestClient buildRestClient(String baseUrl) {
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
			HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
		requestFactory.setReadTimeout(READ_TIMEOUT);
		return RestClient.builder()
			.baseUrl(baseUrl)
			.requestFactory(requestFactory)
			.build();
	}

	/**
	 * Calea absolută a endpoint-ului de Chat Completions, specifică fiecărui provider
	 * (ex. OpenCode: {@code /inference/openai/v1/chat/completions}, Groq: {@code /openai/v1/chat/completions}).
	 *
	 * @return calea completă, relativă la baza URL
	 */
	protected abstract String chatCompletionsPath();

	@Override
	public boolean isConfigured() {
		return apiKey != null && !apiKey.isBlank();
	}

	@Override
	public Optional<String> tryGenerate(String prompt) {
		return tryChat(chatModel, List.of(Map.of("role", "user", "content", prompt)));
	}

	@Override
	public Optional<String> tryAnalyzeClothingImage(byte[] imageBytes, String mimeType, String prompt) {
		String dataUri = "data:" + mimeType + ";base64," + Base64.getEncoder().encodeToString(imageBytes);
		List<Map<String, Object>> content = List.of(
			Map.of("type", "text", "text", prompt),
			Map.of("type", "image_url", "image_url", Map.of("url", dataUri))
		);
		return tryChat(visionModel != null && !visionModel.isBlank() ? visionModel : chatModel,
			List.of(Map.of("role", "user", "content", content)));
	}

	/**
	 * Apelează Chat Completions cu modelul și mesajele date și extrage textul primului răspuns.
	 *
	 * @param model    identificatorul modelului (chat sau vision)
	 * @param messages mesajele conversației (text simplu sau conținut multimodal)
	 * @return textul generat sau {@link Optional#empty()} la orice eroare
	 */
	private Optional<String> tryChat(String model, List<Map<String, Object>> messages) {
		if (!isConfigured()) {
			return Optional.empty();
		}
		try {
			ChatResponse response = restClient.post()
				.uri(chatCompletionsPath())
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
				.contentType(MediaType.APPLICATION_JSON)
				.body(Map.of("model", model, "messages", messages))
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
