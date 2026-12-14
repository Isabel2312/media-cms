package ru.mipt.mediacms;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import ru.mipt.mediacms.comment.Comment;
import ru.mipt.mediacms.comment.CommentService;
import ru.mipt.mediacms.content.ContentDeletedEvent;
import ru.mipt.mediacms.content.ContentType;
import ru.mipt.mediacms.security.Role;
import ru.mipt.mediacms.session.UserSession;
import ru.mipt.mediacms.session.UserSessionRepository;
import ru.mipt.mediacms.user.AppUser;
import ru.mipt.mediacms.user.UserRepository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.notNullValue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {

    private static final AtomicInteger COUNTER = new AtomicInteger();

    private static final String ARTICLE = """
            {"title":"Java 21","text":"Records and pattern matching","author":"Ivan Petrov","publishedAt":"2025-12-01"}
            """;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @MockitoBean
    private CommentService commentService;

    @MockitoBean
    private UserSessionRepository sessionRepository;

    private final Map<String, UserSession> sessions = new ConcurrentHashMap<>();

    @BeforeEach
    void inMemorySessionStore() {
        when(sessionRepository.save(any(UserSession.class))).thenAnswer(inv -> {
            UserSession session = inv.getArgument(0);
            sessions.put(session.getId(), session);
            return session;
        });
        when(sessionRepository.saveAll(anyIterable())).thenAnswer(inv -> {
            List<UserSession> saved = new ArrayList<>();
            inv.<Iterable<UserSession>>getArgument(0).forEach(saved::add);
            saved.forEach(session -> sessions.put(session.getId(), session));
            return saved;
        });
        when(sessionRepository.findById(anyString()))
                .thenAnswer(inv -> Optional.ofNullable(sessions.get(inv.<String>getArgument(0))));
        when(sessionRepository.findByUsernameAndRevokedAtIsNullAndExpiresAtAfterOrderByCreatedAtDesc(anyString(), any()))
                .thenAnswer(inv -> sessions.values().stream()
                        .filter(session -> session.getUsername().equals(inv.getArgument(0)))
                        .filter(session -> session.isActive(inv.getArgument(1)))
                        .toList());
    }

    @Test
    void registerLoginAndMe() throws Exception {
        String username = uniqueName("reader");

        perform(post("/api/auth/register"), null, credentials(username, "password123"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.role").value("USER"));

        String token = login(username, "password123");

        perform(get("/api/auth/me"), token, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value(username))
                .andExpect(jsonPath("$.roles", contains("ROLE_USER")));
    }

    @Test
    void registerRejectsDuplicateAndInvalidInput() throws Exception {
        String username = uniqueName("dup");
        perform(post("/api/auth/register"), null, credentials(username, "password123"))
                .andExpect(status().isCreated());

        perform(post("/api/auth/register"), null, credentials(username, "password123"))
                .andExpect(status().isConflict());

        perform(post("/api/auth/register"), null, credentials("x", "short"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.username", notNullValue()))
                .andExpect(jsonPath("$.errors.password", notNullValue()));
    }

    @Test
    void loginWithWrongPasswordReturns401() throws Exception {
        String username = createUser(Role.USER);
        perform(post("/api/auth/login"), null, credentials(username, "wrong-password"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void invalidTokenIsRejected() throws Exception {
        perform(get("/api/auth/me"), "not-a-jwt", null)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void sessionsAreStoredAndCanBeRevoked() throws Exception {
        String username = createUser(Role.USER);
        String first = login(username, "password123");
        String secondResponse = loginResponse(username, "password123");
        String second = JsonPath.read(secondResponse, "$.accessToken");
        String secondId = JsonPath.read(secondResponse, "$.sessionId");

        perform(get("/api/auth/sessions"), first, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[?(@.current == true)]", hasSize(1)));

        perform(delete("/api/auth/sessions/" + secondId), first, null).andExpect(status().isNoContent());
        perform(get("/api/auth/me"), second, null).andExpect(status().isUnauthorized());
        perform(delete("/api/auth/sessions/unknown"), first, null).andExpect(status().isNotFound());

        perform(post("/api/auth/logout"), first, null).andExpect(status().isNoContent());
        perform(get("/api/auth/me"), first, null).andExpect(status().isUnauthorized());
    }

    @Test
    void roleChangeAndAdminRevocationEndSessions() throws Exception {
        String admin = login("admin", "admin12345");
        String username = createUser(Role.USER);
        long userId = userRepository.findByUsername(username).orElseThrow().getId();

        String oldToken = login(username, "password123");
        perform(patch("/api/admin/users/" + userId + "/role"), admin, "{\"role\":\"AUTHOR\"}")
                .andExpect(status().isOk());
        perform(get("/api/auth/me"), oldToken, null).andExpect(status().isUnauthorized());

        String newToken = login(username, "password123");
        perform(get("/api/auth/me"), newToken, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles", contains("ROLE_AUTHOR")));

        perform(delete("/api/admin/users/" + userId + "/sessions"), admin, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.revoked").value(1));
        perform(get("/api/auth/me"), newToken, null).andExpect(status().isUnauthorized());
        perform(delete("/api/admin/users/999999/sessions"), admin, null).andExpect(status().isNotFound());
    }

    @Test
    void anonymousCanReadButNotWrite() throws Exception {
        perform(get("/api/articles"), null, null).andExpect(status().isOk());
        perform(get("/api/videos"), null, null).andExpect(status().isOk());
        perform(get("/api/podcasts"), null, null).andExpect(status().isOk());

        perform(post("/api/articles"), null, ARTICLE).andExpect(status().isUnauthorized());
    }

    @Test
    void userWithoutAuthorRoleCannotCreateContent() throws Exception {
        String token = tokenFor(Role.USER);
        perform(post("/api/articles"), token, ARTICLE).andExpect(status().isForbidden());
    }

    @Test
    void articleCrud() throws Exception {
        String token = tokenFor(Role.AUTHOR);

        String body = perform(post("/api/articles"), token, ARTICLE)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.title").value("Java 21"))
                .andExpect(jsonPath("$.author").value("Ivan Petrov"))
                .andExpect(jsonPath("$.publishedAt").value("2025-12-01"))
                .andReturn().getResponse().getContentAsString();
        long id = idOf(body);

        perform(get("/api/articles/" + id), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.text").value("Records and pattern matching"));

        perform(get("/api/articles?size=100"), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].id", hasItem((int) id)))
                .andExpect(jsonPath("$.page.totalElements", notNullValue()));

        perform(put("/api/articles/" + id), token, """
                {"title":"Java 21 LTS","text":"Updated","author":"Ivan Petrov","publishedAt":"2025-12-02"}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java 21 LTS"))
                .andExpect(jsonPath("$.publishedAt").value("2025-12-02"));

        perform(delete("/api/articles/" + id), token, null).andExpect(status().isNoContent());
        perform(get("/api/articles/" + id), null, null).andExpect(status().isNotFound());

        verify(commentService, timeout(1000)).onContentDeleted(eq(new ContentDeletedEvent(ContentType.ARTICLE, id)));
    }

    @Test
    void videoCrudAndValidation() throws Exception {
        String token = tokenFor(Role.AUTHOR);

        perform(post("/api/videos"), token, """
                {"title":"Spring Boot intro","url":"not a url","durationSeconds":0}
                """)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.url", notNullValue()))
                .andExpect(jsonPath("$.errors.durationSeconds", notNullValue()));

        String body = perform(post("/api/videos"), token, """
                {"title":"Spring Boot intro","url":"https://video.example.com/1","durationSeconds":600}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.durationSeconds").value(600))
                .andReturn().getResponse().getContentAsString();
        long id = idOf(body);

        perform(put("/api/videos/" + id), token, """
                {"title":"Spring Boot intro, part 1","url":"https://video.example.com/1","durationSeconds":720}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.durationSeconds").value(720));

        perform(get("/api/videos/" + id), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").value("https://video.example.com/1"));

        perform(delete("/api/videos/" + id), token, null).andExpect(status().isNoContent());
    }

    @Test
    void podcastWithEpisodes() throws Exception {
        String token = tokenFor(Role.AUTHOR);

        String body = perform(post("/api/podcasts"), token, """
                {"title":"Backend talks","audioUrl":"https://cdn.example.com/podcast.mp3",
                 "episodes":[{"number":2,"title":"Docker","durationSeconds":1800},
                             {"number":1,"title":"Spring","durationSeconds":2400}]}
                """)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.episodes[0].number").value(1))
                .andExpect(jsonPath("$.episodes[1].title").value("Docker"))
                .andReturn().getResponse().getContentAsString();
        long id = idOf(body);

        perform(put("/api/podcasts/" + id), token, """
                {"title":"Backend talks","audioUrl":"https://cdn.example.com/podcast.mp3",
                 "episodes":[{"number":1,"title":"Spring"},{"number":1,"title":"Again"}]}
                """)
                .andExpect(status().isBadRequest());

        perform(put("/api/podcasts/" + id), token, """
                {"title":"Backend talks S2","audioUrl":"https://cdn.example.com/podcast.mp3",
                 "episodes":[{"number":3,"title":"Kafka"}]}
                """)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.episodes.length()").value(1))
                .andExpect(jsonPath("$.episodes[0].title").value("Kafka"));

        perform(get("/api/podcasts/" + id), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Backend talks S2"));

        perform(delete("/api/podcasts/" + id), token, null).andExpect(status().isNoContent());
    }

    @Test
    void onlyOwnerOrAdminCanModifyContent() throws Exception {
        String owner = tokenFor(Role.AUTHOR);
        String stranger = tokenFor(Role.AUTHOR);
        String admin = login("admin", "admin12345");

        long id = idOf(perform(post("/api/articles"), owner, ARTICLE)
                .andReturn().getResponse().getContentAsString());

        perform(put("/api/articles/" + id), stranger, ARTICLE).andExpect(status().isForbidden());
        perform(delete("/api/articles/" + id), stranger, null).andExpect(status().isForbidden());

        perform(put("/api/articles/" + id), admin, ARTICLE).andExpect(status().isOk());
        perform(delete("/api/articles/" + id), admin, null).andExpect(status().isNoContent());
    }

    @Test
    void adminManagesRoles() throws Exception {
        String admin = login("admin", "admin12345");
        String username = uniqueName("writer");
        long userId = idOf(perform(post("/api/auth/register"), null, credentials(username, "password123"))
                .andReturn().getResponse().getContentAsString());

        perform(patch("/api/admin/users/" + userId + "/role"), login(username, "password123"), "{\"role\":\"ADMIN\"}")
                .andExpect(status().isForbidden());

        perform(get("/api/admin/users?size=200"), admin, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[*].username", hasItem(username)));

        perform(patch("/api/admin/users/" + userId + "/role"), admin, "{\"role\":\"AUTHOR\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("AUTHOR"));

        perform(patch("/api/admin/users/999999/role"), admin, "{\"role\":\"AUTHOR\"}")
                .andExpect(status().isNotFound());

        perform(post("/api/articles"), login(username, "password123"), ARTICLE)
                .andExpect(status().isCreated());
    }

    @Test
    void malformedJsonReturns400() throws Exception {
        perform(post("/api/articles"), tokenFor(Role.AUTHOR), "{ broken")
                .andExpect(status().isBadRequest());
    }

    @Test
    void commentsEndpoints() throws Exception {
        Comment comment = new Comment(ContentType.ARTICLE, 1L, "reader", "Great", Instant.now(), Map.of("lang", "ru"));
        comment.setId("c1");
        when(commentService.findByContent(eq(ContentType.ARTICLE), eq(1L), any()))
                .thenReturn(new PageImpl<>(List.of(comment)));
        when(commentService.findThreadsWithAuthor(eq("reader"), any()))
                .thenReturn(new PageImpl<>(List.of(comment)));
        when(commentService.create(any(), any())).thenReturn(comment);
        when(commentService.reply(eq("c1"), any(), any())).thenReturn(comment);

        perform(get("/api/comments?contentType=ARTICLE&contentId=1"), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].text").value("Great"))
                .andExpect(jsonPath("$.content[0].metadata.lang").value("ru"));

        perform(get("/api/comments/search?author=reader"), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value("c1"));

        String body = """
                {"contentType":"ARTICLE","contentId":1,"text":"Great"}
                """;
        perform(post("/api/comments"), null, body).andExpect(status().isUnauthorized());

        String token = tokenFor(Role.USER);
        perform(post("/api/comments"), token, body).andExpect(status().isCreated());
        perform(post("/api/comments"), token, "{\"contentType\":\"ARTICLE\",\"text\":\"\"}")
                .andExpect(status().isBadRequest());
        perform(post("/api/comments/c1/replies"), token, "{\"text\":\"Thanks\"}")
                .andExpect(status().isCreated());
        perform(delete("/api/comments/c1"), token, null).andExpect(status().isNoContent());
    }

    @Test
    void openApiDocumentationIsAvailable() throws Exception {
        perform(get("/v3/api-docs"), null, null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Media CMS API"))
                .andExpect(jsonPath("$.paths['/api/articles']", notNullValue()));
        perform(get("/actuator/health"), null, null)
                .andExpect(status().isOk())
                .andExpect(content -> containsString("UP").matches(content.getResponse().getContentAsString()));
    }

    private ResultActions perform(MockHttpServletRequestBuilder request, String token, String json) throws Exception {
        if (token != null) {
            request.header("Authorization", "Bearer " + token);
        }
        if (json != null) {
            request.contentType(MediaType.APPLICATION_JSON).content(json);
        }
        return mvc.perform(request);
    }

    private String tokenFor(Role role) throws Exception {
        return login(createUser(role), "password123");
    }

    private String createUser(Role role) {
        String username = uniqueName(role.name().toLowerCase());
        userRepository.save(new AppUser(username, passwordEncoder.encode("password123"), role));
        return username;
    }

    private String login(String username, String password) throws Exception {
        return JsonPath.read(loginResponse(username, password), "$.accessToken");
    }

    private String loginResponse(String username, String password) throws Exception {
        return perform(post("/api/auth/login"), null, credentials(username, password))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tokenType").value("Bearer"))
                .andExpect(jsonPath("$.sessionId", notNullValue()))
                .andReturn().getResponse().getContentAsString();
    }

    private static String credentials(String username, String password) {
        return "{\"username\":\"" + username + "\",\"password\":\"" + password + "\"}";
    }

    private static String uniqueName(String prefix) {
        return prefix + COUNTER.incrementAndGet();
    }

    private static long idOf(String json) {
        return ((Number) JsonPath.read(json, "$.id")).longValue();
    }
}
