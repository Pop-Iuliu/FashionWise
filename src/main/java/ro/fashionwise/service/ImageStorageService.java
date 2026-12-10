package ro.fashionwise.service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/**
 * Stocarea locală a imaginilor articolelor vestimentare (pe disc, în directorul
 * configurat prin {@code fashionwise.uploads.dir}).
 *
 * <p>Garantările de securitate oferite:</p>
 * <ul>
 *   <li>acceptă doar formatele imagine suportate de aplicație (JPEG, PNG, WebP),
 *       verificând atât tipul MIME declarat, cât și extensia fișierului;</li>
 *   <li>respinge fișierele goale;</li>
 *   <li>fișierele salvate primesc nume generate cu {@link UUID}, deci numele original
 *       trimis de client nu ajunge niciodată pe disc (elimină atacurile de tip
 *       path traversal prin nume de fișier);</li>
 *   <li>șteterile verifică întotdeauna că calea rezultată rămâne în interiorul
 *       directorului rădăcină.</li>
 * </ul>
 *
 * <p>Decizie YAGNI: nu există redimensionare, stocare cloud sau curățare asincronă —
 * imaginile se salvează ca atare, iar la ștergerea/înlocuirea lor fișierele
 * corespunzătoare se elimină.</p>
 */
@Service
public class ImageStorageService {

	private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("image/jpeg", "image/png", "image/webp");
	private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png", "webp");

	private final Path rootDir;

	/**
	 * Creează serviciul pe baza directorului configurat.
	 *
	 * @param uploadsDir directorul în care se salvează imaginile (relativ sau absolut)
	 */
	public ImageStorageService(@Value("${fashionwise.uploads.dir:uploads}") String uploadsDir) {
		this.rootDir = Path.of(uploadsDir).toAbsolutePath().normalize();
	}

	/**
	 * Returnează calea absolută a directorului rădăcină (folosită la servirea fișierelor).
	 *
	 * @return calea absolută a directorului de imagini
	 */
	public Path getRootDir() {
		return rootDir;
	}

	/**
	 * Salvează o imagine primită prin upload și returnează numele generat al fișierului.
	 *
	 * @param file fișierul primit în formular
	 * @return numele de fișier generat (ex. {@code 8d1c...-e2f9.png}), de salvat în baza de date
	 * @throws IllegalArgumentException dacă fișierul este gol, are tip MIME neacceptat
	 *                                  sau extensie nepermisă
	 * @throws IllegalStateException    dacă scrierea pe disc eșuează
	 */
	public String store(MultipartFile file) {
		if (file == null || file.isEmpty()) {
			throw new IllegalArgumentException("Fișierul imagine este gol.");
		}
		String contentType = file.getContentType();
		if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
			throw new IllegalArgumentException("Formatul nu este o imagine suportată (permise: JPEG, PNG, WebP).");
		}
		String extension = extensionOf(file.getOriginalFilename());
		if (!ALLOWED_EXTENSIONS.contains(extension)) {
			throw new IllegalArgumentException("Extensia fișierului nu este permisă (permise: jpg, jpeg, png, webp).");
		}
		try {
			Files.createDirectories(rootDir);
			String fileName = UUID.randomUUID() + "." + extension;
			Path target = rootDir.resolve(fileName).normalize();
			if (!target.startsWith(rootDir)) {
				throw new IllegalArgumentException("Cale de fișier invalidă.");
			}
			try (var input = file.getInputStream()) {
				Files.copy(input, target);
			}
			return fileName;
		} catch (IOException ex) {
			throw new IllegalStateException("Salvarea imaginii a eșuat.", ex);
		}
	}

	/**
	 * Șterge fișierul cu numele dat, dacă există. Căile care ar ieși din directorul
	 * rădăcină (path traversal) sunt ignorate silențios, nu șterg nimic în afara lui.
	 *
	 * @param fileName numele fișierului salvat anterior (poate fi {@code null} sau gol)
	 */
	public void deleteIfExists(String fileName) {
		if (fileName == null || fileName.isBlank()) {
			return;
		}
		Path target = rootDir.resolve(fileName).normalize();
		if (!target.startsWith(rootDir)) {
			return;
		}
		try {
			Files.deleteIfExists(target);
		} catch (IOException ex) {
			// nu blochează operația de business dacă fișierul nu poate fi șters
		}
	}

	private String extensionOf(String originalName) {
		if (originalName == null) {
			return "";
		}
		int dot = originalName.lastIndexOf('.');
		if (dot < 0 || dot == originalName.length() - 1) {
			return "";
		}
		return originalName.substring(dot + 1).toLowerCase(Locale.ROOT);
	}
}
