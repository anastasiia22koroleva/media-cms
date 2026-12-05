package mediacms.common;

import org.junit.jupiter.api.Test;
import org.springframework.http.ProblemDetail;

import static org.assertj.core.api.Assertions.assertThat;

class ApiExceptionHandlerTest {

    @Test
    void unexpectedErrorHidesDetails() {
        ProblemDetail problem = new ApiExceptionHandler()
                .unexpected(new IllegalStateException("connection string with password"));

        assertThat(problem.getStatus()).isEqualTo(500);
        assertThat(problem.getDetail()).isEqualTo("Внутренняя ошибка сервера");
    }
}
