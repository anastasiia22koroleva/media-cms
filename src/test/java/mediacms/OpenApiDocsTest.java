package mediacms;

import com.fasterxml.jackson.databind.JsonNode;
import mediacms.support.IntegrationTest;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

class OpenApiDocsTest extends IntegrationTest {

    @Test
    void openApiDescribesAllEndpointsAndBearerAuth() throws Exception {
        JsonNode docs = getJson("/v3/api-docs", null, 200);

        assertThat(docs.get("info").get("title").asText()).isEqualTo("Media CMS API");
        JsonNode paths = docs.get("paths");
        for (String path : new String[]{"/api/auth/register", "/api/auth/login", "/api/articles", "/api/videos/{id}",
                "/api/podcasts", "/api/content/popular", "/api/content/{id}/stats", "/api/admin/users/{id}/role"}) {
            assertThat(paths.has(path)).as(path).isTrue();
        }
        assertThat(docs.at("/components/securitySchemes/bearerAuth/scheme").asText()).isEqualTo("bearer");
        assertThat(docs.at("/components/schemas/ContentResponse/oneOf")).hasSize(3);
        assertThat(docs.at("/components/schemas/ProblemDetail/properties").has("errors")).isTrue();
    }

    @Test
    void responseCodesMatchRealBehaviour() throws Exception {
        JsonNode paths = getJson("/v3/api-docs", null, 200).get("paths");

        assertThat(codes(paths, "/api/articles", "post")).containsExactlyInAnyOrder("201", "400", "401", "403");
        assertThat(codes(paths, "/api/articles/{id}", "put")).containsExactlyInAnyOrder("200", "400", "401", "403", "404");
        assertThat(codes(paths, "/api/videos/{id}", "delete")).containsExactlyInAnyOrder("204", "401", "403", "404");
        assertThat(codes(paths, "/api/podcasts/{id}", "get")).containsExactlyInAnyOrder("200", "404");
        assertThat(codes(paths, "/api/auth/register", "post")).containsExactlyInAnyOrder("201", "400", "409");
        assertThat(codes(paths, "/api/auth/logout", "post")).containsExactlyInAnyOrder("204", "401");
        assertThat(codes(paths, "/api/admin/users/{id}/role", "patch"))
                .containsExactlyInAnyOrder("200", "400", "401", "403", "404", "409");
        assertThat(paths.at("/~1api~1content~1{id}/get/responses/404/content").has("application/problem+json")).isTrue();
    }

    private static List<String> codes(JsonNode paths, String path, String method) {
        List<String> result = new ArrayList<>();
        paths.get(path).get(method).get("responses").fieldNames().forEachRemaining(result::add);
        return result;
    }

    @Test
    void swaggerUiAndHealthArePublic() throws Exception {
        perform(get("/swagger-ui/index.html"), null, null, 200);
        assertThat(perform(get("/v3/api-docs.yaml"), null, null, 200).getResponse().getContentAsString())
                .contains("openapi:");
        assertThat(getJson("/actuator/health", null, 200).get("status").asText()).isEqualTo("UP");
    }
}
