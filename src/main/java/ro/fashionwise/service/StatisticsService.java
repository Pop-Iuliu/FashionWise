package ro.fashionwise.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fashionwise.dto.CategoryExpenseStat;
import ro.fashionwise.dto.MonthlyExpenseStat;
import ro.fashionwise.model.ClothingItem;
import ro.fashionwise.repository.PurchaseRepository;

/**
 * Logica de business pentru statisticile privind cheltuielile vestimentare:
 * totaluri anuale, evoluție lunară, distribuție pe categorii și clasamente
 * pe baza costului per purtare.
 */
@Service
@Transactional(readOnly = true)
public class StatisticsService {

	private final PurchaseRepository purchaseRepository;
	private final ClothingItemService clothingItemService;

	/**
	 * Creează serviciul cu dependențele sale.
	 *
	 * @param purchaseRepository  repository-ul JPA pentru achiziții (agregări SQL)
	 * @param clothingItemService serviciul prin care se obțin articolele utilizatorului
	 */
	public StatisticsService(PurchaseRepository purchaseRepository, ClothingItemService clothingItemService) {
		this.purchaseRepository = purchaseRepository;
		this.clothingItemService = clothingItemService;
	}

	/**
	 * Calculează suma totală cheltuită într-un an calendaristic.
	 *
	 * @param year anul căutat
	 * @return suma totală (0 dacă nu au existat achiziții)
	 */
	public BigDecimal getYearlyTotal(int year) {
		return purchaseRepository.sumSpentBetween(LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
	}

	/**
	 * Construiește evoluția lunară a cheltuielilor pentru un an: exact 12 intrări
	 * (ianuarie..decembrie), inclusiv lunile fără nicio achiziție (total 0).
	 *
	 * <p>Agregarea se face în baza de date printr-o interogare HQL grupată pe lună;
	 * serviciul completează apoi lunile lipsă cu valori zero.</p>
	 *
	 * @param year anul pentru care se generează breakdown-ul
	 * @return lista cu 12 statistici lunare, ordonate de la ianuarie la decembrie
	 */
	public List<MonthlyExpenseStat> getMonthlyBreakdown(int year) {
		Map<Integer, Object[]> byMonth = new HashMap<>();
		for (Object[] row : purchaseRepository.sumByYearGroupedByMonth(year)) {
			byMonth.put(((Number) row[0]).intValue(), row);
		}
		List<MonthlyExpenseStat> breakdown = new ArrayList<>(12);
		for (int month = 1; month <= 12; month++) {
			Object[] row = byMonth.get(month);
			breakdown.add(new MonthlyExpenseStat(
				year,
				month,
				row == null ? BigDecimal.ZERO : toBigDecimal(row[1]),
				row == null ? 0 : ((Number) row[2]).longValue()
			));
		}
		return breakdown;
	}

	/**
	 * Calculează distribuția cheltuielilor pe categorii pentru garderoba utilizatorului
	 * curent: număr de articole, total cheltuit și costul mediu per purtare.
	 *
	 * <p>Decizie de implementare (YAGNI): agregarea se face în memorie pornind de la
	 * articolele utilizatorului, pentru că Cost Per Wear mediu necesită oricum accesul
	 * la fiecare articol, iar volumele sunt mici. Rezultatul este sortat descrescător
	 * după totalul cheltuit.</p>
	 *
	 * @return statisticile pe categorii (poate fi listă goală)
	 */
	public List<CategoryExpenseStat> getBreakdownByCategory() {
		Map<String, List<ClothingItem>> byCategory = new HashMap<>();
		for (ClothingItem item : clothingItemService.findAllForCurrentUser()) {
			if (item.getCategory() != null && !item.getCategory().isBlank()) {
				byCategory.computeIfAbsent(item.getCategory().trim(), key -> new ArrayList<>()).add(item);
			}
		}
		return byCategory.entrySet().stream()
			.map(entry -> {
				List<ClothingItem> items = entry.getValue();
				BigDecimal total = items.stream()
					.map(item -> item.getPurchase() != null && item.getPurchase().getPrice() != null
						? item.getPurchase().getPrice()
						: BigDecimal.ZERO)
					.reduce(BigDecimal.ZERO, BigDecimal::add);
				BigDecimal averageCpw = items.stream()
					.map(ClothingItem::getCostPerWear)
					.reduce(BigDecimal.ZERO, BigDecimal::add)
					.divide(BigDecimal.valueOf(items.size()), 2, RoundingMode.HALF_UP);
				return new CategoryExpenseStat(entry.getKey(), items.size(), total, averageCpw);
			})
			.sorted(Comparator.comparing(CategoryExpenseStat::totalSpent).reversed())
			.toList();
	}

	/**
	 * Returnează articolele cu cel mai bun raport preț/purtări (cel mai mic Cost Per Wear),
	 * considerând doar articolele purtate cel puțin o dată.
	 *
	 * @param limit numărul maxim de articole returnate
	 * @return top articole ordonate crescător după Cost Per Wear
	 */
	public List<ClothingItem> getMostCostEffectiveItems(int limit) {
		return clothingItemService.findAllForCurrentUser().stream()
			.filter(item -> item.getWearCount() > 0)
			.sorted(Comparator.comparing(ClothingItem::getCostPerWear))
			.limit(Math.max(limit, 0))
			.toList();
	}

	/**
	 * Returnează articolele cel mai puțin utilizate: sortate crescător după numărul
	 * de purtări, iar la egalitate descrescător după Cost Per Wear (cele mai „scumpe
	 * pe neutilizat” primele — exact ținta funcționalității „articole rar utilizate”).
	 *
	 * @param limit numărul maxim de articole returnate
	 * @return top articolele cel mai puțin utilizate
	 */
	public List<ClothingItem> getLeastUsedItems(int limit) {
		return clothingItemService.findAllForCurrentUser().stream()
			.sorted(Comparator.comparingInt(ClothingItem::getWearCount)
				.thenComparing(ClothingItem::getCostPerWear, Comparator.reverseOrder()))
			.limit(Math.max(limit, 0))
			.toList();
	}

	private static BigDecimal toBigDecimal(Object value) {
		return value instanceof BigDecimal decimal ? decimal : new BigDecimal(value.toString());
	}
}
