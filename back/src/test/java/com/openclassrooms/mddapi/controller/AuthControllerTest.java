package com.openclassrooms.mddapi.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.openclassrooms.mddapi.config.SecurityConfiguration;
import com.openclassrooms.mddapi.dto.request.LoginRequest;
import com.openclassrooms.mddapi.dto.request.RegisterRequest;
import com.openclassrooms.mddapi.dto.response.AuthResponse;
import com.openclassrooms.mddapi.exception.BadRequestException;
import com.openclassrooms.mddapi.exception.ConflictException;
import com.openclassrooms.mddapi.exception.GlobalExceptionHandler;
import com.openclassrooms.mddapi.exception.InvalidCredentialsException;
import com.openclassrooms.mddapi.security.JwtService;
import com.openclassrooms.mddapi.service.IAuthService;

/**
 * Auth routes are public: no {@code @WithMockUser}, the requests are anonymous on purpose.
 */
@WebMvcTest(AuthController.class)
@Import({ SecurityConfiguration.class, GlobalExceptionHandler.class, JwtService.class })
class AuthControllerTest {

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private IAuthService authService;

	private static String registerBody(String email, String username, String password) {
		return """
				{"email": "%s", "username": "%s", "password": "%s"}
				""".formatted(email, username, password);
	}

	// ---------- register ----------

	@Test
	void register_valid_returns201WithToken() throws Exception {
		when(authService.register(new RegisterRequest("alice@test.fr", "alice", "Abcdef1!")))
				.thenReturn(new AuthResponse("jwt-token"));

		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(registerBody("alice@test.fr", "alice", "Abcdef1!")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.token").value("jwt-token"))
				.andExpect(jsonPath("$.password").doesNotExist())
				.andExpect(jsonPath("$.email").doesNotExist());
	}

	/** One case per password rule: too short, no digit, no lowercase, no uppercase, no special character. */
	@ParameterizedTest
	@ValueSource(strings = { "Abcde1!", "Abcdefg!", "ABCDEF1!", "abcdef1!", "Abcdefg1" })
	void register_weakPassword_returns400WithPasswordError(String password) throws Exception {
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(registerBody("alice@test.fr", "alice", password)))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.title").value("Bad Request"))
				.andExpect(jsonPath("$.detail").value("Données invalides"))
				.andExpect(jsonPath("$.instance").value("/api/auth/register"))
				.andExpect(jsonPath("$.errors.password").value(containsString("au moins 8 caractères")))
				.andExpect(jsonPath("$.errors.email").doesNotExist())
				.andExpect(jsonPath("$.errors.username").doesNotExist());

		verify(authService, never()).register(any());
	}

