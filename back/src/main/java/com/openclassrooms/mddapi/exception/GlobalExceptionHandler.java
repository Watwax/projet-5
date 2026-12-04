package com.openclassrooms.mddapi.exception;

import java.net.URI;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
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
 * Spring MVC errors (malformed JSON, non-numeric id, unsupported method…) are built by
 * {@link ResponseEntityExceptionHandler}; {@link #handleExceptionInternal} gives them a French
 * {@code detail}, an {@code instance} and a log line like the business errors. This class also
 * adds the business exceptions and the per-field details of validation errors.
 * <p>
 * Every client error is logged at WARN level (method, path, status, detail) and every
 * unexpected error at ERROR level with its stack trace; the client never sees the stack trace.
 */
@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

	private static final String INTERNAL_ERROR = "Une erreur interne est survenue, veuillez réessayer plus tard";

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
	 * Errors raised by Spring MVC itself (malformed JSON, non-numeric path variable, missing
	 * parameter, unsupported method or media type, unknown route…): replaces Spring's English
	 * {@code detail} with a French message, sets the {@code instance} and logs the error like
	 * the business ones (WARN for a 4xx, ERROR with the stack trace for a 5xx).
	 *
	 * @param ex         the exception
	 * @param body       the problem prepared by Spring
	 * @param headers    the response headers
	 * @param statusCode the response status
	 * @param request    the current request, whose path becomes the {@code instance}
	 * @return the problem with a French detail
	 */
	@Override
	protected ResponseEntity<Object> handleExceptionInternal(Exception ex, Object body, HttpHeaders headers,
			HttpStatusCode statusCode, WebRequest request) {
		ProblemDetail problem = body instanceof ProblemDetail prepared ? prepared : ProblemDetail.forStatus(statusCode);
		problem.setDetail(frenchDetail(ex, statusCode));
		if (request instanceof ServletWebRequest servletRequest) {
			HttpServletRequest httpRequest = servletRequest.getRequest();
			problem.setInstance(URI.create(httpRequest.getRequestURI()));
			if (statusCode.is5xxServerError()) {
				log.error("{} {} -> {}", httpRequest.getMethod(), httpRequest.getRequestURI(), statusCode.value(), ex);
			} else {
				log.warn("{} {} -> {} {} ({})", httpRequest.getMethod(), httpRequest.getRequestURI(),
						statusCode.value(), problem.getDetail(), ex.getClass().getSimpleName());
			}
		}
		return super.handleExceptionInternal(ex, problem, headers, statusCode, request);
	}

	/** User-facing French message of a Spring MVC error (never echoes the submitted value). */
	private static String frenchDetail(Exception ex, HttpStatusCode statusCode) {
		if (statusCode.is5xxServerError()) {
			return INTERNAL_ERROR;
		}
		if (ex instanceof HttpMessageNotReadableException) {
			return "Le corps de la requête est invalide";
		}
		if (ex instanceof TypeMismatchException mismatch) {
			return "La valeur du paramètre « " + mismatch.getPropertyName() + " » n'est pas valide";
		}
		if (ex instanceof MissingServletRequestParameterException missing) {
			return "Le paramètre « " + missing.getParameterName() + " » est obligatoire";
		}
		return switch (statusCode.value()) {
			case 404 -> "Ressource introuvable";
			case 405 -> "Méthode HTTP non autorisée pour cette ressource";
			case 406 -> "Format de réponse non supporté";
			case 415 -> "Type de contenu non supporté";
			default -> "Requête invalide";
		};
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
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, INTERNAL_ERROR);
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
