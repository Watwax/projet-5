package com.openclassrooms.mddapi.controller;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.openclassrooms.mddapi.dto.response.TopicDto;
import com.openclassrooms.mddapi.service.ITopicService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Topics and subscriptions of the current user.
 */
@RestController
@RequestMapping("/api/topics")
@Tag(name = "Thèmes", description = "Liste des thèmes, abonnement et désabonnement")
public class TopicController {

	private final ITopicService topicService;

	/**
	 * Creates the controller.
	 *
	 * @param topicService business logic, injected by Spring
	 */
	public TopicController(ITopicService topicService) {
		this.topicService = topicService;
	}

	/**
	 * Lists every topic, with whether the current user follows it.
	 *
	 * @param userId id of the current user (JWT subject)
	 * @return all the topics
	 */
	@GetMapping
	@Operation(summary = "Lister tous les thèmes")
	@ApiResponse(responseCode = "200", description = "Liste des thèmes, avec le statut d'abonnement")
	@ApiResponse(responseCode = "401", description = "Non authentifié")
	public List<TopicDto> getTopics(@Parameter(hidden = true) @AuthenticationPrincipal Long userId) {
		return topicService.getTopics(userId);
	}

	/**
	 * Subscribes the current user to a topic (idempotent).
	 *
	 * @param userId id of the current user (JWT subject)
	 * @param id     id of the topic
	 * @return 204
	 */
	@PostMapping("/{id}/subscription")
	@Operation(summary = "S'abonner à un thème")
	@ApiResponse(responseCode = "204", description = "Abonné (aussi si l'utilisateur l'était déjà)")
	@ApiResponse(responseCode = "401", description = "Non authentifié")
	@ApiResponse(responseCode = "404", description = "Thème introuvable")
	public ResponseEntity<Void> subscribe(@Parameter(hidden = true) @AuthenticationPrincipal Long userId,
			@PathVariable Long id) {
		topicService.subscribe(userId, id);
		return ResponseEntity.noContent().build();
	}

	/**
	 * Unsubscribes the current user from a topic (idempotent).
	 *
	 * @param userId id of the current user (JWT subject)
	 * @param id     id of the topic
	 * @return 204
	 */
	@DeleteMapping("/{id}/subscription")
	@Operation(summary = "Se désabonner d'un thème")
	@ApiResponse(responseCode = "204", description = "Désabonné (aussi si l'utilisateur ne l'était pas)")
	@ApiResponse(responseCode = "401", description = "Non authentifié")
	@ApiResponse(responseCode = "404", description = "Thème introuvable")
	public ResponseEntity<Void> unsubscribe(@Parameter(hidden = true) @AuthenticationPrincipal Long userId,
			@PathVariable Long id) {
		topicService.unsubscribe(userId, id);
		return ResponseEntity.noContent().build();
	}
}
