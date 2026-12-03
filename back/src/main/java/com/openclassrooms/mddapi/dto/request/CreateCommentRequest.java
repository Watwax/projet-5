package com.openclassrooms.mddapi.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Body of {@code POST /api/posts/{id}/comments}. The author and the date are set by the server.
 *
 * @param content text of the comment
 */
public record CreateCommentRequest(

		@NotBlank(message = "Le commentaire est obligatoire")
		@Size(max = 2000, message = "Le commentaire ne doit pas dépasser 2 000 caractères")
		String content) {
}
