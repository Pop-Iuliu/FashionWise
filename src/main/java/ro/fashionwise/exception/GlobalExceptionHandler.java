package ro.fashionwise.exception;

import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

/**
 * Tratarea globală a erorilor: transformă excepțiile de business și cele de upload
 * în pagini prietenoase, în locul stack-trace-urilor brute.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

	/**
	 * Resursa căutată (articol, purtare) nu există → pagina 404 prietenoasă.
	 *
	 * @param ex    excepția prinsă
	 * @param model modelul Thymeleaf
	 * @return numele template-ului de eroare 404
	 */
	@ExceptionHandler(ResourceNotFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public String handleNotFound(ResourceNotFoundException ex, Model model) {
		model.addAttribute("message", ex.getMessage());
		return "error/404";
	}

	/**
	 * URL inexistent (resursă statică sau rută greșită) → pagina 404.
	 *
	 * @param model modelul Thymeleaf
	 * @return numele template-ului de eroare 404
	 */
	@ExceptionHandler(NoResourceFoundException.class)
	@ResponseStatus(HttpStatus.NOT_FOUND)
	public String handleNoResource(Model model) {
		model.addAttribute("message", "Pagina căutată nu există.");
		return "error/404";
	}

	/**
	 * Fișierul încărcat depășește limita configurată → mesaj prietenos.
	 *
	 * @param model modelul Thymeleaf
	 * @return numele template-ului de eroare cu dimensiune depășită
	 */
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	@ResponseStatus(HttpStatus.PAYLOAD_TOO_LARGE)
	public String handleTooLarge(Model model) {
		model.addAttribute("message",
			"Fișierul atașat este prea mare. Limita maximă este 10 MB per imagine.");
		return "error/404";
	}

	/**
	 * Orice eroare neașteptată → pagina 500 prietenoasă.
	 *
	 * @param ex    excepția prinsă
	 * @param model modelul Thymeleaf
	 * @return numele template-ului de eroare 500
	 */
	@ExceptionHandler(Exception.class)
	@ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
	public String handleGeneric(Exception ex, Model model) {
		model.addAttribute("message", "A apărut o eroare neașteptată. Încearcă din nou.");
		return "error/500";
	}
}
