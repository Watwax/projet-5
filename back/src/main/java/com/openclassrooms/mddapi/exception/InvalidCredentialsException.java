package com.openclassrooms.mddapi.exception;

/**
 * Login failed (unknown identifier or wrong password): answered with 401.
 * <p>
 * The same message is used in both cases so as not to reveal whether an account exists.
 */
public class InvalidCredentialsException extends RuntimeException {

	/**
	 * Builds the exception with its fixed French message.
	 */
	public InvalidCredentialsException() {
		super("Identifiant ou mot de passe incorrect");
	}
}
