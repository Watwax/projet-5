package com.openclassrooms.mddapi.dto.response;

import java.time.LocalDateTime;

/**
 * A comment of a post.
 *
 * @param id             comment id
 * @param content        text
 * @param createdAt      creation date, set by the server
 * @param authorUsername username of the author
 */
public record CommentDto(Long id, String content, LocalDateTime createdAt, String authorUsername) {
}
