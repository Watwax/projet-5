package com.openclassrooms.mddapi.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;

/**
 * Topics, subscriptions and feed with real tokens: the feed only holds posts of followed topics.
 */
@SpringBootTest
@AutoConfigureMockMvc
class TopicFeedIntegrationTest extends IntegrationTestSupport {

	private void createPost(String token, Long topicId, String title) throws Exception {
		mockMvc.perform(bearer(post("/api/posts"), token).contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"topicId": %d, "title": "%s", "content": "Contenu de %s"}
						""".formatted(topicId, title, title)))
				.andExpect(status().isCreated());
	}

	@Test
	void topics_listsTheEightSeededTopics_notSubscribed() throws Exception {
		String token = register("alice");

		mockMvc.perform(bearer(get("/api/topics"), token))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.length()").value(8))
				.andExpect(jsonPath("$[0].name").value("Java"))
				.andExpect(jsonPath("$[0].description").isNotEmpty())
				.andExpect(jsonPath("$[?(@.subscribed == true)]").isEmpty());
	}

	@Test
	void subscribe_thenFeed_onlyHoldsFollowedTopics_sortedDescThenAsc() throws Exception {
		Long java = topicId("Java");
		Long spring = topicId("Spring");
		Long angular = topicId("Angular");
		String alice = register("alice");
		String bob = register("bob");

		// empty feed without any subscription
		mockMvc.perform(bearer(get("/api/posts"), alice))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$").isEmpty());

		// subscribing twice is idempotent
		mockMvc.perform(bearer(post("/api/topics/" + java + "/subscription"), alice)).andExpect(status().isNoContent());
		mockMvc.perform(bearer(post("/api/topics/" + java + "/subscription"), alice)).andExpect(status().isNoContent());
		mockMvc.perform(bearer(post("/api/topics/" + spring + "/subscription"), alice)).andExpect(status().isNoContent());

		mockMvc.perform(bearer(get("/api/topics"), alice))
				.andExpect(jsonPath("$[?(@.subscribed == true)].name", contains("Java", "Spring")));
		assertThat(userRepository.findWithSubscriptionsById(
				userRepository.findByEmailOrUsername("alice", "alice").orElseThrow().getId())
				.orElseThrow().getSubscriptions()).hasSize(2);

		createPost(bob, java, "Premier");
		createPost(bob, angular, "Hors abonnement");
		createPost(bob, spring, "Deuxieme");
		createPost(alice, java, "Troisieme");

		mockMvc.perform(bearer(get("/api/posts"), alice))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].title", contains("Troisieme", "Deuxieme", "Premier")))
				.andExpect(jsonPath("$[0].authorUsername").value("alice"))
				.andExpect(jsonPath("$[1].topicName").value("Spring"))
				.andExpect(jsonPath("$[2].authorUsername").value("bob"));
		mockMvc.perform(bearer(get("/api/posts").param("sort", "desc"), alice))
				.andExpect(jsonPath("$[*].title", contains("Troisieme", "Deuxieme", "Premier")));
		mockMvc.perform(bearer(get("/api/posts").param("sort", "asc"), alice))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$[*].title", contains("Premier", "Deuxieme", "Troisieme")));
		mockMvc.perform(bearer(get("/api/posts").param("sort", "sideways"), alice))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("Le tri doit valoir « asc » ou « desc »"));

		// bob follows nothing: his own posts are not in his feed
		mockMvc.perform(bearer(get("/api/posts"), bob))
				.andExpect(jsonPath("$").isEmpty());
	}

	@Test
	void unsubscribe_fromProfile_removesTopicFromProfileTopicsAndFeed() throws Exception {
		Long java = topicId("Java");
		Long spring = topicId("Spring");
		String alice = register("alice");
		mockMvc.perform(bearer(post("/api/topics/" + java + "/subscription"), alice)).andExpect(status().isNoContent());
		mockMvc.perform(bearer(post("/api/topics/" + spring + "/subscription"), alice)).andExpect(status().isNoContent());
		createPost(alice, java, "Sur Java");
		createPost(alice, spring, "Sur Spring");

		mockMvc.perform(bearer(get("/api/users/me"), alice))
				.andExpect(jsonPath("$.subscriptions[*].name", contains("Java", "Spring")));

		mockMvc.perform(bearer(delete("/api/topics/" + java + "/subscription"), alice)).andExpect(status().isNoContent());
		// unsubscribing again is idempotent
		mockMvc.perform(bearer(delete("/api/topics/" + java + "/subscription"), alice)).andExpect(status().isNoContent());

		mockMvc.perform(bearer(get("/api/users/me"), alice))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.subscriptions.length()").value(1))
				.andExpect(jsonPath("$.subscriptions[0].name").value("Spring"))
				.andExpect(jsonPath("$.subscriptions[0].subscribed").value(true));
		mockMvc.perform(bearer(get("/api/topics"), alice))
				.andExpect(jsonPath("$[?(@.subscribed == true)].name", contains("Spring")));
		mockMvc.perform(bearer(get("/api/posts"), alice))
				.andExpect(jsonPath("$[*].title", contains("Sur Spring")));
	}

	@Test
	void subscribe_unknownTopic_returns404() throws Exception {
		String alice = register("alice");

		mockMvc.perform(bearer(post("/api/topics/9999/subscription"), alice))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.status").value(404))
				.andExpect(jsonPath("$.detail").value("Thème introuvable"));
		mockMvc.perform(bearer(delete("/api/topics/9999/subscription"), alice))
				.andExpect(status().isNotFound());
	}

	@Test
	void protectedRoutes_withoutToken_return401() throws Exception {
		mockMvc.perform(get("/api/topics")).andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/topics/1/subscription")).andExpect(status().isUnauthorized());
		mockMvc.perform(delete("/api/topics/1/subscription")).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/posts")).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/posts/1")).andExpect(status().isUnauthorized());
		mockMvc.perform(post("/api/posts/1/comments").contentType(MediaType.APPLICATION_JSON)
				.content("{\"content\": \"x\"}")).andExpect(status().isUnauthorized());
		mockMvc.perform(get("/api/users/me"))
				.andExpect(status().isUnauthorized())
				.andExpect(jsonPath("$.detail").value("Authentification requise"));
	}
}
