package com.openclassrooms.mddapi.dto.request;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PasswordRulesTest {

	@Test
	void regex_acceptsValidPassword() {
		assertThat("Abcdef1!").matches(PasswordRules.REGEX);
	}

	/** One case per rule: too short, no digit, no lowercase, no uppercase, no special character. */
	@ParameterizedTest
	@ValueSource(strings = { "Abcde1!", "Abcdefg!", "ABCDEF1!", "abcdef1!", "Abcdefg1" })
	void regex_rejectsEachBrokenRule(String password) {
		assertThat(password).doesNotMatch(PasswordRules.REGEX);
	}

	@Test
	void fitsBcrypt_72AsciiBytes_true() {
		assertThat(PasswordRules.fitsBcrypt("a".repeat(72))).isTrue();
	}

	@Test
	void fitsBcrypt_73AsciiBytes_false() {
		assertThat(PasswordRules.fitsBcrypt("a".repeat(73))).isFalse();
	}

	@Test
	void fitsBcrypt_countsUtf8BytesNotCharacters() {
		assertThat(PasswordRules.fitsBcrypt("é".repeat(36))).isTrue();   // 36 chars, 72 bytes
		assertThat(PasswordRules.fitsBcrypt("é".repeat(37))).isFalse();  // 37 chars, 74 bytes
		assertThat(PasswordRules.fitsBcrypt("Ab1!" + "é".repeat(60))).isFalse(); // 64 chars, 124 bytes
	}

	@Test
	void fitsBcrypt_empty_true() {
		assertThat(PasswordRules.fitsBcrypt("")).isTrue();
	}
}
