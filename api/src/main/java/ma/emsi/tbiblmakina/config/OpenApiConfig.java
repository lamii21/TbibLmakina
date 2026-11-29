package ma.emsi.tbiblmakina.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    OpenAPI tbibLmakinaOpenApi() {
        return new OpenAPI().info(new Info()
                .title("TbibLmakina API")
                .description("API de la GMAO TbibLmakina")
                .version("0.1.0"));
    }
}
