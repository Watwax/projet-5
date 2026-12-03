package com.openclassrooms.mddapi.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.jayway.jsonpath.JsonPath;
import com.openclassrooms.mddapi.model.Topic;
import com.openclassrooms.mddapi.repository.CommentRepository;
import com.openclassrooms.mddapi.repository.PostRepository;
import com.openclassrooms.mddapi.repository.TopicRepository;
import com.openclassrooms.mddapi.repository.UserRepository;

/**
 * Shared helpers of the integration tests: H2 (MySQL mode) database with the 8 topics of
 * {@code data.sql}, real tokens obtained through {@code /api/auth/register}.
 */
abstract class IntegrationTestSupport {

	protected static final String PASSWORD = "Abcdef1!";

	@Autowired
	protected MockMvc mockMvc;

	@Autowired
	protected UserRepository userRepository;

	@Autowired
	protected TopicRepository topicRepository;

	@Autowired
	protected PostRepository postRepository;

	@Autowired
	protected CommentRepository commentRepository;

	/** Foreign keys: comments → posts → users (subscriptions rows go with their user). */
	@BeforeEach
	void cleanDatabase() {
		commentRepository.deleteAll();
		postRepository.deleteAll();
		userRepository.deleteAll();
	}

	protected String register(String username) throws Exception {
		ResultActions result = mockMvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"email": "%s@test.fr", "username": "%s", "password": "%s"}
						""".formatted(username, username, PASSWORD)))
				.andExpect(status().isCreated());
		return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.token");
	}

	protected ResultActions login(String identifier, String password) throws Exception {
		return mockMvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"identifier": "%s", "password": "%s"}
						""".formatted(identifier, password)));
	}

	protected static MockHttpServletRequestBuilder bearer(MockHttpServletRequestBuilder request, String token) {
		return request.header(HttpHeaders.AUTHORIZATION, "Bearer " + token);
	}

	protected Long topicId(String name) {
		return topicRepository.findAll().stream()
				.filter(topic -> topic.getName().equals(name))
				.map(Topic::getId)
				.findFirst()
				.orElseThrow();
	}

	protected static Number id(ResultActions result) throws Exception {
		return JsonPath.read(result.andReturn().getResponse().getContentAsString(), "$.id");
	}
}
