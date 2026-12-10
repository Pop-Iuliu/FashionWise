package ro.fashionwise.service;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import ro.fashionwise.dto.ClothingItemForm;
import ro.fashionwise.exception.ResourceNotFoundException;
import ro.fashionwise.model.ClothingItem;
import ro.fashionwise.model.Purchase;
import ro.fashionwise.model.User;
import ro.fashionwise.repository.ClothingItemRepository;

/**
 * Logica de business pentru gestionarea garderobei: listare, căutare, creare,
 * actualizare și ștergere articole vestimentare, împreună cu achiziția și
 * imaginea lor.
 *
 * <p>Toate operațiile sunt raportate la utilizatorul implicit returnat de
 * {@link CurrentUserService}.</p>
 */
@Service
@Transactional(readOnly = true)
public class ClothingItemService {

	private final ClothingItemRepository clothingItemRepository;
	private final CurrentUserService currentUserService;
	private final ImageStorageService imageStorageService;

	/**
	 * Creează serviciul cu dependențele sale.
	 *
	 * @param clothingItemRepository repository-ul JPA pentru articole
	 * @param currentUserService     serviciul care rezolvă utilizatorul curent
	 * @param imageStorageService    serviciul de stocare a imaginilor
	 */
	public ClothingItemService(ClothingItemRepository clothingItemRepository, CurrentUserService currentUserService,
		ImageStorageService imageStorageService) {
		this.clothingItemRepository = clothingItemRepository;
		this.currentUserService = currentUserService;
		this.imageStorageService = imageStorageService;
	}

	/**
	 * Returnează toate articolele vestimentare ale utilizatorului curent, fără sortare.
	 *
	 * @return lista articolelor utilizatorului (poate fi goală)
	 */
	public List<ClothingItem> findAllForCurrentUser() {
		User user = currentUserService.getCurrentUser();
		return clothingItemRepository.findByUserId(user.getId());
	}

	/**
	 * Returnează articolele utilizatorului curent după filtrarea și sortarea cerute.
	 *
	 * <p>Pentru volumul de date al unui utilizator individual (ordinul sutelor), filtrarea
	 * și sortarea în memorie sunt suficiente și ușor de testat (decizie YAGNI:
	 * nu se folosesc interogări SQL dinamice).</p>
	 *
	 * @param category       categoria căutată; {@code null} sau gol = toate categoriile
	 * @param rarelyWornOnly {@code true} pentru a păstra doar articolele rar purtate
	 *                       (vezi {@link ClothingItem#RARELY_WORN_THRESHOLD})
	 * @param sort           cheia de sortare: {@code "name_asc"} (implicit), {@code "cpw_desc"},
	 *                       {@code "wears_asc"} sau {@code "date_desc"}; valori necunoscute
	 *                       cad la {@code "name_asc"}
	 * @return lista articolelor filtrate și sortate (poate fi goală)
	 */
	public List<ClothingItem> findForCurrentUser(String category, boolean rarelyWornOnly, String sort) {
		Stream<ClothingItem> stream = findAllForCurrentUser().stream();
		if (category != null && !category.isBlank()) {
			stream = stream.filter(item -> category.equalsIgnoreCase(item.getCategory()));
		}
		if (rarelyWornOnly) {
			stream = stream.filter(item -> item.getWearCount() <= ClothingItem.RARELY_WORN_THRESHOLD);
		}
		return stream.sorted(comparatorFor(sort)).toList();
	}

	/**
	 * Returnează categoriile distincte prezente în garderoba utilizatorului curent,
	 * sortate alfabetic (case-insensitive), pentru construirea filtrului din UI.
	 *
	 * @return lista de nume de categorii (poate fi goală)
	 */
	public List<String> findDistinctCategoriesForCurrentUser() {
		return findAllForCurrentUser().stream()
			.map(ClothingItem::getCategory)
			.filter(category -> category != null && !category.isBlank())
			.distinct()
			.sorted(String.CASE_INSENSITIVE_ORDER)
			.toList();
	}

