package mediacms.auth;

import com.fasterxml.jackson.databind.JsonNode;
import mediacms.support.IntegrationTest;
import mediacms.user.Role;
import mediacms.user.User;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;

class AuthApiTest extends IntegrationTest {

    @Test
    void registrationCreatesReaderWithHashedPassword() throws Exception {
        JsonNode user = postJson("/api/auth/register", null,
                Map.of("username", "anna", "password", "secret-pass-1"), 201);

        assertThat(user.get("username").asText()).isEqualTo("anna");
        assertThat(user.get("role").asText()).isEqualTo("READER");
        User saved = users.findByUsername("anna").orElseThrow();
        assertThat(saved.getPasswordHash()).isNotEqualTo("secret-pass-1").startsWith("$2");
    }

    @Test
    void duplicateUsernameIsConflict() throws Exception {
        createUser("anna", Role.READER);

        JsonNode problem = postJson("/api/auth/register", null,
                Map.of("username", "anna", "password", "secret-pass-1"), 409);

        assertThat(problem.get("detail").asText()).contains("anna");
    }

    @Test
    void registrationValidatesFields() throws Exception {
        JsonNode problem = postJson("/api/auth/register", null,
                Map.of("username", "a b", "password", "short"), 400);

        assertThat(fieldNames(problem.get("errors"))).containsExactlyInAnyOrder("username", "password");
    }

    @Test
    void passwordLongerThanBcryptLimitIsRejected() throws Exception {
        String cyrillic = "пароль".repeat(7); // 42 буквы = 84 байта

        JsonNode problem = postJson("/api/auth/register", null,
                Map.of("username", "anna", "password", cyrillic), 400);

        assertThat(problem.get("errors").has("passwordWithinLimit")).isTrue();
    }

    @Test
    void loginReturnsBearerTokenForMe() throws Exception {
        createUser("anna", Role.EDITOR);

        JsonNode token = postJson("/api/auth/login", null, Map.of("username", "anna", "password", PASSWORD), 200);

        assertThat(token.get("tokenType").asText()).isEqualTo("Bearer");
        assertThat(token.get("role").asText()).isEqualTo("EDITOR");
        assertThat(token.get("expiresIn").asLong()).isBetween(3500L, 3600L);
        JsonNode me = getJson("/api/auth/me", token.get("accessToken").asText(), 200);
        assertThat(me.get("username").asText()).isEqualTo("anna");
    }

    @Test
    void wrongPasswordAndUnknownUserGetSameAnswer() throws Exception {
        createUser("anna", Role.READER);

        JsonNode wrongPassword = postJson("/api/auth/login", null,
                Map.of("username", "anna", "password", "wrong-password"), 401);
        JsonNode unknownUser = postJson("/api/auth/login", null,
                Map.of("username", "nobody", "password", PASSWORD), 401);
        JsonNode tooLong = postJson("/api/auth/login", null,
                Map.of("username", "anna", "password", "я".repeat(40)), 401);

        assertThat(wrongPassword.get("detail")).isEqualTo(unknownUser.get("detail")).isEqualTo(tooLong.get("detail"));
    }

    @Test
    void meNeedsValidToken() throws Exception {
        JsonNode missing = getJson("/api/auth/me", null, 401);
        JsonNode garbage = getJson("/api/auth/me", "not-a-jwt", 401);

        assertThat(missing.get("detail").asText()).contains("Authorization: Bearer");
        assertThat(garbage.get("detail").asText()).contains("Войдите заново");
    }

    @Test
    void logoutRevokesTokenInRedis() throws Exception {
        String token = tokenFor("anna", Role.READER);
        getJson("/api/auth/me", token, 200);

        postJson("/api/auth/logout", token, null, 204);

        getJson("/api/auth/me", token, 401);
        assertThat(redis.keys("auth:revoked:*")).hasSize(1);
        Long ttl = redis.getExpire(redis.keys("auth:revoked:*").iterator().next());
        assertThat(ttl).isPositive().isLessThanOrEqualTo(3600);
    }

    private static Set<String> fieldNames(JsonNode node) {
        Set<String> names = new HashSet<>();
        node.fieldNames().forEachRemaining(names::add);
        return names;
    }
}
