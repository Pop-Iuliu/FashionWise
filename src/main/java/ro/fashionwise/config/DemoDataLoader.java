package ro.fashionwise.config;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ro.fashionwise.model.ClothingItem;
import ro.fashionwise.model.Purchase;
import ro.fashionwise.model.User;
import ro.fashionwise.model.WearRecord;
import ro.fashionwise.repository.ClothingItemRepository;
import ro.fashionwise.repository.UserRepository;
import ro.fashionwise.service.BudgetService;
import ro.fashionwise.service.CurrentUserService;

/**
 * Încărcătorul de date demo, activat doar cu profilul {@code demo}
 * (ex. {@code ./mvnw spring-boot:run -Dspring-boot.run.profiles=h2,demo}).
 *
 * <p>Populează baza de date cu o garderobă realistă (articole purtate des, purtate rar
 * și nepurtate), cu achiziții răspândite pe ultimele luni și un buget aproape consumat —
 * exact scenariul ideal pentru a demonstra toate funcționalitățile aplicației.
 * Rulează doar dacă baza de date este goală, deci nu suprascrie date reale.</p>
 */
@Component
@Profile("demo")
public class DemoDataLoader implements ApplicationRunner {

	private final UserRepository userRepository;
	private final ClothingItemRepository clothingItemRepository;
	private final CurrentUserService currentUserService;
	private final BudgetService budgetService;

	/**
	 * Creează încărcătorul de date demo.
	 *
	 * @param userRepository        repository-ul de utilizatori (verificarea bazei goale)
	 * @param clothingItemRepository repository-ul de articole
	 * @param currentUserService    serviciul utilizatorului implicit
	 * @param budgetService         serviciul de buget (bugetul demo al lunii curente)
	 */
	public DemoDataLoader(UserRepository userRepository, ClothingItemRepository clothingItemRepository,
		CurrentUserService currentUserService, BudgetService budgetService) {
		this.userRepository = userRepository;
		this.clothingItemRepository = clothingItemRepository;
		this.currentUserService = currentUserService;
		this.budgetService = budgetService;
	}

	/**
	 * Rulează la pornirea aplicației și inserează datele demo dacă nu există utilizatori.
	 *
	 * @param args argumentele aplicației (nefolosite)
	 */
	@Override
	@Transactional
	public void run(ApplicationArguments args) {
		if (userRepository.count() > 0) {
			return;
		}
		User user = currentUserService.getCurrentUser();

		addItem(user, "Adidași albi de zi cu zi", "Încălțăminte", "Alb", "Casual",
			new BigDecimal("349.99"), LocalDate.now().minusMonths(4).minusDays(3), "SneakerHub", 18);
		addItem(user, "Blugi drepți clasici", "Pantaloni", "Albastru", "Casual",
			new BigDecimal("249.99"), LocalDate.now().minusMonths(3).minusDays(10), "Zara", 12);
		addItem(user, "Cămașă albă de birou", "Cămași", "Alb", "Business casual",
			new BigDecimal("159.90"), LocalDate.now().minusMonths(2).minusDays(15), "H&M", 9);
		addItem(user, "Geacă denim", "Jachete", "Albastru închis", "Casual",
			new BigDecimal("379.00"), LocalDate.now().minusMonths(2).minusDays(2), "Zara", 6);
		addItem(user, "Pulover oversize bej", "Tricotaje", "Bej", "Casual",
			new BigDecimal("189.00"), LocalDate.now().minusMonths(1).minusDays(20), "Reserved", 3);
		addItem(user, "Blugi slim negri", "Pantaloni", "Negru", "Casual",
			new BigDecimal("229.99"), LocalDate.now().minusMonths(1).minusDays(6), "Levi's", 1);
		addItem(user, "Rochie de ocazie", "Rochii", "Negru", "Elegant",
			new BigDecimal("459.00"), LocalDate.now().minusMonths(1).minusDays(2), "Mango", 0);
		addItem(user, "Cravată mătase bordo", "Accesorii", "Bordo", "Elegant",
			new BigDecimal("129.00"), LocalDate.now().minusDays(20), "Casa lui Ion", 0);
		addItem(user, "Pantofi oxford piele", "Încălțăminte", "Maro", "Elegant",
			new BigDecimal("529.00"), LocalDate.now().minusDays(5), "Bigotti", 0);

		// Buget demo: aproape consumat, perfect pentru a arăta avertizarea de 80%+ și recomandările AI.
		budgetService.setMonthlyBudget(LocalDate.now().getYear(), LocalDate.now().getMonthValue(),
			new BigDecimal("1000"));
	}

	private void addItem(User user, String name, String category, String color, String style,
		BigDecimal price, LocalDate purchaseDate, String store, int wears) {
		ClothingItem item = new ClothingItem();
		item.setName(name);
		item.setCategory(category);
		item.setColor(color);
		item.setStyle(style);
		item.setUser(user);
		item.setPurchase(new Purchase(price, purchaseDate, store));
		for (int i = 0; i < wears; i++) {
			item.getWearRecords().add(new WearRecord(purchaseDate.plusDays((i + 1) * 5L), item));
		}
		clothingItemRepository.save(item);
	}
}
