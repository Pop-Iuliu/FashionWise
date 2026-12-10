package ro.fashionwise;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

/**
 * Teste pentru tratarea globală a erorilor (pagini 404/500 prietenoase).
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class ErrorHandlingMvcTest {

	@Autowired
	private MockMvc mockMvc;

	@Test
	void missingWardrobeItemRendersFriendly404() throws Exception {
		mockMvc.perform(get("/wardrobe/99999"))
			.andExpect(status().isNotFound())
			.andExpect(view().name("error/404"))
			.andExpect(model().attributeExists("message"));
	}

	@Test
	void unknownUrlRendersFriendly404() throws Exception {
		mockMvc.perform(get("/ruta-inexistenta"))
			.andExpect(status().isNotFound())
			.andExpect(view().name("error/404"));
	}
}
