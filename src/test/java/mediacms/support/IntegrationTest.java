package mediacms.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import mediacms.security.TokenService;
import mediacms.user.Role;
import mediacms.user.User;
import mediacms.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.core.RedisCallback;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Общий контекст для интеграционных тестов: контейнеры поднимаются один раз на все классы. */
@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@ActiveProfiles("test")
public abstract class IntegrationTest {

    protected static final String PASSWORD = "password-123";

    @Autowired
    protected MockMvc mvc;
    @Autowired
    protected ObjectMapper objectMapper;
    @Autowired
    protected JdbcTemplate jdbc;
    @Autowired
    protected StringRedisTemplate redis;
    @Autowired
    protected UserRepository users;
    @Autowired
    protected PasswordEncoder passwordEncoder;
    @Autowired
    protected TokenService tokens;

    @BeforeEach
    void cleanState() {
        jdbc.execute("truncate table podcast_episode, podcast, video, article, content, users restart identity cascade");
        redis.execute((RedisCallback<Void>) connection -> {
            connection.serverCommands().flushDb();
            return null;
        });
    }

    protected User createUser(String username, Role role) {
        return users.save(new User(username, passwordEncoder.encode(PASSWORD), role));
    }

    protected String tokenFor(String username, Role role) {
        return tokens.issue(createUser(username, role)).value();
    }

    protected MvcResult perform(MockHttpServletRequestBuilder request, String token, Object body, int expectedStatus)
            throws Exception {
        if (token != null) {
            request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
        }
        if (body != null) {
            request.contentType(MediaType.APPLICATION_JSON)
                    .content(body instanceof String s ? s : objectMapper.writeValueAsString(body));
        }
        return mvc.perform(request).andExpect(status().is(expectedStatus)).andReturn();
    }

    protected JsonNode getJson(String url, String token, int expectedStatus) throws Exception {
        return json(perform(get(url), token, null, expectedStatus));
    }

    protected JsonNode postJson(String url, String token, Object body, int expectedStatus) throws Exception {
        return json(perform(post(url), token, body, expectedStatus));
    }

    protected JsonNode putJson(String url, String token, Object body, int expectedStatus) throws Exception {
        return json(perform(put(url), token, body, expectedStatus));
    }

    protected void deleteAt(String url, String token, int expectedStatus) throws Exception {
        perform(delete(url), token, null, expectedStatus);
    }

    protected JsonNode json(MvcResult result) throws Exception {
        String body = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
        return body.isEmpty() ? objectMapper.nullNode() : objectMapper.readTree(body);
    }

    protected long createArticle(String token, String title) throws Exception {
        return postJson("/api/articles", token, Map.of("title", title, "text", "Текст: " + title), 201)
                .get("id").asLong();
    }

    protected long createVideo(String token, String title) throws Exception {
        return postJson("/api/videos", token,
                Map.of("title", title, "url", "https://video.example.com/v.mp4", "durationSeconds", 120), 201)
                .get("id").asLong();
    }

    protected long createPodcast(String token, String title, List<String> episodeTitles) throws Exception {
        List<Map<String, Object>> episodes = episodeTitles.stream()
                .map(t -> Map.<String, Object>of("title", t, "durationSeconds", 600))
                .toList();
        return postJson("/api/podcasts", token,
                Map.of("title", title, "audioUrl", "https://audio.example.com/p.mp3", "episodes", episodes), 201)
                .get("id").asLong();
    }

    protected void view(String url, int times) throws Exception {
        for (int i = 0; i < times; i++) {
            perform(get(url), null, null, 200);
        }
    }
}
