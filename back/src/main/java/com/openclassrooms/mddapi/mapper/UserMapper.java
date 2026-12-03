package com.openclassrooms.mddapi.mapper;

import java.util.List;

import org.springframework.stereotype.Component;

import com.openclassrooms.mddapi.dto.request.RegisterRequest;
import com.openclassrooms.mddapi.dto.response.TopicDto;
import com.openclassrooms.mddapi.dto.response.UserProfileDto;
import com.openclassrooms.mddapi.model.User;

/**
 * Hand-written conversions between {@link User} and its DTOs.
 */
@Component
public class UserMapper {

	/**
	 * Builds a new user from a registration request. The password is <b>not</b> copied:
	 * the service sets its BCrypt hash.
	 *
	 * @param request the registration request
	 * @return a user without id nor password
	 */
	public User toEntity(RegisterRequest request) {
		User user = new User();
		user.setEmail(request.email().trim());
		user.setUsername(request.username().trim());
		return user;
	}

	/**
	 * Builds the profile of a user. The password is never copied.
	 *
	 * @param user          the user
	 * @param subscriptions the user's topics, already converted
	 * @return the profile DTO
	 */
	public UserProfileDto toProfileDto(User user, List<TopicDto> subscriptions) {
		return new UserProfileDto(user.getId(), user.getEmail(), user.getUsername(), subscriptions);
	}
}
