package ro.fashionwise.dto;

import java.math.BigDecimal;

/**
 * Statistică agregată pe o categorie de articole vestimentare.
 *
 * <p>Generată de {@code StatisticsService} pe baza articolelor din garderoba utilizatorului:
 * total cheltuit este suma prețurilor de achiziție, iar CPW mediu este media costurilor
 * per purtare ale articolelor din categorie.</p>
 *
 * @param category          numele categoriei (ex. „Pantaloni”)
 * @param itemCount         numărul de articole din categorie
 * @param totalSpent        suma totală cheltuită pe categorie
 * @param averageCostPerWear costul mediu per purtare pentru articolele din categorie
 */
public record CategoryExpenseStat(
	String category,
	long itemCount,
	BigDecimal totalSpent,
	BigDecimal averageCostPerWear
) {
}
