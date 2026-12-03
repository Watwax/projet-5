package com.openclassrooms.mddapi.dto.response;

import java.time.LocalDateTime;

/**
 * A post as listed in the feed (and returned on creation).
 *
 * @param id             post id
 * @param title          title
 * @param content        text
 * @param createdAt      creation date, set by the server
 * @param topicName      name of the post's topic
 * @param authorUsername username of the author
 */
public record PostDto(Long id, String title, String content, LocalDateTime createdAt, String topicName,
		String authorUsername) {
}
