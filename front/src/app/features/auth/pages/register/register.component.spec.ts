import { HttpErrorResponse } from '@angular/common/http';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { FormGroup } from '@angular/forms';
import { Router, provideRouter } from '@angular/router';
import { Subject, of, throwError } from 'rxjs';

import { LOGGED_IN_HOME } from '../../../../core/guards/auth.guard';
import { AuthService } from '../../../../core/services/auth.service';
import { RegisterComponent } from './register.component';

describe('RegisterComponent', () => {
  let fixture: ComponentFixture<RegisterComponent>;
  let el: HTMLElement;
  let router: Router;
  const authService = { register: jest.fn() };

  beforeEach(async () => {
    jest.clearAllMocks();
    await TestBed.configureTestingModule({
      imports: [RegisterComponent],
      providers: [provideRouter([]), { provide: AuthService, useValue: authService }],
    }).compileComponents();

    router = TestBed.inject(Router);
    jest.spyOn(router, 'navigateByUrl').mockResolvedValue(true);
    fixture = TestBed.createComponent(RegisterComponent);
    el = fixture.nativeElement;
    fixture.detectChanges();
  });

  const input = (id: string) => el.querySelector<HTMLInputElement>(`#${id}`)!;
  const submitButton = () => el.querySelector<HTMLButtonElement>('button[type="submit"]')!;

  function type(id: string, value: string): void {
    const field = input(id);
    field.value = value;
    field.dispatchEvent(new Event('input'));
    field.dispatchEvent(new Event('blur'));
  }

  function fill(username = 'alice', email = 'alice@test.fr', password = 'Abcdef1!'): void {
    type('username', username);
    type('email', email);
    type('password', password);
    fixture.detectChanges();
  }

  function submit(): void {
    el.querySelector('form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
  }

  it('renders the form with the submit button disabled while empty', () => {
    expect(el.querySelector('h1')?.textContent).toContain('Inscription');
    expect(input('username')).toBeTruthy();
    expect(input('email')).toBeTruthy();
    expect(input('password').type).toBe('password');
    expect(submitButton().disabled).toBe(true);
  });

  it('enables the submit button once the form is valid', () => {
    fill();
    expect(submitButton().disabled).toBe(false);
    expect(el.querySelectorAll('.field-error').length).toBe(0);
  });

  it.each([
    ['Abcde1!', 'fewer than 8 characters'],
    ['Abcdefg!', 'no digit'],
    ['ABCDEF1!', 'no lowercase'],
    ['abcdef1!', 'no uppercase'],
    ['Abcdefg1', 'no special character'],
  ])('rejects the password %p (%s) and shows the rule', (password) => {
    fill('alice', 'alice@test.fr', password);
    expect(submitButton().disabled).toBe(true);
    expect(el.querySelector('.field-error')?.textContent).toContain('8 caractères');
  });

  it('rejects an invalid email', () => {
    fill('alice', 'not-an-email');
    expect(submitButton().disabled).toBe(true);
    expect(el.querySelector('.field-error')?.textContent).toContain('e-mail valide');
  });

  // Syntactically valid emails (local part <= 64, labels <= 63): only the length is at stake.
  // Note: Angular's Validators.email already caps an email at 254 characters.
  const longEmail = (length: number) => {
    const domain = `${'b'.repeat(60)}.${'c'.repeat(60)}.${'d'.repeat(60)}.${'e'.repeat(8)}.fr`; // 194 chars
    return `${'a'.repeat(length - domain.length - 1)}@${domain}`;
  };
  const emailControl = () =>
    (fixture.componentInstance as unknown as { form: FormGroup }).form.controls['email'];

  it('accepts a long email of 254 characters', () => {
    const email = longEmail(254);
    expect(email).toHaveLength(254);
    fill('alice', email);
    expect(submitButton().disabled).toBe(false);
  });

  it('rejects an email longer than 255 characters (maxlength error)', () => {
    const email = longEmail(256);
    expect(email).toHaveLength(256);
    fill('alice', email);
    expect(emailControl().errors?.['maxlength']).toEqual({ requiredLength: 255, actualLength: 256 });
    expect(submitButton().disabled).toBe(true);
    expect(el.querySelector('.field-error')?.textContent).toContain('255 caractères maximum');
  });

  it('rejects a password longer than 64 characters even if it matches the pattern', () => {
    const password = `Abcdef1!${'a'.repeat(57)}`;
    expect(password).toHaveLength(65);
    fill('alice', 'alice@test.fr', password);
    expect(submitButton().disabled).toBe(true);
    expect(el.querySelector('.field-error')?.textContent).toContain('64 caractères maximum');
  });

  it('accepts a password of exactly 64 characters', () => {
    fill('alice', 'alice@test.fr', `Abcdef1!${'a'.repeat(56)}`);
    expect(submitButton().disabled).toBe(false);
  });

  it.each([
    ['', 'empty'],
    ['ab', 'fewer than 3 characters'],
    ['a'.repeat(51), 'more than 50 characters'],
    ['a@b', 'contains @'],
    ['a b', 'contains a space'],
  ])('rejects the username %p (%s)', (username) => {
    fill(username);
    expect(submitButton().disabled).toBe(true);
    expect(el.querySelector('.field-error')?.textContent).toContain('Entre 3 et 50 caractères, sans espace ni « @ »');
  });

  it('accepts usernames of 3 and 50 characters', () => {
    fill('abc');
    expect(submitButton().disabled).toBe(false);
    fill('a'.repeat(50));
    expect(submitButton().disabled).toBe(false);
  });

  it('does not call the API when the form is invalid', () => {
    fill('alice', 'alice@test.fr', 'weak');
    submit();
    expect(authService.register).not.toHaveBeenCalled();
  });

  it('registers then navigates to LOGGED_IN_HOME', () => {
    authService.register.mockReturnValue(of({ token: 'jwt' }));
    fill();
    submit();

    expect(authService.register).toHaveBeenCalledWith({
      username: 'alice',
      email: 'alice@test.fr',
      password: 'Abcdef1!',
    });
    expect(router.navigateByUrl).toHaveBeenCalledWith(LOGGED_IN_HOME);
    expect(el.querySelector('.form-error')).toBeNull();
  });

  it('disables the button while the request is pending and ignores a second submit', () => {
    const pending = new Subject<{ token: string }>();
    authService.register.mockReturnValue(pending.asObservable());
    fill();
    submit();
    submit();

    expect(authService.register).toHaveBeenCalledTimes(1);
    expect(submitButton().disabled).toBe(true);
  });

  it('shows the API error (409 already used) and re-enables the button', () => {
    authService.register.mockReturnValue(
      throwError(
        () => new HttpErrorResponse({ status: 409, error: { status: 409, detail: 'Cet email est déjà utilisé.' } }),
      ),
    );
    fill();
    submit();

    const error = el.querySelector('.form-error');
    expect(error?.textContent).toContain('Cet email est déjà utilisé.');
    expect(error?.getAttribute('role')).toBe('alert');
    expect(router.navigateByUrl).not.toHaveBeenCalled();
    expect(submitButton().disabled).toBe(false);
  });

  it('has a back link to the home page', () => {
    expect(el.querySelector('a.back-link')?.getAttribute('href')).toBe('/');
  });
});
