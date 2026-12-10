package ro.fashionwise.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Teste MockMvc pentru {@link AdvisorController}: consultantul text și
 * verificarea după poză.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AdvisorControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void advisorPageRenders() throws Exception {
		mockMvc.perform(get("/advisor"))
			.andExpect(status().isOk())
			.andExpect(view().name("advisor/index"))
			.andExpect(model().attributeExists("purchaseAdviceForm"));
	}

	@Test
	void evaluateReturnsAdviceWithFallbackRules() throws Exception {
		mockMvc.perform(post("/advisor/evaluate")
				.param("name", "Blugi slim")
				.param("category", "Pantaloni")
				.param("estimatedPrice", "320"))
			.andExpect(status().isOk())
			.andExpect(view().name("advisor/index"))
			.andExpect(model().attributeExists("advice"));
	}

	@Test
	void evaluateRejectsInvalidInput() throws Exception {
		mockMvc.perform(post("/advisor/evaluate")
				.param("category", "Pantaloni")
				.param("estimatedPrice", "-5"))
			.andExpect(status().isOk())
			.andExpect(view().name("advisor/index"))
			.andExpect(model().attributeHasFieldErrors("purchaseAdviceForm", "name", "estimatedPrice"));
	}

	@Test
	void imageCheckPageRenders() throws Exception {
		mockMvc.perform(get("/advisor/image"))
			.andExpect(status().isOk())
			.andExpect(view().name("advisor/image-check"))
			.andExpect(model().attributeExists("aiConfigured"));
	}

	@Test
	void imageCheckWithoutFileRedirectsWithError() throws Exception {
		mockMvc.perform(post("/advisor/image"))
			.andExpect(status().is3xxRedirection())
			.andExpect(redirectedUrl("/advisor/image"))
			.andExpect(flash().attributeExists("errorMessage"));
	}

	@Test
	void imageCheckWithValidImageReturnsResult() throws Exception {
		MockMultipartFile image = new MockMultipartFile("image", "blugi.png", "image/png",
			new byte[] { (byte) 0x89, 'P', 'N', 'G' });

		mockMvc.perform(multipart("/advisor/image").file(image))
			.andExpect(status().isOk())
			.andExpect(view().name("advisor/image-check"))
			.andExpect(model().attributeExists("result", "similarItems"));
	}
}
