package com.openclassrooms.mddapi.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import com.openclassrooms.mddapi.model.User;

/**
 * Data access to the {@link User} entity.
 */
public interface UserRepository extends JpaRepository<User, Long> {

	/**
	 * Registration: is the email already used?
	 *
	 * @param email email to check
	 * @return {@code true} if an account already has it
	 */
	boolean existsByEmail(String email);

	/**
	 * Registration: is the username already used?
	 *
	 * @param username username to check
	 * @return {@code true} if an account already has it
	 */
	boolean existsByUsername(String username);

	/**
	 * Profile update: is the email used by <b>another</b> account?
	 *
	 * @param email email to check
	 * @param id    id of the account being updated (excluded from the check)
	 * @return {@code true} if another account already has it
	 */
	boolean existsByEmailAndIdNot(String email, Long id);

	/**
	 * Profile update: is the username used by <b>another</b> account?
	 *
	 * @param username username to check
	 * @param id       id of the account being updated (excluded from the check)
	 * @return {@code true} if another account already has it
	 */
	boolean existsByUsernameAndIdNot(String username, Long id);

	/**
	 * Login lookup: the identifier is compared to both the email and the username
	 * (the service passes the same value twice).
	 *
	 * @param email    value compared to the email
	 * @param username value compared to the username
	 * @return the matching user, if any (usernames cannot contain {@code @}, so at most one matches)
	 */
	Optional<User> findByEmailOrUsername(String email, String username);

	/**
	 * Loads a user with their subscribed topics fetched in the same query.
	 *
	 * @param id user id
	 * @return the user, if it exists
	 */
	@EntityGraph(attributePaths = "subscriptions")
	Optional<User> findWithSubscriptionsById(Long id);
}
