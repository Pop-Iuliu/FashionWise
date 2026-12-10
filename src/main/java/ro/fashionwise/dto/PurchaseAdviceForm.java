package ro.fashionwise.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Obiect de legare pentru formularul consultantului AI („merită să cumpăr?”).
 *
 * <p>Clasa este intenționat mutabilă (getteri + setteri) pentru a fi folosită de
 * Spring MVC ca obiect de legare ({@code @ModelAttribute}) și de Thymeleaf prin {@code th:object}.</p>
 */
public class PurchaseAdviceForm {

	@NotBlank(message = "Denumirea articolului este obligatorie.")
	private String name;

	@NotBlank(message = "Categoria este obligatorie.")
	private String category;

	@NotNull(message = "Prețul estimat este obligatoriu.")
	@DecimalMin(value = "0.00", message = "Prețul estimat trebuie să fie un număr pozitiv.")
	private BigDecimal estimatedPrice;

	/**
	 * Culoarea estimată (opțional).
	 */
	private String color;

	/**
	 * Stilul estimat (opțional).
	 */
	private String style;

	/**
	 * Notițe libere (opțional).
	 */
	private String notes;

	/**
	 * Constructor gol necesar pentru legarea formularelor Spring MVC.
	 */
	public PurchaseAdviceForm() {
	}

	/**
	 * Creează un formular de consultanță (folosit la precompletare din analiza de imagine).
	 *
	 * @param name           denumirea articolului
	 * @param category       categoria
	 * @param estimatedPrice prețul estimat
	 * @param color          culoarea
	 * @param style          stilul
	 * @param notes          notițe
	 */
	public PurchaseAdviceForm(String name, String category, BigDecimal estimatedPrice, String color,
		String style, String notes) {
		this.name = name;
		this.category = category;
		this.estimatedPrice = estimatedPrice;
		this.color = color;
		this.style = style;
		this.notes = notes;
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

	public BigDecimal getEstimatedPrice() {
		return estimatedPrice;
	}

	public void setEstimatedPrice(BigDecimal estimatedPrice) {
		this.estimatedPrice = estimatedPrice;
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
}
