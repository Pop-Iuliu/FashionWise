package ro.fashionwise.config;

import java.nio.file.Path;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Configurare web: expune imaginile salvate local de {@code ImageStorageService}
 * la adresa {@code /uploads/**}, fără a fi nevoie de un controller dedicat.
 */
@Configuration
public class WebConfig implements WebMvcConfigurer {

	private final String uploadsDir;

	/**
	 * Creează configurarea pe baza aceluiași director folosit la salvare.
	 *
	 * @param uploadsDir valoarea proprietății {@code fashionwise.uploads.dir}
	 */
	public WebConfig(@Value("${fashionwise.uploads.dir:uploads}") String uploadsDir) {
		this.uploadsDir = uploadsDir;
	}

	/**
	 * Mapază resursele {@code /uploads/**} la directorul local de imagini.
	 *
	 * @param registry registry-ul de handlere de resurse
	 */
	@Override
	public void addResourceHandlers(ResourceHandlerRegistry registry) {
		String location = Path.of(uploadsDir).toAbsolutePath().normalize().toUri().toString();
		registry.addResourceHandler("/uploads/**").addResourceLocations(location);
	}
}
