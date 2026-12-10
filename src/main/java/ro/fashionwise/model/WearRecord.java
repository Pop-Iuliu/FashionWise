package ro.fashionwise.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

/**
 * O purtare înregistrată a unui articol vestimentar, la o anumită dată.
 *
 * <p>Fiecare rând crește numărul de purtări al articolului și implicit scade
 * costul per purtare al acestuia.</p>
 */
@Entity
@Table(name = "wear_records")
public class WearRecord {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotNull
	@Column(nullable = false)
	private LocalDate wornDate = LocalDate.now();

	@Column(length = 255)
	private String notes;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "clothing_item_id", nullable = false)
	private ClothingItem clothingItem;

	public WearRecord() {
	}

	public WearRecord(LocalDate wornDate, ClothingItem clothingItem) {
		this.wornDate = wornDate;
		this.clothingItem = clothingItem;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public LocalDate getWornDate() {
		return wornDate;
	}

	public void setWornDate(LocalDate wornDate) {
		this.wornDate = wornDate;
	}

	public String getNotes() {
		return notes;
	}

	public void setNotes(String notes) {
		this.notes = notes;
	}

	public ClothingItem getClothingItem() {
		return clothingItem;
	}

	public void setClothingItem(ClothingItem clothingItem) {
		this.clothingItem = clothingItem;
	}
}
