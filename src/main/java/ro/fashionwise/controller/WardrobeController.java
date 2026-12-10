package ro.fashionwise.controller;

import jakarta.validation.Valid;
import java.time.LocalDate;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ro.fashionwise.dto.ClothingItemForm;
import ro.fashionwise.dto.WearRecordForm;
import ro.fashionwise.model.ClothingItem;
import ro.fashionwise.service.ClothingItemService;
import ro.fashionwise.service.WearRecordService;

/**
 * Controller web pentru gestionarea garderobei: listarea cu filtre și sortări,
 * crearea/editarea/ștergerea articolelor, pagina de detaliu și înregistrarea purtărilor.
 */
@Controller
@RequestMapping("/wardrobe")
public class WardrobeController {

	private final ClothingItemService clothingItemService;
	private final WearRecordService wearRecordService;

	/**
	 * Creează controller-ul cu serviciile de care are nevoie.
	 *
	 * @param clothingItemService serviciul pentru articolele vestimentare
	 * @param wearRecordService   serviciul pentru purtări
	 */
	public WardrobeController(ClothingItemService clothingItemService, WearRecordService wearRecordService) {
		this.clothingItemService = clothingItemService;
		this.wearRecordService = wearRecordService;
	}

	/**
	 * Afișează lista articolelor din garderobă, cu filtrare pe categorie,
	 * filtru „rar purtate” și sortare.
	 *
	 * @param model      modelul Thymeleaf
	 * @param category   filtru opțional pe categorie
	 * @param rarelyWorn {@code true} pentru a afișa doar articolele rar purtate
	 * @param sort       cheia de sortare ({@code name_asc}, {@code cpw_desc},
	 *                   {@code wears_asc}, {@code date_desc})
	 * @return numele template-ului listei
	 */
	@GetMapping
	public String list(Model model,
		@RequestParam(required = false) String category,
		@RequestParam(defaultValue = "false") boolean rarelyWorn,
		@RequestParam(defaultValue = "name_asc") String sort) {
		model.addAttribute("items", clothingItemService.findForCurrentUser(category, rarelyWorn, sort));
		model.addAttribute("categories", clothingItemService.findDistinctCategoriesForCurrentUser());
		model.addAttribute("selectedCategory", category);
		model.addAttribute("rarelyWorn", rarelyWorn);
		model.addAttribute("selectedSort", sort);
		model.addAttribute("rarelyWornThreshold", ClothingItem.RARELY_WORN_THRESHOLD);
		return "wardrobe/list";
	}

	/**
	 * Afișează formularul gol de adăugare a unui articol, cu precompletare opțională
	 * (din rezultatul analizei de imagine din consultantul AI).
	 *
	 * @param category categoria precompletată (opțional)
	 * @param color    culoarea precompletată (opțional)
	 * @param style    stilul precompletat (opțional)
	 * @param model    modelul Thymeleaf
	 * @return numele template-ului formularului
	 */
	@GetMapping("/new")
	public String newForm(@RequestParam(required = false) String category,
		@RequestParam(required = false) String color, @RequestParam(required = false) String style,
		Model model) {
		model.addAttribute("clothingItemForm",
			new ClothingItemForm(null, category, color, style, null, null, null, null));
		addCategories(model);
		return "wardrobe/form";
	}

