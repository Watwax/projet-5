package com.openclassrooms.mddapi.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

/**
 * Post creation, reading and comments with real tokens: author and date are set by the server.
 */
@SpringBootTest
@AutoConfigureMockMvc
class PostCommentIntegrationTest extends IntegrationTestSupport {

	private static LocalDateTime createdAt(ResultActions result, String path) throws Exception {
		return LocalDateTime.parse(JsonPath.<String>read(result.andReturn().getResponse().getContentAsString(), path));
	}

	@Test
	void createPost_thenComment_thenReadIt_authorAndDateSetByServer() throws Exception {
		Long java = topicId("Java");
		String alice = register("alice");
		String bob = register("bob");
		LocalDateTime before = LocalDateTime.now().minusSeconds(5);

		// the client tries to choose the author and the date: ignored
		ResultActions created = mockMvc.perform(bearer(post("/api/posts"), alice).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"topicId": %d, "title": "  Mon titre ", "content": "Mon contenu",
						 "author": "bob", "authorUsername": "bob", "createdAt": "2000-01-01T00:00:00"}
						""".formatted(java)))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.title").value("Mon titre"))
				.andExpect(jsonPath("$.content").value("Mon contenu"))
				.andExpect(jsonPath("$.topicName").value("Java"))
				.andExpect(jsonPath("$.authorUsername").value("alice"));
		assertThat(createdAt(created, "$.createdAt")).isAfter(before);
		long postId = id(created).longValue();
		assertThat(postRepository.count()).isEqualTo(1);

		ResultActions comment = mockMvc.perform(bearer(post("/api/posts/" + postId + "/comments"), bob)
				.contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"content": " Bravo ! ", "author": "alice", "createdAt": "2000-01-01T00:00:00"}
						"""))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").isNumber())
				.andExpect(jsonPath("$.content").value("Bravo !"))
				.andExpect(jsonPath("$.authorUsername").value("bob"));
		assertThat(createdAt(comment, "$.createdAt")).isAfter(before);
		mockMvc.perform(bearer(post("/api/posts/" + postId + "/comments"), alice)
				.contentType(MediaType.APPLICATION_JSON).content("{\"content\": \"Merci\"}"))
				.andExpect(status().isCreated());

		ResultActions detail = mockMvc.perform(bearer(get("/api/posts/" + postId), bob))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.id").value(postId))
				.andExpect(jsonPath("$.title").value("Mon titre"))
				.andExpect(jsonPath("$.authorUsername").value("alice"))
				.andExpect(jsonPath("$.topicName").value("Java"))
				.andExpect(jsonPath("$.comments.length()").value(2))
				.andExpect(jsonPath("$.comments[0].content").value("Bravo !"))
				.andExpect(jsonPath("$.comments[0].authorUsername").value("bob"))
				.andExpect(jsonPath("$.comments[1].content").value("Merci"))
				.andExpect(jsonPath("$.comments[1].authorUsername").value("alice"));
		assertThat(createdAt(detail, "$.createdAt")).isAfter(before);
	}

	@Test
	void createPost_invalidOrUnknownTopic_createsNothing() throws Exception {
		String alice = register("alice");

		mockMvc.perform(bearer(post("/api/posts"), alice).contentType(MediaType.APPLICATION_JSON)
				.content("{\"title\": \"\", \"content\": \"\"}"))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.errors.topicId").exists())
				.andExpect(jsonPath("$.errors.title").exists())
				.andExpect(jsonPath("$.errors.content").exists());
		mockMvc.perform(bearer(post("/api/posts"), alice).contentType(MediaType.APPLICATION_JSON)
				.content("{\"topicId\": 9999, \"title\": \"Titre\", \"content\": \"Contenu\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Thème introuvable"));

		assertThat(postRepository.count()).isZero();
	}

	@Test
	void unknownPost_returns404_forReadAndComment() throws Exception {
		String alice = register("alice");

		mockMvc.perform(bearer(get("/api/posts/9999"), alice))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Article introuvable"))
				.andExpect(jsonPath("$.instance").value("/api/posts/9999"));
		mockMvc.perform(bearer(post("/api/posts/9999/comments"), alice).contentType(MediaType.APPLICATION_JSON)
				.content("{\"content\": \"Bravo\"}"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.detail").value("Article introuvable"));

		assertThat(commentRepository.count()).isZero();
	}
}
