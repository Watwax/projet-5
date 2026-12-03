package com.openclassrooms.mddapi.dto.request;

import jakarta.validation.constraints.NotBlank;

/**
 * Body of {@code POST /api/auth/login}.
 *
 * @param identifier email <b>or</b> username of the account
 * @param password   clear password
 */
public record LoginRequest(

		@NotBlank(message = "L'e-mail ou le nom d'utilisateur est obligatoire")
		String identifier,

		@NotBlank(message = "Le mot de passe est obligatoire")
		String password) {
}
