package mediacms.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@OpenAPIDefinition(info = @Info(
        title = "Media CMS API",
        version = "1.0",
        description = """
                Бэкенд CMS мультиформатного медиапортала: статьи, видео и подкасты.

                Чтение контента открыто всем. Создавать контент могут EDITOR и ADMIN, менять и удалять \
                EDITOR - только свой, ADMIN - любой. Токен выдаёт POST /api/auth/login, \
                его нужно передать кнопкой Authorize.

                Просмотры, топ популярного и кэш карточек хранятся в Redis."""))
@SecurityScheme(name = OpenApiConfig.BEARER, type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {

    public static final String BEARER = "bearerAuth";
}
