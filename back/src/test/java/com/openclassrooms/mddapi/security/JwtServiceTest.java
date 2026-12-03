package com.openclassrooms.mddapi.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Date;

import org.junit.jupiter.api.Test;

import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;

class JwtServiceTest {

	private static final String SECRET = "dGVzdC1vbmx5LWp3dC1zZWNyZXQta2V5LWZvci1tZGQtYXBpLTEyMzQ1Njc4OTA=";
	private static final String OTHER_SECRET = "YW5vdGhlci10ZXN0LW9ubHktand0LXNlY3JldC1rZXktZm9yLW1kZC1hcGk=";

	private final JwtService jwtService = new JwtService(SECRET, 3_600_000);

	@Test
	void generateToken_thenExtractUserId_returnsSameId() {
		String token = jwtService.generateToken(42L);

		assertThat(token).isNotBlank();
		assertThat(jwtService.extractUserId(token)).isEqualTo(42L);
	}

	@Test
	void generateToken_subjectIsUserId_andExpirationIsSet() {
		String token = jwtService.generateToken(7L);

		var claims = Jwts.parser().verifyWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET))).build()
				.parseSignedClaims(token).getPayload();
		assertThat(claims.getSubject()).isEqualTo("7");
		assertThat(claims.getIssuedAt()).isNotNull();
		assertThat(claims.getExpiration()).isAfter(claims.getIssuedAt());
		assertThat(claims.getExpiration().getTime() - claims.getIssuedAt().getTime()).isEqualTo(3_600_000L);
	}

	@Test
	void extractUserId_tokenSignedWithAnotherKey_throws() {
		String foreign = new JwtService(OTHER_SECRET, 3_600_000).generateToken(42L);

		assertThrows(JwtException.class, () -> jwtService.extractUserId(foreign));
	}

	@Test
	void extractUserId_tamperedPayload_throws() {
		String token = jwtService.generateToken(42L);
		String[] parts = token.split("\\.");
		String forgedPayload = java.util.Base64.getUrlEncoder().withoutPadding()
				.encodeToString("{\"sub\":\"1\"}".getBytes());
		String tampered = parts[0] + "." + forgedPayload + "." + parts[2];

		assertThrows(JwtException.class, () -> jwtService.extractUserId(tampered));
	}

	@Test
	void extractUserId_garbage_throws() {
		assertThrows(JwtException.class, () -> jwtService.extractUserId("not-a-jwt"));
	}

	@Test
	void extractUserId_empty_throwsIllegalArgument() {
		assertThrows(IllegalArgumentException.class, () -> jwtService.extractUserId(""));
	}

	@Test
	void extractUserId_nonNumericSubject_throwsIllegalArgument() {
		String token = Jwts.builder().subject("alice")
				.expiration(new Date(System.currentTimeMillis() + 60_000))
				.signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(SECRET))).compact();

		assertThrows(IllegalArgumentException.class, () -> jwtService.extractUserId(token));
	}

	@Test
	void extractUserId_expiredToken_throws() throws InterruptedException {
		JwtService shortLived = new JwtService(SECRET, 1);
		String token = shortLived.generateToken(42L);
		Thread.sleep(1_100); // JWT dates have a 1-second precision

		assertThrows(ExpiredJwtException.class, () -> shortLived.extractUserId(token));
	}

	@Test
	void constructor_zeroExpiration_rejected() {
		assertThrows(IllegalArgumentException.class, () -> new JwtService(SECRET, 0));
	}

	@Test
	void constructor_negativeExpiration_rejected() {
		assertThrows(IllegalArgumentException.class, () -> new JwtService(SECRET, -1));
	}

	@Test
	void constructor_tooShortKey_rejected() {
		// 16 bytes: below the 256 bits required by HMAC-SHA256
		assertThrows(JwtException.class, () -> new JwtService("MTIzNDU2Nzg5MDEyMzQ1Ng==", 3_600_000));
	}
}
