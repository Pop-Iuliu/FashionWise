package ro.fashionwise.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import ro.fashionwise.repository.ClothingItemRepository;
import ro.fashionwise.service.ImageStorageService;

/**
 * Teste MockMvc pentru upload-ul de imagini în cadrul CRUD-ului garderobei.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class WardrobeImageUploadMvcTest {

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private ClothingItemRepository clothingItemRepository;

	@Autowired
	private ImageStorageService imageStorageService;

	@Test
	void uploadSavesImagePathOnCreatedItem() throws Exception {
		MockMultipartFile image = new MockMultipartFile("image", "blugi.png", "image/png",
			new byte[] { (byte) 0x89, 'P', 'N', 'G' });

		mockMvc.perform(multipart("/wardrobe")
				.file(image)
				.param("name", "Blugi cu poză")
				.param("category", "Pantaloni")
				.param("price", "199.99")
				.param("purchaseDate", LocalDate.now().toString()))
			.andExpect(status().is3xxRedirection())
			.andExpect(redirectedUrl("/wardrobe"));

		assertThat(clothingItemRepository.findAll())
			.anyMatch(item -> "Blugi cu poză".equals(item.getName()) && item.getImagePath() != null);
	}

	@Test
	void uploadRejectsNonImageFileWithFormError() throws Exception {
		MockMultipartFile pdf = new MockMultipartFile("image", "document.pdf", "application/pdf",
			new byte[] { '%', 'P', 'D', 'F' });

		mockMvc.perform(multipart("/wardrobe")
				.file(pdf)
				.param("name", "Blugi refile")
				.param("category", "Pantaloni")
				.param("price", "199.99")
				.param("purchaseDate", LocalDate.now().toString()))
			.andExpect(status().isOk())
			.andExpect(view().name("wardrobe/form"))
			.andExpect(model().attributeHasFieldErrors("clothingItemForm", "image"));

		assertThat(clothingItemRepository.findAll())
			.noneMatch(item -> "Blugi refile".equals(item.getName()));
	}

	@Test
	void uploadedImageIsServedFromUploadsLocation() throws Exception {
		byte[] content = new byte[] { (byte) 0xFF, (byte) 0xD8, 'J', 'P', 'G' };
		MockMultipartFile image = new MockMultipartFile("image", "geaca.jpg", "image/jpeg", content);

		String imagePath = imageStorageService.store(image);

		byte[] served = mockMvc.perform(get("/uploads/{name}", imagePath))
			.andExpect(status().isOk())
			.andReturn().getResponse().getContentAsByteArray();

		assertThat(served).isEqualTo(content);
	}
}
