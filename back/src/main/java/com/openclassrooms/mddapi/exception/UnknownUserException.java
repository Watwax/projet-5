package com.openclassrooms.mddapi.exception;

/**
 * The token is valid but its user no longer exists (e.g. the database was recreated):
 * answered with 401 so that the client logs out.
 */
public class UnknownUserException extends RuntimeException {

	/**
	 * Builds the exception with its fixed French message.
	 */
	public UnknownUserException() {
		super("Session invalide, veuillez vous reconnecter");
	}
}
