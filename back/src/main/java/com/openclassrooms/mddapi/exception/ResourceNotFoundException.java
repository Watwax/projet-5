package com.openclassrooms.mddapi.exception;

/**
 * The requested resource (topic, post…) does not exist: answered with 404.
 */
public class ResourceNotFoundException extends RuntimeException {

	/**
	 * @param message French message sent to the client
	 */
	public ResourceNotFoundException(String message) {
		super(message);
	}

	/**
	 * @return the exception for an unknown topic
	 */
	public static ResourceNotFoundException topic() {
		return new ResourceNotFoundException("Thème introuvable");
	}

	/**
	 * @return the exception for an unknown post
	 */
	public static ResourceNotFoundException post() {
		return new ResourceNotFoundException("Article introuvable");
	}
}
