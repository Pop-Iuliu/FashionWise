package ro.fashionwise.repository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ro.fashionwise.model.Purchase;

/**
 * Repository-ul JPA pentru achiziții, cu interogări agregate folosite la
 * statisticile de cheltuieli și la calculul stării bugetului.
 */
public interface PurchaseRepository extends JpaRepository<Purchase, Long> {

	/**
	 * Calculează suma totală cheltuită de-a lungul întregului istoric.
	 *
	 * @return suma totală (0 dacă nu există achiziții)
	 */
	@Query("select coalesce(sum(p.price), 0) from Purchase p")
	BigDecimal sumTotalSpent();

	/**
	 * Calculează suma cheltuită într-un interval de date (inclusiv capetele).
	 *
	 * @param start prima zi a intervalului
	 * @param end   ultima zi a intervalului
	 * @return suma din interval (0 dacă nu există achiziții)
	 */
	@Query("select coalesce(sum(p.price), 0) from Purchase p where p.purchaseDate between :start and :end")
	BigDecimal sumSpentBetween(@Param("start") LocalDate start, @Param("end") LocalDate end);

	/**
	 * Agregă cheltuielile unui an pe luni: fiecare rând conține
	 * {@code [luna (int), suma cheltuită, numărul de achiziții]}.
	 *
	 * <p>Lunile fără achiziții nu apar în rezultat; {@code StatisticsService}
	 * le completează cu zero.</p>
	 *
	 * @param year anul pentru care se face agregarea
	 * @return lista de rânduri ordonate crescător după lună
	 */
	@Query("""
		select month(p.purchaseDate), coalesce(sum(p.price), 0), count(p)
		from Purchase p
		where year(p.purchaseDate) = :year
		group by month(p.purchaseDate)
		order by month(p.purchaseDate)
		""")
	List<Object[]> sumByYearGroupedByMonth(@Param("year") int year);
}
