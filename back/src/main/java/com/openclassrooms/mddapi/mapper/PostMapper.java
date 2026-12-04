package com.openclassrooms.mddapi.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.openclassrooms.mddapi.dto.request.CreatePostRequest;
import com.openclassrooms.mddapi.dto.response.CommentDto;
import com.openclassrooms.mddapi.dto.response.PostDetailDto;
import com.openclassrooms.mddapi.dto.response.PostDto;
import com.openclassrooms.mddapi.model.Post;

/**
 * Hand-written conversions between {@link Post} and its DTOs.
 */
@Component
public class PostMapper {

	/**
	 * Converts a post to its feed (summary) form.
	 *
	 * @param post the post, with its topic and author loaded
	 * @return the feed DTO
	 */
	public PostDto toDto(Post post) {
		return new PostDto(post.getId(), post.getTitle(), post.getContent(), post.getCreatedAt(),
				post.getTopic() != null ? post.getTopic().getName() : null,
				post.getAuthor() != null ? post.getAuthor().getUsername() : null);
	}

	/**
	 * Converts a list of posts, keeping their order.
	 *
	 * @param posts the posts, with their topic and author loaded
	 * @return the feed DTOs, in the same order
	 */
	public List<PostDto> toDtos(List<Post> posts) {
		return posts.stream().map(this::toDto).toList();
	}

	/**
	 * Converts a post and its comments to the detail form.
	 *
	 * @param post     the post, with its topic and author loaded
	 * @param comments its comments, already converted
	 * @return the detail DTO
	 */
	public PostDetailDto toDetailDto(Post post, List<CommentDto> comments) {
		PostDto dto = toDto(post);
		return new PostDetailDto(dto.id(), dto.title(), dto.content(), dto.createdAt(), dto.topicName(),
				dto.authorUsername(), comments);
	}

	/**
	 * Builds a new post from the request. Topic, author and date are set by the service and
	 * Hibernate, never taken from the client.
	 *
	 * @param request the creation request
	 * @return a post without id, topic, author nor date
	 */
	public Post toEntity(CreatePostRequest request) {
		Post post = new Post();
		post.setTitle(request.title().trim());
		post.setContent(request.content().trim());
		return post;
	}
}
