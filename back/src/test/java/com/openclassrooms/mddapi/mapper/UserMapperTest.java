package com.openclassrooms.mddapi.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.openclassrooms.mddapi.dto.request.RegisterRequest;
import com.openclassrooms.mddapi.dto.response.TopicDto;
import com.openclassrooms.mddapi.dto.response.UserProfileDto;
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

	@Test
	void toProfileDto_copiesIdEmailUsernameAndSubscriptions_butNotPassword() {
		User user = new User();
		user.setId(42L);
		user.setEmail("alice@test.fr");
		user.setUsername("alice");
		user.setPassword("$2a$10$hash");
		List<TopicDto> subscriptions = List.of(new TopicDto(1L, "Java", "desc", true));

		UserProfileDto dto = mapper.toProfileDto(user, subscriptions);

		assertThat(dto).isEqualTo(new UserProfileDto(42L, "alice@test.fr", "alice", subscriptions));
		assertThat(dto.toString()).doesNotContain("$2a$10$hash");
	}

	@Test
	void toProfileDto_noSubscription() {
		User user = new User();
		user.setId(1L);
		user.setEmail("bob@test.fr");
		user.setUsername("bob");

		UserProfileDto dto = mapper.toProfileDto(user, List.of());

		assertThat(dto.subscriptions()).isEmpty();
		assertThat(dto.email()).isEqualTo("bob@test.fr");
	}
}
