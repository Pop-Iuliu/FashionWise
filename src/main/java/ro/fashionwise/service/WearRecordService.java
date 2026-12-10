package ro.fashionwise.service;

import java.time.LocalDate;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fashionwise.exception.ResourceNotFoundException;
import ro.fashionwise.model.ClothingItem;
import ro.fashionwise.model.WearRecord;
import ro.fashionwise.repository.WearRecordRepository;

/**
 * Logica de business pentru monitorizarea purtărilor: înregistrare, ștergere,
 * istoric și identificarea articolelor rar utilizate.
 */
@Service
@Transactional(readOnly = true)
public class WearRecordService {

	private final WearRecordRepository wearRecordRepository;
	private final ClothingItemService clothingItemService;

	/**
	 * Creează serviciul cu dependențele sale.
	 *
	 * @param wearRecordRepository repository-ul JPA pentru purtări
	 * @param clothingItemService serviciul prin care se validează existența articolelor
	 */
	public WearRecordService(WearRecordRepository wearRecordRepository, ClothingItemService clothingItemService) {
		this.wearRecordRepository = wearRecordRepository;
		this.clothingItemService = clothingItemService;
	}

	/**
	 * Returnează istoricul purtărilor unui articol, ordonat descrescător după dată.
	 *
	 * @param itemId identificatorul articolului
	 * @return lista de purtări (poate fi goală)
	 */
	public List<WearRecord> findByItemId(Long itemId) {
		return wearRecordRepository.findByClothingItemIdOrderByWornDateDesc(itemId);
	}

	/**
	 * Înregistază o purtare pentru un articol.
	 *
	 * <p>Purtarea este adăugată și în colecția gestionată de articol, pentru ca
	 * Cost Per Wear și numărul de purtări afișate imediat după operație să fie corecte.</p>
	 *
	 * @param itemId   identificatorul articolului purtat
	 * @param wornDate data purtării; {@code null} sau ziua curentă pentru „azi”
	 * @param notes    notițe libere (opțional, poate fi {@code null})
	 * @return purtarea salvată
	 * @throws ResourceNotFoundException dacă articolul nu există
	 * @throws IllegalArgumentException  dacă data este în viitor
	 */
	@Transactional
	public WearRecord recordWear(Long itemId, LocalDate wornDate, String notes) {
		if (wornDate != null && wornDate.isAfter(LocalDate.now())) {
			throw new IllegalArgumentException("Data purtării nu poate fi în viitor.");
		}
		ClothingItem item = clothingItemService.findById(itemId);
		WearRecord record = new WearRecord(wornDate == null ? LocalDate.now() : wornDate, item);
		record.setNotes(notes);
		item.getWearRecords().add(record);
		return wearRecordRepository.save(record);
	}

	/**
	 * Șterge o purtare înregistrată din greșeală (ex. bifare dublă).
	 *
	 * @param itemId identificatorul articolului la care aparține purtarea
	 * @param wearId identificatorul purtării
	 * @throws ResourceNotFoundException dacă purtarea nu există sau nu aparține articolului dat
	 */
	@Transactional
	public void deleteWear(Long itemId, Long wearId) {
		WearRecord record = wearRecordRepository.findById(wearId)
			.orElseThrow(() -> new ResourceNotFoundException("Purtarea nu a fost găsită (id=" + wearId + ")."));
		if (record.getClothingItem() == null || !itemId.equals(record.getClothingItem().getId())) {
			throw new ResourceNotFoundException("Purtarea nu aparține articolului specificat.");
		}
		record.getClothingItem().getWearRecords().remove(record);
		wearRecordRepository.delete(record);
	}

	/**
	 * Returnează articolele rar purtate ale utilizatorului curent: articole al căror
	 * număr de purtări este mai mic sau egal cu pragul dat.
	 *
	 * @param maxWears numărul maxim de purtări considerat „rar” (ex. 2)
	 * @return lista articolelor rar purtate (poate fi goală)
	 */
	public List<ClothingItem> findRarelyWornForCurrentUser(int maxWears) {
		return clothingItemService.findAllForCurrentUser().stream()
			.filter(item -> item.getWearCount() <= maxWears)
			.toList();
	}
}
