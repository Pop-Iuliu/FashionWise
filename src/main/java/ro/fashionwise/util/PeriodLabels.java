package ro.fashionwise.util;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Utilitar pentru etichetele de perioadă afișate în interfață (numele lunilor în
 * limba română), ca să nu apară apeluri de tip {@code T(...)} în template-urile Thymeleaf.
 */
public final class PeriodLabels {

	private static final Locale ROMANIAN = Locale.of("ro");
	private static final DateTimeFormatter MONTH_YEAR = DateTimeFormatter.ofPattern("MMMM yyyy", ROMANIAN);
	private static final DateTimeFormatter MONTH_ONLY = DateTimeFormatter.ofPattern("MMMM", ROMANIAN);

	private PeriodLabels() {
	}

	/**
	 * Formatează o lună ca etichetă completă, ex. „decembrie 2026”.
	 *
	 * @param year  anul
	 * @param month luna (1-12)
	 * @return eticheta formatată
	 */
	public static String monthYear(int year, int month) {
		return LocalDate.of(year, month, 1).format(MONTH_YEAR);
	}

	/**
	 * Returnează numele lunilor în română, indexate de la ianuarie la decembrie,
	 * pentru listele derulante și tabelele de statistici.
	 *
	 * @return listă cu exact 12 nume de luni
	 */
	public static List<String> monthNames() {
		List<String> names = new ArrayList<>(12);
		for (int month = 1; month <= 12; month++) {
			names.add(LocalDate.of(2000, month, 1).format(MONTH_ONLY));
		}
		return names;
	}
}
