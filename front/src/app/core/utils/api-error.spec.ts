import { HttpErrorResponse } from '@angular/common/http';

import { apiErrorMessage } from './api-error';

const DEFAULT_FALLBACK = 'Une erreur est survenue, veuillez réessayer.';

describe('apiErrorMessage', () => {
  it('returns the fallback for a non-HTTP error', () => {
    expect(apiErrorMessage(new Error('boom'))).toBe(DEFAULT_FALLBACK);
    expect(apiErrorMessage(undefined, 'Autre message')).toBe('Autre message');
  });

  it('reports an unreachable server (status 0)', () => {
    expect(apiErrorMessage(new HttpErrorResponse({ status: 0 }))).toBe('Le serveur est injoignable.');
  });

  it('joins the validation errors of a 400 ProblemDetail', () => {
    const error = new HttpErrorResponse({
      status: 400,
      error: { status: 400, detail: 'Validation failed', errors: { email: 'Email invalide.', password: 'Trop court.' } },
    });
    expect(apiErrorMessage(error)).toBe('Email invalide. Trop court.');
  });

  it('returns the ProblemDetail detail (e.g. 409 conflict)', () => {
    const error = new HttpErrorResponse({ status: 409, error: { status: 409, detail: 'Cet email est déjà utilisé.' } });
    expect(apiErrorMessage(error)).toBe('Cet email est déjà utilisé.');
  });

  it('returns the fallback when the body has no detail', () => {
    expect(apiErrorMessage(new HttpErrorResponse({ status: 500, error: null }))).toBe(DEFAULT_FALLBACK);
    expect(apiErrorMessage(new HttpErrorResponse({ status: 500, error: {} }), 'Oups')).toBe('Oups');
  });
});
