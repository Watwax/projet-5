package com.openclassrooms.mddapi.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.openclassrooms.mddapi.model.User;

/**
 * Data access to the {@link User} entity.
 */
public interface UserRepository extends JpaRepository<User, Long> {

	/** Registration: is the email already used? */
	boolean existsByEmail(String email);

	/** Registration: is the username already used? */
	boolean existsByUsername(String username);

	/** Profile update: is the email used by <b>another</b> account? */
	boolean existsByEmailAndIdNot(String email, Long id);

	/** Profile update: is the username used by <b>another</b> account? */
	boolean existsByUsernameAndIdNot(String username, Long id);

	/** Login lookup: the identifier is compared to both the email and the username. */
	Optional<User> findByEmailOrUsername(String email, String username);

	/** A user with their subscribed topics fetched in the same query. */
	@EntityGraph(attributePaths = "subscriptions")
	Optional<User> findWithSubscriptionsById(Long id);
}
