package ro.fashionwise.repository;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import ro.fashionwise.model.Budget;

public interface BudgetRepository extends JpaRepository<Budget, Long> {
	Optional<Budget> findByUserIdAndYearAndMonth(Long userId, int year, int month);
}
