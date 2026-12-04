package com.openclassrooms.mddapi.dto.request;

/**
 * Username policy shared by the registration and the profile update (also enforced by the client).
 */
public final class UsernameRules {

	public static final int MIN_LENGTH = 3;
	public static final int MAX_LENGTH = 50;
	public static final String LENGTH_MESSAGE = "Le nom d'utilisateur doit contenir entre 3 et 50 caractères";

	/**
	 * No space nor {@code @}: a username can then never equal another account's email,
	 * which keeps the email-or-username login unambiguous.
	 */
	public static final String REGEX = "^[^@\\s]*$";
	public static final String REGEX_MESSAGE = "Le nom d'utilisateur ne doit contenir ni espace ni @";

	private UsernameRules() {
	}
}
