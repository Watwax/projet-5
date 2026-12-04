import { HttpClient } from '@angular/common/http';
import { Injectable, inject, signal } from '@angular/core';
import { Observable, tap } from 'rxjs';

import { AuthResponse, LoginRequest, RegisterRequest } from '../models/auth.model';

const TOKEN_KEY = 'mdd_token';

/**
 * Registration, login and logout. The JWT is kept in localStorage so that the user stays
 * logged in across browser sessions (functional requirement).
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = '/api/auth';

  private readonly tokenSignal = signal<string | null>(readToken());

  readonly token = this.tokenSignal.asReadonly();

  /**
   * True while a non-expired token is stored. An expired token is forgotten right away, so
   * that the guards send the user back to the login page instead of keeping a dead session.
   */
  isLoggedIn(): boolean {
    const token = this.tokenSignal();
    if (token === null) {
      return false;
    }
    if (isExpired(token)) {
      this.logout();
      return false;
    }
    return true;
  }

  /** `POST /api/auth/register`: creates the account and stores the returned token (logged in right away). */
  register(request: RegisterRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.baseUrl}/register`, request)
      .pipe(tap((response) => this.storeToken(response.token)));
  }

  /** `POST /api/auth/login` with email or username: stores the returned token. */
  login(request: LoginRequest): Observable<AuthResponse> {
    return this.http
      .post<AuthResponse>(`${this.baseUrl}/login`, request)
      .pipe(tap((response) => this.storeToken(response.token)));
  }

  /** Client-side logout: the API is stateless, forgetting the token is enough. */
  logout(): void {
    try {
      localStorage.removeItem(TOKEN_KEY);
    } catch {
      // Storage unavailable: nothing to remove.
    }
    this.tokenSignal.set(null);
  }

  private storeToken(token: string): void {
    try {
      localStorage.setItem(TOKEN_KEY, token);
    } catch {
      // Storage unavailable (private mode…): the session lasts until the tab is closed.
    }
    this.tokenSignal.set(token);
  }
}

function readToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_KEY);
  } catch {
    return null;
  }
}

/** Reads the "exp" claim (seconds) of a JWT; an unreadable token counts as expired. */
function isExpired(token: string): boolean {
  try {
    const payload = token.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const { exp } = JSON.parse(atob(payload)) as { exp?: number };
    return typeof exp !== 'number' || exp * 1000 <= Date.now();
  } catch {
    return true;
  }
}
