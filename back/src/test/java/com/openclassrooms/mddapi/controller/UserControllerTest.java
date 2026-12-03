package com.openclassrooms.mddapi.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.doThrow;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import com.openclassrooms.mddapi.config.SecurityConfiguration;
import com.openclassrooms.mddapi.exception.GlobalExceptionHandler;
import com.openclassrooms.mddapi.exception.ResourceNotFoundException;
import com.openclassrooms.mddapi.exception.UnknownUserException;
import com.openclassrooms.mddapi.security.JwtService;
import com.openclassrooms.mddapi.dto.request.UpdateProfileRequest;
import com.openclassrooms.mddapi.dto.response.TopicDto;
import com.openclassrooms.mddapi.dto.response.UserProfileDto;
import com.openclassrooms.mddapi.exception.BadRequestException;
import com.openclassrooms.mddapi.exception.ConflictException;
import com.openclassrooms.mddapi.service.IUserService;

@WebMvcTest(UserController.class)
@Import({ SecurityConfiguration.class, GlobalExceptionHandler.class, JwtService.class })
class UserControllerTest {

	private static final Long USER_ID = 1L;

	/** The JWT filter puts the user id (a Long) as principal; @WithMockUser would put a User object. */
	private static RequestPostProcessor asUser() {
		return authentication(new UsernamePasswordAuthenticationToken(USER_ID, null,
				List.of(new SimpleGrantedAuthority("ROLE_USER"))));
	}

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private IUserService userService;

	private static UserProfileDto profile(String email, String username) {
		return new UserProfileDto(USER_ID, email, username, List.of(new TopicDto(1L, "Java", "Le langage Java", true)));
	}

	private static String body(String email, String username, String password) {
		return """
				{"email": "%s", "username": "%s", "password": %s}
				""".formatted(email, username, password == null ? "null" : '"' + password + '"');
	}

	// ---------- GET /api/users/me ----------

