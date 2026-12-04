package com.openclassrooms.mddapi.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;
import com.openclassrooms.mddapi.model.User;
import com.openclassrooms.mddapi.repository.CommentRepository;
import com.openclassrooms.mddapi.repository.PostRepository;
import com.openclassrooms.mddapi.repository.UserRepository;
import com.openclassrooms.mddapi.security.JwtService;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

/**
 * Full authentication flow against the H2 (MySQL mode) test database, with real tokens.
 */
@SpringBootTest
@AutoConfigureMockMvc
class AuthIntegrationTest {

	private static final String PASSWORD = "Abcdef1!";

	@Autowired
	private MockMvc mockMvc;

	@Autowired
	private UserRepository userRepository;

	@Autowired
	private PostRepository postRepository;

	@Autowired
	private CommentRepository commentRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private JwtService jwtService;

	@BeforeEach
	void cleanDatabase() {
		// Foreign keys: comments -> posts -> users (the H2 database is shared with the other integration tests)
		commentRepository.deleteAll();
		postRepository.deleteAll();
		userRepository.deleteAll();
	}

	private ResultActions register(String email, String username, String password) throws Exception {
		return mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email": "%s", "username": "%s", "password": "%s"}
						""".formatted(email, username, password)));
	}

	private ResultActions login(String identifier, String password) throws Exception {
		return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"identifier": "%s", "password": "%s"}
						""".formatted(identifier, password)));
	}

	private static String token(ResultActions result) throws Exception {
		return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.token");
	}

	@Test
	void register_thenLoginByEmailAndByUsername() throws Exception {
		String registerToken = token(register("alice@test.fr", "alice", PASSWORD)
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.token").isNotEmpty()));

		User stored = userRepository.findByEmailOrUsername("alice@test.fr", "alice@test.fr").orElseThrow();
		assertThat(stored.getUsername()).isEqualTo("alice");
		assertThat(stored.getPassword()).isNotEqualTo(PASSWORD);
		assertThat(passwordEncoder.matches(PASSWORD, stored.getPassword())).isTrue();
		assertThat(jwtService.extractUserId(registerToken)).isEqualTo(stored.getId());

		String byEmail = token(login("alice@test.fr", PASSWORD).andExpect(status().isOk()));
		String byUsername = token(login("alice", PASSWORD).andExpect(status().isOk()));

		assertThat(jwtService.extractUserId(byEmail)).isEqualTo(stored.getId());
		assertThat(jwtService.extractUserId(byUsername)).isEqualTo(stored.getId());
	}

	@Test
	void login_wrongPasswordOrUnknownIdentifier_returnsSame401() throws Exception {
		register("bob@test.fr", "bob", PASSWORD).andExpect(status().isCreated());

		login("bob", "Wrong1!x")
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.detail").value("Identifiant ou mot de passe incorrect"));
		login("nobody@test.fr", PASSWORD)
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("Identifiant ou mot de passe incorrect"));
	}

	@Test
	void register_duplicateEmailOrUsername_returns409() throws Exception {
		register("carol@test.fr", "carol", PASSWORD).andExpect(status().isCreated());

		register("carol@test.fr", "other", PASSWORD)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.detail").value("Cet e-mail est déjà utilisé"))
				.andExpect(jsonPath("$.instance").value("/api/auth/register"));
		register("other@test.fr", "carol", PASSWORD)
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Ce nom d'utilisateur est déjà utilisé"));

		assertThat(userRepository.count()).isEqualTo(1);
	}

	@Test
	void register_usernameEqualToAnotherUsersEmail_returns400_andOwnerStillLogsInByEmail() throws Exception {
		register("grace@test.fr", "grace", PASSWORD).andExpect(status().isCreated());

		register("henry@test.fr", "grace@test.fr", PASSWORD)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.username").value("Le nom d'utilisateur ne doit contenir ni espace ni @"));
		assertThat(userRepository.count()).isEqualTo(1);

		String token = token(login("grace@test.fr", PASSWORD).andExpect(status().isOk()));
		User grace = userRepository.findByEmailOrUsername("grace", "grace").orElseThrow();
		assertThat(jwtService.extractUserId(token)).isEqualTo(grace.getId());
	}

	@Test
	void register_passwordOver72Bytes_returns400_andLoginWithItReturns401() throws Exception {
		String tooLong = "Ab1!" + "é".repeat(60); // 64 characters, 124 UTF-8 bytes

		register("ivan@test.fr", "ivan", tooLong)
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Le mot de passe est trop long"))
				.andExpect(jsonPath("$.instance").value("/api/auth/register"));
		assertThat(userRepository.count()).isZero();

		login("ivan@test.fr", tooLong).andExpect(status().isUnauthorized());
	}

	@Test
	void register_weakPassword_returns400_andCreatesNothing() throws Exception {
		register("dave@test.fr", "dave", "abcdefgh")
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.password").exists());

		assertThat(userRepository.count()).isZero();
	}

	@Test
	void protectedRoute_withoutToken_returns401() throws Exception {
		mockMvc.perform(get("/api/topics"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.title").value("Unauthorized"))
				.andExpect(jsonPath("$.detail").value("Authentification requise"))
				.andExpect(jsonPath("$.instance").value("/api/topics"));
	}

	@Test
	void protectedRoute_withRegisteredUserToken_returns200() throws Exception {
		String token = token(register("erin@test.fr", "erin", PASSWORD).andExpect(status().isCreated()));

		mockMvc.perform(get("/api/topics").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isArray());
	}

	@Test
	void protectedRoute_withForgedToken_returns401() throws Exception {
		// Valid structure and subject, but signed with another key
		String forged = Jwts.builder().subject("1")
				.signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(
						"YW5vdGhlci10ZXN0LW9ubHktand0LXNlY3JldC1rZXktZm9yLW1kZC1hcGk=")))
				.compact();

		mockMvc.perform(get("/api/topics").header(HttpHeaders.AUTHORIZATION, "Bearer " + forged))
				.andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/topics").header(HttpHeaders.AUTHORIZATION, "Bearer garbage"))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void protectedRoute_withNonBearerHeader_returns401() throws Exception {
		String token = token(register("frank@test.fr", "frank", PASSWORD).andExpect(status().isCreated()));

		mockMvc.perform(get("/api/topics").header(HttpHeaders.AUTHORIZATION, token))
				.andExpect(status().isUnauthorized());
	}

	@Test
	void apiResponses_carryTheSecurityHeaders() throws Exception {
		String token = token(register("gina@test.fr", "gina", PASSWORD).andExpect(status().isCreated()));

		// Spring Security defaults: no MIME sniffing, no framing (clickjacking), no caching of private data.
		mockMvc.perform(get("/api/users/me").header(HttpHeaders.AUTHORIZATION, "Bearer " + token))
				.andExpect(status().isOk())
				.andExpect(header().string("X-Content-Type-Options", "nosniff"))
				.andExpect(header().string("X-Frame-Options", "DENY"))
				.andExpect(header().string(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, max-age=0, must-revalidate"));
	}

	@Test
	void crossOriginRequest_getsNoCorsHeader() throws Exception {
		String token = token(register("hank@test.fr", "hank", PASSWORD).andExpect(status().isCreated()));

		// No CORS configuration: the Angular client goes through the dev-server proxy (same origin),
		// so a browser on another site cannot read the answers of the API.
		mockMvc.perform(get("/api/topics")
				.header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
				.header(HttpHeaders.ORIGIN, "https://evil.example"))
				.andExpect(header().doesNotExist(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN));
	}
}
