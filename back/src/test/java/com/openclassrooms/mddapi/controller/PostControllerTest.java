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
import com.openclassrooms.mddapi.dto.request.CreatePostRequest;
import com.openclassrooms.mddapi.dto.response.CommentDto;
import com.openclassrooms.mddapi.dto.response.PostDetailDto;
import com.openclassrooms.mddapi.dto.response.PostDto;
import com.openclassrooms.mddapi.exception.BadRequestException;
import com.openclassrooms.mddapi.service.IPostService;

@WebMvcTest(PostController.class)
@Import({ SecurityConfiguration.class, GlobalExceptionHandler.class, JwtService.class })
class PostControllerTest {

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
	private IPostService postService;

	private static String postBody(Object topicId, String title, String content) {
		return """
				{"topicId": %s, "title": %s, "content": %s}
				""".formatted(topicId, title == null ? "null" : '"' + title + '"',
				content == null ? "null" : '"' + content + '"');
	}

	// ---------- GET /api/posts ----------

	@Test
	void getFeed_withoutSortParam_usesDescByDefault() throws Exception {
		when(postService.getFeed(USER_ID, "desc")).thenReturn(List.of(
				new PostDto(2L, "Titre 2", "Contenu 2", CREATED_AT, "Java", "alice"),
				new PostDto(1L, "Titre 1", "Contenu 1", CREATED_AT.minusDays(1), "Spring", "bob")));

		mockMvc.perform(get("/api/posts").with(asUser()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(2))
				.andExpect(jsonPath("$[0].id").value(2))
				.andExpect(jsonPath("$[0].title").value("Titre 2"))
				.andExpect(jsonPath("$[0].content").value("Contenu 2"))
				.andExpect(jsonPath("$[0].createdAt").value("2026-03-01T12:30:15"))
				.andExpect(jsonPath("$[0].topicName").value("Java"))
				.andExpect(jsonPath("$[0].authorUsername").value("alice"))
				.andExpect(jsonPath("$[0].author").doesNotExist())
				.andExpect(jsonPath("$[1].id").value(1));
	}

	@Test
	void getFeed_sortAsc_isPassedToService() throws Exception {
		when(postService.getFeed(USER_ID, "asc")).thenReturn(List.of());

		mockMvc.perform(get("/api/posts").param("sort", "asc").with(asUser()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isEmpty());

		verify(postService).getFeed(USER_ID, "asc");
	}

	@Test
	void getFeed_invalidSort_returns400ProblemDetail() throws Exception {
		when(postService.getFeed(USER_ID, "sideways"))
				.thenThrow(new BadRequestException("Le tri doit valoir « asc » ou « desc »"));

		mockMvc.perform(get("/api/posts").param("sort", "sideways").with(asUser()))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("Le tri doit valoir « asc » ou « desc »"))
				.andExpect(jsonPath("$.instance").value("/api/posts"));
	}

	@Test
	void getFeed_withoutToken_returns401() throws Exception {
		mockMvc.perform(get("/api/posts"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.status").value(401))
				.andExpect(jsonPath("$.detail").value("Authentification requise"));

		verify(postService, never()).getFeed(any(), any());
	}

	@Test
	void getFeed_unexpectedError_returnsGeneric500ProblemDetail() throws Exception {
		when(postService.getFeed(USER_ID, "desc")).thenThrow(new RuntimeException("boom"));

		mockMvc.perform(get("/api/posts").with(asUser()))
				.andExpect(status().isInternalServerError())
				.andExpect(jsonPath("$.status").value(500))
				.andExpect(jsonPath("$.detail").value("Une erreur interne est survenue, veuillez réessayer plus tard"))
				.andExpect(jsonPath("$.instance").value("/api/posts"));
	}

	// ---------- POST /api/posts ----------

	@Test
	void create_valid_returns201_withServerSideAuthorAndDate() throws Exception {
		when(postService.create(USER_ID, new CreatePostRequest(1L, "Mon titre", "Mon contenu")))
				.thenReturn(new PostDto(10L, "Mon titre", "Mon contenu", CREATED_AT, "Java", "alice"));

		// author / createdAt sent by the client are not part of the request DTO and are ignored
		mockMvc.perform(post("/api/posts").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"topicId": 1, "title": "Mon titre", "content": "Mon contenu",
						 "author": "mallory", "authorId": 99, "createdAt": "2000-01-01T00:00:00"}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(10))
				.andExpect(jsonPath("$.authorUsername").value("alice"))
				.andExpect(jsonPath("$.createdAt").value("2026-03-01T12:30:15"))
				.andExpect(jsonPath("$.topicName").value("Java"));

		verify(postService).create(USER_ID, new CreatePostRequest(1L, "Mon titre", "Mon contenu"));
	}

	@Test
	void create_missingFields_returns400WithAllErrors() throws Exception {
		mockMvc.perform(post("/api/posts").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content(postBody(null, " ", "")))
				.andExpect(status().isBadRequest())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(400))
				.andExpect(jsonPath("$.detail").value("Données invalides"))
				.andExpect(jsonPath("$.instance").value("/api/posts"))
				.andExpect(jsonPath("$.errors.topicId").value("Le thème est obligatoire"))
				.andExpect(jsonPath("$.errors.title").value("Le titre est obligatoire"))
				.andExpect(jsonPath("$.errors.content").value("Le contenu est obligatoire"));

		verify(postService, never()).create(any(), any());
	}

	@Test
	void create_titleOver255Chars_returns400() throws Exception {
		mockMvc.perform(post("/api/posts").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content(postBody(1, "a".repeat(256), "Contenu")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.title").value("Le titre ne doit pas dépasser 255 caractères"))
				.andExpect(jsonPath("$.errors.content").doesNotExist());

		verify(postService, never()).create(any(), any());
	}

	@Test
	void create_contentOver10000Chars_returns400() throws Exception {
		mockMvc.perform(post("/api/posts").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content(postBody(1, "Titre", "a".repeat(10001))))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.content").value("Le contenu ne doit pas dépasser 10 000 caractères"));
	}

	@Test
	void create_unknownTopic_returns404ProblemDetail() throws Exception {
		when(postService.create(eq(USER_ID), any())).thenThrow(new ResourceNotFoundException("Thème introuvable"));

		mockMvc.perform(post("/api/posts").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content(postBody(99, "Titre", "Contenu")))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.detail").value("Thème introuvable"))
				.andExpect(jsonPath("$.instance").value("/api/posts"));
	}

	@Test
	void create_unknownUser_returns401() throws Exception {
		when(postService.create(eq(USER_ID), any())).thenThrow(new UnknownUserException());

		mockMvc.perform(post("/api/posts").with(asUser()).contentType(MediaType.APPLICATION_JSON)
				.content(postBody(1, "Titre", "Contenu")))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("Session invalide, veuillez vous reconnecter"));
	}

	@Test
	void create_withoutToken_returns401() throws Exception {
		mockMvc.perform(post("/api/posts").contentType(MediaType.APPLICATION_JSON)
				.content(postBody(1, "Titre", "Contenu")))
				.andExpect(status().isUnauthorized());

		verify(postService, never()).create(any(), any());
	}

	// ---------- GET /api/posts/{id} ----------

	@Test
	void getPost_returns200WithComments() throws Exception {
		when(postService.getPost(10L)).thenReturn(new PostDetailDto(10L, "Titre", "Contenu", CREATED_AT, "Java",
				"alice", List.of(new CommentDto(5L, "Bravo", CREATED_AT.plusHours(1), "bob"))));

		mockMvc.perform(get("/api/posts/10").with(asUser()))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(10))
				.andExpect(jsonPath("$.title").value("Titre"))
				.andExpect(jsonPath("$.content").value("Contenu"))
				.andExpect(jsonPath("$.createdAt").value("2026-03-01T12:30:15"))
				.andExpect(jsonPath("$.topicName").value("Java"))
				.andExpect(jsonPath("$.authorUsername").value("alice"))
				.andExpect(jsonPath("$.comments.length()").value(1))
				.andExpect(jsonPath("$.comments[0].id").value(5))
				.andExpect(jsonPath("$.comments[0].content").value("Bravo"))
				.andExpect(jsonPath("$.comments[0].createdAt").value("2026-03-01T13:30:15"))
				.andExpect(jsonPath("$.comments[0].authorUsername").value("bob"));
	}

	@Test
	void getPost_unknownPost_returns404ProblemDetail() throws Exception {
		when(postService.getPost(99L)).thenThrow(new ResourceNotFoundException("Article introuvable"));

		mockMvc.perform(get("/api/posts/99").with(asUser()))
				.andExpect(status().isNotFound())
				.andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.title").value("Not Found"))
				.andExpect(jsonPath("$.detail").value("Article introuvable"))
				.andExpect(jsonPath("$.instance").value("/api/posts/99"));
	}

	@Test
	void getPost_withoutToken_returns401() throws Exception {
		mockMvc.perform(get("/api/posts/10"))
				.andExpect(status().isUnauthorized());

		verify(postService, never()).getPost(any());
	}
}
