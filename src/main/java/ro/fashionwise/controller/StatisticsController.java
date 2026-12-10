package ro.fashionwise.controller;

import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import ro.fashionwise.service.StatisticsService;
import ro.fashionwise.util.PeriodLabels;

/**
 * Controller web pentru statisticile privind cheltuielile vestimentare:
 * total anual, evoluție lunară, distribuție pe categorii și clasamente Cost Per Wear.
 */
@Controller
@RequestMapping("/stats")
public class StatisticsController {

	private final StatisticsService statisticsService;

	/**
	 * Creează controller-ul cu serviciul de statistici.
	 *
	 * @param statisticsService serviciul de statistici
	 */
	public StatisticsController(StatisticsService statisticsService) {
		this.statisticsService = statisticsService;
	}

	/**
	 * Afișează pagina de statistici pentru anul cerut (implicit anul curent).
	 *
	 * @param year  anul vizualizat (opțional)
	 * @param model modelul Thymeleaf
	 * @return numele template-ului paginii de statistici
	 */
	@GetMapping
	public String index(@RequestParam(required = false) Integer year, Model model) {
		int selectedYear = year != null ? year : LocalDate.now().getYear();
		model.addAttribute("year", selectedYear);
		model.addAttribute("monthNames", PeriodLabels.monthNames());
		model.addAttribute("maxMonthly", statisticsService.getMonthlyBreakdown(selectedYear).stream()
			.mapToDouble(s -> s.totalSpent().doubleValue())
			.max()
			.orElse(0.0));
		model.addAttribute("yearlyTotal", statisticsService.getYearlyTotal(selectedYear));
		model.addAttribute("monthlyBreakdown", statisticsService.getMonthlyBreakdown(selectedYear));
		model.addAttribute("categoryBreakdown", statisticsService.getBreakdownByCategory());
		model.addAttribute("mostCostEffective", statisticsService.getMostCostEffectiveItems(3));
		model.addAttribute("leastUsed", statisticsService.getLeastUsedItems(3));
		return "stats/index";
	}
}
