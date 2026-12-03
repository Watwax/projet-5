package com.openclassrooms.mddapi.dto.response;

import java.time.LocalDateTime;
import java.util.List;

/**
 * A post with its comments (oldest first).
 *
 * @param id             post id
 * @param title          title
 * @param content        text
 * @param createdAt      creation date, set by the server
 * @param topicName      name of the post's topic
 * @param authorUsername username of the author
 * @param comments       comments of the post
 */
public record PostDetailDto(Long id, String title, String content, LocalDateTime createdAt, String topicName,
		String authorUsername, List<CommentDto> comments) {
}
