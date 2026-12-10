package ro.fashionwise.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import ro.fashionwise.dto.CategoryExpenseStat;
import ro.fashionwise.dto.MonthlyExpenseStat;
import ro.fashionwise.model.ClothingItem;
import ro.fashionwise.model.Purchase;
import ro.fashionwise.model.User;
import ro.fashionwise.model.WearRecord;
import ro.fashionwise.repository.ClothingItemRepository;

/**
 * Teste de integrare (H2 in-memory) pentru {@link StatisticsService},
 * incluzând interogările agregate HQL pe luni.
 */
@SpringBootTest
@Transactional
class StatisticsServiceTest {

	@Autowired
	private StatisticsService statisticsService;

	@Autowired
	private CurrentUserService currentUserService;

	@Autowired
	private ClothingItemRepository clothingItemRepository;

	private User user;

	@BeforeEach
	void setUp() {
		user = currentUserService.getCurrentUser();
	}

	private ClothingItem item(String name, String category, String price, LocalDate purchaseDate, int wears) {
		ClothingItem item = new ClothingItem();
		item.setName(name);
		item.setCategory(category);
		item.setUser(user);
		item.setPurchase(new Purchase(new BigDecimal(price), purchaseDate, "Magazin"));
		for (int k = 0; k < wears; k++) {
			item.getWearRecords().add(new WearRecord(purchaseDate.plusDays(k), item));
		}
		return clothingItemRepository.save(item);
	}

	@Test
	void yearlyTotalSumsPurchasesPerYear() {
		item("Blugi", "Pantaloni", "300", LocalDate.of(2026, 1, 15), 2);
		item("Cămașă", "Cămași", "100", LocalDate.of(2026, 3, 10), 4);
		item("Cizme", "Încălțăminte", "150", LocalDate.of(2025, 6, 1), 1);

		assertThat(statisticsService.getYearlyTotal(2026)).isEqualByComparingTo("400");
		assertThat(statisticsService.getYearlyTotal(2025)).isEqualByComparingTo("150");
	}

	@Test
	void monthlyBreakdownCoversAllTwelveMonths() {
		item("Blugi", "Pantaloni", "300", LocalDate.of(2026, 1, 15), 0);
		item("Cămașă", "Cămași", "100", LocalDate.of(2026, 3, 10), 0);

		List<MonthlyExpenseStat> breakdown = statisticsService.getMonthlyBreakdown(2026);

		assertThat(breakdown).hasSize(12);
		assertThat(breakdown.get(0).month()).isEqualTo(1);
		assertThat(breakdown.get(0).totalSpent()).isEqualByComparingTo("300");
		assertThat(breakdown.get(0).purchaseCount()).isEqualTo(1);
		assertThat(breakdown.get(2).totalSpent()).isEqualByComparingTo("100");
		assertThat(breakdown.get(1).totalSpent()).isEqualByComparingTo("0");
		assertThat(breakdown.get(1).purchaseCount()).isZero();
	}

	@Test
	void categoryBreakdownAggregatesTotalsAndAverageCpw() {
		item("Blugi", "Pantaloni", "300", LocalDate.of(2026, 1, 15), 2);
		item("Blugi scurți", "Pantaloni", "100", LocalDate.of(2026, 2, 15), 0);
		item("Cămașă", "Cămași", "100", LocalDate.of(2026, 3, 10), 4);

		List<CategoryExpenseStat> categories = statisticsService.getBreakdownByCategory();

		assertThat(categories).hasSize(2);
		CategoryExpenseStat pantaloni = categories.get(0);
		assertThat(pantaloni.category()).isEqualTo("Pantaloni");
		assertThat(pantaloni.itemCount()).isEqualTo(2);
		assertThat(pantaloni.totalSpent()).isEqualByComparingTo("400");
		assertThat(pantaloni.averageCostPerWear()).isEqualByComparingTo("125.00");
	}

	@Test
	void mostCostEffectiveRanksByCpwAndIgnoresUnworn() {
		item("Blugi", "Pantaloni", "300", LocalDate.of(2026, 1, 15), 2);
		item("Cămașă", "Cămași", "100", LocalDate.of(2026, 3, 10), 4);
		item("Rochie", "Rochii", "200", LocalDate.of(2026, 2, 5), 0);

		List<ClothingItem> top = statisticsService.getMostCostEffectiveItems(2);

		assertThat(top).extracting(ClothingItem::getName).containsExactly("Cămașă", "Blugi");
	}

	@Test
	void leastUsedPutsZeroWearsFirst() {
		item("Blugi", "Pantaloni", "300", LocalDate.of(2026, 1, 15), 2);
		item("Rochie", "Rochii", "200", LocalDate.of(2026, 2, 5), 0);

		List<ClothingItem> top = statisticsService.getLeastUsedItems(2);

		assertThat(top).extracting(ClothingItem::getName).containsExactly("Rochie", "Blugi");
	}
}
