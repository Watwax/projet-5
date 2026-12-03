package com.openclassrooms.mddapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.openclassrooms.mddapi.dto.request.UpdateProfileRequest;
import com.openclassrooms.mddapi.dto.response.TopicDto;
import com.openclassrooms.mddapi.dto.response.UserProfileDto;
import com.openclassrooms.mddapi.exception.BadRequestException;
import com.openclassrooms.mddapi.exception.ConflictException;
import com.openclassrooms.mddapi.exception.UnknownUserException;
import com.openclassrooms.mddapi.mapper.TopicMapper;
import com.openclassrooms.mddapi.mapper.UserMapper;
import com.openclassrooms.mddapi.model.Topic;
import com.openclassrooms.mddapi.model.User;
import com.openclassrooms.mddapi.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

	private static final Long USER_ID = 42L;
	private static final String OLD_HASH = "$2a$10$oldhash";
	private static final String NEW_HASH = "$2a$10$newhash";

	@Mock
	private UserRepository userRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Spy
	private UserMapper userMapper = new UserMapper();

	@Spy
	private TopicMapper topicMapper = new TopicMapper();

	@InjectMocks
	private UserService userService;

	private static Topic topic(Long id, String name) {
		Topic topic = new Topic();
		topic.setId(id);
		topic.setName(name);
		topic.setDescription("Description " + name);
		return topic;
	}

	private static User alice(Topic... subscriptions) {
		User user = new User();
		user.setId(USER_ID);
		user.setEmail("alice@test.fr");
		user.setUsername("alice");
		user.setPassword(OLD_HASH);
		user.getSubscriptions().addAll(List.of(subscriptions));
		return user;
	}

	// ---------- getProfile ----------

	@Test
	void getProfile_returnsUserWithSubscriptionsSortedById_allFlaggedSubscribed() {
		when(userRepository.findWithSubscriptionsById(USER_ID))
				.thenReturn(Optional.of(alice(topic(3L, "Angular"), topic(1L, "Java"), topic(2L, "Spring"))));

		UserProfileDto profile = userService.getProfile(USER_ID);

		assertThat(profile.id()).isEqualTo(USER_ID);
		assertThat(profile.email()).isEqualTo("alice@test.fr");
		assertThat(profile.username()).isEqualTo("alice");
		assertThat(profile.subscriptions()).containsExactly(
				new TopicDto(1L, "Java", "Description Java", true),
				new TopicDto(2L, "Spring", "Description Spring", true),
				new TopicDto(3L, "Angular", "Description Angular", true));
	}

	@Test
	void getProfile_noSubscription_returnsEmptyList() {
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(alice()));

		assertThat(userService.getProfile(USER_ID).subscriptions()).isEmpty();
	}

	@Test
	void getProfile_unknownUser_throwsUnknownUserException() {
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.empty());

		assertThrows(UnknownUserException.class, () -> userService.getProfile(USER_ID));
	}

	// ---------- updateProfile ----------

	@Test
	void updateProfile_withPassword_updatesEverything_andHashesPassword() {
		User user = alice(topic(1L, "Java"));
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user));
		when(userRepository.existsByEmailAndIdNot("new@test.fr", USER_ID)).thenReturn(false);
		when(userRepository.existsByUsernameAndIdNot("newalice", USER_ID)).thenReturn(false);
		when(passwordEncoder.encode("Newpass1!")).thenReturn(NEW_HASH);

		UserProfileDto profile = userService.updateProfile(USER_ID,
				new UpdateProfileRequest("  new@test.fr ", " newalice ", "Newpass1!"));

		verify(userRepository).saveAndFlush(user);
		assertThat(user.getEmail()).isEqualTo("new@test.fr");
		assertThat(user.getUsername()).isEqualTo("newalice");
		assertThat(user.getPassword()).isEqualTo(NEW_HASH);
		assertThat(profile).isEqualTo(new UserProfileDto(USER_ID, "new@test.fr", "newalice",
				List.of(new TopicDto(1L, "Java", "Description Java", true))));
	}

	@Test
	void updateProfile_nullPassword_keepsPasswordUnchanged() {
		User user = alice();
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user));
		when(userRepository.existsByEmailAndIdNot("new@test.fr", USER_ID)).thenReturn(false);
		when(userRepository.existsByUsernameAndIdNot("alice", USER_ID)).thenReturn(false);

		userService.updateProfile(USER_ID, new UpdateProfileRequest("new@test.fr", "alice", null));

		verifyNoInteractions(passwordEncoder);
		verify(userRepository).saveAndFlush(user);
		assertThat(user.getPassword()).isEqualTo(OLD_HASH);
		assertThat(user.getEmail()).isEqualTo("new@test.fr");
	}

	@Test
	void updateProfile_sameEmailAndUsername_isAllowed() {
		User user = alice();
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user));
		// the check excludes the current user: their own email and username are not a conflict
		when(userRepository.existsByEmailAndIdNot("alice@test.fr", USER_ID)).thenReturn(false);
		when(userRepository.existsByUsernameAndIdNot("alice", USER_ID)).thenReturn(false);

		UserProfileDto profile = userService.updateProfile(USER_ID,
				new UpdateProfileRequest("alice@test.fr", "alice", null));

		assertThat(profile.email()).isEqualTo("alice@test.fr");
		verify(userRepository).saveAndFlush(user);
	}

	@Test
	void updateProfile_emailTakenByAnotherUser_throwsConflict_andChangesNothing() {
		User user = alice();
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user));
		when(userRepository.existsByEmailAndIdNot("bob@test.fr", USER_ID)).thenReturn(true);

		ConflictException ex = assertThrows(ConflictException.class, () -> userService.updateProfile(USER_ID,
				new UpdateProfileRequest("bob@test.fr", "alice", "Newpass1!")));

		assertThat(ex.getMessage()).isEqualTo("Cet e-mail est déjà utilisé");
		assertThat(user.getEmail()).isEqualTo("alice@test.fr");
		assertThat(user.getPassword()).isEqualTo(OLD_HASH);
		verify(userRepository, never()).saveAndFlush(any());
		verifyNoInteractions(passwordEncoder);
	}

	@Test
	void updateProfile_usernameTakenByAnotherUser_throwsConflict_andChangesNothing() {
		User user = alice();
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user));
		when(userRepository.existsByEmailAndIdNot("alice@test.fr", USER_ID)).thenReturn(false);
		when(userRepository.existsByUsernameAndIdNot("bob", USER_ID)).thenReturn(true);

		ConflictException ex = assertThrows(ConflictException.class, () -> userService.updateProfile(USER_ID,
				new UpdateProfileRequest("alice@test.fr", "bob", null)));

		assertThat(ex.getMessage()).isEqualTo("Ce nom d'utilisateur est déjà utilisé");
		assertThat(user.getUsername()).isEqualTo("alice");
		verify(userRepository, never()).saveAndFlush(any());
	}

	@Test
	void updateProfile_passwordOver72Bytes_throwsBadRequest_andChangesNothing() {
		User user = alice();
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user));
		when(userRepository.existsByEmailAndIdNot("new@test.fr", USER_ID)).thenReturn(false);
		when(userRepository.existsByUsernameAndIdNot("alice", USER_ID)).thenReturn(false);
		String tooLong = "Ab1!" + "é".repeat(60); // 64 characters, 124 UTF-8 bytes

		BadRequestException ex = assertThrows(BadRequestException.class, () -> userService.updateProfile(USER_ID,
				new UpdateProfileRequest("new@test.fr", "alice", tooLong)));

		assertThat(ex.getMessage()).isEqualTo("Le mot de passe est trop long");
		assertThat(user.getEmail()).isEqualTo("alice@test.fr");
		assertThat(user.getPassword()).isEqualTo(OLD_HASH);
		verify(passwordEncoder, never()).encode(anyString());
		verify(userRepository, never()).saveAndFlush(any());
	}

	@Test
	void updateProfile_unknownUser_throwsUnknownUserException() {
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.empty());

		assertThrows(UnknownUserException.class, () -> userService.updateProfile(USER_ID,
				new UpdateProfileRequest("new@test.fr", "alice", null)));
		verify(userRepository, never()).saveAndFlush(any());
	}
}
