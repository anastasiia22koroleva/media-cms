package mediacms.config;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Коды ошибок, которые может вернуть операция. По ним OpenApiConfig добавляет в документацию ответы
 * со схемой ProblemDetail, чтобы не повторять у каждого метода длинные @ApiResponse.
 */
@Documented
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
public @interface ApiErrors {

    int[] value();
}
