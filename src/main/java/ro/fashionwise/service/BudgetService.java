package ro.fashionwise.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.Optional;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fashionwise.dto.BudgetSummary;
import ro.fashionwise.model.Budget;
import ro.fashionwise.model.User;
import ro.fashionwise.repository.BudgetRepository;
import ro.fashionwise.repository.PurchaseRepository;

/**
 * Logica de business pentru gestionarea bugetului vestimentar lunar:
 * stabilirea limitei și calculul stării de consum (cheltuit / rămas / depășire).
 */
@Service
@Transactional(readOnly = true)
public class BudgetService {

	private final BudgetRepository budgetRepository;
	private final PurchaseRepository purchaseRepository;
	private final CurrentUserService currentUserService;

	/**
	 * Creează serviciul cu dependențele sale.
	 *
	 * @param budgetRepository    repository-ul JPA pentru bugete
	 * @param purchaseRepository  repository-ul JPA pentru achiziții (calculul sumelor)
	 * @param currentUserService  serviciul care rezolvă utilizatorul curent
	 */
	public BudgetService(BudgetRepository budgetRepository, PurchaseRepository purchaseRepository,
		CurrentUserService currentUserService) {
		this.budgetRepository = budgetRepository;
		this.purchaseRepository = purchaseRepository;
		this.currentUserService = currentUserService;
	}

	/**
	 * Stabilește (sau actualizează) limita bugetului pentru o lună.
	 *
	 * <p>Se comportă ca „create or update”: dacă utilizatorul are deja un buget pentru
	 * perechea (an, lună), doar limita este suprascrisă, nu se creează o linie nouă.</p>
	 *
	 * @param year        anul bugetului
	 * @param month       luna bugetului (1-12)
	 * @param amountLimit limita de cheltuieli
	 * @return bugetul salvat
	 */
	@Transactional
	public Budget setMonthlyBudget(int year, int month, BigDecimal amountLimit) {
		User user = currentUserService.getCurrentUser();
		Budget budget = budgetRepository.findByUserIdAndYearAndMonth(user.getId(), year, month)
			.orElseGet(() -> new Budget(amountLimit, year, month, user));
		budget.setAmountLimit(amountLimit);
		return budgetRepository.save(budget);
	}

	/**
	 * Calculează rezumatul bugetului pentru o lună: limita, suma cheltuită,
	 * cât mai rămâne, procentul consumat și dacă bugetul a fost depășit.
	 *
	 * @param year  anul rezumatului
	 * @param month luna rezumatului (1-12)
	 * @return rezumatul calculat; dacă nu există buget setat, {@code hasBudget} este
	 *         {@code false} iar {@code limit}, {@code remaining} sunt {@code null}
	 */
	public BudgetSummary getSummary(int year, int month) {
		User user = currentUserService.getCurrentUser();
		YearMonth period = YearMonth.of(year, month);
		BigDecimal spent = purchaseRepository.sumSpentBetween(period.atDay(1), period.atEndOfMonth());
		Budget budget = budgetRepository.findByUserIdAndYearAndMonth(user.getId(), year, month).orElse(null);
		return buildSummary(year, month, spent, budget);
	}

	/**
	 * Calculează pur matematic rezumatul bugetului, separat de accesul la date
	 * pentru a fi ușor de testat unitar.
	 *
	 * @param year   anul rezumatului
	 * @param month  luna rezumatului (1-12)
	 * @param spent  suma cheltuită în perioadă
	 * @param budget bugetul setat sau {@code null} dacă nu există
	 * @return rezumatul calculat
	 */
	static BudgetSummary buildSummary(int year, int month, BigDecimal spent, Budget budget) {
		if (budget == null || budget.getAmountLimit() == null) {
			return new BudgetSummary(year, month, false, null, spent, null, 0, false);
		}
		BigDecimal limit = budget.getAmountLimit();
		BigDecimal remaining = limit.subtract(spent);
		int percentUsed = limit.signum() > 0
			? spent.multiply(BigDecimal.valueOf(100)).divide(limit, 0, RoundingMode.HALF_UP).intValue()
			: 0;
		boolean exceeded = spent.compareTo(limit) > 0;
		return new BudgetSummary(year, month, true, limit, spent, remaining, percentUsed, exceeded);
	}
}
