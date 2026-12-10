package ro.fashionwise.controller;

import jakarta.validation.Valid;
import java.time.YearMonth;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ro.fashionwise.dto.BudgetForm;
import ro.fashionwise.service.BudgetService;
import ro.fashionwise.util.PeriodLabels;

/**
 * Controller web pentru gestionarea bugetului vestimentar lunar:
 * vizualizarea stării de consum și salvarea limitei de cheltuieli.
 */
@Controller
@RequestMapping("/budget")
public class BudgetController {

	private final BudgetService budgetService;

	/**
	 * Creează controller-ul cu serviciul de buget.
	 *
	 * @param budgetService serviciul de buget
	 */
	public BudgetController(BudgetService budgetService) {
		this.budgetService = budgetService;
	}

	/**
	 * Afișează pagina bugetului: formularul de setare a limitei și rezumatul consumului
	 * pentru luna cerută (implicit luna curentă).
	 *
	 * @param year  anul vizualizat (opțional, implicit anul curent)
	 * @param month luna vizualizată (opțional, implicit luna curentă)
	 * @param model modelul Thymeleaf
	 * @return numele template-ului paginii de buget
	 */
	@GetMapping
	public String index(@RequestParam(required = false) Integer year,
		@RequestParam(required = false) Integer month, Model model) {
		YearMonth now = YearMonth.now();
		int selectedYear = year != null ? year : now.getYear();
		int selectedMonth = month != null ? month : now.getMonthValue();
		addViewModel(model, selectedYear, selectedMonth);
		model.addAttribute("budgetForm", new BudgetForm(selectedYear, selectedMonth, null));
		return "budget/index";
	}

	/**
	 * Salvează bugetul lunii cerute. În caz de erori de validare, pagina este
	 * reafișată cu mesajele corespunzătoare.
	 *
	 * @param form               datele trimise din formular
	 * @param bindingResult      rezultatul validării
	 * @param model              modelul Thymeleaf
	 * @param redirectAttributes atribute pentru mesajul flash de succes
	 * @return redirect la pagina bugetului pentru perioada salvată
	 */
	@PostMapping
	public String save(@Valid @ModelAttribute("budgetForm") BudgetForm form, BindingResult bindingResult,
		Model model, RedirectAttributes redirectAttributes) {
		YearMonth now = YearMonth.now();
		int year = form.getYear() != null ? form.getYear() : now.getYear();
		int month = form.getMonth() != null ? form.getMonth() : now.getMonthValue();
		if (bindingResult.hasErrors()) {
			addViewModel(model, year, month);
			return "budget/index";
		}
		budgetService.setMonthlyBudget(form.getYear(), form.getMonth(), form.getAmountLimit());
		redirectAttributes.addFlashAttribute("successMessage", "Bugetul a fost salvat.");
		return "redirect:/budget?year=" + form.getYear() + "&month=" + form.getMonth();
	}

	private void addViewModel(Model model, int year, int month) {
		model.addAttribute("summary", budgetService.getSummary(year, month));
		model.addAttribute("periodLabel", PeriodLabels.monthYear(year, month));
		model.addAttribute("monthNames", PeriodLabels.monthNames());
	}
}
