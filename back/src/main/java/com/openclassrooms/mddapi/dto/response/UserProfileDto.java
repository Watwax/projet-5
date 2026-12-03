package com.openclassrooms.mddapi.dto.response;

import java.util.List;

/**
 * Profile of the current user (never contains the password).
 *
 * @param id            user id
 * @param email         email
 * @param username      username
 * @param subscriptions topics the user follows (all with {@code subscribed = true})
 */
public record UserProfileDto(Long id, String email, String username, List<TopicDto> subscriptions) {
}
