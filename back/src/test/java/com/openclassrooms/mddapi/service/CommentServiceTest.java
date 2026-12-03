package com.openclassrooms.mddapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import com.openclassrooms.mddapi.dto.request.CreateCommentRequest;
import com.openclassrooms.mddapi.dto.response.CommentDto;
import com.openclassrooms.mddapi.exception.ResourceNotFoundException;
import com.openclassrooms.mddapi.exception.UnknownUserException;
import com.openclassrooms.mddapi.mapper.CommentMapper;
import com.openclassrooms.mddapi.model.Comment;
import com.openclassrooms.mddapi.model.Post;
import com.openclassrooms.mddapi.model.User;
import com.openclassrooms.mddapi.repository.CommentRepository;
import com.openclassrooms.mddapi.repository.PostRepository;
import com.openclassrooms.mddapi.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class CommentServiceTest {

	private static final Long USER_ID = 42L;
	private static final LocalDateTime NOW = LocalDateTime.of(2026, 3, 1, 12, 0);

	@Mock
	private CommentRepository commentRepository;

	@Mock
	private PostRepository postRepository;

	@Mock
	private UserRepository userRepository;

	@Spy
	private CommentMapper commentMapper = new CommentMapper();

	@InjectMocks
	private CommentService commentService;

	private static User alice() {
		User user = new User();
		user.setId(USER_ID);
		user.setEmail("alice@test.fr");
		user.setUsername("alice");
		return user;
	}

	@Test
	void addComment_setsCurrentUserAsAuthorAndPost_andReturnsSavedComment() {
		User alice = alice();
		Post post = new Post();
		post.setId(10L);
		when(userRepository.findById(USER_ID)).thenReturn(Optional.of(alice));
		when(postRepository.findById(10L)).thenReturn(Optional.of(post));
		when(commentRepository.saveAndFlush(any(Comment.class))).thenAnswer(invocation -> {
			Comment comment = invocation.getArgument(0);
			comment.setId(5L);
			comment.setCreatedAt(NOW); // what @CreationTimestamp does on flush
			return comment;
		});

		CommentDto dto = commentService.addComment(USER_ID, 10L, new CreateCommentRequest("  Bravo !  "));

		ArgumentCaptor<Comment> captor = ArgumentCaptor.forClass(Comment.class);
		verify(commentRepository).saveAndFlush(captor.capture());
		Comment saved = captor.getValue();
		assertThat(saved.getAuthor()).isSameAs(alice);
		assertThat(saved.getPost()).isSameAs(post);
		assertThat(saved.getContent()).isEqualTo("Bravo !");
		assertThat(dto).isEqualTo(new CommentDto(5L, "Bravo !", NOW, "alice"));
	}

	@Test
	void addComment_unknownPost_throwsResourceNotFound_andSavesNothing() {
		when(userRepository.findById(USER_ID)).thenReturn(Optional.of(alice()));
		when(postRepository.findById(99L)).thenReturn(Optional.empty());

		ResourceNotFoundException ex = assertThrows(ResourceNotFoundException.class,
				() -> commentService.addComment(USER_ID, 99L, new CreateCommentRequest("Bravo")));

		assertThat(ex.getMessage()).isEqualTo("Article introuvable");
		verify(commentRepository, never()).saveAndFlush(any());
	}

	@Test
	void addComment_unknownUser_throwsUnknownUserException_andSavesNothing() {
		when(userRepository.findById(USER_ID)).thenReturn(Optional.empty());

		assertThrows(UnknownUserException.class,
				() -> commentService.addComment(USER_ID, 10L, new CreateCommentRequest("Bravo")));
		verifyNoInteractions(commentRepository, postRepository);
	}
}
