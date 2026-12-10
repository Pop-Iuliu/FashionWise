package ro.fashionwise.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import ro.fashionwise.service.AiClient;
import ro.fashionwise.service.GroqService;

/**
 * Verifică selecția providerului AI prin proprietatea {@code fashionwise.ai.provider}:
 * cu {@code groq}, bean-ul activ trebuie să fie {@link GroqService}.
 */
@SpringBootTest(properties = "fashionwise.ai.provider=groq")
class GroqProviderWiringTest {

	@Autowired
	private ApplicationContext applicationContext;

	@Test
	void groqBeanIsActiveInsteadOfGeminiOrOpenCode() {
		AiClient client = applicationContext.getBean(AiClient.class);
		assertThat(client).isInstanceOf(GroqService.class);
		assertThat(applicationContext.containsBeanDefinition("geminiService")).isFalse();
		assertThat(applicationContext.containsBeanDefinition("openCodeService")).isFalse();
	}
}
