package ro.fashionwise.controller;

import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ro.fashionwise.dto.ImageAnalysisResult;
import ro.fashionwise.dto.PurchaseAdviceForm;
import ro.fashionwise.dto.PurchaseAdviceRequest;
import ro.fashionwise.service.ImageAnalysisService;
import ro.fashionwise.service.PurchaseAdvisorService;
import ro.fashionwise.service.SimilarityService;

/**
 * Controller web pentru consultantul de achiziții:
 * evaluarea „merită să cumpăr?” (text + context garderobă) și verificarea
 * pozei unui articol dorit prin Gemini Vision, cu detectarea articolelor similare.
 */
@Controller
@RequestMapping("/advisor")
public class AdvisorController {

	private final PurchaseAdvisorService purchaseAdvisorService;
	private final ImageAnalysisService imageAnalysisService;
	private final SimilarityService similarityService;

	/**
	 * Creează controller-ul cu serviciile AI.
	 *
	 * @param purchaseAdvisorService consultantul de achiziții (text)
	 * @param imageAnalysisService   analiza de imagini (Gemini Vision)
	 * @param similarityService      identificarea articolelor similare
	 */
	public AdvisorController(PurchaseAdvisorService purchaseAdvisorService,
		ImageAnalysisService imageAnalysisService, SimilarityService similarityService) {
		this.purchaseAdvisorService = purchaseAdvisorService;
		this.imageAnalysisService = imageAnalysisService;
		this.similarityService = similarityService;
	}

	/**
	 * Afișează formularul de evaluare a unei achiziții, cu precompletare opțională
	 * (de exemplu din rezultatul analizei de imagine).
	 *
	 * @param category categoria precompletată (opțional)
	 * @param color    culoarea precompletată (opțional)
	 * @param style    stilul precompletat (opțional)
	 * @param model    modelul Thymeleaf
	 * @return numele template-ului consultantului
	 */
	@GetMapping
	public String index(@RequestParam(required = false) String category,
		@RequestParam(required = false) String color, @RequestParam(required = false) String style,
		Model model) {
		model.addAttribute("purchaseAdviceForm",
			new PurchaseAdviceForm(null, category, null, color, style, null));
		return "advisor/index";
	}

	/**
	 * Evaluează achiziția vizată prin consultantul AI. În caz de erori de validare,
	 * formularul este reafișat.
	 *
	 * @param form           datele trimise din formular
	 * @param bindingResult  rezultatul validării
	 * @param model          modelul Thymeleaf
	 * @return template-ul consultantului cu recomandarea afișată
	 */
	@PostMapping("/evaluate")
	public String evaluate(@Valid @ModelAttribute("purchaseAdviceForm") PurchaseAdviceForm form,
		BindingResult bindingResult, Model model) {
		if (bindingResult.hasErrors()) {
			return "advisor/index";
		}
		model.addAttribute("advice", purchaseAdvisorService.evaluate(
			new PurchaseAdviceRequest(form.getName(), form.getCategory(), form.getEstimatedPrice(),
				form.getColor(), form.getStyle(), form.getNotes())));
		return "advisor/index";
	}

	/**
	 * Afișează pagina de verificare a unei poze (Gemini Vision + articole similare).
	 *
	 * @param model modelul Thymeleaf
	 * @return numele template-ului de analiză imagine
	 */
	@GetMapping("/image")
	public String imageCheck(Model model) {
		model.addAttribute("aiConfigured", imageAnalysisService.isConfigured());
		return "advisor/image-check";
	}

	/**
	 * Procesează poza încărcată: extrage atributele prin Gemini Vision și identifică
	 * articolele similare din garderobă.
	 *
	 * @param image              fișierul imagine încărcat
	 * @param model              modelul Thymeleaf
	 * @param redirectAttributes atribute pentru mesajele flash
	 * @return template-ul de analiză imagine cu rezultatele sau redirect cu eroare
	 */
	@PostMapping("/image")
	public String analyzeImage(@RequestParam(value = "image", required = false) MultipartFile image,
		Model model, RedirectAttributes redirectAttributes) {
		model.addAttribute("aiConfigured", imageAnalysisService.isConfigured());
		if (image == null || image.isEmpty()) {
			redirectAttributes.addFlashAttribute("errorMessage", "Atașează o poză pentru analiză.");
			return "redirect:/advisor/image";
		}
		try {
			ImageAnalysisResult result =
				imageAnalysisService.analyze(image.getBytes(), image.getContentType());
			model.addAttribute("result", result);
			model.addAttribute("similarItems", similarityService.findSimilarItems(result, SimilarityService.MIN_SCORE));
			return "advisor/image-check";
		} catch (IllegalArgumentException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", ex.getMessage());
			return "redirect:/advisor/image";
		} catch (java.io.IOException ex) {
			redirectAttributes.addFlashAttribute("errorMessage", "Citirea fișierului a eșuat.");
			return "redirect:/advisor/image";
		}
	}
}
