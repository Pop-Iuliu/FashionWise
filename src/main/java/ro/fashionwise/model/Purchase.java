package ro.fashionwise.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Achiziția unui articol vestimentar: prețul plătit, data cumpărării și magazinul.
 *
 * <p>Este în relație „1 la 1” cu {@link ro.fashionwise.model.ClothingItem} și furnizează
 * prețul folosit la calcularea costului per purtare și la statisticile de cheltuieli.</p>
 */
@Entity
@Table(name = "purchases")
public class Purchase {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotNull
	@DecimalMin("0.00")
	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal price;

	@NotNull
	@Column(nullable = false)
	private LocalDate purchaseDate;

	@Column(length = 120)
	private String store;

	@OneToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "clothing_item_id", nullable = false, unique = true)
	private ClothingItem clothingItem;

	public Purchase() {
	}

	public Purchase(BigDecimal price, LocalDate purchaseDate, String store) {
		this.price = price;
		this.purchaseDate = purchaseDate;
		this.store = store;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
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

	public ClothingItem getClothingItem() {
		return clothingItem;
	}

	public void setClothingItem(ClothingItem clothingItem) {
		this.clothingItem = clothingItem;
	}
}
