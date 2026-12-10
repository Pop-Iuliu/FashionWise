package ro.fashionwise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ro.fashionwise.dto.BudgetSummary;
import ro.fashionwise.model.Budget;
import ro.fashionwise.model.User;
import ro.fashionwise.repository.BudgetRepository;
import ro.fashionwise.repository.PurchaseRepository;

/**
 * Teste unitare (Mockito) pentru {@link BudgetService}.
 */
@ExtendWith(MockitoExtension.class)
class BudgetServiceTest {

	@Mock
	private BudgetRepository budgetRepository;

	@Mock
	private PurchaseRepository purchaseRepository;

	@Mock
	private CurrentUserService currentUserService;

	@InjectMocks
	private BudgetService service;

	private final User user = new User("Elena", "elena@fashionwise.ro");

	@Test
	void setMonthlyBudgetCreatesWhenMissing() {
		user.setId(1L);
		when(currentUserService.getCurrentUser()).thenReturn(user);
		when(budgetRepository.findByUserIdAndYearAndMonth(1L, 2026, 12)).thenReturn(Optional.empty());
		when(budgetRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

		Budget saved = service.setMonthlyBudget(2026, 12, new BigDecimal("500"));

		assertThat(saved.getAmountLimit()).isEqualByComparingTo("500");
		assertThat(saved.getUser()).isSameAs(user);
		assertThat(saved.getYear()).isEqualTo(2026);
		assertThat(saved.getMonth()).isEqualTo(12);
	}

	@Test
	void setMonthlyBudgetUpdatesExisting() {
		user.setId(1L);
		Budget existing = new Budget(new BigDecimal("300"), 2026, 12, user);
		existing.setId(3L);
		when(currentUserService.getCurrentUser()).thenReturn(user);
		when(budgetRepository.findByUserIdAndYearAndMonth(1L, 2026, 12)).thenReturn(Optional.of(existing));
		when(budgetRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

		Budget saved = service.setMonthlyBudget(2026, 12, new BigDecimal("500"));

		assertThat(saved.getId()).isEqualTo(3L);
		assertThat(saved.getAmountLimit()).isEqualByComparingTo("500");
	}

	@Test
	void getSummaryWithoutBudgetHasNoLimitAndZeroPercent() {
		user.setId(1L);
		when(currentUserService.getCurrentUser()).thenReturn(user);
		when(purchaseRepository.sumSpentBetween(any(), any())).thenReturn(new BigDecimal("250"));
		when(budgetRepository.findByUserIdAndYearAndMonth(1L, 2026, 12)).thenReturn(Optional.empty());

		BudgetSummary summary = service.getSummary(2026, 12);

		assertThat(summary.hasBudget()).isFalse();
		assertThat(summary.limit()).isNull();
		assertThat(summary.spent()).isEqualByComparingTo("250");
		assertThat(summary.percentUsed()).isZero();
		assertThat(summary.exceeded()).isFalse();
	}

	@Test
	void getSummaryComputesPercentAndExceeded() {
		user.setId(1L);
		when(currentUserService.getCurrentUser()).thenReturn(user);
		when(purchaseRepository.sumSpentBetween(any(), any())).thenReturn(new BigDecimal("120"));
		when(budgetRepository.findByUserIdAndYearAndMonth(1L, 2026, 12))
			.thenReturn(Optional.of(new Budget(new BigDecimal("100"), 2026, 12, user)));

		BudgetSummary summary = service.getSummary(2026, 12);

		assertThat(summary.hasBudget()).isTrue();
		assertThat(summary.remaining()).isEqualByComparingTo("-20");
		assertThat(summary.percentUsed()).isEqualTo(120);
		assertThat(summary.exceeded()).isTrue();
	}

	@Test
	void getSummaryUnderBudgetStaysPositive() {
		user.setId(1L);
		when(currentUserService.getCurrentUser()).thenReturn(user);
		when(purchaseRepository.sumSpentBetween(any(), any())).thenReturn(new BigDecimal("250"));
		when(budgetRepository.findByUserIdAndYearAndMonth(1L, 2026, 12))
			.thenReturn(Optional.of(new Budget(new BigDecimal("500"), 2026, 12, user)));

		BudgetSummary summary = service.getSummary(2026, 12);

		assertThat(summary.remaining()).isEqualByComparingTo("250");
		assertThat(summary.percentUsed()).isEqualTo(50);
		assertThat(summary.exceeded()).isFalse();
	}
}
