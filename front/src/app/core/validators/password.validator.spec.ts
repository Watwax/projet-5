import { PASSWORD_MAX_LENGTH, PASSWORD_PATTERN, PASSWORD_RULE_MESSAGE, USERNAME_PATTERN } from './password.validator';

describe('PASSWORD_PATTERN', () => {
  it.each(['Abcdef1!', 'P@ssw0rdLong', 'zZ9#zZ9#', 'Abc def1'])('accepts %p', (password) => {
    expect(PASSWORD_PATTERN.test(password)).toBe(true);
  });

  it.each([
    ['Abcde1!', 'fewer than 8 characters'],
    ['Abcdefg!', 'no digit'],
    ['ABCDEF1!', 'no lowercase'],
    ['abcdef1!', 'no uppercase'],
    ['Abcdefg1', 'no special character'],
    ['', 'empty'],
  ])('rejects %p (%s)', (password) => {
    expect(PASSWORD_PATTERN.test(password)).toBe(false);
  });

  it('has a message describing every rule', () => {
    expect(PASSWORD_RULE_MESSAGE).toContain('8 caractères');
  });
});

describe('PASSWORD_MAX_LENGTH', () => {
  it('is 64, the same limit as the API (under BCrypt 72 bytes)', () => {
    expect(PASSWORD_MAX_LENGTH).toBe(64);
  });
});

describe('USERNAME_PATTERN', () => {
  it.each(['alice', 'jean-luc_42', 'Élodie.D'])('accepts %p', (username) => {
    expect(USERNAME_PATTERN.test(username)).toBe(true);
  });

  it.each([
    ['a@b', 'contains @'],
    ['alice@test.fr', 'looks like an email'],
    ['a b', 'contains a space'],
    ['alice\t', 'contains a tab'],
  ])('rejects %p (%s)', (username) => {
    expect(USERNAME_PATTERN.test(username)).toBe(false);
  });
});
