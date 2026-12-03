import { HttpErrorResponse } from '@angular/common/http';

import { ProblemDetail } from '../models/problem-detail.model';

/** Turns an API error into a message for the user. */
export function apiErrorMessage(error: unknown, fallback = 'Une erreur est survenue, veuillez réessayer.'): string {
  if (!(error instanceof HttpErrorResponse)) {
    return fallback;
  }
  if (error.status === 0) {
    return 'Le serveur est injoignable.';
  }
  const problem = error.error as ProblemDetail | null;
  if (problem?.errors) {
    return Object.values(problem.errors).join(' ');
  }
  return problem?.detail ?? fallback;
}
