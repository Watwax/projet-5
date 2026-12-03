package com.openclassrooms.mddapi.dto.response;

/**
 * A topic as seen by the current user.
 *
 * @param id          topic id
 * @param name        topic name
 * @param description topic description
 * @param subscribed  whether the current user follows this topic
 */
public record TopicDto(Long id, String name, String description, boolean subscribed) {
}
