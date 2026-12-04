package com.openclassrooms.mddapi.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;

/**
 * Errors raised by Spring MVC and Spring Security (not by the services): the client gets a
 * ProblemDetail with a French detail and the request path, and the server logs a WARN line.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(OutputCaptureExtension.class)
class ErrorHandlingIntegrationTest extends IntegrationTestSupport {

	@Test
	void nonNumericPostId_returns400InFrench_andLogsIt(CapturedOutput output) throws Exception {
		String token = register("alice");

		mockMvc.perform(bearer(get("/api/posts/NaN"), token))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.title").value("Bad Request"))
				.andExpect(jsonPath("$.detail").value("La valeur du paramètre « id » n'est pas valide"))
				.andExpect(jsonPath("$.instance").value("/api/posts/NaN"));

		assertThat(output).contains("WARN").contains("GET /api/posts/NaN -> 400");
	}

	@Test
	void malformedJson_returns400InFrench_andLogsIt(CapturedOutput output) throws Exception {
		mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON).content("{not json"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Le corps de la requête est invalide"))
				.andExpect(jsonPath("$.instance").value("/api/auth/login"));

		assertThat(output).contains("POST /api/auth/login -> 400 Le corps de la requête est invalide");
	}

	@Test
	void unsupportedMethod_returns405InFrench(CapturedOutput output) throws Exception {
		String token = register("bob");

		mockMvc.perform(bearer(patch("/api/posts"), token))
				.andExpect(status().isMethodNotAllowed())
				.andExpect(jsonPath("$.detail").value("Méthode HTTP non autorisée pour cette ressource"))
				.andExpect(jsonPath("$.instance").value("/api/posts"));

		assertThat(output).contains("PATCH /api/posts -> 405");
	}

	@Test
	void unsupportedMediaType_returns415InFrench() throws Exception {
		String token = register("carol");

		mockMvc.perform(bearer(post("/api/posts"), token).contentType(MediaType.TEXT_PLAIN).content("hello"))
				.andExpect(status().isUnsupportedMediaType())
				.andExpect(jsonPath("$.detail").value("Type de contenu non supporté"));
	}

	@Test
	void unknownRoute_returns404InFrench(CapturedOutput output) throws Exception {
		String token = register("dave");

		mockMvc.perform(bearer(get("/api/unknown"), token))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Ressource introuvable"))
				.andExpect(jsonPath("$.instance").value("/api/unknown"));

		assertThat(output).contains("GET /api/unknown -> 404");
	}

	@Test
	void missingToken_returns401_andLogsIt(CapturedOutput output) throws Exception {
		mockMvc.perform(get("/api/users/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("Authentification requise"))
				.andExpect(jsonPath("$.instance").value("/api/users/me"));

		assertThat(output).contains("WARN").contains("GET /api/users/me -> 401 Authentification requise");
	}
}
