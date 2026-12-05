package mediacms;

import com.fasterxml.jackson.databind.JsonNode;
import mediacms.support.IntegrationTest;
import org.junit.jupiter.api.Test;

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
    }

    @Test
    void swaggerUiAndHealthArePublic() throws Exception {
        perform(get("/swagger-ui/index.html"), null, null, 200);
        assertThat(perform(get("/v3/api-docs.yaml"), null, null, 200).getResponse().getContentAsString())
                .contains("openapi:");
        assertThat(getJson("/actuator/health", null, 200).get("status").asText()).isEqualTo("UP");
    }
}
