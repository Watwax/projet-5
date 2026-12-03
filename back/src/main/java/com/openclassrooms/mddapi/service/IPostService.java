package com.openclassrooms.mddapi.service;

import java.util.List;

import com.openclassrooms.mddapi.dto.request.CreatePostRequest;
import com.openclassrooms.mddapi.dto.response.PostDetailDto;
import com.openclassrooms.mddapi.dto.response.PostDto;

/**
 * Posts and the feed.
 */
public interface IPostService {

	/**
	 * Builds the user's feed: the posts of the topics they follow, sorted by creation date.
	 *
	 * @param userId id of the current user
	 * @param sort   {@code "desc"} (newest first) or {@code "asc"} (oldest first), case-insensitive
	 * @return the feed, empty if the user follows no topic
	 * @throws com.openclassrooms.mddapi.exception.BadRequestException if {@code sort} is neither value
	 * @throws com.openclassrooms.mddapi.exception.UnknownUserException if the user no longer exists
	 */
	List<PostDto> getFeed(Long userId, String sort);

	/**
	 * Creates a post; the current user is the author and the date is set automatically.
	 *
	 * @param userId  id of the current user
	 * @param request topic, title and content
	 * @return the created post
	 * @throws com.openclassrooms.mddapi.exception.ResourceNotFoundException if the topic does not exist
	 * @throws com.openclassrooms.mddapi.exception.UnknownUserException if the user no longer exists
	 */
	PostDto create(Long userId, CreatePostRequest request);

	/**
	 * Reads a post with its comments (oldest first).
	 *
	 * @param postId id of the post
	 * @return the post and its comments
	 * @throws com.openclassrooms.mddapi.exception.ResourceNotFoundException if the post does not exist
	 */
	PostDetailDto getPost(Long postId);
}
