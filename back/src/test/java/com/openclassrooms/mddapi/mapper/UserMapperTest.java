package com.openclassrooms.mddapi.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.openclassrooms.mddapi.dto.request.RegisterRequest;
import com.openclassrooms.mddapi.model.User;

class UserMapperTest {

	private final UserMapper mapper = new UserMapper();

	@Test
	void toEntity_copiesEmailAndUsername() {
		User user = mapper.toEntity(new RegisterRequest("alice@test.fr", "alice", "Abcdef1!"));

		assertThat(user.getEmail()).isEqualTo("alice@test.fr");
		assertThat(user.getUsername()).isEqualTo("alice");
	}

	@Test
	void toEntity_trimsEmailAndUsername() {
		User user = mapper.toEntity(new RegisterRequest("  alice@test.fr \t", "  alice  ", "Abcdef1!"));

		assertThat(user.getEmail()).isEqualTo("alice@test.fr");
		assertThat(user.getUsername()).isEqualTo("alice");
	}

	@Test
	void toEntity_neverCopiesPasswordNorId() {
		User user = mapper.toEntity(new RegisterRequest("alice@test.fr", "alice", "Abcdef1!"));

		assertThat(user.getPassword()).isNull();
		assertThat(user.getId()).isNull();
		assertThat(user.getSubscriptions()).isEmpty();
	}
}
