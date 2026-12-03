package com.openclassrooms.mddapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.openclassrooms.mddapi.dto.request.LoginRequest;
import com.openclassrooms.mddapi.dto.request.RegisterRequest;
import com.openclassrooms.mddapi.dto.response.AuthResponse;
import com.openclassrooms.mddapi.exception.BadRequestException;
import com.openclassrooms.mddapi.exception.ConflictException;
import com.openclassrooms.mddapi.exception.InvalidCredentialsException;
import com.openclassrooms.mddapi.mapper.UserMapper;
import com.openclassrooms.mddapi.model.User;
import com.openclassrooms.mddapi.repository.UserRepository;
import com.openclassrooms.mddapi.security.JwtService;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

	private static final String PASSWORD = "Abcdef1!";
	private static final String HASH = "$2a$10$hashedpassword";
	private static final String DUMMY_HASH = "$2a$10$dummyhash";

	@Mock
	private UserRepository userRepository;

	@Mock
	private PasswordEncoder passwordEncoder;

	@Mock
	private JwtService jwtService;

	@Spy
	private UserMapper userMapper = new UserMapper();

	@InjectMocks
	private AuthService authService;

	private static User storedUser() {
		User user = new User();
		user.setId(42L);
		user.setEmail("alice@test.fr");
		user.setUsername("alice");
		user.setPassword(HASH);
		return user;
	}

	// ---------- register ----------

	@Test
	void register_savesUserWithHashedPassword_andReturnsToken() {
		when(userRepository.existsByEmail("alice@test.fr")).thenReturn(false);
		when(userRepository.existsByUsername("alice")).thenReturn(false);
		when(passwordEncoder.encode(PASSWORD)).thenReturn(HASH);
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
			User user = invocation.getArgument(0);
			user.setId(42L);
			return user;
		});
		when(jwtService.generateToken(42L)).thenReturn("jwt-token");

		AuthResponse response = authService.register(new RegisterRequest(" alice@test.fr ", " alice ", PASSWORD));

		assertThat(response.token()).isEqualTo("jwt-token");
		ArgumentCaptor<User> captor = ArgumentCaptor.forClass(User.class);
		verify(userRepository).save(captor.capture());
		User saved = captor.getValue();
		assertThat(saved.getEmail()).isEqualTo("alice@test.fr");
		assertThat(saved.getUsername()).isEqualTo("alice");
		assertThat(saved.getPassword()).isEqualTo(HASH).isNotEqualTo(PASSWORD);
		verify(jwtService).generateToken(42L);
	}

	@Test
	void register_emailAlreadyUsed_throwsConflict_andSavesNothing() {
		when(userRepository.existsByEmail("alice@test.fr")).thenReturn(true);

		ConflictException ex = assertThrows(ConflictException.class,
				() -> authService.register(new RegisterRequest("alice@test.fr", "alice", PASSWORD)));

		assertThat(ex.getMessage()).isEqualTo("Cet e-mail est déjà utilisé");
		verify(userRepository, never()).save(any());
		verify(passwordEncoder, never()).encode(anyString());
		verify(jwtService, never()).generateToken(anyLong());
	}

	@Test
	void register_usernameAlreadyUsed_throwsConflict_andSavesNothing() {
		when(userRepository.existsByEmail("alice@test.fr")).thenReturn(false);
		when(userRepository.existsByUsername("alice")).thenReturn(true);

		ConflictException ex = assertThrows(ConflictException.class,
				() -> authService.register(new RegisterRequest("alice@test.fr", "alice", PASSWORD)));

		assertThat(ex.getMessage()).isEqualTo("Ce nom d'utilisateur est déjà utilisé");
		verify(userRepository, never()).save(any());
		verify(jwtService, never()).generateToken(anyLong());
	}

	@Test
	void register_passwordOver72Bytes_throwsBadRequest_andSavesNothing() {
		String tooLong = "Ab1!" + "é".repeat(60); // 64 characters (accepted by @Size) but 124 UTF-8 bytes
		when(userRepository.existsByEmail("alice@test.fr")).thenReturn(false);
		when(userRepository.existsByUsername("alice")).thenReturn(false);

		BadRequestException ex = assertThrows(BadRequestException.class,
				() -> authService.register(new RegisterRequest("alice@test.fr", "alice", tooLong)));

		assertThat(ex.getMessage()).isEqualTo("Le mot de passe est trop long");
		verify(userRepository, never()).save(any());
		verifyNoInteractions(passwordEncoder, jwtService);
	}

	@Test
	void register_passwordOf72AsciiBytes_isAccepted() {
		String limit = "Ab1!" + "a".repeat(68); // exactly 72 bytes
		when(passwordEncoder.encode(limit)).thenReturn(HASH);
		when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
			User user = invocation.getArgument(0);
			user.setId(1L);
			return user;
		});
		when(jwtService.generateToken(1L)).thenReturn("jwt-token");

		assertThat(authService.register(new RegisterRequest("alice@test.fr", "alice", limit)).token()).isEqualTo("jwt-token");
	}

	// ---------- login ----------

	@Test
	void login_withEmail_returnsToken() {
		when(userRepository.findByEmailOrUsername("alice@test.fr", "alice@test.fr")).thenReturn(Optional.of(storedUser()));
		when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(true);
		when(jwtService.generateToken(42L)).thenReturn("jwt-token");

		AuthResponse response = authService.login(new LoginRequest("alice@test.fr", PASSWORD));

		assertThat(response.token()).isEqualTo("jwt-token");
	}

	@Test
	void login_withUsername_returnsToken() {
		when(userRepository.findByEmailOrUsername("alice", "alice")).thenReturn(Optional.of(storedUser()));
		when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(true);
		when(jwtService.generateToken(42L)).thenReturn("jwt-token");

		AuthResponse response = authService.login(new LoginRequest("alice", PASSWORD));

		assertThat(response.token()).isEqualTo("jwt-token");
	}

	@Test
	void login_trimsIdentifier() {
		when(userRepository.findByEmailOrUsername("alice", "alice")).thenReturn(Optional.of(storedUser()));
		when(passwordEncoder.matches(PASSWORD, HASH)).thenReturn(true);
		when(jwtService.generateToken(42L)).thenReturn("jwt-token");

		assertThat(authService.login(new LoginRequest("  alice  ", PASSWORD)).token()).isEqualTo("jwt-token");
	}

	@Test
	void login_wrongPassword_throwsInvalidCredentials() {
		when(userRepository.findByEmailOrUsername("alice", "alice")).thenReturn(Optional.of(storedUser()));
		when(passwordEncoder.matches("Wrong1!x", HASH)).thenReturn(false);

		InvalidCredentialsException ex = assertThrows(InvalidCredentialsException.class,
				() -> authService.login(new LoginRequest("alice", "Wrong1!x")));

		assertThat(ex.getMessage()).isEqualTo("Identifiant ou mot de passe incorrect");
		verify(jwtService, never()).generateToken(anyLong());
	}

	@Test
	void login_unknownIdentifier_throwsSameInvalidCredentials_afterComparingWithDummyHash() {
		when(userRepository.findByEmailOrUsername("nobody", "nobody")).thenReturn(Optional.empty());
		when(passwordEncoder.encode(anyString())).thenReturn(DUMMY_HASH);
		when(passwordEncoder.matches(PASSWORD, DUMMY_HASH)).thenReturn(false);

		InvalidCredentialsException ex = assertThrows(InvalidCredentialsException.class,
				() -> authService.login(new LoginRequest("nobody", PASSWORD)));

		assertThat(ex.getMessage()).isEqualTo("Identifiant ou mot de passe incorrect");
		// Constant timing: BCrypt runs even though the account does not exist
		verify(passwordEncoder).matches(PASSWORD, DUMMY_HASH);
		verify(jwtService, never()).generateToken(anyLong());
	}

	@Test
	void login_unknownIdentifier_evenIfDummyHashMatches_throwsInvalidCredentials() {
		when(userRepository.findByEmailOrUsername("nobody", "nobody")).thenReturn(Optional.empty());
		when(passwordEncoder.encode(anyString())).thenReturn(DUMMY_HASH);
		when(passwordEncoder.matches(anyString(), eq(DUMMY_HASH))).thenReturn(true);

		assertThrows(InvalidCredentialsException.class, () -> authService.login(new LoginRequest("nobody", PASSWORD)));
		verify(jwtService, never()).generateToken(anyLong());
	}

	@Test
	void login_unknownIdentifierTwice_computesDummyHashOnlyOnce() {
		when(userRepository.findByEmailOrUsername(anyString(), anyString())).thenReturn(Optional.empty());
		when(passwordEncoder.encode(anyString())).thenReturn(DUMMY_HASH);

		assertThrows(InvalidCredentialsException.class, () -> authService.login(new LoginRequest("nobody", PASSWORD)));
		assertThrows(InvalidCredentialsException.class, () -> authService.login(new LoginRequest("ghost", PASSWORD)));

		verify(passwordEncoder, times(1)).encode(anyString());
		verify(passwordEncoder, times(2)).matches(PASSWORD, DUMMY_HASH);
	}

	@Test
	void login_passwordOver72Bytes_throwsInvalidCredentials_withoutCallingEncoder() {
		String tooLong = "Ab1!" + "é".repeat(60); // 64 characters, 124 UTF-8 bytes

		assertThrows(InvalidCredentialsException.class, () -> authService.login(new LoginRequest("alice", tooLong)));

		verifyNoInteractions(passwordEncoder, userRepository, jwtService);
	}
}
