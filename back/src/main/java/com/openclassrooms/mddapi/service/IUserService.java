package com.openclassrooms.mddapi.service;

import com.openclassrooms.mddapi.dto.request.UpdateProfileRequest;
import com.openclassrooms.mddapi.dto.response.UserProfileDto;

/**
 * Profile of the current user.
 */
public interface IUserService {

	/**
	 * Reads the user's profile: email, username and subscriptions.
	 *
	 * @param userId id of the current user
	 * @return the profile
	 * @throws com.openclassrooms.mddapi.exception.UnknownUserException if the user no longer exists
	 */
	UserProfileDto getProfile(Long userId);

	/**
	 * Updates the email, the username and, if given, the password (hashed with BCrypt).
	 * The token stays valid since its subject is the user id.
	 *
	 * @param userId  id of the current user
	 * @param request new email, username and optional password
	 * @return the updated profile
	 * @throws com.openclassrooms.mddapi.exception.ConflictException if the email or the username
	 *         is used by another account
	 * @throws com.openclassrooms.mddapi.exception.BadRequestException if the password exceeds 72 bytes
	 * @throws com.openclassrooms.mddapi.exception.UnknownUserException if the user no longer exists
	 */
	UserProfileDto updateProfile(Long userId, UpdateProfileRequest request);
}
