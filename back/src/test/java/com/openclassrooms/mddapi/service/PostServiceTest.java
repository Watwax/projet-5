package com.openclassrooms.mddapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.Captor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import com.openclassrooms.mddapi.dto.request.CreatePostRequest;
import com.openclassrooms.mddapi.dto.response.CommentDto;
import com.openclassrooms.mddapi.dto.response.PostDetailDto;
import com.openclassrooms.mddapi.dto.response.PostDto;
import com.openclassrooms.mddapi.exception.BadRequestException;
import com.openclassrooms.mddapi.exception.ResourceNotFoundException;
import com.openclassrooms.mddapi.exception.UnknownUserException;
import com.openclassrooms.mddapi.mapper.CommentMapper;
import com.openclassrooms.mddapi.mapper.PostMapper;
import com.openclassrooms.mddapi.model.Comment;
import com.openclassrooms.mddapi.model.Post;
import com.openclassrooms.mddapi.model.Topic;
import com.openclassrooms.mddapi.model.User;
import com.openclassrooms.mddapi.repository.CommentRepository;
import com.openclassrooms.mddapi.repository.PostRepository;
import com.openclassrooms.mddapi.repository.TopicRepository;
import com.openclassrooms.mddapi.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class PostServiceTest {

	private static final Long USER_ID = 42L;
	private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 1, 12, 0);

	@Mock
	private PostRepository postRepository;

	@Mock
	private TopicRepository topicRepository;

	@Mock
	private UserRepository userRepository;

	@Mock
	private CommentRepository commentRepository;

	@Spy
	private PostMapper postMapper = new PostMapper();

	@Spy
	private CommentMapper commentMapper = new CommentMapper();

	@InjectMocks
	private PostService postService;

	@Captor
	private ArgumentCaptor<Collection<Long>> topicIdsCaptor;

	@Captor
	private ArgumentCaptor<Sort> sortCaptor;

	private static Topic topic(Long id, String name) {
		Topic topic = new Topic();
		topic.setId(id);
		topic.setName(name);
		return topic;
	}

	private static User user(Long id, String username, Topic... subscriptions) {
		User user = new User();
		user.setId(id);
		user.setEmail(username + "@test.fr");
		user.setUsername(username);
		user.getSubscriptions().addAll(List.of(subscriptions));
		return user;
	}

	private static Post post(Long id, Topic topic, User author) {
		Post post = new Post();
		post.setId(id);
		post.setTitle("Titre " + id);
		post.setContent("Contenu " + id);
		post.setCreatedAt(NOW);
		post.setTopic(topic);
		post.setAuthor(author);
		return post;
	}

	// ---------- getFeed ----------

	@Test
	void getFeed_returnsPostsOfSubscribedTopics_newestFirstByDefault() {
		Topic java = topic(1L, "Java");
		Topic spring = topic(2L, "Spring");
		User bob = user(7L, "bob");
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user(USER_ID, "alice", java, spring)));
		when(postRepository.findByTopicIdIn(topicIdsCaptor.capture(), sortCaptor.capture()))
				.thenReturn(List.of(post(11L, spring, bob), post(10L, java, bob)));

		List<PostDto> feed = postService.getFeed(USER_ID, "desc");

		assertThat(topicIdsCaptor.getValue()).containsExactlyInAnyOrder(1L, 2L);
		assertThat(sortCaptor.getValue()).isEqualTo(Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
		assertThat(feed).containsExactly(
				new PostDto(11L, "Titre 11", "Contenu 11", NOW, "Spring", "bob"),
				new PostDto(10L, "Titre 10", "Contenu 10", NOW, "Java", "bob"));
	}

	@ParameterizedTest
	@NullSource
	@ValueSource(strings = { "desc", "DESC", "Desc" })
	void getFeed_nullOrDescIgnoringCase_sortsDescending(String sort) {
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user(USER_ID, "alice", topic(1L, "Java"))));
		when(postRepository.findByTopicIdIn(any(), sortCaptor.capture())).thenReturn(List.of());

		postService.getFeed(USER_ID, sort);

		assertThat(sortCaptor.getValue()).isEqualTo(Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by(Sort.Direction.DESC, "id")));
	}

	@ParameterizedTest
	@ValueSource(strings = { "asc", "ASC", "aSc" })
	void getFeed_ascIgnoringCase_sortsAscending(String sort) {
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user(USER_ID, "alice", topic(1L, "Java"))));
		when(postRepository.findByTopicIdIn(any(), sortCaptor.capture())).thenReturn(List.of());

		postService.getFeed(USER_ID, sort);

		assertThat(sortCaptor.getValue()).isEqualTo(Sort.by(Sort.Direction.ASC, "createdAt").and(Sort.by(Sort.Direction.ASC, "id")));
	}

	@ParameterizedTest
	@ValueSource(strings = { "", "up", "createdAt", "descending" })
	void getFeed_invalidSort_throwsBadRequest_beforeAnyRepositoryCall(String sort) {
		BadRequestException ex = assertThrows(BadRequestException.class, () -> postService.getFeed(USER_ID, sort));

		assertThat(ex.getMessage()).isEqualTo("Le tri doit valoir « asc » ou « desc »");
		verifyNoInteractions(userRepository, postRepository);
	}

	@Test
	void getFeed_noSubscription_returnsEmptyList_withoutQueryingPosts() {
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.of(user(USER_ID, "alice")));

		assertThat(postService.getFeed(USER_ID, "desc")).isEmpty();
		verifyNoInteractions(postRepository);
	}

	@Test
	void getFeed_unknownUser_throwsUnknownUserException() {
		when(userRepository.findWithSubscriptionsById(USER_ID)).thenReturn(Optional.empty());

		assertThrows(UnknownUserException.class, () -> postService.getFeed(USER_ID, "desc"));
		verifyNoInteractions(postRepository);
	}

	// ---------- create ----------

	@Test
	void create_setsCurrentUserAsAuthorAndTopic_andReturnsSavedPost() {
		User alice = user(USER_ID, "alice");
		Topic java = topic(1L, "Java");
		when(userRepository.findById(USER_ID)).thenReturn(Optional.of(alice));
		when(topicRepository.findById(1L)).thenReturn(Optional.of(java));
		when(postRepository.saveAndFlush(any(Post.class))).thenAnswer(invocation -> {
			Post post = invocation.getArgument(0);
			post.setId(100L);
			post.setCreatedAt(NOW); // what @CreationTimestamp does on flush
			return post;
		});

		PostDto dto = postService.create(USER_ID, new CreatePostRequest(1L, "  Mon titre ", " Mon contenu "));

		ArgumentCaptor<Post> captor = ArgumentCaptor.forClass(Post.class);
		verify(postRepository).saveAndFlush(captor.capture());
		Post saved = captor.getValue();
		assertThat(saved.getAuthor()).isSameAs(alice);
		assertThat(saved.getTopic()).isSameAs(java);
		assertThat(saved.getTitle()).isEqualTo("Mon titre");
		assertThat(saved.getContent()).isEqualTo("Mon contenu");
		assertThat(dto).isEqualTo(new PostDto(100L, "Mon titre", "Mon contenu", NOW, "Java", "alice"));
	}

	@Test
	void create_unknownTopic_throwsResourceNotFound_andSavesNothing() {
		when(userRepository.findById(USER_ID)).thenReturn(Optional.of(user(USER_ID, "alice")));
		when(topicRepository.findById(99L)).thenReturn(Optional.empty());

		ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
				() -> postService.create(USER_ID, new CreatePostRequest(99L, "Titre", "Contenu")));

		assertThat(ex.getMessage()).isEqualTo("Thème introuvable");
		verify(postRepository, never()).saveAndFlush(any());
	}

	@Test
	void create_unknownUser_throwsUnknownUserException_andSavesNothing() {
		when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

		assertThrows(UnknownUserException.class,
				() -> postService.create(USER_ID, new CreatePostRequest(1L, "Titre", "Contenu")));
		verifyNoInteractions(postRepository, topicRepository);
	}

	// ---------- getPost ----------

	@Test
	void getPost_returnsPostWithItsComments() {
		Topic java = topic(1L, "Java");
		User alice = user(USER_ID, "alice");
		User bob = user(7L, "bob");
		Comment comment = new Comment();
		comment.setId(5L);
		comment.setContent("Bravo");
		comment.setCreatedAt(NOW);
		comment.setAuthor(bob);
		when(postRepository.findWithTopicAndAuthorById(10L)).thenReturn(Optional.of(post(10L, java, alice)));
		when(commentRepository.findByPostIdOrderByCreatedAtAscIdAsc(10L)).thenReturn(List.of(comment));

		PostDetailDto dto = postService.getPost(10L);

		assertThat(dto).isEqualTo(new PostDetailDto(10L, "Titre 10", "Contenu 10", NOW, "Java", "alice",
				List.of(new CommentDto(5L, "Bravo", NOW, "bob"))));
	}

	@Test
	void getPost_withoutComment_returnsEmptyCommentList() {
		when(postRepository.findWithTopicAndAuthorById(10L))
				.thenReturn(Optional.of(post(10L, topic(1L, "Java"), user(USER_ID, "alice"))));
		when(commentRepository.findByPostIdOrderByCreatedAtAscIdAsc(10L)).thenReturn(List.of());

		assertThat(postService.getPost(10L).comments()).isEmpty();
	}

	@Test
	void getPost_unknownPost_throwsResourceNotFound() {
		when(postRepository.findWithTopicAndAuthorById(99L)).thenReturn(Optional.empty());

		ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class, () -> postService.getPost(99L));

		assertThat(ex.getMessage()).isEqualTo("Article introuvable");
		verify(commentRepository, never()).findByPostIdOrderByCreatedAtAscIdAsc(anyLong());
	}
}
