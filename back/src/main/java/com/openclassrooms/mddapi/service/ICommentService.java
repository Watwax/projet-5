package com.openclassrooms.mddapi.service;

import com.openclassrooms.mddapi.dto.request.CreateCommentRequest;
import com.openclassrooms.mddapi.dto.response.CommentDto;

/**
 * Comments of posts.
 */
public interface ICommentService {

	/**
	 * Adds a comment to a post; the current user is the author and the date is set automatically.
	 *
	 * @param userId  id of the current user
	 * @param postId  id of the commented post
	 * @param request content of the comment
	 * @return the created comment
	 * @throws com.openclassrooms.mddapi.exception.ResourceNotFoundException if the post does not exist
	 * @throws com.openclassrooms.mddapi.exception.UnknownUserException if the user no longer exists
	 */
	CommentDto addComment(Long userId, Long postId, CreateCommentRequest request);
}
