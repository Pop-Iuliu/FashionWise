package ro.fashionwise.service;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientResponseException;
import ro.fashionwise.config.GeminiProperties;

/**
 * Client REST pentru Google Gemini API (generare text și analiză de imagini),
 * implementare {@link AiClient} activă implicit ({@code fashionwise.ai.provider=gemini}).
 *
 * <p>Metodele {@code try*} returnează {@link Optional#empty()} pentru orice fel de
 * problemă (cheie lipsă, eroare HTTP, timeout, rețea) — apelantul decide dacă afișează
 * mesaj sau folosește un fallback.</p>
 */
@Service
@ConditionalOnProperty(name = "fashionwise.ai.provider", havingValue = "gemini", matchIfMissing = true)
public class GeminiService implements AiClient {

	/**
	 * Timeout de conectare la API.
	 */
	private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);

	/**
	 * Timeout pentru răspunsul complet al modelului (generarea poate dura zeci de secunde).
	 */
	private static final Duration READ_TIMEOUT = Duration.ofSeconds(60);

	private final GeminiProperties properties;
	private final RestClient restClient;

	/**
	 * Creează serviciul cu un client REST configurat cu timeout-uri stricte.
	 *
	 * @param properties proprietățile de configurare Gemini (cheie, model, URL bază)
	 */
	@Autowired
	public GeminiService(GeminiProperties properties) {
		this(properties, buildRestClient(properties));
	}

	/**
	 * Constructor de test: permite injectarea unui client REST mock-abil.
	 *
	 * @param properties proprietățile de configurare
	 * @param restClient clientul REST de folosit
	 */
	GeminiService(GeminiProperties properties, RestClient restClient) {
		this.properties = properties;
		this.restClient = restClient;
	}

	private static RestClient buildRestClient(GeminiProperties properties) {
		JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(
			HttpClient.newBuilder().connectTimeout(CONNECT_TIMEOUT).build());
		requestFactory.setReadTimeout(READ_TIMEOUT);
		return RestClient.builder()
			.baseUrl(properties.baseUrl())
			.requestFactory(requestFactory)
			.build();
	}

	/**
	 * Verifică dacă integrarea AI este pregătită de utilizare.
	 *
	 * @return {@code true} dacă există o cheie API configurată
	 */
	@Override
	public boolean isConfigured() {
		return properties.isConfigured();
	}

	/**
	 * Încearcă să genereze o recomandare text; la orice problemă returnează empty.
	 *
	 * @param prompt promptul complet trimis modelului
	 * @return textul generat de model sau {@link Optional#empty()} la eroare
	 */
	@Override
	public Optional<String> tryGenerate(String prompt) {
		if (!isConfigured()) {
			return Optional.empty();
		}
		return tryCall(Map.of("contents", List.of(Map.of("parts", List.of(Map.of("text", prompt))))));
	}

	/**
	 * Încearcă să analizeze o imagine a unui articol vestimentar; la orice problemă returnează empty.
	 *
	 * @param imageBytes conținutul binar al imaginii
	 * @param mimeType   tipul MIME al imaginii (ex. {@code image/jpeg})
	 * @param prompt     instrucțiunea pentru model (ce să extragă din imagine)
	 * @return textul generat (de regulă JSON structurat) sau {@link Optional#empty()} la eroare
	 */
	@Override
	public Optional<String> tryAnalyzeClothingImage(byte[] imageBytes, String mimeType, String prompt) {
		if (!isConfigured()) {
			return Optional.empty();
		}
		String base64 = Base64.getEncoder().encodeToString(imageBytes);
		Map<String, Object> body = Map.of(
			"contents", List.of(
				Map.of("parts", List.of(
					Map.of("text", prompt),
					Map.of("inline_data", Map.of(
						"mime_type", mimeType,
						"data", base64
					))
				))
			)
		);
		return tryCall(body);
	}

	/**
	 * Numele afișabil al providerului.
	 *
	 * @return „Google Gemini”
	 */
	@Override
	public String displayName() {
		return "Google Gemini";
	}

	private Optional<String> tryCall(Map<String, Object> body) {
		try {
			GeminiResponse response = restClient.post()
				.uri("/v1beta/models/{model}:generateContent", properties.model())
				.header("x-goog-api-key", properties.apiKey())
				.contentType(MediaType.APPLICATION_JSON)
				.body(body)
				.retrieve()
				.body(GeminiResponse.class);

			if (response == null || response.candidates() == null || response.candidates().isEmpty()
				|| response.candidates().getFirst().content() == null
				|| response.candidates().getFirst().content().parts() == null
				|| response.candidates().getFirst().content().parts().isEmpty()) {
				return Optional.empty();
			}
			return Optional.ofNullable(response.candidates().getFirst().content().parts().getFirst().text());
		} catch (RestClientResponseException ex) {
			return Optional.empty();
		} catch (RuntimeException ex) {
			return Optional.empty();
		}
	}

	private record GeminiResponse(List<Candidate> candidates) {
	}

	private record Candidate(Content content) {
	}

	private record Content(List<Part> parts) {
	}

	private record Part(String text) {
	}
}
