package ro.fashionwise.model;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Teste unitare pure pentru regulile de calcul ale entității {@link ClothingItem}
 * (Cost Per Wear și pragul „rar purtat”).
 */
@DisplayName("Cost Per Wear")
class ClothingItemCostPerWearTest {

	private ClothingItem itemWith(BigDecimal price, int wears) {
		ClothingItem item = new ClothingItem();
		item.setName("Articol test");
		item.setCategory("Pantaloni");
		if (price != null) {
			item.setPurchase(new Purchase(price, LocalDate.now(), "Magazin"));
		}
		for (int i = 0; i < wears; i++) {
			item.getWearRecords().add(new WearRecord(LocalDate.now(), item));
		}
		return item;
	}

	@Test
	void zeroWearsCostPerWearEqualsPrice() {
		assertThat(itemWith(new BigDecimal("300.00"), 0).getCostPerWear()).isEqualByComparingTo("300.00");
	}

	@Test
	void oneWearCostPerWearEqualsPrice() {
		assertThat(itemWith(new BigDecimal("300.00"), 1).getCostPerWear()).isEqualByComparingTo("300.00");
	}

	@Test
	void threeWearsRoundHalfUpToTwoDecimals() {
		assertThat(itemWith(new BigDecimal("100.00"), 3).getCostPerWear()).isEqualByComparingTo("33.33");
	}

	@Test
	void missingPurchaseReturnsZero() {
		assertThat(itemWith(null, 2).getCostPerWear()).isEqualByComparingTo("0");
	}

	@Test
	void rarelyWornDependsOnThreshold() {
		ClothingItem item = itemWith(new BigDecimal("300.00"), 2);
		assertThat(item.isRarelyWorn()).isTrue();
		assertThat(item.isRarelyWorn(1)).isFalse();
	}
}
