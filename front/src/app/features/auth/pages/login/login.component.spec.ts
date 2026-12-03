import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { Router, provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';

import { LOGGED_IN_HOME } from '../../../../core/guards/auth.guard';
import { AuthService } from '../../../../core/services/auth.service';
import { LoginComponent } from './login.component';

describe('LoginComponent', () => {
  let fixture: ComponentFixture<LoginComponent>;
  let el: HTMLElement;
  let router: Router;
  const authService = { login: jest.fn() };

  beforeEach(async () => {
    jest.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [LoginComponent],
      providers: [provideRouter([]), { provide: AuthService, useValue: authService }],
    }).compileComponents();

    router = TestBed.inject(Router);
    jest.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
    fixture = TestBed.createComponent(LoginComponent);
    el = fixture.nativeElement;
    fixture.detectChanges();
  });

  const submitButton = () => el.querySelector<HTMLButtonElement>('button[type="submit"]')!;

  function fill(identifier: string, password: string): void {
    for (const [id, value] of [
      ['identifier', identifier],
      ['password', password],
    ]) {
      const field = el.querySelector<HTMLInputElement>(`#${id}`)!;
      field.value = value;
      field.dispatchEvent(new Event('input'));
    }
    fixture.detectChanges();
  }

  function submit(): void {
    el.querySelector('form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }

  it('renders the form with the submit button disabled while empty', () => {
    expect(el.querySelector('h1')?.textContent).toContain('Se connecter');
    expect(el.querySelector('#identifier')).toBeTruthy();
    expect(el.querySelector<HTMLInputElement>('#password')?.type).toBe('password');
    expect(submitButton().disabled).toBe(true);
  });

  it('keeps the button disabled when a field is missing', () => {
    fill('alice', '');
    expect(submitButton().disabled).toBe(true);
    fill('', 'Abcdef1!');
    expect(submitButton().disabled).toBe(true);
  });

  it('does not call the API when the form is invalid', () => {
    submit();
    expect(authService.login).not.toHaveBeenCalled();
  });

  it.each([
    ['an email', 'alice@test.fr'],
    ['a username', 'alice'],
  ])('logs in with %s then navigates to LOGGED_IN_HOME', (_label, identifier) => {
    authService.login.mockReturnValue(of({ token: 'jwt' }));
    fill(identifier, 'Abcdef1!');
    expect(submitButton().disabled).toBe(false);
    submit();

    expect(authService.login).toHaveBeenCalledWith({ identifier, password: 'Abcdef1!' });
    expect(router.navigateByUrl).toHaveBeenCalledWith(LOGGED_IN_HOME);
  });

  it('disables the button while the request is pending and ignores a second submit', () => {
    authService.login.mockReturnValue(new Subject<{ token: string }>().asObservable());
    fill('alice', 'Abcdef1!');
    submit();
    submit();

    expect(authService.login).toHaveBeenCalledTimes(1);
    expect(submitButton().disabled).toBe(true);
  });

  it('shows the API error on a wrong password (401) and re-enables the button', () => {
    authService.login.mockReturnValue(
      throwError(() => new HttpErrorResponse({ status: 401, error: { status: 401, detail: 'Identifiants invalides.' } })),
    );
    fill('alice', 'Wrong1!pass');
    submit();

    const error = el.querySelector('.form-error');
    expect(error?.textContent).toContain('Identifiants invalides.');
    expect(error?.getAttribute('role')).toBe('alert');
    expect(router.navigateByUrl).not.toHaveBeenCalled();
    expect(submitButton().disabled).toBe(false);
  });

  it('clears the previous error on a new attempt', () => {
    authService.login.mockReturnValueOnce(throwError(() => new HttpErrorResponse({ status: 0 })));
    fill('alice', 'Abcdef1!');
    submit();
    expect(el.querySelector('.form-error')?.textContent).toContain('injoignable');

    authService.login.mockReturnValueOnce(new Subject().asObservable());
    submit();
    expect(el.querySelector('.form-error')).toBeNull();
  });

  it('has a back link to the home page', () => {
    expect(el.querySelector('a.back-link')?.getAttribute('href')).toBe('/');
  });
});
