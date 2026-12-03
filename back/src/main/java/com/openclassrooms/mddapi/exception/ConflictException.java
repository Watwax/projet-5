package com.openclassrooms.mddapi.exception;

/**
 * A unique value (email, username…) is already used: answered with 409.
 */
public class ConflictException extends RuntimeException {

	public ConflictException(String message) {
		super(message);
	}
}
