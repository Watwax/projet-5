package com.openclassrooms.mddapi.dto.request;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code PUT /api/users/me}. Same rules as the registration.
 *
 * @param email    new email (unique)
 * @param username new username (unique, 3 to 50 characters, no space nor {@code @})
 * @param password new clear password, or {@code null} to keep the current one
 */
public record UpdateProfileRequest(

		@NotBlank(message = "L'e-mail est obligatoire")
		@Email(message = "L'e-mail n'est pas valide")
		@Size(max = 255, message = "L'e-mail ne doit pas dépasser 255 caractères")
		String email,

		@NotBlank(message = "Le nom d'utilisateur est obligatoire")
		@Size(min = 3, max = 50, message = "Le nom d'utilisateur doit contenir entre 3 et 50 caractères")
		@Pattern(regexp = "^[^@\\s]*$", message = "Le nom d'utilisateur ne doit contenir ni espace ni @")
		String username,

		// null is valid for @Pattern and @Size: the password is then left unchanged.
		@Pattern(regexp = PasswordRules.REGEX, message = PasswordRules.MESSAGE)
		@Size(max = PasswordRules.MAX_LENGTH, message = PasswordRules.MAX_LENGTH_MESSAGE)
		String password) {
}
