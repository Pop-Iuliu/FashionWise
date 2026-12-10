package ro.fashionwise.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Proprietăți pentru integrarea AI Groq (api.groq.com, compatibil OpenAI).
 *
 * <p>Groq folosește modele distincte pentru text și pentru viziune, deci sunt două
 * proprietăți de model separate.</p>
 *
 * @param apiKey      cheia personală din console.groq.com
 * @param chatModel   modelul de text (ex. {@code llama-3.3-70b-versatile})
 * @param visionModel modelul multimodal pentru analiza imaginilor
 *                    (ex. {@code meta-llama/llama-4-scout-17b-16e-instruct})
 * @param baseUrl     baza URL a API-ului
 */
@ConfigurationProperties(prefix = "fashionwise.groq")
public record GroqProperties(
	String apiKey,
	String chatModel,
	String visionModel,
	String baseUrl
) {
	/**
	 * Verifică dacă integrarea este pregătită de utilizare.
	 *
	 * @return {@code true} dacă există o cheie API configurată
	 */
	public boolean isConfigured() {
		return apiKey != null && !apiKey.isBlank();
	}
}
