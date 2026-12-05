package mediacms.security;

import com.fasterxml.jackson.databind.JsonNode;
import mediacms.support.IntegrationTest;
import mediacms.user.Role;
import mediacms.user.User;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;

class AccessControlApiTest extends IntegrationTest {

    private static final Map<String, String> ARTICLE = Map.of("title", "Статья", "text", "текст");

    @Test
    void onlyEditorsAndAdminsCreateContent() throws Exception {
        postJson("/api/articles", null, ARTICLE, 401);
        postJson("/api/articles", tokenFor("reader", Role.READER), ARTICLE, 403);
        postJson("/api/articles", tokenFor("editor", Role.EDITOR), ARTICLE, 201);
        postJson("/api/articles", tokenFor("admin", Role.ADMIN), ARTICLE, 201);
    }

    @Test
    void editorChangesOnlyOwnContentAdminChangesAny() throws Exception {
        String author = tokenFor("author", Role.EDITOR);
        String otherEditor = tokenFor("other", Role.EDITOR);
        String admin = tokenFor("admin", Role.ADMIN);
        long id = createArticle(author, "Чужая статья");

        JsonNode denied = putJson("/api/articles/" + id, otherEditor, ARTICLE, 403);
        assertThat(denied.get("detail").asText()).contains("только свой");
        deleteAt("/api/articles/" + id, otherEditor, 403);
        deleteAt("/api/content/" + id, tokenFor("reader", Role.READER), 403);

        putJson("/api/articles/" + id, author, ARTICLE, 200);
        putJson("/api/articles/" + id, admin, Map.of("title", "Поправил админ", "text", "текст"), 200);
        deleteAt("/api/articles/" + id, admin, 204);
    }

    @Test
    void adminManagesRoles() throws Exception {
        String admin = tokenFor("admin", Role.ADMIN);
        User reader = createUser("reader", Role.READER);
        String readerToken = tokens.issue(reader).value();

        getJson("/api/admin/users", readerToken, 403);
        JsonNode list = getJson("/api/admin/users", admin, 200);
        assertThat(list.get("items").findValuesAsText("username")).containsExactly("admin", "reader");

        JsonNode promoted = json(perform(patch("/api/admin/users/" + reader.getId() + "/role"), admin,
                Map.of("role", "EDITOR"), 200));
        assertThat(promoted.get("role").asText()).isEqualTo("EDITOR");

        // в старом токене роль прежняя, новая действует после входа
        postJson("/api/articles", readerToken, ARTICLE, 403);
        String fresh = postJson("/api/auth/login", null, Map.of("username", "reader", "password", PASSWORD), 200)
                .get("accessToken").asText();
        postJson("/api/articles", fresh, ARTICLE, 201);
    }

    @Test
    void roleChangeErrors() throws Exception {
        User admin = createUser("admin", Role.ADMIN);
        String adminToken = tokens.issue(admin).value();

        perform(patch("/api/admin/users/" + admin.getId() + "/role"), adminToken, Map.of("role", "READER"), 409);
        perform(patch("/api/admin/users/999/role"), adminToken, Map.of("role", "EDITOR"), 404);
        perform(patch("/api/admin/users/" + admin.getId() + "/role"), adminToken, Map.of("role", "KING"), 400);
        perform(patch("/api/admin/users/" + admin.getId() + "/role"), adminToken, Map.of(), 400);
    }

    @Test
    void analyticsIsForEditorsAndAdmins() throws Exception {
        getJson("/api/analytics/views/daily", null, 401);
        getJson("/api/analytics/views/daily", tokenFor("reader", Role.READER), 403);
        getJson("/api/analytics/views/daily", tokenFor("editor", Role.EDITOR), 200);
        getJson("/api/analytics/views/daily?days=0", tokenFor("admin", Role.ADMIN), 400);
    }
}
