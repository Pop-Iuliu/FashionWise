package ro.fashionwise.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import ro.fashionwise.config.OpenCodeProperties;

/**
 * Client AI OpenCode: inferență prin endpoint-ul compatibil OpenAI de la opencode.ai,
 * cu model implicit {@code glm-5.3-flash} (multimodal — suportă text și imagini).
 *
 * <p>Activ doar când {@code fashionwise.ai.provider=opencode}; altfel se folosește
 * {@link GeminiService}. Ambele implementează {@link AiClient}, deci restul aplicației
 * nu știe ce provider rulează.</p>
 */
@Service
@ConditionalOnProperty(name = "fashionwise.ai.provider", havingValue = "opencode")
public class OpenCodeService extends OpenAiCompatibleAiClient {

	private final OpenCodeProperties properties;

	/**
	 * Creează serviciul pe baza proprietăților configurate.
	 *
	 * @param properties proprietățile de configurare OpenCode (cheie, model, URL bază)
	 */
	@Autowired
	public OpenCodeService(OpenCodeProperties properties) {
		this(properties, OpenAiCompatibleAiClient.buildRestClient(properties.baseUrl()));
	}

	/**
	 * Constructor de test: permite injectarea unui client REST mock-abil.
	 *
	 * @param properties proprietățile de configurare
	 * @param restClient clientul REST de folosit
	 */
	OpenCodeService(OpenCodeProperties properties, RestClient restClient) {
		super(properties.apiKey(), properties.model(), null, restClient);
		this.properties = properties;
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
	 * Endpoint-ul de inferență OpenCode, compatibil OpenAI.
	 *
	 * @return calea către Chat Completions
	 */
	@Override
	protected String chatCompletionsPath() {
		return "/inference/openai/v1/chat/completions";
	}
}
