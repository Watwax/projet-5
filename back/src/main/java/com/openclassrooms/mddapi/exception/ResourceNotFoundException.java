package com.openclassrooms.mddapi.exception;

/**
 * The requested resource (topic, post…) does not exist: answered with 404.
 */
public class ResourceNotFoundException extends RuntimeException {

	public ResourceNotFoundException(String message) {
		super(message);
	}
}
