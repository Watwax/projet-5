import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, Router, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';

import { AuthService } from '../services/auth.service';
import { LOGGED_IN_HOME, authGuard, guestGuard } from './auth.guard';

describe('auth guards', () => {
  const isLoggedIn = jest.fn<boolean, []>();
  const route = {} as ActivatedRouteSnapshot;
  const state = {} as RouterStateSnapshot;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideRouter([]), { provide: AuthService, useValue: { isLoggedIn } }],
    });
  });

  const run = (guard: typeof authGuard) => TestBed.runInInjectionContext(() => guard(route, state));
  const url = (result: unknown) => TestBed.inject(Router).serializeUrl(result as UrlTree);

  it('LOGGED_IN_HOME is /topics', () => {
    expect(LOGGED_IN_HOME).toBe('/topics');
  });

  describe('authGuard', () => {
    it('lets a logged-in user through', () => {
      isLoggedIn.mockReturnValue(true);
      expect(run(authGuard)).toBe(true);
    });

    it('redirects a guest to /login', () => {
      isLoggedIn.mockReturnValue(false);
      const result = run(authGuard);
      expect(result).toBeInstanceOf(UrlTree);
      expect(url(result)).toBe('/login');
    });
  });

  describe('guestGuard', () => {
    it('lets a guest through', () => {
      isLoggedIn.mockReturnValue(false);
      expect(run(guestGuard)).toBe(true);
    });

    it('redirects a logged-in user to LOGGED_IN_HOME', () => {
      isLoggedIn.mockReturnValue(true);
      const result = run(guestGuard);
      expect(result).toBeInstanceOf(UrlTree);
      expect(url(result)).toBe(LOGGED_IN_HOME);
    });
  });
});
