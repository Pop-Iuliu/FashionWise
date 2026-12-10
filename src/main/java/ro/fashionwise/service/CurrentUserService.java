package ro.fashionwise.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ro.fashionwise.model.User;
import ro.fashionwise.repository.UserRepository;

/**
 * Rezolvă utilizatorul „curent” pentru operațiile din aplicație.
 *
 * <p>Pentru nivelul de demo, aplicația folosește un utilizator implicit unic
 * (creat automat la prima utilizare). Metoda este punctul extins de extensie:
 * atunci când se va adăuga autentificare reală, doar această clasă va trebui
 * modificată pentru a returna utilizatorul autentificat din sesiune.</p>
 */
@Service
public class CurrentUserService {

	/**
	 * Email-ul folosit ca identificator stabil pentru utilizatorul implicit.
	 */
	public static final String DEFAULT_USER_EMAIL = "elena@fashionwise.ro";

	private final UserRepository userRepository;

	/**
	 * Creează serviciul cu repository-ul de utilizatori.
	 *
	 * @param userRepository repository-ul JPA pentru {@link User}
	 */
	public CurrentUserService(UserRepository userRepository) {
		this.userRepository = userRepository;
	}

	/**
	 * Returnează utilizatorul implicit, creându-l la prima apelare dacă nu există.
	 *
	 * <p>Crearea este {@code @Transactional} pentru ca atât citirea, cât și eventuala
	 * inserare să se petreacă în aceeași tranzacție.</p>
	 *
	 * @return utilizatorul implicit garantat persistent
	 */
	@Transactional
	public User getCurrentUser() {
		return userRepository.findByEmail(DEFAULT_USER_EMAIL)
			.orElseGet(() -> userRepository.save(new User("Elena Pop", DEFAULT_USER_EMAIL)));
	}
}
