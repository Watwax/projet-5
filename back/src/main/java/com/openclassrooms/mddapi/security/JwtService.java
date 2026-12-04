package com.openclassrooms.mddapi.security;

import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

/**
 * Issues and verifies the JWTs (HMAC-SHA signed) used to authenticate API calls.
 * <p>
 * The subject of the token is the <b>user id</b>: email and username can be changed from
 * the profile, which must not invalidate the token.
 */
@Service
public class JwtService {

	private final SecretKey signingKey;
	private final long expirationMs;

	/**
	 * Decodes the signing key once at startup and checks the token lifetime.
	 *
	 * @param base64Secret Base64 key of at least 32 bytes ({@code JWT_SECRET})
	 * @param expirationMs token lifetime in milliseconds ({@code JWT_EXPIRATION_MS})
	 */
	public JwtService(@Value("${app.jwt.secret}") String base64Secret,
			@Value("${app.jwt.expiration-ms}") long expirationMs) {
		if (expirationMs <= 0) {
			throw new IllegalArgumentException("app.jwt.expiration-ms doit être positif");
		}
		this.signingKey = Keys.hmacShaKeyFor(Decoders.BASE64.decode(base64Secret));
		this.expirationMs = expirationMs;
	}

	/**
	 * Creates a signed token for a user.
	 *
	 * @param userId id of the authenticated user
	 * @return the compact JWT
	 */
	public String generateToken(Long userId) {
		Instant now = Instant.now();
		return Jwts.builder()
				.subject(userId.toString())
				.issuedAt(Date.from(now))
				.expiration(Date.from(now.plusMillis(expirationMs)))
				.signWith(signingKey)
				.compact();
	}

	/**
	 * Verifies a token (signature and expiration) and reads the user id it carries.
	 *
	 * @param token the compact JWT
	 * @return the user id
	 * @throws JwtException if the token is malformed, expired or wrongly signed
	 * @throws IllegalArgumentException if the token is empty or its subject is not an id
	 */
	public Long extractUserId(String token) {
		String subject = Jwts.parser()
				.verifyWith(signingKey)
				.build()
				.parseSignedClaims(token)
				.getPayload()
				.getSubject();
		return Long.valueOf(subject);
	}
}
