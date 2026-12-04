package com.openclassrooms.mddapi.service;

import java.util.Comparator;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.openclassrooms.mddapi.dto.request.PasswordRules;
import com.openclassrooms.mddapi.dto.request.UpdateProfileRequest;
import com.openclassrooms.mddapi.dto.response.UserProfileDto;
import com.openclassrooms.mddapi.exception.BadRequestException;
import com.openclassrooms.mddapi.exception.ConflictException;
import com.openclassrooms.mddapi.exception.UnknownUserException;
import com.openclassrooms.mddapi.mapper.TopicMapper;
import com.openclassrooms.mddapi.mapper.UserMapper;
import com.openclassrooms.mddapi.model.Topic;
import com.openclassrooms.mddapi.model.User;
import com.openclassrooms.mddapi.repository.UserRepository;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Profile of the current user: reading and update (email, username, optional password).
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserService implements IUserService {

	private final UserRepository userRepository;
	private final UserMapper userMapper;
	private final TopicMapper topicMapper;
	private final PasswordEncoder passwordEncoder;

	@Override
	@Transactional(readOnly = true)
	public UserProfileDto getProfile(Long userId) {
		return toProfile(loadUser(userId));
	}

	@Override
	@Transactional
	public UserProfileDto updateProfile(Long userId, UpdateProfileRequest request) {
		User user = loadUser(userId);
		String email = request.email().trim();
		String username = request.username().trim();
		if (userRepository.existsByEmailAndIdNot(email, userId)) {
			throw new ConflictException("Cet e-mail est déjà utilisé");
		}
		if (userRepository.existsByUsernameAndIdNot(username, userId)) {
			throw new ConflictException("Ce nom d'utilisateur est déjà utilisé");
		}
		String password = request.password();
		if (password != null) {
			if (!PasswordRules.fitsBcrypt(password)) {
				throw new BadRequestException("Le mot de passe est trop long");
			}
			user.setPassword(passwordEncoder.encode(password));
		}
		user.setEmail(email);
		user.setUsername(username);
		userRepository.saveAndFlush(user); // flush: a unique violation surfaces here as a 409
		log.info("User {} updated their profile (password changed: {})", userId, password != null);
		return toProfile(user);
	}

	private User loadUser(Long userId) {
		return userRepository.findWithSubscriptionsById(userId).orElseThrow(UnknownUserException::new);
	}

	private UserProfileDto toProfile(User user) {
		return userMapper.toProfileDto(user, user.getSubscriptions().stream()
				.sorted(Comparator.comparing(Topic::getId))
				.map(topic -> topicMapper.toDto(topic, true))
				.toList());
	}
}
