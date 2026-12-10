package ro.fashionwise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.fashionwise.exception.ResourceNotFoundException;
import ro.fashionwise.model.ClothingItem;
import ro.fashionwise.model.User;
import ro.fashionwise.model.WearRecord;
import ro.fashionwise.repository.WearRecordRepository;

/**
 * Teste unitare (Mockito) pentru {@link WearRecordService}.
 */
@ExtendWith(MockitoExtension.class)
class WearRecordServiceTest {

	@Mock
	private WearRecordRepository wearRecordRepository;

	@Mock
	private ClothingItemService clothingItemService;

	@InjectMocks
	private WearRecordService service;

	private ClothingItem item;

	@BeforeEach
	void setUp() {
		item = new ClothingItem();
		item.setId(7L);
		item.setName("Blugi");
		item.setUser(new User("Elena", "elena@fashionwise.ro"));
	}

	@Test
	void recordWearAddsToItemHistory() {
		when(clothingItemService.findById(7L)).thenReturn(item);
		when(wearRecordRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

		WearRecord saved = service.recordWear(7L, LocalDate.now(), "birou");

		assertThat(item.getWearRecords()).hasSize(1);
		assertThat(saved.getClothingItem()).isSameAs(item);
		assertThat(saved.getNotes()).isEqualTo("birou");
	}

	@Test
	void recordWearDefaultsToTodayWhenDateMissing() {
		when(clothingItemService.findById(7L)).thenReturn(item);
		when(wearRecordRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

		WearRecord saved = service.recordWear(7L, null, null);

		assertThat(saved.getWornDate()).isEqualTo(LocalDate.now());
	}

	@Test
	void recordWearRejectsFutureDates() {
		assertThatThrownBy(() -> service.recordWear(7L, LocalDate.now().plusDays(2), null))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("viitor");
		verify(wearRecordRepository, never()).save(any());
	}

	@Test
	void deleteWearRemovesFromItemHistory() {
		WearRecord record = new WearRecord(LocalDate.now(), item);
		item.getWearRecords().add(record);
		when(wearRecordRepository.findById(11L)).thenReturn(Optional.of(record));

		service.deleteWear(7L, 11L);

		assertThat(item.getWearRecords()).isEmpty();
		verify(wearRecordRepository).delete(record);
	}

	@Test
	void deleteWearRejectsForeignItem() {
		WearRecord record = new WearRecord(LocalDate.now(), item);
		when(wearRecordRepository.findById(11L)).thenReturn(Optional.of(record));

		assertThatThrownBy(() -> service.deleteWear(8L, 11L))
			.isInstanceOf(ResourceNotFoundException.class);
		verify(wearRecordRepository, never()).delete(any());
	}

	@Test
	void findRarelyWornFiltersByThreshold() {
		ClothingItem often = new ClothingItem();
		often.setName("Adidași");
		for (int k = 0; k < 5; k++) {
			often.getWearRecords().add(new WearRecord(LocalDate.now(), often));
		}
		ClothingItem rare = new ClothingItem();
		rare.setName("Rochie");
		rare.getWearRecords().add(new WearRecord(LocalDate.now(), rare));
		when(clothingItemService.findAllForCurrentUser()).thenReturn(List.of(often, rare));

		List<ClothingItem> result = service.findRarelyWornForCurrentUser(2);

		assertThat(result).extracting(ClothingItem::getName).containsExactly("Rochie");
	}
}
