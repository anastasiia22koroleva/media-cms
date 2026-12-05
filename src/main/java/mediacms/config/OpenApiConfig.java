package mediacms.config;

import io.swagger.v3.oas.annotations.OpenAPIDefinition;
import io.swagger.v3.oas.annotations.enums.SecuritySchemeType;
import io.swagger.v3.oas.annotations.info.Info;
import io.swagger.v3.oas.annotations.security.SecurityScheme;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.IntegerSchema;
import io.swagger.v3.oas.models.media.MapSchema;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.ObjectSchema;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.Map;

@Configuration(proxyBeanMethods = false)
@OpenAPIDefinition(info = @Info(
        title = "Media CMS API",
        version = "1.0",
        description = """
                Бэкенд CMS мультиформатного медиапортала: статьи, видео и подкасты.

                Чтение контента открыто всем. Создавать контент могут EDITOR и ADMIN, менять и удалять \
                EDITOR - только свой, ADMIN - любой. Токен выдаёт POST /api/auth/login, \
                его нужно передать кнопкой Authorize.

                Просмотры, топ популярного и кэш карточек хранятся в Redis. \
                Ошибки возвращаются в формате RFC 9457 (application/problem+json)."""))
@SecurityScheme(name = OpenApiConfig.BEARER, type = SecuritySchemeType.HTTP, scheme = "bearer", bearerFormat = "JWT")
public class OpenApiConfig {

    public static final String BEARER = "bearerAuth";

    private static final String PROBLEM_SCHEMA = "ProblemDetail";
    private static final Map<Integer, String> ERROR_DESCRIPTIONS = Map.of(
            400, "Неверный запрос: в errors - ошибки по полям или параметрам",
            401, "Нет токена или он недействителен",
            403, "Недостаточно прав",
            404, "Не найдено",
            409, "Конфликт с текущим состоянием");

    @Bean
    OpenApiCustomizer problemDetailSchema() {
        return openApi -> {
            if (openApi.getComponents() == null) {
                openApi.setComponents(new Components());
            }
            Schema<?> problem = new ObjectSchema()
                    .description("Ошибка в формате RFC 9457")
                    .addProperty("type", new StringSchema().example("about:blank"))
                    .addProperty("title", new StringSchema().example("Not Found"))
                    .addProperty("status", new IntegerSchema().example(404))
                    .addProperty("detail", new StringSchema().example("Контент 42 не найден"))
                    .addProperty("instance", new StringSchema().example("/api/content/42"))
                    .addProperty("errors", new MapSchema()
                            .additionalProperties(new StringSchema())
                            .description("Только для 400: поле или параметр -> что не так"));
            openApi.getComponents().addSchemas(PROBLEM_SCHEMA, problem);
        };
    }

    @Bean
    OperationCustomizer errorResponses() {
        return (operation, handlerMethod) -> {
            ApiErrors errors = handlerMethod.getMethodAnnotation(ApiErrors.class);
            if (errors != null) {
                for (int status : errors.value()) {
                    Content body = new Content().addMediaType("application/problem+json",
                            new MediaType().schema(new Schema<>().$ref("#/components/schemas/" + PROBLEM_SCHEMA)));
                    operation.getResponses().addApiResponse(Integer.toString(status),
                            new ApiResponse().description(ERROR_DESCRIPTIONS.get(status)).content(body));
                }
            }
            return operation;
        };
    }
}
