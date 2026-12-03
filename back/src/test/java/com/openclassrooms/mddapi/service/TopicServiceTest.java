package com.openclassrooms.mddapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.anyLong;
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
import org.springframework.data.domain.Sort;

import com.openclassrooms.mddapi.dto.response.TopicDto;
import com.openclassrooms.mddapi.exception.ResourceNotFoundException;
import com.openclassrooms.mddapi.exception.UnknownUserException;
import com.openclassrooms.mddapi.mapper.TopicMapper;
import com.openclassrooms.mddapi.model.Topic;
import com.openclassrooms.mddapi.model.User;
import com.openclassrooms.mddapi.repository.TopicRepository;
import com.openclassrooms.mddapi.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class TopicServiceTest {

	private static final Long USER_ID = 42L;

	@Mock
	private TopicRepository topicRepository;

	@Mock
	private UserRepository userRepository;

	@Spy
	private TopicMapper topicMapper = new TopicMapper();

	@InjectMocks
	private TopicService topicService;

	private static Topic topic(Long id, String name) {
		Topic topic = new Topic();
		topic.setId(id);
		topic.setName(name);
		topic.setDescription("Description " + name);
		return topic;
	}

	private static User user(Topic... subscriptions) {
		User user = new User();
		user.setId(USER_ID);
		user.setEmail("alice@test.fr");
		user.setUsername("alice");
		user.getSubscriptions().addAll(List.of(subscriptions));
		return user;
	}

	// ---------- getTopics ----------

	@Test
	void getTopics_returnsAllTopicsWithSubscribedFlag() {
		Topic java = topic(1L, "Java");
		Topic spring = topic(2L, "Spring");
		Topic angular = topic(3L, "Angular");
		// a distinct instance with the same id: the flag must rely on the id, not on identity
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user(topic(2L, "Spring"))));
		when(topicRepository.findAll(Sort.by("id"))).thenReturn(List.of(java, spring, angular));

		List<TopicDto> topics = topicService.getTopics(USER_ID);

		assertThat(topics).containsExactly(
				new TopicDto(1L, "Java", "Description Java", false),
				new TopicDto(2L, "Spring", "Description Spring", true),
				new TopicDto(3L, "Angular", "Description Angular", false));
	}

	@Test
	void getTopics_noTopic_returnsEmptyList() {
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user()));
		when(topicRepository.findAll(Sort.by("id"))).thenReturn(List.of());

		assertThat(topicService.getTopics(USER_ID)).isEmpty();
	}

	@Test
	void getTopics_unknownUser_throwsUnknownUserException() {
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.empty());

		assertThrows(UnknownUserException.class, () -> topicService.getTopics(USER_ID));
		verifyNoInteractions(topicRepository);
	}

	// ---------- subscribe ----------

	@Test
	void subscribe_addsTopicToSubscriptions() {
		User user = user();
		Topic java = topic(1L, "Java");
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user));
		when(topicRepository.findById(1L)).thenReturn(Optional.of(java));

		topicService.subscribe(USER_ID, 1L);

		assertThat(user.getSubscriptions()).containsExactly(java);
	}

	@Test
	void subscribe_alreadySubscribed_isIdempotent() {
		Topic subscribed = topic(1L, "Java");
		User user = user(subscribed);
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user));
		// another instance with the same id, as a new persistence context could return
		when(topicRepository.findById(1L)).thenReturn(Optional.of(topic(1L, "Java")));

		topicService.subscribe(USER_ID, 1L);

		assertThat(user.getSubscriptions()).containsExactly(subscribed);
	}

	@Test
	void subscribe_unknownTopic_throwsResourceNotFound() {
		User user = user();
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user));
		when(topicRepository.findById(99L)).thenReturn(Optional.empty());

		ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
				() -> topicService.subscribe(USER_ID, 99L));

		assertThat(ex.getMessage()).isEqualTo("Thème introuvable");
		assertThat(user.getSubscriptions()).isEmpty();
	}

	@Test
	void subscribe_unknownUser_throwsUnknownUserException() {
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.empty());

		assertThrows(UnknownUserException.class, () -> topicService.subscribe(USER_ID, 1L));
		verifyNoInteractions(topicRepository);
	}

	// ---------- unsubscribe ----------

	@Test
	void unsubscribe_removesTopicFromSubscriptions() {
		Topic java = topic(1L, "Java");
		Topic spring = topic(2L, "Spring");
		User user = user(java, spring);
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user));
		when(topicRepository.existsById(1L)).thenReturn(true);

		topicService.unsubscribe(USER_ID, 1L);

		assertThat(user.getSubscriptions()).containsExactly(spring);
	}

	@Test
	void unsubscribe_notSubscribed_isIdempotent() {
		Topic spring = topic(2L, "Spring");
		User user = user(spring);
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user));
		when(topicRepository.existsById(1L)).thenReturn(true);

		topicService.unsubscribe(USER_ID, 1L);

		assertThat(user.getSubscriptions()).containsExactly(spring);
	}

	@Test
	void unsubscribe_unknownTopic_throwsResourceNotFound() {
		Topic java = topic(1L, "Java");
		User user = user(java);
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user));
		when(topicRepository.existsById(99L)).thenReturn(false);

		ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
				() -> topicService.unsubscribe(USER_ID, 99L));

		assertThat(ex.getMessage()).isEqualTo("Thème introuvable");
		assertThat(user.getSubscriptions()).containsExactly(java);
	}

	@Test
	void unsubscribe_unknownUser_throwsUnknownUserException() {
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.empty());

		assertThrows(UnknownUserException.class, () -> topicService.unsubscribe(USER_ID, 1L));
		verify(topicRepository, never()).existsById(anyLong());
	}
}
