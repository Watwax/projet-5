package com.openclassrooms.mddapi.service;

import com.openclassrooms.mddapi.dto.request.LoginRequest;
import com.openclassrooms.mddapi.dto.request.RegisterRequest;
import com.openclassrooms.mddapi.dto.response.AuthResponse;

/**
 * Account creation and login.
 */
public interface IAuthService {

	/**
	 * Creates an account (password hashed with BCrypt) and logs the new user in.
	 *
	 * @param request email, username and clear password
	 * @return a JWT for the new user
	 * @throws com.openclassrooms.mddapi.exception.ConflictException if the email or the
	 *         username is already used
	 */
	AuthResponse register(RegisterRequest request);

	/**
	 * Logs a user in with their email or username and their password.
	 *
	 * @param request identifier (email or username) and clear password
	 * @return a JWT for the user
	 * @throws com.openclassrooms.mddapi.exception.InvalidCredentialsException if the
	 *         identifier is unknown or the password is wrong (same error in both cases)
	 */
	AuthResponse login(LoginRequest request);
}
