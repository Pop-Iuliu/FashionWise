package ro.fashionwise.dto;

import java.math.BigDecimal;

/**
 * Rezumatul stării bugetului vestimentar pentru o lună calendaristică.
 *
 * <p>Calculat de {@code BudgetService} pe baza limitei setate de utilizator și a sumei
 * cheltuite (prețurile achizițiilor din luna respectivă).</p>
 *
 * @param year        anul rezumatului
 * @param month       luna rezumatului (1-12)
 * @param hasBudget   {@code true} dacă utilizatorul are un buget setat pentru perioada respectivă
 * @param limit       limita bugetului; {@code null} dacă nu există buget setat
 * @param spent       suma cheltuită în luna respectivă
 * @param remaining   cât mai este disponibil ({@code limit - spent}); {@code null} dacă nu există buget
 * @param percentUsed procentul consumat din buget (0 dacă nu există buget); poate depăși 100 la depășire
 * @param exceeded    {@code true} dacă suma cheltuită a depășit limita bugetului
 */
public record BudgetSummary(
	int year,
	int month,
	boolean hasBudget,
	BigDecimal limit,
	BigDecimal spent,
	BigDecimal remaining,
	int percentUsed,
	boolean exceeded
) {
}
