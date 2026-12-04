package com.openclassrooms.mddapi.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.openclassrooms.mddapi.dto.request.LoginRequest;
import com.openclassrooms.mddapi.dto.request.RegisterRequest;
import com.openclassrooms.mddapi.dto.response.AuthResponse;
import com.openclassrooms.mddapi.service.IAuthService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

/**
 * Public authentication endpoints: registration and login.
 */
@RestController
@RequestMapping("/api/auth")
@Tag(name = "Authentification", description = "Inscription et connexion")
@SecurityRequirements // public routes: no Bearer token in Swagger UI
public class AuthController {

	private final IAuthService authService;

	/**
	 * Creates the controller.
	 *
	 * @param authService business logic, injected by Spring
	 */
	public AuthController(IAuthService authService) {
		this.authService = authService;
	}

	/**
	 * Creates an account and returns a token, so that the user is logged in right away.
	 *
	 * @param request email, username and password
	 * @return 201 with the JWT
	 */
	@PostMapping("/register")
	@Operation(summary = "Créer un compte")
	@ApiResponse(responseCode = "201", description = "Compte créé, token renvoyé")
	@ApiResponse(responseCode = "400", description = "Champs invalides (email, mot de passe trop faible…)")
	@ApiResponse(responseCode = "409", description = "Email ou nom d'utilisateur déjà utilisé")
	public ResponseEntity<AuthResponse> register(@Valid @RequestBody RegisterRequest request) {
		return ResponseEntity.status(HttpStatus.CREATED).body(authService.register(request));
	}

	/**
	 * Logs a user in with their email or username.
	 *
	 * @param request identifier (email or username) and password
	 * @return the JWT
	 */
	@PostMapping("/login")
	@Operation(summary = "Se connecter avec son email ou son nom d'utilisateur")
	@ApiResponse(responseCode = "200", description = "Connexion réussie, token renvoyé")
	@ApiResponse(responseCode = "400", description = "Champs manquants")
	@ApiResponse(responseCode = "401", description = "Identifiant ou mot de passe incorrect")
	public AuthResponse login(@Valid @RequestBody LoginRequest request) {
		return authService.login(request);
	}
}
