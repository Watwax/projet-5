package com.openclassrooms.mddapi.config;

import java.net.URI;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

import com.openclassrooms.mddapi.security.JwtAuthenticationFilter;
import com.openclassrooms.mddapi.security.JwtService;

import lombok.extern.slf4j.Slf4j;
import tools.jackson.databind.json.JsonMapper;

/**
 * HTTP security of the API: stateless, every route requires authentication except the
 * authentication endpoints and the API documentation.
 * <p>
 * Requests are authenticated by {@link JwtAuthenticationFilter} from their Bearer token;
 * the principal is the user id. A request refused for lack of a valid token is answered with
 * a 401 ProblemDetail and logged at WARN, like the other client errors.
 */
@Slf4j
@Configuration
public class SecurityConfiguration {

	private static final String[] PUBLIC_PATHS = {
			"/api/auth/**",
			"/api/swagger", "/api/swagger-ui/**",
			"/api/openapi", "/api/openapi/**",
			// Error dispatch: lets a 500 reach the client instead of being turned into a 401.
			"/error"
	};

	/**
	 * Builds the security filter chain.
	 *
	 * @param http       the Spring Security HTTP configuration
	 * @param jwtService verifies the Bearer tokens
	 * @param jsonMapper serializes the 401 ProblemDetail
	 * @return the configured filter chain
	 * @throws Exception if the configuration cannot be built
	 */
	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtService jwtService, JsonMapper jsonMapper) throws Exception {
		return http
				// No cookie-based authentication: the JWT travels in the Authorization header.
				.csrf(AbstractHttpConfigurer::disable)
				.httpBasic(AbstractHttpConfigurer::disable)
				.formLogin(AbstractHttpConfigurer::disable)
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.authorizeHttpRequests(auth -> auth
						.requestMatchers(PUBLIC_PATHS).permitAll()
						.anyRequest().authenticated())
				.addFilterBefore(new JwtAuthenticationFilter(jwtService), UsernamePasswordAuthenticationFilter.class)
				.exceptionHandling(exceptions -> exceptions.authenticationEntryPoint((request, response, ex) -> {
					log.warn("{} {} -> 401 Authentification requise", request.getMethod(), request.getRequestURI());
					ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.UNAUTHORIZED, "Authentification requise");
					problem.setInstance(URI.create(request.getRequestURI()));
					response.setStatus(HttpStatus.UNAUTHORIZED.value());
					response.setContentType(MediaType.APPLICATION_PROBLEM_JSON_VALUE);
					jsonMapper.writeValue(response.getOutputStream(), problem);
				}))
				.build();
	}

	/**
	 * Hashes passwords with BCrypt.
	 *
	 * @return the password encoder used for registration and login
	 */
	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}
}
