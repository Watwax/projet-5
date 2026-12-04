package com.openclassrooms.mddapi.mapper;

import org.springframework.stereotype.Component;

import com.openclassrooms.mddapi.dto.response.TopicDto;
import com.openclassrooms.mddapi.model.Topic;

/**
 * Hand-written conversions between {@link Topic} and its DTO.
 */
@Component
public class TopicMapper {

	/**
	 * Converts a topic for the current user.
	 *
	 * @param topic      the topic
	 * @param subscribed whether the current user follows it
	 * @return the DTO
	 */
	public TopicDto toDto(Topic topic, boolean subscribed) {
		return new TopicDto(topic.getId(), topic.getName(), topic.getDescription(), subscribed);
	}
}
