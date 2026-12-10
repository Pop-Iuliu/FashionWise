package ro.fashionwise.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Proprietăți pentru integrarea AI OpenCode (inferența de la opencode.ai,
 * compatibilă OpenAI). Modelul implicit este GLM-5.3-Flash (multimodal: text + imagini).
 *
 * @param apiKey  cheia personală din Console (sau cea din OpenCode CLI)
 * @param model   identificatorul modelului (ex. {@code glm-5.3-flash})
 * @param baseUrl baza URL a endpoint-ului de inferență
 */
@ConfigurationProperties(prefix = "fashionwise.opencode")
public record OpenCodeProperties(
	String apiKey,
	String model,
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