	@Test
	void register_invalidEmail_returns400WithEmailError() throws Exception {
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(registerBody("not-an-email", "alice", "Abcdef1!")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.errors.email").value("L'e-mail n'est pas valide"))
				.andExpect(jsonPath("$.errors.password").doesNotExist());

		verify(authService, never()).register(any());
	}

	@Test
	void register_blankFields_returns400WithAllErrors() throws Exception {
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email": "", "username": " ", "password": ""}
						"""))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.email").exists())
				.andExpect(jsonPath("$.errors.username").exists())
				.andExpect(jsonPath("$.errors.password").exists());
	}

	@ParameterizedTest
	@ValueSource(ints = { 2, 51 })
	void register_usernameLengthOutOfBounds_returns400(int length) throws Exception {
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(registerBody("alice@test.fr", "a".repeat(length), "Abcdef1!")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.username").value("Le nom d'utilisateur doit contenir entre 3 et 50 caractères"));

		verify(authService, never()).register(any());
	}

	@ParameterizedTest
	@ValueSource(strings = { "a@x.fr", " ab ", "al ice" })
	void register_usernameWithAtOrSpace_returns400(String username) throws Exception {
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(registerBody("alice@test.fr", username, "Abcdef1!")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.username").value("Le nom d'utilisateur ne doit contenir ni espace ni @"));

		verify(authService, never()).register(any());
	}

	@Test
	void register_passwordOf65Chars_returns400() throws Exception {
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(registerBody("alice@test.fr", "alice", "Ab1!" + "a".repeat(61))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.password").value("Le mot de passe ne doit pas dépasser 64 caractères"));

		verify(authService, never()).register(any());
	}

	@Test
	void register_passwordOf64Chars_returns201() throws Exception {
		when(authService.register(any())).thenReturn(new AuthResponse("jwt-token"));

		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(registerBody("alice@test.fr", "alice", "Ab1!" + "a".repeat(60))))
				.andExpect(status().isCreated());
	}

	@Test
	void register_badRequestException_returns400ProblemDetail() throws Exception {
		when(authService.register(any())).thenThrow(new BadRequestException("Le mot de passe est trop long"));

		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(registerBody("alice@test.fr", "alice", "Ab1!" + "é".repeat(60))))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.title").value("Bad Request"))
				.andExpect(jsonPath("$.detail").value("Le mot de passe est trop long"))
				.andExpect(jsonPath("$.instance").value("/api/auth/register"));
	}

	@ParameterizedTest
	@ValueSource(ints = { 3, 50 })
	void register_usernameLengthAtBounds_returns201(int length) throws Exception {
		when(authService.register(any())).thenReturn(new AuthResponse("jwt-token"));

		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(registerBody("alice@test.fr", "a".repeat(length), "Abcdef1!")))
				.andExpect(status().isCreated());
	}

	@Test
	void register_malformedJson_returns400ProblemDetail() throws Exception {
		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON).content("{not json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("Le corps de la requête est invalide"))
				.andExpect(jsonPath("$.instance").value("/api/auth/register"));
	}

	@Test
	void register_conflict_returns409ProblemDetail() throws Exception {
		when(authService.register(any())).thenThrow(new ConflictException("Cet e-mail est déjà utilisé"));

		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(registerBody("alice@test.fr", "alice", "Abcdef1!")))
				.andExpect(status().isConflict())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.title").value("Conflict"))
				.andExpect(jsonPath("$.detail").value("Cet e-mail est déjà utilisé"))
				.andExpect(jsonPath("$.instance").value("/api/auth/register"));
	}

	@Test
	void register_dataIntegrityViolation_returns409ProblemDetail() throws Exception {
		when(authService.register(any())).thenThrow(new DataIntegrityViolationException("duplicate key users.email"));

		mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content(registerBody("alice@test.fr", "alice", "Abcdef1!")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.detail").value("Cette valeur est déjà utilisée"));
	}

	// ---------- login ----------

	@Test
	void login_valid_returns200WithToken() throws Exception {
		when(authService.login(new LoginRequest("alice", "Abcdef1!"))).thenReturn(new AuthResponse("jwt-token"));

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"identifier": "alice", "password": "Abcdef1!"}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.token").value("jwt-token"));
	}

	@Test
	void login_badCredentials_returns401ProblemDetail() throws Exception {
		when(authService.login(any())).thenThrow(new InvalidCredentialsException());

		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"identifier": "alice", "password": "Wrong1!x"}
						"""))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.title").value("Unauthorized"))
				.andExpect(jsonPath("$.detail").value("Identifiant ou mot de passe incorrect"))
				.andExpect(jsonPath("$.instance").value("/api/auth/login"))
				.andExpect(jsonPath("$.token").doesNotExist());
	}

	@Test
	void login_missingFields_returns400() throws Exception {
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.identifier").value("L'e-mail ou le nom d'utilisateur est obligatoire"))
				.andExpect(jsonPath("$.errors.password").value("Le mot de passe est obligatoire"));

		verify(authService, never()).login(any());
	}

	// ---------- security ----------

	@Test
	void protectedRoute_withoutToken_returns401ProblemDetail() throws Exception {
		mockMvc.perform(get("/api/users/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.title").value("Unauthorized"))
				.andExpect(jsonPath("$.detail").value("Authentification requise"))
				.andExpect(jsonPath("$.instance").value("/api/users/me"));
	}
}
