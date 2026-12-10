package ro.fashionwise.exception;

/**
 * Excepție de business aruncată atunci când o resursă (articol vestimentar, purtare, buget)
 * căutată după identificator nu există în baza de date.
 *
 * <p>Este translatată ulterior într-un răspuns HTTP 404 prietenos de handler-ul global de erori.</p>
 */
public class ResourceNotFoundException extends RuntimeException {

	/**
	 * Creează excepția cu un mesaj descriptiv destinat logării și afișării în UI.
	 *
	 * @param message mesajul care descrie resursa negăsită
	 */
	public ResourceNotFoundException(String message) {
		super(message);
	}
}
