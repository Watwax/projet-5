package com.openclassrooms.mddapi.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.openclassrooms.mddapi.dto.request.CreatePostRequest;
import com.openclassrooms.mddapi.dto.response.PostDetailDto;
import com.openclassrooms.mddapi.dto.response.PostDto;
import com.openclassrooms.mddapi.service.IPostService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Feed, post creation and post reading.
 */
@RestController
@RequestMapping("/api/posts")
@Tag(name = "Articles", description = "Fil d'actualité, création et consultation d'articles")
public class PostController {

	private final IPostService postService;

	/**
	 * Creates the controller.
	 *
	 * @param postService business logic, injected by Spring
	 */
	public PostController(IPostService postService) {
		this.postService = postService;
	}

	/**
	 * Returns the feed of the current user: posts of the topics they follow.
	 *
	 * @param userId id of the current user (JWT subject)
	 * @param sort   {@code desc} (newest first, default) or {@code asc}
	 * @return the sorted posts
	 */
	@GetMapping
	@Operation(summary = "Fil d'actualité : articles des thèmes suivis")
	@ApiResponse(responseCode = "200", description = "Articles triés par date")
	@ApiResponse(responseCode = "400", description = "Paramètre de tri invalide")
	@ApiResponse(responseCode = "401", description = "Non authentifié")
	public List<PostDto> getFeed(@Parameter(hidden = true) @AuthenticationPrincipal Long userId,
			@Parameter(description = "desc (plus récent d'abord) ou asc") @RequestParam(defaultValue = "desc") String sort) {
		return postService.getFeed(userId, sort);
	}

	/**
	 * Creates a post written by the current user.
	 *
	 * @param userId  id of the current user (JWT subject)
	 * @param request topic, title and content
	 * @return 201 with the created post
	 */
	@PostMapping
	@Operation(summary = "Créer un article (auteur et date fixés par le serveur)")
	@ApiResponse(responseCode = "201", description = "Article créé")
	@ApiResponse(responseCode = "400", description = "Champs invalides")
	@ApiResponse(responseCode = "401", description = "Non authentifié")
	@ApiResponse(responseCode = "404", description = "Thème introuvable")
	public ResponseEntity<PostDto> create(@Parameter(hidden = true) @AuthenticationPrincipal Long userId,
			@Valid @RequestBody CreatePostRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(postService.create(userId, request));
	}

	/**
	 * Reads a post with its comments.
	 *
	 * @param id id of the post
	 * @return the post and its comments
	 */
	@GetMapping("/{id}")
	@Operation(summary = "Consulter un article et ses commentaires")
	@ApiResponse(responseCode = "200", description = "Article et commentaires")
	@ApiResponse(responseCode = "401", description = "Non authentifié")
	@ApiResponse(responseCode = "404", description = "Article introuvable")
	public PostDetailDto getPost(@PathVariable Long id) {
		return postService.getPost(id);
	}
}