	@Test
	void getProfile_returns200_withoutPassword() throws Exception {
		when(userService.getProfile(USER_ID)).thenReturn(profile("alice@test.fr", "alice"));

		mockMvc.perform(get("/api/users/me").with(asUser()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(1))
				.andExpect(jsonPath("$.email").value("alice@test.fr"))
				.andExpect(jsonPath("$.username").value("alice"))
				.andExpect(jsonPath("$.subscriptions.length()").value(1))
				.andExpect(jsonPath("$.subscriptions[0].id").value(1))
				.andExpect(jsonPath("$.subscriptions[0].name").value("Java"))
				.andExpect(jsonPath("$.subscriptions[0].subscribed").value(true))
				.andExpect(jsonPath("$.password").doesNotExist());
	}

	@Test
	void getProfile_unknownUser_returns401() throws Exception {
		when(userService.getProfile(USER_ID)).thenThrow(new UnknownUserException());

		mockMvc.perform(get("/api/users/me").with(asUser()))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.detail").value("Session invalide, veuillez vous reconnecter"))
				.andExpect(jsonPath("$.instance").value("/api/users/me"));
	}

	@Test
	void getProfile_unexpectedError_returnsGeneric500() throws Exception {
		when(userService.getProfile(USER_ID)).thenThrow(new RuntimeException("boom"));

		mockMvc.perform(get("/api/users/me").with(asUser()))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.detail").value("Une erreur interne est survenue, veuillez réessayer plus tard"));
	}

	@Test
	void getProfile_withoutToken_returns401() throws Exception {
		mockMvc.perform(get("/api/users/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("Authentification requise"));

		verify(userService, never()).getProfile(any());
	}

	// ---------- PUT /api/users/me ----------

	@Test
	void updateProfile_withPassword_returns200() throws Exception {
		when(userService.updateProfile(USER_ID, new UpdateProfileRequest("new@test.fr", "newalice", "Newpass1!")))
				.thenReturn(profile("new@test.fr", "newalice"));

		mockMvc.perform(put("/api/users/me").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content(body("new@test.fr", "newalice", "Newpass1!")))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("new@test.fr"))
				.andExpect(jsonPath("$.username").value("newalice"))
				.andExpect(jsonPath("$.password").doesNotExist());
	}

	@Test
	void updateProfile_withoutPassword_isValid() throws Exception {
		when(userService.updateProfile(USER_ID, new UpdateProfileRequest("new@test.fr", "alice", null)))
				.thenReturn(profile("new@test.fr", "alice"));

		mockMvc.perform(put("/api/users/me").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email": "new@test.fr", "username": "alice"}
						"""))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("new@test.fr"));

		verify(userService).updateProfile(USER_ID, new UpdateProfileRequest("new@test.fr", "alice", null));
	}

	/** One case per password rule: too short, no digit, no lowercase, no uppercase, no special character. */
	@ParameterizedTest
	@ValueSource(strings = { "Abcde1!", "Abcdefg!", "ABCDEF1!", "abcdef1!", "Abcdefg1" })
	void updateProfile_weakPassword_returns400(String password) throws Exception {
		mockMvc.perform(put("/api/users/me").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content(body("alice@test.fr", "alice", password)))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("Données invalides"))
				.andExpect(jsonPath("$.instance").value("/api/users/me"))
				.andExpect(jsonPath("$.errors.password").value(org.hamcrest.Matchers.containsString("au moins 8 caractères")))
				.andExpect(jsonPath("$.errors.email").doesNotExist());

		verify(userService, never()).updateProfile(any(), any());
	}

	@Test
	void updateProfile_passwordOf65Chars_returns400() throws Exception {
		mockMvc.perform(put("/api/users/me").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content(body("alice@test.fr", "alice", "Ab1!" + "a".repeat(61))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.password").value("Le mot de passe ne doit pas dépasser 64 caractères"));
	}

	@Test
	void updateProfile_invalidEmailAndUsername_returns400() throws Exception {
		mockMvc.perform(put("/api/users/me").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content(body("not-an-email", "al ice", null)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.email").value("L'e-mail n'est pas valide"))
				.andExpect(jsonPath("$.errors.username").value("Le nom d'utilisateur ne doit contenir ni espace ni @"));

		verify(userService, never()).updateProfile(any(), any());
	}

	@Test
	void updateProfile_blankFields_returns400() throws Exception {
		mockMvc.perform(put("/api/users/me").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content(body("", "", null)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.email").exists())
				.andExpect(jsonPath("$.errors.username").exists())
				.andExpect(jsonPath("$.errors.password").doesNotExist());
	}

	@ParameterizedTest
	@ValueSource(ints = { 2, 51 })
	void updateProfile_usernameLengthOutOfBounds_returns400(int length) throws Exception {
		mockMvc.perform(put("/api/users/me").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content(body("alice@test.fr", "a".repeat(length), null)))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.username").value("Le nom d'utilisateur doit contenir entre 3 et 50 caractères"));
	}

	@Test
	void updateProfile_conflict_returns409ProblemDetail() throws Exception {
		when(userService.updateProfile(eq(USER_ID), any())).thenThrow(new ConflictException("Cet e-mail est déjà utilisé"));

		mockMvc.perform(put("/api/users/me").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content(body("bob@test.fr", "alice", null)))
				.andExpect(status().isConflict())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.title").value("Conflict"))
				.andExpect(jsonPath("$.detail").value("Cet e-mail est déjà utilisé"))
				.andExpect(jsonPath("$.instance").value("/api/users/me"));
	}

	@Test
	void updateProfile_passwordTooLongInBytes_returns400() throws Exception {
		when(userService.updateProfile(eq(USER_ID), any())).thenThrow(new BadRequestException("Le mot de passe est trop long"));

		mockMvc.perform(put("/api/users/me").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content(body("alice@test.fr", "alice", "Ab1!" + "é".repeat(60))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Le mot de passe est trop long"));
	}

	@Test
	void updateProfile_withoutToken_returns401() throws Exception {
		mockMvc.perform(put("/api/users/me").contentType(MediaType.APPLICATION_JSON)
				.content(body("alice@test.fr", "alice", null)))
				.andExpect(status().isUnauthorized());

		verify(userService, never()).updateProfile(any(), any());
	}
}
