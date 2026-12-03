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
import com.openclassrooms.mddapi.dto.request.CreateCommentRequest;
import com.openclassrooms.mddapi.dto.response.CommentDto;
import com.openclassrooms.mddapi.service.ICommentService;

@WebMvcTest(CommentController.class)
@Import({ SecurityConfiguration.class, GlobalExceptionHandler.class, JwtService.class })
class CommentControllerTest {

	private static final LocalDateTime CREATED_AT = LocalDateTime.of(2026, 3, 1, 12, 30, 15);

	private static final Long USER_ID = 1L;

	/** The JWT filter puts the user id (a Long) as principal; @WithMockUser would put a User object. */
	private static RequestPostProcessor asUser() {
		return authentication(new UsernamePasswordAuthenticationToken(USER_ID, null,
				List.of(new SimpleGrantedAuthority("ROLE_USER"))));
	}

	@Autowired
	private MockMvc mockMvc;

	@MockitoBean
	private ICommentService commentService;

	@Test
	void addComment_valid_returns201_withServerSideAuthorAndDate() throws Exception {
		when(commentService.addComment(USER_ID, 10L, new CreateCommentRequest("Bravo")))
				.thenReturn(new CommentDto(5L, "Bravo", CREATED_AT, "alice"));

		mockMvc.perform(post("/api/posts/10/comments").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"content": "Bravo", "author": "mallory", "createdAt": "2000-01-01T00:00:00"}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(5))
				.andExpect(jsonPath("$.content").value("Bravo"))
				.andExpect(jsonPath("$.createdAt").value("2026-03-01T12:30:15"))
				.andExpect(jsonPath("$.authorUsername").value("alice"));

		verify(commentService).addComment(USER_ID, 10L, new CreateCommentRequest("Bravo"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "{}", "{\"content\": \"\"}", "{\"content\": \"   \"}" })
	void addComment_blankContent_returns400(String body) throws Exception {
		mockMvc.perform(post("/api/posts/10/comments").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content(body))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("Données invalides"))
				.andExpect(jsonPath("$.instance").value("/api/posts/10/comments"))
				.andExpect(jsonPath("$.errors.content").value("Le commentaire est obligatoire"));

		verify(commentService, never()).addComment(any(), any(), any());
	}

	@Test
	void addComment_contentOver2000Chars_returns400() throws Exception {
		mockMvc.perform(post("/api/posts/10/comments").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"content\": \"" + "a".repeat(2001) + "\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.content").value("Le commentaire ne doit pas dépasser 2 000 caractères"));

		verify(commentService, never()).addComment(any(), any(), any());
	}

	@Test
	void addComment_contentOf2000Chars_returns201() throws Exception {
		when(commentService.addComment(eq(USER_ID), eq(10L), any()))
				.thenReturn(new CommentDto(5L, "a".repeat(2000), CREATED_AT, "alice"));

		mockMvc.perform(post("/api/posts/10/comments").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"content\": \"" + "a".repeat(2000) + "\"}"))
				.andExpect(status().isCreated());
	}

	@Test
	void addComment_unknownPost_returns404ProblemDetail() throws Exception {
		when(commentService.addComment(eq(USER_ID), eq(99L), any()))
				.thenThrow(new ResourceNotFoundException("Article introuvable"));

		mockMvc.perform(post("/api/posts/99/comments").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"content\": \"Bravo\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.detail").value("Article introuvable"))
				.andExpect(jsonPath("$.instance").value("/api/posts/99/comments"));
	}

	@Test
	void addComment_unknownUser_returns401() throws Exception {
		when(commentService.addComment(eq(USER_ID), eq(10L), any())).thenThrow(new UnknownUserException());

		mockMvc.perform(post("/api/posts/10/comments").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"content\": \"Bravo\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("Session invalide, veuillez vous reconnecter"));
	}

	@Test
	void addComment_unexpectedError_returnsGeneric500() throws Exception {
		when(commentService.addComment(eq(USER_ID), eq(10L), any())).thenThrow(new RuntimeException("boom"));

		mockMvc.perform(post("/api/posts/10/comments").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content("{\"content\": \"Bravo\"}"))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.detail").value("Une erreur interne est survenue, veuillez réessayer plus tard"));
	}

	@Test
	void addComment_withoutToken_returns401() throws Exception {
		mockMvc.perform(post("/api/posts/10/comments").contentType(MediaType.APPLICATION_JSON)
				.content("{\"content\": \"Bravo\"}"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401));

		verify(commentService, never()).addComment(any(), any(), any());
	}
}
