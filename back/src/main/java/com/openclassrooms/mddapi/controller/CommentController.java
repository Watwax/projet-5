package com.openclassrooms.mddapi.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.openclassrooms.mddapi.dto.request.CreateCommentRequest;
import com.openclassrooms.mddapi.dto.response.CommentDto;
import com.openclassrooms.mddapi.service.ICommentService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Comments of a post.
 */
@RestController
@RequestMapping("/api/posts/{postId}/comments")
@Tag(name = "Commentaires", description = "Ajout de commentaires à un article")
public class CommentController {

	private final ICommentService commentService;

	/**
	 * Creates the controller.
	 *
	 * @param commentService business logic, injected by Spring
	 */
	public CommentController(ICommentService commentService) {
		this.commentService = commentService;
	}

	/**
	 * Adds a comment written by the current user to a post.
	 *
	 * @param userId  id of the current user (JWT subject)
	 * @param postId  id of the post
	 * @param request content of the comment
	 * @return 201 with the created comment
	 */
	@PostMapping
	@Operation(summary = "Commenter un article (auteur et date fixés par le serveur)")
	@ApiResponse(responseCode = "201", description = "Commentaire créé")
	@ApiResponse(responseCode = "400", description = "Contenu invalide")
	@ApiResponse(responseCode = "401", description = "Non authentifié")
	@ApiResponse(responseCode = "404", description = "Article introuvable")
	public ResponseEntity<CommentDto> addComment(@Parameter(hidden = true) @AuthenticationPrincipal Long userId,
			@PathVariable Long postId, @Valid @RequestBody CreateCommentRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(commentService.addComment(userId, postId, request));
	}
}
