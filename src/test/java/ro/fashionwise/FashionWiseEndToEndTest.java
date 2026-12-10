package ro.fashionwise;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ro.fashionwise.model.ClothingItem;
import ro.fashionwise.repository.ClothingItemRepository;
import ro.fashionwise.repository.UserRepository;
import ro.fashionwise.service.CurrentUserService;

/**
 * Test end-to-end pe fluxul complet al aplicației: adăugare articol cu poză →
 * purtări și Cost Per Wear → buget → statistici → consultant AI → verificare poză.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class FashionWiseEndToEndTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ClothingItemRepository clothingItemRepository;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private CurrentUserService currentUserService;

	@Test
	void fullUserJourneyWorks() throws Exception {
		// 1. Adaugă articol nou (cu poză) prin formularul din garderobă
		MockMultipartFile image = new MockMultipartFile("image", "blugi-e2e.png", "image/png",
			new byte[] { (byte) 0x89, 'P', 'N', 'G' });
		mockMvc.perform(multipart("/wardrobe")
				.file(image)
				.param("name", "Blugi E2E")
				.param("category", "Pantaloni")
				.param("color", "Albastru")
				.param("style", "Casual")
				.param("price", "100")
				.param("purchaseDate", LocalDate.now().toString()))
			.andExpect(status().is3xxRedirection());

		Long itemId = clothingItemRepository.findAll().stream()
			.filter(item -> "Blugi E2E".equals(item.getName()))
			.findFirst()
			.orElseThrow()
			.getId();

		// 2. Înregistrează două purtări rapide
		mockMvc.perform(post("/wardrobe/{id}/wears/quick", itemId)).andExpect(status().is3xxRedirection());
		mockMvc.perform(post("/wardrobe/{id}/wears/quick", itemId)).andExpect(status().is3xxRedirection());

		// 3. Detaliul arată 2 purtări și CPW 50,00 RON
		String detail = mockMvc.perform(get("/wardrobe/{id}", itemId))
			.andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString();
		assertThat(detail).contains("Cost per purtare").contains("50,00 RON").contains("uploads/");

		// 4. Setează bugetul lunii curente
		mockMvc.perform(post("/budget")
				.param("year", String.valueOf(LocalDate.now().getYear()))
				.param("month", String.valueOf(LocalDate.now().getMonthValue()))
				.param("amountLimit", "500"))
			.andExpect(status().is3xxRedirection());

		// 5. Statisticile se randează
		mockMvc.perform(get("/stats"))
			.andExpect(status().isOk())
			.andExpect(view().name("stats/index"));

		// 6. Consultantul AI oferă o recomandare (fallback, fără cheie API)
		mockMvc.perform(post("/advisor/evaluate")
				.param("name", "Blugi slim")
				.param("category", "Pantaloni")
				.param("estimatedPrice", "320"))
			.andExpect(status().isOk())
			.andExpect(view().name("advisor/index"))
			.andExpect(model().attributeExists("advice"));

		// 7. Verificarea după poză rulează și fără AI (rezultat indisponibil, fără excepții)
		MockMultipartFile photo = new MockMultipartFile("image", "dorinta.png", "image/png",
			new byte[] { (byte) 0x89, 'P', 'N', 'G' });
		mockMvc.perform(multipart("/advisor/image").file(photo))
			.andExpect(status().isOk())
			.andExpect(view().name("advisor/image-check"))
			.andExpect(model().attributeExists("result", "similarItems"));

		// 8. Verificări de consistență în baza de date
		ClothingItem saved = clothingItemRepository.findById(itemId).orElseThrow();
		assertThat(saved.getWearCount()).isEqualTo(2);
		assertThat(saved.getCostPerWear()).isEqualByComparingTo("50.00");
		assertThat(saved.getImagePath()).isNotNull();
		assertThat(userRepository.findByEmail(CurrentUserService.DEFAULT_USER_EMAIL)).isPresent();
		assertThat(currentUserService.getCurrentUser().getEmail()).isEqualTo(CurrentUserService.DEFAULT_USER_EMAIL);
	}
}
