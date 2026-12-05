package capstone.capstoneproject.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "recipe-data.import")
public record RecipeDataImportProperties(boolean enabled, String path, String charset) {
}
