package com.openclassrooms.mddapi.dto.response;

/**
 * Answer of the authentication endpoints.
 *
 * @param token signed JWT to send back in the {@code Authorization: Bearer} header
 */
public record AuthResponse(String token) {
}
