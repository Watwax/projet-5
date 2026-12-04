package com.openclassrooms.mddapi.service;

import java.util.Optional;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.openclassrooms.mddapi.dto.request.LoginRequest;
import com.openclassrooms.mddapi.dto.request.PasswordRules;
import com.openclassrooms.mddapi.dto.request.RegisterRequest;
import com.openclassrooms.mddapi.dto.response.AuthResponse;
import com.openclassrooms.mddapi.exception.BadRequestException;
import com.openclassrooms.mddapi.exception.ConflictException;
import com.openclassrooms.mddapi.exception.InvalidCredentialsException;
import com.openclassrooms.mddapi.mapper.UserMapper;
import com.openclassrooms.mddapi.model.User;
import com.openclassrooms.mddapi.repository.UserRepository;
import com.openclassrooms.mddapi.security.JwtService;

import lombok.RequiredArgsConstructor;

/**
 * Registration and login: uniqueness checks, BCrypt hashing and JWT issuing.
 */
@Service
@RequiredArgsConstructor
public class AuthService implements IAuthService {

	private final UserRepository userRepository;
	private final UserMapper userMapper;
	private final PasswordEncoder passwordEncoder;
	private final JwtService jwtService;

	/**
	 * BCrypt hash compared when the identifier is unknown, so that a failed login takes
	 * the same time whether the account exists or not.
	 */
	private String dummyHash;

	@Override
	@Transactional
	public AuthResponse register(RegisterRequest request) {
		User user = userMapper.toEntity(request);
		if (userRepository.existsByEmail(user.getEmail())) {
			throw new ConflictException("Cet e-mail est déjà utilisé");
		}
		if (userRepository.existsByUsername(user.getUsername())) {
			throw new ConflictException("Ce nom d'utilisateur est déjà utilisé");
		}
		if (!PasswordRules.fitsBcrypt(request.password())) {
			throw new BadRequestException("Le mot de passe est trop long");
		}
		user.setPassword(passwordEncoder.encode(request.password()));
		User saved = userRepository.save(user);
		return new AuthResponse(jwtService.generateToken(saved.getId()));
	}

	@Override
	@Transactional(readOnly = true)
	public AuthResponse login(LoginRequest request) {
		if (!PasswordRules.fitsBcrypt(request.password())) {
			// Could never have been registered; BCrypt would throw.
			throw new InvalidCredentialsException();
		}
		String identifier = request.identifier().trim();
		Optional<User> user = userRepository.findByEmailOrUsername(identifier, identifier);
		String hash = user.map(User::getPassword).orElseGet(this::dummyHash);
		boolean passwordMatches = passwordEncoder.matches(request.password(), hash);
		if (user.isEmpty() || !passwordMatches) {
			throw new InvalidCredentialsException();
		}
		return new AuthResponse(jwtService.generateToken(user.get().getId()));
	}

	private String dummyHash() {
		if (dummyHash == null) {
			dummyHash = passwordEncoder.encode("dummy-password-for-timing");
		}
		return dummyHash;
	}
}
