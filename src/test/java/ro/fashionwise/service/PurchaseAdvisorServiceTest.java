package ro.fashionwise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.fashionwise.dto.BudgetSummary;
import ro.fashionwise.dto.PurchaseAdviceRequest;
import ro.fashionwise.dto.PurchaseAdviceResponse;
import ro.fashionwise.model.ClothingItem;
import ro.fashionwise.model.Purchase;
import ro.fashionwise.model.User;
import ro.fashionwise.model.WearRecord;

/**
 * Teste unitare (Mockito) pentru {@link PurchaseAdvisorService}: regulile de fallback,
 * folosirea răspunsului AI și construcția promptului cu context real.
 */
@ExtendWith(MockitoExtension.class)
class PurchaseAdvisorServiceTest {

	@Mock
	private GeminiService geminiService;

	@Mock
	private BudgetService budgetService;

	@Mock
	private ClothingItemService clothingItemService;

	@InjectMocks
	private PurchaseAdvisorService service;

	private User user;

	@BeforeEach
	void setUp() {
		user = new User("Elena", "elena@fashionwise.ro");
		user.setId(1L);
	}

	private ClothingItem item(String category, int wears) {
		ClothingItem item = new ClothingItem();
		item.setName(category + " #" + wears);
		item.setCategory(category);
		item.setUser(user);
		item.setPurchase(new Purchase(new BigDecimal("100"), LocalDate.now(), null));
		for (int k = 0; k < wears; k++) {
			item.getWearRecords().add(new WearRecord(LocalDate.now(), item));
		}
		return item;
	}

	private BudgetSummary summary(String remaining) {
		return new BudgetSummary(2026, 12, true, new BigDecimal("500"), new BigDecimal("80"),
			new BigDecimal(remaining), 16, false);
	}

	@Test
	void fallbackRecommendsWhenNoRiskSignals() {
		when(clothingItemService.findAllForCurrentUser())
			.thenReturn(List.of(item("Pantaloni", 5)));
		when(budgetService.getSummary(anyInt(), anyInt())).thenReturn(summary("420.00"));

		PurchaseAdviceResponse advice = service.evaluate(
			new PurchaseAdviceRequest("Rochie", "Rochii", new BigDecimal("100"), null, null, null));

		assertThat(advice.verdict()).isEqualTo("RECOMANDAT");
		assertThat(advice.source()).isEqualTo("fallback");
		assertThat(advice.monthlyBudgetRemaining()).isEqualByComparingTo("420.00");
	}

	@Test
	void fallbackAvoidsWhenPriceExceedsRemainingBudget() {
		when(clothingItemService.findAllForCurrentUser()).thenReturn(List.of());
		when(budgetService.getSummary(anyInt(), anyInt())).thenReturn(summary("100.00"));

		PurchaseAdviceResponse advice = service.evaluate(
			new PurchaseAdviceRequest("Sacou", "Sacouri", new BigDecimal("320"), null, null, null));

		assertThat(advice.verdict()).isEqualTo("EVITĂ");
		assertThat(advice.explanation()).contains("depășește");
	}

	@Test
	void fallbackAnalyzesWhenCategorySaturated() {
		when(clothingItemService.findAllForCurrentUser())
			.thenReturn(List.of(item("Pantaloni", 5), item("Pantaloni", 4), item("Pantaloni", 1)));
		when(budgetService.getSummary(anyInt(), anyInt())).thenReturn(summary("420.00"));

		PurchaseAdviceResponse advice = service.evaluate(
			new PurchaseAdviceRequest("Alți blugi", "Pantaloni", new BigDecimal("100"), null, null, null));

		assertThat(advice.verdict()).isEqualTo("ANALIZEAZĂ");
		assertThat(advice.itemsInSameCategory()).isEqualTo(3);
		assertThat(advice.rarelyWornInSameCategory()).isEqualTo(1);
	}

	@Test
	void geminiResponseIsPreferredWhenAvailable() {
		when(clothingItemService.findAllForCurrentUser()).thenReturn(List.of());
		when(budgetService.getSummary(anyInt(), anyInt())).thenReturn(summary("420.00"));
		when(geminiService.tryGenerate(any())).thenReturn(Optional.of("VERDICT: RECOMANDAT\n1. Context bun"));

		PurchaseAdviceResponse advice = service.evaluate(
			new PurchaseAdviceRequest("Rochie", "Rochii", new BigDecimal("100"), null, null, null));

		assertThat(advice.source()).isEqualTo("gemini");
		assertThat(advice.verdict()).isEqualTo("RECOMANDAT");
		assertThat(advice.explanation()).contains("Context bun");
	}

	@Test
	void promptContainsRealWardrobeAndBudgetContext() {
		when(clothingItemService.findAllForCurrentUser())
			.thenReturn(List.of(item("Pantaloni", 5), item("Pantaloni", 0)));
		when(budgetService.getSummary(anyInt(), anyInt())).thenReturn(summary("420.00"));
		when(geminiService.tryGenerate(any())).thenReturn(Optional.empty());

		service.evaluate(new PurchaseAdviceRequest("Blugi slim", "Pantaloni", new BigDecimal("320"),
			"Negru", "Casual", null));

		ArgumentCaptor<String> promptCaptor = ArgumentCaptor.forClass(String.class);
		verify(geminiService).tryGenerate(promptCaptor.capture());
		String prompt = promptCaptor.getValue();
		assertThat(prompt)
			.contains("Blugi slim")
			.contains("Pantaloni")
			.contains("320")
			.contains("420.00")
			.contains("2");
	}
}
