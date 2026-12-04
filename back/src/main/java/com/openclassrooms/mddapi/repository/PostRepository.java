package com.openclassrooms.mddapi.repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.openclassrooms.mddapi.model.Post;

/**
 * Data access to the {@link Post} entity.
 */
public interface PostRepository extends JpaRepository<Post, Long> {

	/**
	 * Feed query: posts of the given topics, with topic and author fetched in the same query.
	 *
	 * @param topicIds ids of the topics followed by the user
	 * @param sort     order of the posts (by creation date)
	 * @return the matching posts
	 */
	@EntityGraph(attributePaths = { "topic", "author" })
	List<Post> findByTopicIdIn(Collection<Long> topicIds, Sort sort);

	/**
	 * Loads a post with its topic and author fetched in the same query.
	 *
	 * @param id post id
	 * @return the post, if it exists
	 */
	@EntityGraph(attributePaths = { "topic", "author" })
	Optional<Post> findWithTopicAndAuthorById(Long id);
}
