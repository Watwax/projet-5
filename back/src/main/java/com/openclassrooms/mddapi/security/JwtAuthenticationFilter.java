package com.openclassrooms.mddapi.security;

import java.io.IOException;
import java.util.List;

import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Authenticates the request from its {@code Authorization: Bearer <jwt>} header.
 * <p>
 * The principal is the user id (a {@link Long}), read in controllers with
 * {@code @AuthenticationPrincipal Long userId}. A missing or invalid token leaves the
 * request anonymous: protected routes then answer 401 through the entry point.
 * <p>
 * Not a Spring bean on purpose: as a {@code @Component}, Spring Boot would also register
 * it as a plain servlet filter, so it would run twice.
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

	private static final String BEARER_PREFIX = "Bearer ";

	private final JwtService jwtService;

	/**
	 * Creates the filter (built by {@code SecurityConfiguration}).
	 *
	 * @param jwtService reads and checks the tokens
	 */
	public JwtAuthenticationFilter(JwtService jwtService) {
		this.jwtService = jwtService;
	}

	/**
	 * Authenticates the request when it carries a valid {@code Bearer} token, with the user id as
	 * principal. An invalid or expired token leaves the request anonymous: protected routes then
	 * answer 401 through the security entry point.
	 */
	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {
		String header = request.getHeader(HttpHeaders.AUTHORIZATION);
		if (header != null && header.startsWith(BEARER_PREFIX)
				&& SecurityContextHolder.getContext().getAuthentication() == null) {
			try {
				Long userId = jwtService.extractUserId(header.substring(BEARER_PREFIX.length()));
				UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
						userId, null, List.of(new SimpleGrantedAuthority("ROLE_USER")));
				SecurityContextHolder.getContext().setAuthentication(authentication);
			} catch (JwtException | IllegalArgumentException ex) {
				SecurityContextHolder.clearContext();
			}
		}
		filterChain.doFilter(request, response);
	}
}
