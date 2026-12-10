package ro.fashionwise.dto;

import java.math.BigDecimal;

/**
 * Statistică agregată a cheltuielilor pentru o singură lună calendaristică.
 *
 * <p>Folosită pentru evoluția lunară a cheltuielilor (12 intrări per an, inclusiv luni fără
 * nicio achiziție, cu total 0).</p>
 *
 * @param year          anul statisticii
 * @param month         luna (1-12)
 * @param totalSpent    suma cheltuită în luna respectivă (0 dacă nu au existat achiziții)
 * @param purchaseCount numărul de achiziții făcute în luna respectivă
 */
public record MonthlyExpenseStat(
	int year,
	int month,
	BigDecimal totalSpent,
	long purchaseCount
) {
}
