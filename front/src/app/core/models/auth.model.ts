/** Body of POST /api/auth/register (mirror of RegisterRequest). */
export interface RegisterRequest {
  email: string;
  username: string;
  password: string;
}

/** Body of POST /api/auth/login (mirror of LoginRequest): identifier is the email or the username. */
export interface LoginRequest {
  identifier: string;
  password: string;
}

/** Answer of the authentication endpoints (mirror of AuthResponse). */
export interface AuthResponse {
  token: string;
}
