package com.openclassrooms.mddapi.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.openclassrooms.mddapi.dto.request.CreateCommentRequest;
import com.openclassrooms.mddapi.dto.response.CommentDto;
import com.openclassrooms.mddapi.model.Comment;

/**
 * Hand-written conversions between {@link Comment} and its DTOs.
 */
@Component
public class CommentMapper {

	/**
	 * Converts one comment.
	 *
	 * @param comment the comment, with its author loaded
	 * @return the DTO
	 */
	public CommentDto toDto(Comment comment) {
		return new CommentDto(comment.getId(), comment.getContent(), comment.getCreatedAt(),
				comment.getAuthor() != null ? comment.getAuthor().getUsername() : null);
	}

	/**
	 * Converts a list of comments, keeping their order.
	 *
	 * @param comments the comments, with their author loaded
	 * @return the DTOs, in the same order
	 */
	public List<CommentDto> toDtos(List<Comment> comments) {
		return comments.stream().map(this::toDto).toList();
	}

	/**
	 * Builds a new comment from the request. Post, author and date are set by the service
	 * and Hibernate.
	 *
	 * @param request the creation request
	 * @return a comment without id, post, author nor date
	 */
	public Comment toEntity(CreateCommentRequest request) {
		Comment comment = new Comment();
		comment.setContent(request.content().trim());
		return comment;
	}
}
