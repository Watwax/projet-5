package com.openclassrooms.mddapi.service;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.openclassrooms.mddapi.dto.request.CreatePostRequest;
import com.openclassrooms.mddapi.dto.response.PostDetailDto;
import com.openclassrooms.mddapi.dto.response.PostDto;
import com.openclassrooms.mddapi.exception.BadRequestException;
import com.openclassrooms.mddapi.exception.ResourceNotFoundException;
import com.openclassrooms.mddapi.exception.UnknownUserException;
import com.openclassrooms.mddapi.mapper.CommentMapper;
import com.openclassrooms.mddapi.mapper.PostMapper;
import com.openclassrooms.mddapi.model.Post;
import com.openclassrooms.mddapi.model.Topic;
import com.openclassrooms.mddapi.model.User;
import com.openclassrooms.mddapi.repository.CommentRepository;
import com.openclassrooms.mddapi.repository.PostRepository;
import com.openclassrooms.mddapi.repository.TopicRepository;
import com.openclassrooms.mddapi.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Service
@RequiredArgsConstructor
public class PostService implements IPostService {

	static final String POST_NOT_FOUND = "Article introuvable";

	private final PostRepository postRepository;
	private final TopicRepository topicRepository;
	private final UserRepository userRepository;
	private final CommentRepository commentRepository;
	private final PostMapper postMapper;
	private final CommentMapper commentMapper;

	@Override
	@Transactional(readOnly = true)
	public List<PostDto> getFeed(Long userId, String sort) {
		Sort.Direction direction = parseDirection(sort);
		List<Long> topicIds = userRepository.findWithSubscriptionsById(userId)
				.orElseThrow(UnknownUserException::new)
				.getSubscriptions().stream()
				.map(Topic::getId)
				.toList();
		if (topicIds.isEmpty()) {
			return List.of();
		}
		// The id breaks ties between posts created in the same instant.
		Sort order = Sort.by(direction, "createdAt").and(Sort.by(direction, "id"));
		return postMapper.toDtos(postRepository.findByTopicIdIn(topicIds, order));
	}

	@Override
	@Transactional
	public PostDto create(Long userId, CreatePostRequest request) {
		User author = userRepository.findById(userId).orElseThrow(UnknownUserException::new);
		Topic topic = topicRepository.findById(request.topicId())
				.orElseThrow(() -> new ResourceNotFoundException(TopicService.TOPIC_NOT_FOUND));
		Post post = postMapper.toEntity(request);
		post.setTopic(topic);
		post.setAuthor(author);
		Post saved = postRepository.saveAndFlush(post); // flush: fills createdAt
		log.info("User {} created post {} in topic {}", userId, saved.getId(), topic.getId());
		return postMapper.toDto(saved);
	}

	@Override
	@Transactional(readOnly = true)
	public PostDetailDto getPost(Long postId) {
		Post post = postRepository.findWithTopicAndAuthorById(postId)
				.orElseThrow(() -> new ResourceNotFoundException(POST_NOT_FOUND));
		return postMapper.toDetailDto(post,
				commentMapper.toDtos(commentRepository.findByPostIdOrderByCreatedAtAscIdAsc(postId)));
	}

	private static Sort.Direction parseDirection(String sort) {
		if (sort == null || sort.equalsIgnoreCase("desc")) {
			return Sort.Direction.DESC;
		}
		if (sort.equalsIgnoreCase("asc")) {
			return Sort.Direction.ASC;
		}
		throw new BadRequestException("Le tri doit valoir « asc » ou « desc »");
	}
}
