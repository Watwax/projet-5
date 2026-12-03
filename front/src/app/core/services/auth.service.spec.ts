import { HttpErrorResponse, provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';

import { AuthService } from './auth.service';

const TOKEN_KEY = 'mdd_token';

/** Builds a fake JWT (base64url payload) whose "exp" claim is `secondsFromNow` away. */
function jwt(payload: object): string {
  const encoded = btoa(JSON.stringify(payload)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  return `header.${encoded}.sig`;
}
const nowSeconds = () => Math.floor(Date.now() / 1000);
const validToken = (sub = '1') => jwt({ sub, exp: nowSeconds() + 3600 });
const expiredToken = () => jwt({ sub: '1', exp: nowSeconds() - 10 });

describe('AuthService', () => {
  let service: AuthService;
  let httpMock: HttpTestingController;

  function setup(): void {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    service = TestBed.inject(AuthService);
    httpMock = TestBed.inject(HttpTestingController);
  }

  beforeEach(() => localStorage.clear());

  afterEach(() => {
    httpMock.verify();
    localStorage.clear();
    jest.restoreAllMocks();
  });

  it('starts logged out when no token is stored', () => {
    setup();
    expect(service.token()).toBeNull();
    expect(service.isLoggedIn()).toBe(false);
  });

  it('restores a stored valid token (login persists across browser sessions)', () => {
    const token = validToken();
    localStorage.setItem(TOKEN_KEY, token);
    setup();
    expect(service.token()).toBe(token);
    expect(service.isLoggedIn()).toBe(true);
  });

  describe('isLoggedIn with an unusable token', () => {
    it.each([
      ['expired', expiredToken()],
      ['expiring exactly now', jwt({ sub: '1', exp: nowSeconds() })],
      ['without exp claim', jwt({ sub: '1' })],
      ['with a non-numeric exp', jwt({ sub: '1', exp: 'tomorrow' })],
      ['not a JWT', 'abc'],
      ['with a payload that is not base64 JSON', 'header.%%%.sig'],
    ])('returns false and logs out when the token is %s', (_label, token) => {
      localStorage.setItem(TOKEN_KEY, token);
      setup();

      expect(service.isLoggedIn()).toBe(false);
      expect(service.token()).toBeNull();
      expect(localStorage.getItem(TOKEN_KEY)).toBeNull();
    });

    it('accepts a base64url payload (characters - and _)', () => {
      // "~~~" and "???" encode to base64 containing "+" and "/" → "-" and "_" in base64url.
      const token = jwt({ sub: '~~~???', exp: nowSeconds() + 3600 });
      expect(token.split('.')[1]).toMatch(/[-_]/);
      localStorage.setItem(TOKEN_KEY, token);
      setup();
      expect(service.isLoggedIn()).toBe(true);
    });

    it('logs out once the token expires during the session', () => {
      const token = validToken();
      localStorage.setItem(TOKEN_KEY, token);
      setup();
      expect(service.isLoggedIn()).toBe(true);

      jest.spyOn(Date, 'now').mockReturnValue((nowSeconds() + 7200) * 1000);

      expect(service.isLoggedIn()).toBe(false);
      expect(localStorage.getItem(TOKEN_KEY)).toBeNull();
    });
  });

  it('register POSTs to /api/auth/register and stores the token', () => {
    setup();
    const body = { email: 'a@b.fr', username: 'alice', password: 'Abcdef1!' };
    const token = validToken();
    let received: string | undefined;

    service.register(body).subscribe((response) => (received = response.token));

    const req = httpMock.expectOne('/api/auth/register');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(body);
    req.flush({ token });

    expect(received).toBe(token);
    expect(localStorage.getItem(TOKEN_KEY)).toBe(token);
    expect(service.token()).toBe(token);
    expect(service.isLoggedIn()).toBe(true);
  });

  it('login POSTs to /api/auth/login with the identifier and stores the token', () => {
    setup();
    const body = { identifier: 'alice', password: 'Abcdef1!' };
    const token = validToken();

    service.login(body).subscribe();

    const req = httpMock.expectOne('/api/auth/login');
    expect(req.request.method).toBe('POST');
    expect(req.request.body).toEqual(body);
    req.flush({ token });

    expect(localStorage.getItem(TOKEN_KEY)).toBe(token);
    expect(service.isLoggedIn()).toBe(true);
  });

  it('does not store anything when login fails', () => {
    setup();
    let error: HttpErrorResponse | undefined;

    service.login({ identifier: 'alice', password: 'wrong' }).subscribe({ error: (e) => (error = e) });
    httpMock
      .expectOne('/api/auth/login')
      .flush({ status: 401, detail: 'Identifiants invalides' }, { status: 401, statusText: 'Unauthorized' });

    expect(error?.status).toBe(401);
    expect(localStorage.getItem(TOKEN_KEY)).toBeNull();
    expect(service.isLoggedIn()).toBe(false);
  });

  it('logout removes the token from storage and from the signal', () => {
    localStorage.setItem(TOKEN_KEY, validToken());
    setup();

    service.logout();

    expect(localStorage.getItem(TOKEN_KEY)).toBeNull();
    expect(service.token()).toBeNull();
    expect(service.isLoggedIn()).toBe(false);
  });

  describe('when localStorage is unavailable', () => {
    const storageError = () => {
      throw new Error('storage disabled');
    };

    it('starts logged out if the token cannot be read', () => {
      jest.spyOn(Storage.prototype, 'getItem').mockImplementation(storageError);
      setup();
      expect(service.isLoggedIn()).toBe(false);
    });

    it('keeps the token in memory if it cannot be written', () => {
      setup();
      jest.spyOn(Storage.prototype, 'setItem').mockImplementation(storageError);
      const token = validToken();

      service.login({ identifier: 'alice', password: 'Abcdef1!' }).subscribe();
      httpMock.expectOne('/api/auth/login').flush({ token });

      expect(service.token()).toBe(token);
      expect(service.isLoggedIn()).toBe(true);
    });

    it('still logs out if the token cannot be removed', () => {
      setup();
      service.login({ identifier: 'alice', password: 'Abcdef1!' }).subscribe();
      httpMock.expectOne('/api/auth/login').flush({ token: validToken() });
      jest.spyOn(Storage.prototype, 'removeItem').mockImplementation(storageError);

      service.logout();

      expect(service.isLoggedIn()).toBe(false);
    });
  });
});
