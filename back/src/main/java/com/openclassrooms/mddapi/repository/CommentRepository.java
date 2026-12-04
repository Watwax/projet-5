package com.openclassrooms.mddapi.repository;

import java.util.List;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.openclassrooms.mddapi.model.Comment;

/**
 * Data access to the {@link Comment} entity.
 */
public interface CommentRepository extends JpaRepository<Comment, Long> {

	/**
	 * Comments of a post, oldest first (ties broken by id), with their author fetched in the same query.
	 *
	 * @param postId post id
	 * @return the comments, possibly empty
	 */
	@EntityGraph(attributePaths = "author")
	List<Comment> findByPostIdOrderByCreatedAtAscIdAsc(Long postId);
}
