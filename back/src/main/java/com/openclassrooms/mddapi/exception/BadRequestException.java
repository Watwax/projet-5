package com.openclassrooms.mddapi.exception;

/**
 * A request that passed Bean Validation but is still invalid (e.g. a password too long
 * for BCrypt once encoded): answered with 400.
 */
public class BadRequestException extends RuntimeException {

	public BadRequestException(String message) {
		super(message);
	}
}
