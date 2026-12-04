package com.openclassrooms.mddapi.exception;

/**
 * The requested resource (topic, post…) does not exist: answered with 404.
 */
public class ResourceNotFoundException extends RuntimeException {

	/**
	 * Creates the exception.
	 *
	 * @param message French message sent to the client
	 */
	public ResourceNotFoundException(String message) {
		super(message);
	}

	/**
	 * Factory for an unknown topic id.
	 *
	 * @return the exception for an unknown topic
	 */
	public static ResourceNotFoundException topic() {
		return new ResourceNotFoundException("Thème introuvable");
	}

	/**
	 * Factory for an unknown post id.
	 *
	 * @return the exception for an unknown post
	 */
	public static ResourceNotFoundException post() {
		return new ResourceNotFoundException("Article introuvable");
	}
}
