package com.openclassrooms.mddapi.service;

import java.util.List;

import com.openclassrooms.mddapi.dto.response.TopicDto;

/**
 * Topics and subscriptions.
 */
public interface ITopicService {

	/**
	 * Lists every topic, telling for each one whether the user follows it.
	 *
	 * @param userId id of the current user
	 * @return all the topics
	 * @throws com.openclassrooms.mddapi.exception.UnknownUserException if the user no longer exists
	 */
	List<TopicDto> getTopics(Long userId);

	/**
	 * Subscribes the user to a topic. Idempotent: subscribing twice is not an error.
	 *
	 * @param userId  id of the current user
	 * @param topicId id of the topic
	 * @throws com.openclassrooms.mddapi.exception.ResourceNotFoundException if the topic does not exist
	 * @throws com.openclassrooms.mddapi.exception.UnknownUserException if the user no longer exists
	 */
	void subscribe(Long userId, Long topicId);

	/**
	 * Unsubscribes the user from a topic. Idempotent: unsubscribing from a topic that is not
	 * followed is not an error.
	 *
	 * @param userId  id of the current user
	 * @param topicId id of the topic
	 * @throws com.openclassrooms.mddapi.exception.ResourceNotFoundException if the topic does not exist
	 * @throws com.openclassrooms.mddapi.exception.UnknownUserException if the user no longer exists
	 */
	void unsubscribe(Long userId, Long topicId);
}
