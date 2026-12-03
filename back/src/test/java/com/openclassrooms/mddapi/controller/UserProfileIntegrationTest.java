package com.openclassrooms.mddapi.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.openclassrooms.mddapi.model.User;

/**
 * Profile read and update with real tokens: the JWT subject is the user id, so the token
 * stays valid after an email or username change.
 */
@SpringBootTest
@AutoConfigureMockMvc
class UserProfileIntegrationTest extends IntegrationTestSupport {

	@Autowired
	private PasswordEncoder passwordEncoder;

	private static String body(String email, String username, String password) {
		return """
				{"email": "%s", "username": "%s", "password": %s}
				""".formatted(email, username, password == null ? "null" : '"' + password + '"');
	}

	@Test
	void getProfile_returnsEmailUsernameAndEmptySubscriptions_withoutPassword() throws Exception {
		String alice = register("alice");

		mockMvc.perform(bearer(get("/api/users/me"), alice))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.email").value("alice@test.fr"))
				.andExpect(jsonPath("$.username").value("alice"))
				.andExpect(jsonPath("$.subscriptions").isEmpty())
				.andExpect(jsonPath("$.password").doesNotExist());
	}

	@Test
	void updateEmailAndUsername_thenLoginWithNewEmail_andOldTokenStillValid() throws Exception {
		String token = register("alice");
		String oldHash = userRepository.findByEmailOrUsername("alice", "alice").orElseThrow().getPassword();

		mockMvc.perform(bearer(put("/api/users/me"), token).contentType(MediaType.APPLICATION_JSON)
				.content(body("new.alice@test.fr", "newalice", null)))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("new.alice@test.fr"))
				.andExpect(jsonPath("$.username").value("newalice"));

		User stored = userRepository.findByEmailOrUsername("newalice", "newalice").orElseThrow();
		assertThat(stored.getEmail()).isEqualTo("new.alice@test.fr");
		assertThat(stored.getPassword()).isEqualTo(oldHash); // password omitted: unchanged

		mockMvc.perform(bearer(get("/api/users/me"), token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.email").value("new.alice@test.fr"));
		login("new.alice@test.fr", PASSWORD).andExpect(status().isOk()).andExpect(jsonPath("$.token").isNotEmpty());
		login("newalice", PASSWORD).andExpect(status().isOk());
		login("alice@test.fr", PASSWORD).andExpect(status().isUnauthorized());
		login("alice", PASSWORD).andExpect(status().isUnauthorized());
	}

	@Test
	void updatePassword_thenLoginOnlyWithNewPassword() throws Exception {
		String token = register("alice");

		mockMvc.perform(bearer(put("/api/users/me"), token).contentType(MediaType.APPLICATION_JSON)
				.content(body("alice@test.fr", "alice", "Newpass1!")))
				.andExpect(status().isOk());

		assertThat(passwordEncoder.matches("Newpass1!",
				userRepository.findByEmailOrUsername("alice", "alice").orElseThrow().getPassword())).isTrue();
		login("alice", "Newpass1!").andExpect(status().isOk());
		login("alice", PASSWORD).andExpect(status().isUnauthorized());
	}

	@Test
	void updateProfile_emailOrUsernameOfAnotherUser_returns409_andChangesNothing() throws Exception {
		String alice = register("alice");
		register("bob");

		mockMvc.perform(bearer(put("/api/users/me"), alice).contentType(MediaType.APPLICATION_JSON)
				.content(body("bob@test.fr", "alice", null)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.status").value(409))
				.andExpect(jsonPath("$.detail").value("Cet e-mail est déjà utilisé"));
		mockMvc.perform(bearer(put("/api/users/me"), alice).contentType(MediaType.APPLICATION_JSON)
				.content(body("alice@test.fr", "bob", null)))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail").value("Ce nom d'utilisateur est déjà utilisé"));
		// keeping one's own email and username is not a conflict
		mockMvc.perform(bearer(put("/api/users/me"), alice).contentType(MediaType.APPLICATION_JSON)
				.content(body("alice@test.fr", "alice", null)))
				.andExpect(status().isOk());

		mockMvc.perform(bearer(get("/api/users/me"), alice))
				.andExpect(jsonPath("$.email").value("alice@test.fr"))
				.andExpect(jsonPath("$.username").value("alice"));
	}

	@Test
	void updateProfile_weakOrTooLongPassword_returns400() throws Exception {
		String alice = register("alice");

		mockMvc.perform(bearer(put("/api/users/me"), alice).contentType(MediaType.APPLICATION_JSON)
				.content(body("alice@test.fr", "alice", "abcdefgh")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.password").exists());
		mockMvc.perform(bearer(put("/api/users/me"), alice).contentType(MediaType.APPLICATION_JSON)
				.content(body("alice@test.fr", "alice", "Ab1!" + "é".repeat(60))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Le mot de passe est trop long"));

		login("alice", PASSWORD).andExpect(status().isOk());
	}

	@Test
	void validTokenOfDeletedUser_returns401() throws Exception {
		String alice = register("alice");
		userRepository.deleteAll();

		mockMvc.perform(bearer(get("/api/users/me"), alice))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("Session invalide, veuillez vous reconnecter"));
		mockMvc.perform(bearer(get("/api/topics"), alice))
				.andExpect(status().isUnauthorized());
	}
}
