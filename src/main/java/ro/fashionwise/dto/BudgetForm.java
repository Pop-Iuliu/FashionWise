package ro.fashionwise.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Obiect de legare pentru formularul de stabilire a bugetului lunar.
 *
 * <p>Clasa este intenționat mutabilă (getteri + setteri) pentru a fi folosită de
 * Spring MVC ca obiect de legare ({@code @ModelAttribute}) și de Thymeleaf prin {@code th:object}.</p>
 */
public class BudgetForm {

	@NotNull(message = "Anul este obligatoriu.")
	@Min(value = 2000, message = "Anul trebuie să fie cel puțin 2000.")
	@Max(value = 2100, message = "Anul trebuie să fie cel mult 2100.")
	private Integer year;

	@NotNull(message = "Luna este obligatorie.")
	@Min(value = 1, message = "Luna trebuie să fie între 1 și 12.")
	@Max(value = 12, message = "Luna trebuie să fie între 1 și 12.")
	private Integer month;

	@NotNull(message = "Limita bugetului este obligatorie.")
	@DecimalMin(value = "0.00", message = "Limita bugetului trebuie să fie un număr pozitiv.")
	private BigDecimal amountLimit;

	/**
	 * Constructor gol necesar pentru legarea formularelor Spring MVC.
	 */
	public BudgetForm() {
	}

	/**
	 * Creează un formular de buget precompletat cu perioada vizualizată.
	 *
	 * @param year        anul bugetului
	 * @param month       luna bugetului (1-12)
	 * @param amountLimit limita bugetului ({@code null} dacă nu este setată încă)
	 */
	public BudgetForm(Integer year, Integer month, BigDecimal amountLimit) {
		this.year = year;
		this.month = month;
		this.amountLimit = amountLimit;
	}

	public Integer getYear() {
		return year;
	}

	public void setYear(Integer year) {
		this.year = year;
	}

	public Integer getMonth() {
		return month;
	}

	public void setMonth(Integer month) {
		this.month = month;
	}

	public BigDecimal getAmountLimit() {
		return amountLimit;
	}

	public void setAmountLimit(BigDecimal amountLimit) {
		this.amountLimit = amountLimit;
	}
}
