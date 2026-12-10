package ro.fashionwise.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

/**
 * Teste unitare pentru {@link ImageStorageService}, cu director real temporar (@TempDir).
 */
class ImageStorageServiceTest {

	@TempDir
	Path tempDir;

	private ImageStorageService service;

	@BeforeEach
	void setUp() {
		service = new ImageStorageService(tempDir.toString());
	}

	private MockMultipartFile image(String name, String contentType) {
		return new MockMultipartFile("image", name, contentType, new byte[] { (byte) 0x89, 'P', 'N', 'G' });
	}

	@Test
	void storeSavesFileWithGeneratedUuidName() throws IOException {
		String fileName = service.store(image("rochie.png", "image/png"));

		assertThat(fileName).endsWith(".png").isNotEqualTo("rochie.png");
		assertThat(fileName).doesNotContain("/");
		assertThat(service.getRootDir().resolve(fileName)).exists();
	}

	@Test
	void storeKeepsCorrectExtensionPerFormat() {
		assertThat(service.store(image("a.jpg", "image/jpeg"))).endsWith(".jpg");
		assertThat(service.store(image("b.webp", "image/webp"))).endsWith(".webp");
	}

	@Test
	void storeRejectsNonImageContentType() {
		MockMultipartFile pdf = image("document.pdf", "application/pdf");

		assertThatThrownBy(() -> service.store(pdf))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("imagine");
	}

	@Test
	void storeRejectsEmptyFile() {
		MockMultipartFile empty = new MockMultipartFile("image", "poza.png", "image/png", new byte[0]);

		assertThatThrownBy(() -> service.store(empty))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("gol");
	}

	@Test
	void storeRejectsDisallowedExtension() {
		MockMultipartFile gifNamedFile = image("animatie.gif", "image/png");

		assertThatThrownBy(() -> service.store(gifNamedFile))
			.isInstanceOf(IllegalArgumentException.class)
			.hasMessageContaining("Extensia");
	}

	@Test
	void deleteIfExistsRemovesOnlyFilesInsideRoot() throws IOException {
		String fileName = service.store(image("blugi.png", "image/png"));
		assertThat(service.getRootDir().resolve(fileName)).exists();

		service.deleteIfExists(fileName);
		assertThat(service.getRootDir().resolve(fileName)).doesNotExist();

		Path outside = tempDir.getParent().resolve("fashionwise-outside-test.txt");
		try {
			Files.writeString(outside, "important");

			service.deleteIfExists("../" + outside.getFileName());

			assertThat(outside).exists();
		} finally {
			Files.deleteIfExists(outside);
		}
	}

	@Test
	void deleteIfExistsToleratesMissingAndBlankNames() {
		service.deleteIfExists("inexistent.png");
		service.deleteIfExists(" ");
		service.deleteIfExists(null);

		assertThat(service.getRootDir()).exists();
	}
}
