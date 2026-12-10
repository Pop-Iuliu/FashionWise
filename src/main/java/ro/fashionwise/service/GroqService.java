package ro.fashionwise.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import ro.fashionwise.config.GroqProperties;

/**
 * Client AI Groq: inferență ultra-rapidă prin API-ul compatibil OpenAI de la api.groq.com.
 *
 * <p>Activ doar când {@code fashionwise.ai.provider=groq}. Deoarece modelele Groq sunt
 * specializate (text sau viziune), analiza imaginilor se face cu modelul de viziune
 * configurat separat ({@code fashionwise.groq.vision-model}).</p>
 */
@Service
@ConditionalOnProperty(name = "fashionwise.ai.provider", havingValue = "groq")
public class GroqService extends OpenAiCompatibleAiClient {

	private final GroqProperties properties;

	/**
	 * Creează serviciul pe baza proprietăților configurate.
	 *
	 * @param properties proprietățile de configurare Groq (cheie, modele, URL bază)
	 */
	@Autowired
	public GroqService(GroqProperties properties) {
		this(properties, OpenAiCompatibleAiClient.buildRestClient(properties.baseUrl()));
	}

	/**
	 * Constructor de test: permite injectarea unui client REST mock-abil.
	 *
	 * @param properties proprietățile de configurare
	 * @param restClient clientul REST de folosit
	 */
	GroqService(GroqProperties properties, RestClient restClient) {
		super(properties.apiKey(), properties.chatModel(), properties.visionModel(), restClient);
		this.properties = properties;
	}

	/**
	 * Numele afișabil al providerului (include modelul de chat configurat).
	 *
	 * @return ex. „Groq / llama-3.3-70b-versatile”
	 */
	@Override
	public String displayName() {
		return "Groq / " + properties.chatModel();
	}

	/**
	 * Endpoint-ul Groq, compatibil OpenAI.
	 *
	 * @return calea către Chat Completions
	 */
	@Override
	protected String chatCompletionsPath() {
		return "/openai/v1/chat/completions";
	}
}