	/**
	 * Caută un articol după identificator.
	 *
	 * @param id identificatorul articolului
	 * @return articolul găsit
	 * @throws ResourceNotFoundException dacă nu există niciun articol cu id-ul dat
	 */
	public ClothingItem findById(Long id) {
		return clothingItemRepository.findById(id)
			.orElseThrow(() -> new ResourceNotFoundException("Articolul vestimentar nu a fost găsit (id=" + id + ")."));
	}

	/**
	 * Creează un articol nou împreună cu achiziția și (opțional) imaginea sa,
	 * atașat utilizatorului curent.
	 *
	 * @param form datele validate din formular
	 * @return articolul salvat (cu id generat)
	 * @throws IllegalArgumentException dacă imaginea atașată nu este validă
	 */
	@Transactional
	public ClothingItem create(ClothingItemForm form) {
		User user = currentUserService.getCurrentUser();
		ClothingItem item = new ClothingItem();
		applyForm(item, form);
		attachImage(item, form);
		item.setUser(user);
		return clothingItemRepository.save(item);
	}

	/**
	 * Actualizează un articol existent (inclusiv achiziția; imaginea este înlocuită
	 * doar dacă în formular a fost atașată una nouă, fișierul vechi fiind șters).
	 *
	 * @param id   identificatorul articolului de actualizat
	 * @param form datele validate din formular
	 * @return articolul actualizat
	 * @throws ResourceNotFoundException dacă articolul nu există
	 * @throws IllegalArgumentException  dacă imaginea atașată nu este validă
	 */
	@Transactional
	public ClothingItem update(Long id, ClothingItemForm form) {
		ClothingItem item = findById(id);
		applyForm(item, form);
		replaceImage(item, form);
		return clothingItemRepository.save(item);
	}

	/**
	 * Șterge un articol împreună cu achiziția și istoricul de purtări (cascadare JPA),
	 * precum și fișierul de imagine de pe disc.
	 *
	 * @param id identificatorul articolului de șters
	 * @throws ResourceNotFoundException dacă articolul nu există
	 */
	@Transactional
	public void delete(Long id) {
		ClothingItem item = findById(id);
		imageStorageService.deleteIfExists(item.getImagePath());
		clothingItemRepository.delete(item);
	}

	private void applyForm(ClothingItem item, ClothingItemForm form) {
		item.setName(form.getName());
		item.setCategory(form.getCategory());
		item.setColor(form.getColor());
		item.setStyle(form.getStyle());
		item.setNotes(form.getNotes());
		Purchase purchase = item.getPurchase();
		if (purchase == null) {
			purchase = new Purchase();
		}
		purchase.setPrice(form.getPrice());
		purchase.setPurchaseDate(form.getPurchaseDate());
		purchase.setStore(form.getStore());
		item.setPurchase(purchase);
	}

	private void attachImage(ClothingItem item, ClothingItemForm form) {
		if (form.hasImage()) {
			item.setImagePath(imageStorageService.store(form.getImage()));
		}
	}

	private void replaceImage(ClothingItem item, ClothingItemForm form) {
		if (!form.hasImage()) {
			return;
		}
		String oldPath = item.getImagePath();
		item.setImagePath(imageStorageService.store(form.getImage()));
		if (oldPath != null && !oldPath.equals(item.getImagePath())) {
			imageStorageService.deleteIfExists(oldPath);
		}
	}

	private Comparator<ClothingItem> comparatorFor(String sort) {
		return switch (sort == null ? "name_asc" : sort) {
			case "cpw_desc" -> Comparator.comparing(ClothingItem::getCostPerWear).reversed();
			case "wears_asc" -> Comparator.comparingInt(ClothingItem::getWearCount);
			case "date_desc" -> Comparator.comparing(
				ClothingItemService::purchaseDateOf, Comparator.reverseOrder());
			default -> Comparator.comparing(ClothingItem::getName, String.CASE_INSENSITIVE_ORDER);
		};
	}

	private static LocalDate purchaseDateOf(ClothingItem item) {
		Purchase purchase = item.getPurchase();
		return purchase != null && purchase.getPurchaseDate() != null
			? purchase.getPurchaseDate()
			: LocalDate.MIN;
	}
}