	/**
	 * Procesează adăugarea unui articol nou. În caz de erori de validare,
	 * formularul este reafișat cu mesajele corespunzătoare.
	 *
	 * @param form              datele trimise din formular
	 * @param bindingResult     rezultatul validării
	 * @param model             modelul Thymeleaf
	 * @param redirectAttributes atribute pentru mesajul flash de succes
	 * @return redirect la listă sau template-ul formularului la erori
	 */
	@PostMapping
	public String create(@Valid @ModelAttribute("clothingItemForm") ClothingItemForm form,
		BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			addCategories(model);
			return "wardrobe/form";
		}
		try {
			ClothingItem saved = clothingItemService.create(form);
			redirectAttributes.addFlashAttribute("successMessage",
				"Articolul „" + saved.getName() + "” a fost adăugat în garderobă.");
		} catch (IllegalArgumentException ex) {
			bindingResult.rejectValue("image", "invalid", ex.getMessage());
			addCategories(model);
			return "wardrobe/form";
		}
		return "redirect:/wardrobe";
	}

	/**
	 * Afișează pagina de detaliu a unui articol: informațiile, Cost Per Wear,
	 * istoricul purtărilor și formularul de înregistrare a unei purtări.
	 *
	 * @param id    identificatorul articolului
	 * @param model modelul Thymeleaf
	 * @return numele template-ului de detaliu
	 */
	@GetMapping("/{id}")
	public String detail(@PathVariable Long id, Model model) {
		model.addAttribute("item", clothingItemService.findById(id));
		model.addAttribute("wearHistory", wearRecordService.findByItemId(id));
		model.addAttribute("wearForm", new WearRecordForm());
		return "wardrobe/detail";
	}

	/**
	 * Afișează formularul de editare populat cu datele articolului existent.
	 *
	 * @param id    identificatorul articolului
	 * @param model modelul Thymeleaf
	 * @return numele template-ului formularului
	 */
	@GetMapping("/{id}/edit")
	public String editForm(@PathVariable Long id, Model model) {
		ClothingItem item = clothingItemService.findById(id);
		model.addAttribute("clothingItemForm", ClothingItemForm.fromEntity(item));
		model.addAttribute("currentImagePath", item.getImagePath());
		addCategories(model);
		return "wardrobe/form";
	}

	/**
	 * Procesează actualizarea unui articol existent.
	 *
	 * @param id                identificatorul articolului
	 * @param form              datele trimise din formular
	 * @param bindingResult     rezultatul validării
	 * @param model             modelul Thymeleaf
	 * @param redirectAttributes atribute pentru mesajul flash de succes
	 * @return redirect la listă sau template-ul formularului la erori
	 */
	@PostMapping("/{id}")
	public String update(@PathVariable Long id, @Valid @ModelAttribute("clothingItemForm") ClothingItemForm form,
		BindingResult bindingResult, Model model, RedirectAttributes redirectAttributes) {
		if (bindingResult.hasErrors()) {
			addCategories(model);
			addCurrentImagePath(model, form);
			return "wardrobe/form";
		}
		try {
			ClothingItem saved = clothingItemService.update(id, form);
			redirectAttributes.addFlashAttribute("successMessage",
				"Articolul „" + saved.getName() + "” a fost actualizat.");
		} catch (IllegalArgumentException ex) {
			bindingResult.rejectValue("image", "invalid", ex.getMessage());
			addCategories(model);
			addCurrentImagePath(model, form);
			return "wardrobe/form";
		}
		return "redirect:/wardrobe";
	}

	/**
	 * Șterge un articol din garderobă (inclusiv achiziția și purtările, prin cascadare).
	 *
	 * @param id                 identificatorul articolului
	 * @param redirectAttributes atribute pentru mesajul flash de succes
	 * @return redirect la lista garderobei
	 */
	@PostMapping("/{id}/delete")
	public String delete(@PathVariable Long id, RedirectAttributes redirectAttributes) {
		ClothingItem item = clothingItemService.findById(id);
		clothingItemService.delete(id);
		redirectAttributes.addFlashAttribute("successMessage",
			"Articolul „" + item.getName() + "” a fost șters din garderobă.");
		return "redirect:/wardrobe";
	}

	/**
	 * Înregistrează rapid o purtare „azi” pentru articolul dat (buton din listă/detaliu).
	 *
	 * @param id                 identificatorul articolului
	 * @param redirectAttributes atribute pentru mesajul flash de succes
	 * @return redirect la pagina de detaliu a articolului
	 */
	@PostMapping("/{id}/wears/quick")
	public String quickWear(@PathVariable Long id, RedirectAttributes redirectAttributes) {
		wearRecordService.recordWear(id, LocalDate.now(), null);
		redirectAttributes.addFlashAttribute("successMessage", "Purtare înregistrată pentru azi.");
		return "redirect:/wardrobe/" + id;
	}

	/**
	 * Înregistrează o purtare cu dată și notițe, din formularul paginii de detaliu.
	 *
	 * @param id                 identificatorul articolului
	 * @param wearForm           datele formularului (data poate fi goală = azi)
	 * @param redirectAttributes atribute pentru mesajele flash (succes sau eroare)
	 * @return redirect la pagina de detaliu a articolului
	 */
	@PostMapping("/{id}/wears")
	public String addWear(@PathVariable Long id, @ModelAttribute("wearForm") WearRecordForm wearForm,
		RedirectAttributes redirectAttributes) {
		try {
			wearRecordService.recordWear(id, wearForm.getDate(), wearForm.getNotes());
			redirectAttributes.addFlashAttribute("successMessage", "Purtarea a fost înregistrată.");
		} catch (IllegalArgumentException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
		}
		return "redirect:/wardrobe/" + id;
	}

	/**
	 * Șterge o purtare înregistrată din greșeală.
	 *
	 * @param id                 identificatorul articolului
	 * @param wearId             identificatorul purtării
	 * @param redirectAttributes atribute pentru mesajul flash de succes
	 * @return redirect la pagina de detaliu a articolului
	 */
	@PostMapping("/{id}/wears/{wearId}/delete")
	public String deleteWear(@PathVariable Long id, @PathVariable Long wearId,
		RedirectAttributes redirectAttributes) {
		wearRecordService.deleteWear(id, wearId);
		redirectAttributes.addFlashAttribute("successMessage", "Purtarea a fost ștearsă.");
		return "redirect:/wardrobe/" + id;
	}

	private void addCategories(Model model) {
		model.addAttribute("categories", clothingItemService.findDistinctCategoriesForCurrentUser());
	}

	private void addCurrentImagePath(Model model, ClothingItemForm form) {
		if (form.getId() != null) {
			model.addAttribute("currentImagePath", clothingItemService.findById(form.getId()).getImagePath());
		}
	}
}
