/**
 * Password policy, identical to the API's (PasswordRules.java): at least 8 characters,
 * with one digit, one lowercase, one uppercase and one special character.
 */
export const PASSWORD_PATTERN = /^(?=.*\d)(?=.*[a-z])(?=.*[A-Z])(?=.*[^A-Za-z\d]).{8,}$/;

export const PASSWORD_RULE_MESSAGE =
  'Au moins 8 caractères, dont un chiffre, une minuscule, une majuscule et un caractère spécial.';

/** Same limit as the API (PasswordRules.MAX_LENGTH): keeps passwords under BCrypt's 72 bytes. */
export const PASSWORD_MAX_LENGTH = 64;

/** No space nor "@", so that a username can never be mistaken for an email at login (same rule as the API). */
export const USERNAME_PATTERN = /^[^@\s]*$/;
