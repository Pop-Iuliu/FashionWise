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
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

/**
 * Bugetul vestimentar stabilit de un utilizator pentru o lună calendaristică.
 *
 * <p>Permite o singură linie de buget per perechea (utilizator, an, lună),
 * constrângere garantată la nivel de bază de date prin constraint-ul unic.</p>
 */
@Entity
@Table(
	name = "budgets",
	uniqueConstraints = @UniqueConstraint(columnNames = {"user_id", "budget_year", "budget_month"})
)
public class Budget {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@NotNull
	@DecimalMin("0.00")
	@Column(nullable = false, precision = 10, scale = 2)
	private BigDecimal amountLimit;

	@Min(2000)
	@Max(2100)
	@Column(name = "budget_year", nullable = false)
	private int year;

	@Min(1)
	@Max(12)
	@Column(name = "budget_month", nullable = false)
	private int month;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	public Budget() {
	}

	public Budget(BigDecimal amountLimit, int year, int month, User user) {
		this.amountLimit = amountLimit;
		this.year = year;
		this.month = month;
		this.user = user;
	}

	public Long getId() {
		return id;
	}

	public void setId(Long id) {
		this.id = id;
	}

	public BigDecimal getAmountLimit() {
		return amountLimit;
	}

	public void setAmountLimit(BigDecimal amountLimit) {
		this.amountLimit = amountLimit;
	}

	public int getYear() {
		return year;
	}

	public void setYear(int year) {
		this.year = year;
	}

	public int getMonth() {
		return month;
	}

	public void setMonth(int month) {
		this.month = month;
	}

	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		this.user = user;
	}
}
