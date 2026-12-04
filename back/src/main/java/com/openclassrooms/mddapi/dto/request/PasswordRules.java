package com.openclassrooms.mddapi.dto.request;

import java.nio.charset.StandardCharsets;

/**
 * Password policy shared by every request that sets a password (also enforced by the client).
 */
public final class PasswordRules {

	/** At least 8 characters, with one digit, one lowercase, one uppercase and one special character. */
	public static final String REGEX = "^(?=.*\\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[^A-Za-z\\d]).{8,}$";

	/** Error message when {@link #REGEX} is not matched. */
	public static final String MESSAGE = "Le mot de passe doit contenir au moins 8 caractères, "
			+ "dont un chiffre, une minuscule, une majuscule et un caractère spécial";

	/** Upper bound that keeps any password under BCrypt's 72-byte limit in most cases. */
	public static final int MAX_LENGTH = 64;

	/** Error message when {@link #MAX_LENGTH} is exceeded. */
	public static final String MAX_LENGTH_MESSAGE = "Le mot de passe ne doit pas dépasser 64 caractères";

	/** BCrypt only accepts passwords up to 72 bytes (UTF-8): longer ones make it throw. */
	public static final int BCRYPT_MAX_BYTES = 72;

	private PasswordRules() {
	}

	/**
	 * Tells whether BCrypt can hash this password (at most 72 bytes once UTF-8 encoded:
	 * 64 accented characters can exceed it).
	 *
	 * @param password the clear password
	 * @return {@code true} if it fits
	 */
	public static boolean fitsBcrypt(String password) {
		return password.getBytes(StandardCharsets.UTF_8).length <= BCRYPT_MAX_BYTES;
	}
}
