package com.openclassrooms.mddapi.exception;

/**
 * A unique value (email, username…) is already used: answered with 409.
 */
public class ConflictException extends RuntimeException {

	/**
	 * Creates the exception.
	 *
	 * @param message French message sent to the client
	 */
	public ConflictException(String message) {
		super(message);
	}
}
