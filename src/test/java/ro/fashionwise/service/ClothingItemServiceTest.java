package ro.fashionwise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockMultipartFile;
import ro.fashionwise.dto.ClothingItemForm;
import ro.fashionwise.exception.ResourceNotFoundException;
import ro.fashionwise.model.ClothingItem;
import ro.fashionwise.model.Purchase;
import ro.fashionwise.model.User;
import ro.fashionwise.model.WearRecord;
import ro.fashionwise.repository.ClothingItemRepository;

/**
 * Teste unitare (Mockito) pentru {@link ClothingItemService}.
 */
@ExtendWith(MockitoExtension.class)
class ClothingItemServiceTest {

	@Mock
	private ClothingItemRepository clothingItemRepository;

	@Mock
	private CurrentUserService currentUserService;

	@Mock
	private ImageStorageService imageStorageService;

	@InjectMocks
	private ClothingItemService service;

	private User user;

	@BeforeEach
	void setUp() {
		user = new User("Elena", "elena@fashionwise.ro");
		user.setId(1L);
	}

	private ClothingItemForm form() {
		return new ClothingItemForm("Blugi", "Pantaloni", "Albastru", "Casual", null,
			new BigDecimal("250.00"), LocalDate.now().minusDays(3), "Zara");
	}

	private ClothingItem item(String name, String category, String price, int wears) {
		ClothingItem item = new ClothingItem();
		item.setName(name);
		item.setCategory(category);
		item.setUser(user);
		item.setPurchase(new Purchase(new BigDecimal(price), LocalDate.now(), null));
		for (int k = 0; k < wears; k++) {
			item.getWearRecords().add(new WearRecord(LocalDate.now(), item));
		}
		return item;
	}

	@Test
	void createAttachesPurchaseAndCurrentUser() {
		when(currentUserService.getCurrentUser()).thenReturn(user);
		when(clothingItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

		ClothingItem saved = service.create(form());

		assertThat(saved.getUser()).isSameAs(user);
		assertThat(saved.getPurchase()).isNotNull();
		assertThat(saved.getPurchase().getPrice()).isEqualByComparingTo("250.00");
		assertThat(saved.getPurchase().getClothingItem()).isSameAs(saved);
		verify(clothingItemRepository).save(any(ClothingItem.class));
	}

	@Test
	void updateAppliesFormToExistingItem() {
		ClothingItem existing = item("Rochie veche", "Rochii", "300", 0);
		when(clothingItemRepository.findById(5L)).thenReturn(Optional.of(existing));
		when(clothingItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
		existing.setId(5L);

		ClothingItem updated = service.update(5L, form());

		assertThat(updated.getName()).isEqualTo("Blugi");
		assertThat(updated.getCategory()).isEqualTo("Pantaloni");
		assertThat(updated.getPurchase().getPrice()).isEqualByComparingTo("250.00");
	}

	@Test
	void findByIdThrowsWhenMissing() {
		when(clothingItemRepository.findById(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.findById(99L))
			.isInstanceOf(ResourceNotFoundException.class)
			.hasMessageContaining("99");
	}

	@Test
	void deleteRemovesExistingItem() {
		ClothingItem existing = item("Blugi", "Pantaloni", "100", 0);
		when(clothingItemRepository.findById(5L)).thenReturn(Optional.of(existing));

		service.delete(5L);

		verify(clothingItemRepository).delete(existing);
	}

	@Test
	void createStoresImageWhenProvided() {
		when(currentUserService.getCurrentUser()).thenReturn(user);
		MockMultipartFile image = new MockMultipartFile("image", "blugi.png", "image/png", new byte[] { 1, 2, 3 });
		when(imageStorageService.store(image)).thenReturn("uuid-generat.png");
		ClothingItemForm itemForm = form();
		itemForm.setImage(image);
		when(clothingItemRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

		ClothingItem saved = service.create(itemForm);

		assertThat(saved.getImagePath()).isEqualTo("uuid-generat.png");
	}

	@Test
	void deleteRemovesImageFileAsWell() {
		ClothingItem existing = item("Blugi", "Pantaloni", "100", 0);
		existing.setImagePath("vechi.png");
		when(clothingItemRepository.findById(5L)).thenReturn(Optional.of(existing));

		service.delete(5L);

		verify(imageStorageService).deleteIfExists("vechi.png");
		verify(clothingItemRepository).delete(existing);
	}

	@Test
	void findForCurrentUserFiltersAndSortsByCostPerWear() {
		when(currentUserService.getCurrentUser()).thenReturn(user);
		ClothingItem cheap = item("Blugi ieftini", "Pantaloni", "50", 10);
		ClothingItem expensive = item("Rochie", "Rochii", "300", 0);
		when(clothingItemRepository.findByUserId(1L)).thenReturn(List.of(cheap, expensive));

		List<ClothingItem> sortedByCpwDesc = service.findForCurrentUser(null, false, "cpw_desc");
		assertThat(sortedByCpwDesc).extracting(ClothingItem::getName).containsExactly("Rochie", "Blugi ieftini");

		List<ClothingItem> rareOnly = service.findForCurrentUser(null, true, "name_asc");
		assertThat(rareOnly).extracting(ClothingItem::getName).containsExactly("Rochie");

		List<ClothingItem> categoryOnly = service.findForCurrentUser("Rochii", false, "name_asc");
		assertThat(categoryOnly).extracting(ClothingItem::getName).containsExactly("Rochie");
	}
}
