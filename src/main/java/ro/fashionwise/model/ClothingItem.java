package ro.fashionwise.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;

/**
 * Un articol vestimentar din garderoba utilizatorului, împreună cu achiziția sa
 * ({@link Purchase}) și istoricul de purtări ({@link WearRecord}).
 *
 * <p>Agregatul răspunde la întrebările-cheie ale aplicației: de câte ori a fost purtat
 * articolul ({@link #getWearCount()}) și cât costă efectiv fiecare purtare
 * ({@link #getCostPerWear()}).</p>
 */
@Entity
@Table(name = "clothing_items")
public class ClothingItem {

	/**
	 * Pragul implicit pentru considerarea unui articol „rar purtat”:
	 * articole cu atât de puține sau mai puține purtări sunt evidențiate în UI.
	 */
	public static final int RARELY_WORN_THRESHOLD = 2;

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotBlank
	@Column(nullable = false, length = 150)
	private String name;

	@NotBlank
	@Column(nullable = false, length = 80)
	private String category;

	@Column(length = 60)
	private String color;

	@Column(length = 80)
	private String style;

	@Column(length = 255)
	private String imagePath;

	@Column(length = 500)
	private String notes;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	@OneToOne(mappedBy = "clothingItem", cascade = CascadeType.ALL, orphanRemoval = true)
	private Purchase purchase;

	@OneToMany(mappedBy = "clothingItem", cascade = CascadeType.ALL, orphanRemoval = true)
	private List<WearRecord> wearRecords = new ArrayList<>();

	public ClothingItem() {
	}

	/**
	 * Returnează numărul de purtări înregistrate pentru acest articol.
	 *
	 * @return dimensiunea istoricului de purtări (0 dacă nu există)
	 */
	public int getWearCount() {
		return wearRecords == null ? 0 : wearRecords.size();
	}

	/**
	 * Calculează costul per purtare (Cost Per Wear): prețul de achiziție împărțit
	 * la numărul de purtări, rotunjit la 2 zecimale ({@code HALF_UP}).
	 *
	 * <p>Reguli speciale: dacă articolul nu are achiziție înregistrată sau prețul
	 * lipsește, rezultatul este {@code 0}; dacă articolul nu a fost purtat deloc,
	 * costul per purtare este egal cu prețul de achiziție (cea mai pesimistă estimare).</p>
	 *
	 * @return costul per purtare ( niciodată {@code null})
	 */
	public BigDecimal getCostPerWear() {
		if (purchase == null || purchase.getPrice() == null) {
			return BigDecimal.ZERO;
		}
		int wears = getWearCount();
		if (wears == 0) {
			return purchase.getPrice();
		}
		return purchase.getPrice().divide(BigDecimal.valueOf(wears), 2, RoundingMode.HALF_UP);
	}

	/**
	 * Verifică dacă articolul este „rar purtat” conform pragului implicit
	 * {@link #RARELY_WORN_THRESHOLD}.
	 *
	 * @return {@code true} dacă numărul de purtări este sub sau egal cu pragul implicit
	 */
	public boolean isRarelyWorn() {
		return isRarelyWorn(RARELY_WORN_THRESHOLD);
	}

	/**
	 * Verifică dacă articolul este „rar purtat” pentru un prag dat.
	 *
	 * @param maxWears numărul maxim de purtări considerat „rar”
	 * @return {@code true} dacă numărul de purtări este mai mic sau egal cu pragul
	 */
	public boolean isRarelyWorn(int maxWears) {
		return getWearCount() <= maxWears;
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

	public String getImagePath() {
		return imagePath;
	}

	public void setImagePath(String imagePath) {
		this.imagePath = imagePath;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}

	public Purchase getPurchase() {
		return purchase;
	}

	public void setPurchase(Purchase purchase) {
		this.purchase = purchase;
		if (purchase != null) {
			purchase.setClothingItem(this);
		}
	}

	public List<WearRecord> getWearRecords() {
		return wearRecords;
	}

	public void setWearRecords(List<WearRecord> wearRecords) {
		this.wearRecords = wearRecords;
	}
}
