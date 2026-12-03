import { HttpClient, HttpErrorResponse, provideHttpClient, withInterceptors } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Router } from '@angular/router';

import { AuthService } from '../services/auth.service';
import { jwtInterceptor } from './jwt.interceptor';

describe('jwtInterceptor', () => {
  let http: HttpClient;
  let httpMock: HttpTestingController;
  const token = signal<string | null>('jwt-token');
  const authService = { token, logout: jest.fn() };
  const router = { navigate: jest.fn() };

  beforeEach(() => {
    token.set('jwt-token');
    jest.clearAllMocks();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(withInterceptors([jwtInterceptor])),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: authService },
        { provide: Router, useValue: router },
      ],
    });
    http = TestBed.inject(HttpClient);
    httpMock = TestBed.inject(HttpTestingController);
  });

  afterEach(() => httpMock.verify());

  it('adds the Bearer token on protected API calls', () => {
    http.get('/api/topics').subscribe();
    const req = httpMock.expectOne('/api/topics');
    expect(req.request.headers.get('Authorization')).toBe('Bearer jwt-token');
    req.flush([]);
  });

  it('does not add the token on /api/auth/** routes', () => {
    http.post('/api/auth/login', {}).subscribe();
    const req = httpMock.expectOne('/api/auth/login');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({ token: 'x' });
  });

  it('does not add the token on non-API URLs', () => {
    http.get('/assets/data.json').subscribe();
    const req = httpMock.expectOne('/assets/data.json');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush({});
  });

  it('does not add any header when the user is logged out', () => {
    token.set(null);
    http.get('/api/topics').subscribe();
    const req = httpMock.expectOne('/api/topics');
    expect(req.request.headers.has('Authorization')).toBe(false);
    req.flush([]);
  });

  it('logs out and redirects to /login on a 401 from a protected API call, and rethrows', () => {
    let error: HttpErrorResponse | undefined;
    http.get('/api/users/me').subscribe({ error: (e) => (error = e) });

    httpMock.expectOne('/api/users/me').flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(authService.logout).toHaveBeenCalledTimes(1);
    expect(router.navigate).toHaveBeenCalledWith(['/login']);
    expect(error?.status).toBe(401);
  });

  it('does not log out on a 401 from /api/auth/login (wrong password)', () => {
    let error: HttpErrorResponse | undefined;
    http.post('/api/auth/login', {}).subscribe({ error: (e) => (error = e) });

    httpMock.expectOne('/api/auth/login').flush(null, { status: 401, statusText: 'Unauthorized' });

    expect(authService.logout).not.toHaveBeenCalled();
    expect(router.navigate).not.toHaveBeenCalled();
    expect(error?.status).toBe(401);
  });

  it('does not log out on other errors', () => {
    http.get('/api/posts/99').subscribe({ error: () => undefined });

    httpMock.expectOne('/api/posts/99').flush(null, { status: 404, statusText: 'Not Found' });

    expect(authService.logout).not.toHaveBeenCalled();
    expect(router.navigate).not.toHaveBeenCalled();
  });
});
