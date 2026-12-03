package com.openclassrooms.mddapi.exception;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;

/**
 * Turns every error of the API into a {@link ProblemDetail} (RFC 9457).
 * <p>
 * Spring MVC errors (malformed JSON, unsupported method…) are already handled by
 * {@link ResponseEntityExceptionHandler}; this class adds the business exceptions and the
 * per-field details of validation errors.
 * <p>
 * Every client error is logged at WARN level (method, path, status, detail) and every
 * unexpected error at ERROR level with its stack trace; the client never sees the stack trace.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	/**
	 * Bean Validation errors on a request body: 400 with an {@code errors} property
	 * mapping each invalid field to its message (the first one when a field breaks several rules).
	 *
	 * @param ex      the validation exception
	 * @param headers the response headers prepared by Spring
	 * @param status  the response status (400)
	 * @param request the current request, whose path becomes the {@code instance}
	 * @return a 400 problem
	 */
	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		Map<String, String> errors = new LinkedHashMap<>();
		for (FieldError error : ex.getBindingResult().getFieldErrors()) {
			errors.putIfAbsent(error.getField(), error.getDefaultMessage());
		}
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Données invalides");
		problem.setProperty("errors", errors);
		if (request instanceof ServletWebRequest servletRequest) {
			HttpServletRequest httpRequest = servletRequest.getRequest();
			problem.setInstance(URI.create(httpRequest.getRequestURI()));
			log.warn("{} {} -> 400 {}", httpRequest.getMethod(), httpRequest.getRequestURI(), errors);
		}
		return ResponseEntity.badRequest().body(problem);
	}

	/**
	 * Request invalid for a business reason.
	 *
	 * @param ex      the exception
	 * @param request the current request, whose path becomes the {@code instance}
	 * @return a 400 problem
	 */
	@ExceptionHandler(BadRequestException.class)
	public ProblemDetail handleBadRequest(BadRequestException ex, HttpServletRequest request) {
		return problem(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
	}

	/**
	 * Email or username already used.
	 *
	 * @param ex      the exception
	 * @param request the current request, whose path becomes the {@code instance}
	 * @return a 409 problem
	 */
	@ExceptionHandler(ConflictException.class)
	public ProblemDetail handleConflict(ConflictException ex, HttpServletRequest request) {
		return problem(HttpStatus.CONFLICT, ex.getMessage(), request);
	}

	/**
	 * A unique constraint was violated at the database level (e.g. two simultaneous
	 * registrations with the same email): same answer as {@link ConflictException}.
	 *
	 * @param ex      the exception
	 * @param request the current request, whose path becomes the {@code instance}
	 * @return a 409 problem
	 */
	@ExceptionHandler(DataIntegrityViolationException.class)
	public ProblemDetail handleDataIntegrityViolation(DataIntegrityViolationException ex, HttpServletRequest request) {
		return problem(HttpStatus.CONFLICT, "Cette valeur est déjà utilisée", request);
	}

	/**
	 * Unknown topic, post…
	 *
	 * @param ex      the exception
	 * @param request the current request, whose path becomes the {@code instance}
	 * @return a 404 problem
	 */
	@ExceptionHandler(ResourceNotFoundException.class)
	public ProblemDetail handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
		return problem(HttpStatus.NOT_FOUND, ex.getMessage(), request);
	}

	/**
	 * Valid token whose user no longer exists: 401, so that the client logs out.
	 *
	 * @param ex      the exception
	 * @param request the current request, whose path becomes the {@code instance}
	 * @return a 401 problem
	 */
	@ExceptionHandler(UnknownUserException.class)
	public ProblemDetail handleUnknownUser(UnknownUserException ex, HttpServletRequest request) {
		return problem(HttpStatus.UNAUTHORIZED, ex.getMessage(), request);
	}

	/**
	 * Any other error: a bug or an unavailable dependency (database…). The stack trace is
	 * logged, the client only gets a generic message.
	 *
	 * @param ex      the exception
	 * @param request the current request, whose path becomes the {@code instance}
	 * @return a 500 problem
	 */
	@ExceptionHandler(Exception.class)
	public ProblemDetail handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("{} {} -> 500", request.getMethod(), request.getRequestURI(), ex);
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
				"Une erreur interne est survenue, veuillez réessayer plus tard");
		problem.setInstance(URI.create(request.getRequestURI()));
		return problem;
	}

	/**
	 * Wrong login.
	 *
	 * @param ex      the exception
	 * @param request the current request, whose path becomes the {@code instance}
	 * @return a 401 problem
	 */
	@ExceptionHandler(InvalidCredentialsException.class)
	public ProblemDetail handleInvalidCredentials(InvalidCredentialsException ex, HttpServletRequest request) {
		return problem(HttpStatus.UNAUTHORIZED, ex.getMessage(), request);
	}

	/** The title defaults to the HTTP reason phrase ("Conflict", "Unauthorized"…). */
	private static ProblemDetail problem(HttpStatus status, String detail, HttpServletRequest request) {
		log.warn("{} {} -> {} {}", request.getMethod(), request.getRequestURI(), status.value(), detail);
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setInstance(URI.create(request.getRequestURI()));
		return problem;
	}
}
