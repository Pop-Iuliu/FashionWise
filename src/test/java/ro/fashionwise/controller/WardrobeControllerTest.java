package ro.fashionwise.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ro.fashionwise.model.ClothingItem;
import ro.fashionwise.model.Purchase;
import ro.fashionwise.model.User;
import ro.fashionwise.model.WearRecord;
import ro.fashionwise.repository.ClothingItemRepository;
import ro.fashionwise.service.CurrentUserService;

/**
 * Teste MockMvc pentru {@link WardrobeController}: listare cu filtre, CRUD
 * articole și înregistrarea purtărilor.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WardrobeControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ClothingItemRepository clothingItemRepository;

	@Autowired
	private CurrentUserService currentUserService;

	private User user;

	@BeforeEach
	void setUp() {
		user = currentUserService.getCurrentUser();
	}

	private ClothingItem item(String name, String category, int wears) {
		ClothingItem clothingItem = new ClothingItem();
		clothingItem.setName(name);
		clothingItem.setCategory(category);
		clothingItem.setUser(user);
		clothingItem.setPurchase(new Purchase(new BigDecimal("100.00"), LocalDate.now(), "Magazin"));
		for (int k = 0; k < wears; k++) {
			clothingItem.getWearRecords().add(new WearRecord(LocalDate.now(), clothingItem));
		}
		return clothingItemRepository.save(clothingItem);
	}

	@Test
	void listRendersItems() throws Exception {
		item("Blugi", "Pantaloni", 0);

		mockMvc.perform(get("/wardrobe"))
			.andExpect(status().isOk())
			.andExpect(view().name("wardrobe/list"))
			.andExpect(model().attributeExists("items", "categories"));
	}

	@Test
	void rarelyWornFilterExcludesWellWornItems() throws Exception {
		item("Rochie rar purtată", "Rochii", 0);
		item("Adidași zilnici", "Încălțăminte", 5);

		String html = mockMvc.perform(get("/wardrobe").param("rarelyWorn", "true"))
			.andExpect(status().isOk())
			.andReturn().getResponse().getContentAsString();

		assertThat(html).contains("Rochie rar purtată").doesNotContain("Adidași zilnici");
	}

	@Test
	void createSavesItemWithPurchase() throws Exception {
		mockMvc.perform(post("/wardrobe")
				.param("name", "Blugi noi")
				.param("category", "Pantaloni")
				.param("price", "249.99")
				.param("purchaseDate", LocalDate.now().minusDays(1).toString()))
			.andExpect(status().is3xxRedirection())
			.andExpect(redirectedUrl("/wardrobe"));

		assertThat(clothingItemRepository.findAll())
			.anyMatch(loaded -> "Blugi noi".equals(loaded.getName())
				&& loaded.getPurchase() != null
				&& loaded.getPurchase().getPrice().compareTo(new BigDecimal("249.99")) == 0);
	}

	@Test
	void createRejectsInvalidPriceAndFutureDate() throws Exception {
		mockMvc.perform(post("/wardrobe")
				.param("name", "Blugi noi")
				.param("category", "Pantaloni")
				.param("price", "-5")
				.param("purchaseDate", LocalDate.now().plusDays(3).toString()))
			.andExpect(status().isOk())
			.andExpect(view().name("wardrobe/form"))
			.andExpect(model().attributeHasFieldErrors("clothingItemForm", "price", "purchaseDate"));
	}

	@Test
	void createRejectsMissingName() throws Exception {
		mockMvc.perform(post("/wardrobe")
				.param("category", "Pantaloni")
				.param("price", "100")
				.param("purchaseDate", LocalDate.now().toString()))
			.andExpect(status().isOk())
			.andExpect(view().name("wardrobe/form"))
			.andExpect(model().attributeHasFieldErrors("clothingItemForm", "name"));
	}

	@Test
	void detailShowsCostPerWear() throws Exception {
		ClothingItem saved = item("Blugi", "Pantaloni", 2);

		String html = mockMvc.perform(get("/wardrobe/{id}", saved.getId()))
			.andExpect(status().isOk())
			.andExpect(view().name("wardrobe/detail"))
			.andExpect(model().attributeExists("item", "wearHistory", "wearForm"))
			.andReturn().getResponse().getContentAsString();

		assertThat(html).contains("50,00");
	}

	@Test
	void quickWearIncrementsWearCount() throws Exception {
		ClothingItem saved = item("Blugi", "Pantaloni", 0);

		mockMvc.perform(post("/wardrobe/{id}/wears/quick", saved.getId()))
			.andExpect(status().is3xxRedirection());

		assertThat(clothingItemRepository.findById(saved.getId()).orElseThrow().getWearCount()).isEqualTo(1);
	}

	@Test
	void addWearRejectsFutureDateWithFlashError() throws Exception {
		ClothingItem saved = item("Blugi", "Pantaloni", 0);

		mockMvc.perform(post("/wardrobe/{id}/wears", saved.getId())
				.param("date", LocalDate.now().plusDays(1).toString()))
			.andExpect(status().is3xxRedirection())
			.andExpect(flash().attributeExists("errorMessage"));

		assertThat(clothingItemRepository.findById(saved.getId()).orElseThrow().getWearCount()).isZero();
	}

	@Test
	void deleteRemovesItem() throws Exception {
		ClothingItem saved = item("Blugi", "Pantaloni", 0);

		mockMvc.perform(post("/wardrobe/{id}/delete", saved.getId()))
			.andExpect(status().is3xxRedirection())
			.andExpect(redirectedUrl("/wardrobe"));

		assertThat(clothingItemRepository.findById(saved.getId())).isEmpty();
	}
}
