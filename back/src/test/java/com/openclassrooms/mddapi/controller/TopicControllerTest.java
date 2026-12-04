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
import com.openclassrooms.mddapi.dto.response.TopicDto;
import com.openclassrooms.mddapi.service.ITopicService;

@WebMvcTest(TopicController.class)
@Import({ SecurityConfiguration.class, GlobalExceptionHandler.class, JwtService.class })
class TopicControllerTest {

	private static final Long USER_ID = 1L;

	/** The JWT filter puts the user id (a Long) as principal; @WithMockUser would put a User object. */
	private static RequestPostProcessor asUser() {
		return authentication(new UsernamePasswordAuthenticationToken(USER_ID, null,
				List.of(new SimpleGrantedAuthority("ROLE_USER"))));
	}

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ITopicService topicService;

	// ---------- GET /api/topics ----------

	@Test
	void getTopics_returns200WithSubscribedFlag_forCurrentUser() throws Exception {
		when(topicService.getTopics(USER_ID)).thenReturn(List.of(
				new TopicDto(1L, "Java", "Le langage Java", true),
				new TopicDto(2L, "Spring", "Le framework Spring", false)));

		mockMvc.perform(get("/api/topics").with(asUser()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].id").value(1))
				.andExpect(jsonPath("$[0].name").value("Java"))
				.andExpect(jsonPath("$[0].description").value("Le langage Java"))
				.andExpect(jsonPath("$[0].subscribed").value(true))
				.andExpect(jsonPath("$[1].subscribed").value(false));
	}

	@Test
	void getTopics_withoutToken_returns401() throws Exception {
		mockMvc.perform(get("/api/topics"))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.detail").value("Authentification requise"))
				.andExpect(jsonPath("$.instance").value("/api/topics"));

		verify(topicService, never()).getTopics(any());
	}

	@Test
	void getTopics_unknownUser_returns401ProblemDetail() throws Exception {
		when(topicService.getTopics(USER_ID)).thenThrow(new UnknownUserException());

		mockMvc.perform(get("/api/topics").with(asUser()))
				.andExpect(status().isUnauthorized())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.detail").value("Session invalide, veuillez vous reconnecter"))
				.andExpect(jsonPath("$.instance").value("/api/topics"));
	}

	@Test
	void getTopics_unexpectedError_returnsGeneric500ProblemDetail() throws Exception {
		when(topicService.getTopics(USER_ID)).thenThrow(new IllegalStateException("SQL secret details"));

		mockMvc.perform(get("/api/topics").with(asUser()))
				.andExpect(status().isInternalServerError())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.title").value("Internal Server Error"))
				.andExpect(jsonPath("$.detail").value("Une erreur interne est survenue, veuillez réessayer plus tard"))
				.andExpect(jsonPath("$.instance").value("/api/topics"));
	}

	// ---------- POST / DELETE /api/topics/{id}/subscription ----------

	@Test
	void subscribe_returns204() throws Exception {
		mockMvc.perform(post("/api/topics/3/subscription").with(asUser()))
				.andExpect(status().isNoContent())
				.andExpect(content().string(""));

		verify(topicService).subscribe(USER_ID, 3L);
	}

	@Test
	void subscribe_unknownTopic_returns404ProblemDetail() throws Exception {
		doThrow(new ResourceNotFoundException("Thème introuvable")).when(topicService).subscribe(USER_ID, 99L);

		mockMvc.perform(post("/api/topics/99/subscription").with(asUser()))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.title").value("Not Found"))
				.andExpect(jsonPath("$.detail").value("Thème introuvable"))
				.andExpect(jsonPath("$.instance").value("/api/topics/99/subscription"));
	}

	@Test
	void subscribe_nonNumericId_returns400() throws Exception {
		mockMvc.perform(post("/api/topics/abc/subscription").with(asUser()))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("La valeur du paramètre « id » n'est pas valide"))
				.andExpect(jsonPath("$.instance").value("/api/topics/abc/subscription"));

		verify(topicService, never()).subscribe(any(), anyLong());
	}

	@Test
	void subscribe_withoutToken_returns401() throws Exception {
		mockMvc.perform(post("/api/topics/3/subscription"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401));

		verify(topicService, never()).subscribe(any(), any());
	}

	@Test
	void unsubscribe_returns204() throws Exception {
		mockMvc.perform(delete("/api/topics/3/subscription").with(asUser()))
				.andExpect(status().isNoContent());

		verify(topicService).unsubscribe(USER_ID, 3L);
	}

	@Test
	void unsubscribe_unknownTopic_returns404ProblemDetail() throws Exception {
		doThrow(new ResourceNotFoundException("Thème introuvable")).when(topicService).unsubscribe(USER_ID, 99L);

		mockMvc.perform(delete("/api/topics/99/subscription").with(asUser()))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.detail").value("Thème introuvable"));
	}

	@Test
	void unsubscribe_withoutToken_returns401() throws Exception {
		mockMvc.perform(delete("/api/topics/3/subscription"))
				.andExpect(status().isUnauthorized());

		verify(topicService, never()).unsubscribe(any(), any());
	}
}
