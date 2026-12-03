import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';

import { AuthService } from '../services/auth.service';

/** Landing page once logged in: the feed. */
export const LOGGED_IN_HOME = '/feed';

/** Pages reserved to logged-in users: guests are sent to the login page. */
export const authGuard: CanActivateFn = () =>
  inject(AuthService).isLoggedIn() ? true : inject(Router).createUrlTree(['/login']);

/** Guest pages (home, login, register): logged-in users are sent to the app. */
export const guestGuard: CanActivateFn = () =>
  inject(AuthService).isLoggedIn() ? inject(Router).createUrlTree([LOGGED_IN_HOME]) : true;
