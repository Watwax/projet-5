import { Validators } from '@angular/forms';

/**
 * Password policy, identical to the API's (PasswordRules.java): at least 8 characters,
 * with one digit, one lowercase, one uppercase and one special character.
 */
export const PASSWORD_PATTERN = /^(?=.*\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[^A-Za-z\d]).{8,}$/;

/** Rule shown under the password fields and used as error message. */
export const PASSWORD_RULE_MESSAGE =
  'Au moins 8 caractères, dont un chiffre, une minuscule, une majuscule et un caractère spécial.';

/** Same limit as the API (PasswordRules.MAX_LENGTH): keeps passwords under BCrypt's 72 bytes. */
export const PASSWORD_MAX_LENGTH = 64;

/** No space nor "@", so that a username can never be mistaken for an email at login (same rule as the API). */
export const USERNAME_PATTERN = /^[^@\s]*$/;

/** Validators of the username field (registration and profile): 3–50 characters, no space nor "@". */
export const USERNAME_VALIDATORS = [
  Validators.required,
  Validators.minLength(3),
  Validators.maxLength(50),
  Validators.pattern(USERNAME_PATTERN),
];

/** Validators of the email field (registration and profile). */
export const EMAIL_VALIDATORS = [Validators.required, Validators.email, Validators.maxLength(255)];

/** Validators of the password rule (add Validators.required where the password is mandatory). */
export const PASSWORD_VALIDATORS = [Validators.pattern(PASSWORD_PATTERN), Validators.maxLength(PASSWORD_MAX_LENGTH)];
