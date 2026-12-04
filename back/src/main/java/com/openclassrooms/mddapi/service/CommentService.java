package com.openclassrooms.mddapi.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Comments of a post: author and date are set by the server.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CommentService implements ICommentService {

	private final CommentRepository commentRepository;
	private final PostRepository postRepository;
	private final UserRepository userRepository;
	private final CommentMapper commentMapper;

	@Override
	@Transactional
	public CommentDto addComment(Long userId, Long postId, CreateCommentRequest request) {
		User author = userRepository.findById(userId).orElseThrow(UnknownUserException::new);
		Post post = postRepository.findById(postId)
				.orElseThrow(ResourceNotFoundException::post);
		Comment comment = commentMapper.toEntity(request);
		comment.setPost(post);
		comment.setAuthor(author);
		Comment saved = commentRepository.saveAndFlush(comment); // flush: fills createdAt
		log.info("User {} commented post {} (comment {})", userId, postId, saved.getId());
		return commentMapper.toDto(saved);
	}
}
