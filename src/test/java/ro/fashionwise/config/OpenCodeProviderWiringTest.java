package ro.fashionwise.config;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import ro.fashionwise.service.AiClient;
import ro.fashionwise.service.OpenCodeService;

/**
 * Verifică selecția providerului AI prin proprietatea {@code fashionwise.ai.provider}:
 * cu {@code opencode}, bean-ul activ trebuie să fie {@link OpenCodeService}.
 */
@SpringBootTest(properties = "fashionwise.ai.provider=opencode")
class OpenCodeProviderWiringTest {

	@Autowired
	private ApplicationContext applicationContext;

	@Test
	void opencodeBeanIsActiveInsteadOfGemini() {
		AiClient client = applicationContext.getBean(AiClient.class);
		assertThat(client).isInstanceOf(OpenCodeService.class);
		assertThat(applicationContext.containsBeanDefinition("geminiService")).isFalse();
	}
}
