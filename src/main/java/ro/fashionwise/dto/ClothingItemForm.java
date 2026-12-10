package ro.fashionwise.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.web.multipart.MultipartFile;
import ro.fashionwise.model.ClothingItem;
import ro.fashionwise.model.Purchase;

/**
 * Obiect de legare pentru formularele de adăugare/editare a unui articol vestimentar.
 *
 * <p>Combină datele despre articol ({@code ClothingItem}) cu cele despre achiziția
 * aferentă ({@code Purchase}) într-un singur formular web, pentru că în procesul real
 * de cumpărare cele două se înregistrează împreună.</p>
 *
 * <p>Clasa este intenționat mutabilă (getteri + setteri) pentru a fi folosită de
 * Spring MVC ca obiect de legare ({@code @ModelAttribute}) și de Thymeleaf prin {@code th:object}.</p>
 */
public class ClothingItemForm {

	/**
	 * Identificatorul articolului editat; {@code null} pentru un formular de adăugare.
	 */
	private Long id;

	@NotBlank(message = "Denumirea este obligatorie.")
	private String name;

	@NotBlank(message = "Categoria este obligatorie.")
	private String category;

	/**
	 * Culoarea articolului (opțional); folosită și de modulul de similaritate.
	 */
	private String color;

	/**
	 * Stilul articolului (ex. casual, elegant) (opțional).
	 */
	private String style;

	/**
	 * Notițe libere despre articol (opțional).
	 */
	private String notes;

	@NotNull(message = "Prețul este obligatoriu.")
	@DecimalMin(value = "0.00", message = "Prețul trebuie să fie un număr pozitiv.")
	private BigDecimal price;

	@NotNull(message = "Data achiziției este obligatorie.")
	@PastOrPresent(message = "Data achiziției nu poate fi în viitor.")
	private LocalDate purchaseDate;

	/**
	 * Magazinul din care a fost cumpărat articolul (opțional).
	 */
	private String store;

	/**
	 * Imaginea articolului (opțional); validată și salvată de {@code ImageStorageService}.
	 */
	private MultipartFile image;

	/**
	 * Constructor gol necesar pentru legarea formularelor Spring MVC.
	 */
	public ClothingItemForm() {
	}

	/**
	 * Creează un formular complet populat (folosit în teste și în inițializare).
	 *
	 * @param name         denumirea articolului
	 * @param category     categoria articolului
	 * @param color        culoarea (poate fi {@code null})
	 * @param style        stilul (poate fi {@code null})
	 * @param notes        notițe libere (pot fi {@code null})
	 * @param price        prețul de achiziție
	 * @param purchaseDate data achiziției
	 * @param store        magazinul (poate fi {@code null})
	 */
	public ClothingItemForm(String name, String category, String color, String style, String notes,
		BigDecimal price, LocalDate purchaseDate, String store) {
		this.name = name;
		this.category = category;
		this.color = color;
		this.style = style;
		this.notes = notes;
		this.price = price;
		this.purchaseDate = purchaseDate;
		this.store = store;
	}

	/**
	 * Transformă un articol persistent în formular populat, pentru pagina de editare.
	 *
	 * @param item articolul existent (cu achiziția preîncărcată)
	 * @return un formular cu toate câmpurile umplute din entitate
	 */
	public static ClothingItemForm fromEntity(ClothingItem item) {
		ClothingItemForm form = new ClothingItemForm();
		form.setId(item.getId());
		form.setName(item.getName());
		form.setCategory(item.getCategory());
		form.setColor(item.getColor());
		form.setStyle(item.getStyle());
		form.setNotes(item.getNotes());
		Purchase purchase = item.getPurchase();
		if (purchase != null) {
			form.setPrice(purchase.getPrice());
			form.setPurchaseDate(purchase.getPurchaseDate());
			form.setStore(purchase.getStore());
		}
		return form;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public String getName() {
		return name;
	}

	public void setName(String name) {
		this.name = name;
	}

	public String getCategory() {
		return category;
	}

	public void setCategory(String category) {
		this.category = category;
	}

	public String getColor() {
		return color;
	}

	public void setColor(String color) {
		this.color = color;
	}

	public String getStyle() {
		return style;
	}

	public void setStyle(String style) {
		this.style = style;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public BigDecimal getPrice() {
		return price;
	}

	public void setPrice(BigDecimal price) {
		this.price = price;
	}

	public LocalDate getPurchaseDate() {
		return purchaseDate;
	}

	public void setPurchaseDate(LocalDate purchaseDate) {
		this.purchaseDate = purchaseDate;
	}

	public String getStore() {
		return store;
	}

	public void setStore(String store) {
		this.store = store;
	}

	/**
	 * Verifică dacă formularul conține o imagine nouă de salvat.
	 *
	 * @return {@code true} dacă a fost atașat un fișier nevid
	 */
	public boolean hasImage() {
		return image != null && !image.isEmpty();
	}

	public MultipartFile getImage() {
		return image;
	}

	public void setImage(MultipartFile image) {
		this.image = image;
	}
}
