package com.openclassrooms.mddapi.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.openclassrooms.mddapi.dto.request.UpdateProfileRequest;
import com.openclassrooms.mddapi.dto.response.UserProfileDto;
import com.openclassrooms.mddapi.service.IUserService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Profile of the current user.
 */
@RestController
@RequestMapping("/api/users/me")
@Tag(name = "Profil", description = "Consultation et modification du profil")
public class UserController {

	private final IUserService userService;

	/**
	 * Creates the controller.
	 *
	 * @param userService business logic, injected by Spring
	 */
	public UserController(IUserService userService) {
		this.userService = userService;
	}

	/**
	 * Reads the profile of the current user.
	 *
	 * @param userId id of the current user (JWT subject)
	 * @return email, username and subscriptions
	 */
	@GetMapping
	@Operation(summary = "Consulter son profil")
	@ApiResponse(responseCode = "200", description = "Profil et abonnements")
	@ApiResponse(responseCode = "401", description = "Non authentifié")
	public UserProfileDto getProfile(@Parameter(hidden = true) @AuthenticationPrincipal Long userId) {
		return userService.getProfile(userId);
	}

	/**
	 * Updates the email, the username and optionally the password of the current user.
	 *
	 * @param userId  id of the current user (JWT subject)
	 * @param request new values; a {@code null} password keeps the current one
	 * @return the updated profile
	 */
	@PutMapping
	@Operation(summary = "Modifier son profil (mot de passe facultatif)")
	@ApiResponse(responseCode = "200", description = "Profil mis à jour")
	@ApiResponse(responseCode = "400", description = "Champs invalides")
	@ApiResponse(responseCode = "401", description = "Non authentifié")
	@ApiResponse(responseCode = "409", description = "Email ou nom d'utilisateur déjà utilisé")
	public UserProfileDto updateProfile(@Parameter(hidden = true) @AuthenticationPrincipal Long userId,
			@Valid @RequestBody UpdateProfileRequest request) {
		return userService.updateProfile(userId, request);
	}
}
