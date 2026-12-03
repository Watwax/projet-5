/** Error body returned by the API (RFC 9457 ProblemDetail). */
export interface ProblemDetail {
  title?: string;
  status?: number;
  detail?: string;
  /** Validation errors (400): field name → message. */
  errors?: Record<string, string>;
}
