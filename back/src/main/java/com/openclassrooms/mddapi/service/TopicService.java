package com.openclassrooms.mddapi.service;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.openclassrooms.mddapi.dto.response.TopicDto;
import com.openclassrooms.mddapi.exception.ResourceNotFoundException;
import com.openclassrooms.mddapi.exception.UnknownUserException;
import com.openclassrooms.mddapi.mapper.TopicMapper;
import com.openclassrooms.mddapi.model.Topic;
import com.openclassrooms.mddapi.model.User;
import com.openclassrooms.mddapi.repository.TopicRepository;
import com.openclassrooms.mddapi.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Topic list with the subscription state of the current user, and idempotent (un)subscription.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TopicService implements ITopicService {


	private final TopicRepository topicRepository;
	private final UserRepository userRepository;
	private final TopicMapper topicMapper;

	@Override
	@Transactional(readOnly = true)
	public List<TopicDto> getTopics(Long userId) {
		Set<Long> subscribedIds = loadUser(userId).getSubscriptions().stream()
				.map(Topic::getId)
				.collect(Collectors.toSet());
		return topicRepository.findAll(Sort.by("id")).stream()
				.map(topic -> topicMapper.toDto(topic, subscribedIds.contains(topic.getId())))
				.toList();
	}

	@Override
	@Transactional
	public void subscribe(Long userId, Long topicId) {
		User user = loadUser(userId);
		Topic topic = topicRepository.findById(topicId)
				.orElseThrow(ResourceNotFoundException::topic);
		boolean alreadySubscribed = user.getSubscriptions().stream().anyMatch(t -> t.getId().equals(topicId));
		if (!alreadySubscribed) {
			user.getSubscriptions().add(topic);
			log.info("User {} subscribed to topic {}", userId, topicId);
		}
	}

	@Override
	@Transactional
	public void unsubscribe(Long userId, Long topicId) {
		User user = loadUser(userId);
		if (!topicRepository.existsById(topicId)) {
			throw ResourceNotFoundException.topic();
		}
		if (user.getSubscriptions().removeIf(t -> t.getId().equals(topicId))) {
			log.info("User {} unsubscribed from topic {}", userId, topicId);
		}
	}

	private User loadUser(Long userId) {
		return userRepository.findWithSubscriptionsById(userId).orElseThrow(UnknownUserException::new);
	}
}
