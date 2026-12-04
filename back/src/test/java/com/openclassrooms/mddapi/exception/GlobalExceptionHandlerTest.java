package com.openclassrooms.mddapi.exception;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.Test;
import org.springframework.beans.TypeMismatchException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.http.server.ServletServerHttpRequest;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

/**
 * French details of the errors built by Spring MVC ({@code handleExceptionInternal}), one case
 * per branch, including those no current endpoint can trigger (missing parameter, 5xx…).
 */
class GlobalExceptionHandlerTest {

	private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

	private ProblemDetail handle(Exception ex, Object body, HttpStatus status, WebRequest request) {
		ResponseEntity<Object> response = handler.handleExceptionInternal(ex, body, new HttpHeaders(), status, request);
		assertThat(response).isNotNull();
		assertThat(response.getStatusCode()).isEqualTo(status);
		return (ProblemDetail) response.getBody();
	}

	private ProblemDetail handle(Exception ex, HttpStatus status) {
		return handle(ex, ProblemDetail.forStatus(status), status,
				new ServletWebRequest(new MockHttpServletRequest("GET", "/api/posts")));
	}

	@Test
	void unreadableBody_isTranslated() {
		ProblemDetail problem = handle(new HttpMessageNotReadableException("bad",
				new ServletServerHttpRequest(new MockHttpServletRequest())), HttpStatus.BAD_REQUEST);

		assertThat(problem.getDetail()).isEqualTo("Le corps de la requête est invalide");
		assertThat(problem.getInstance()).hasToString("/api/posts");
	}

	@Test
	void typeMismatch_namesTheParameter_withoutEchoingTheValue() {
		TypeMismatchException ex = new TypeMismatchException("<script>", Long.class);
		ex.initPropertyName("id");

		ProblemDetail problem = handle(ex, HttpStatus.BAD_REQUEST);

		assertThat(problem.getDetail()).isEqualTo("La valeur du paramètre « id » n'est pas valide")
				.doesNotContain("<script>");
	}

	@Test
	void missingParameter_namesTheParameter() {
		ProblemDetail problem = handle(new MissingServletRequestParameterException("sort", "String"),
				HttpStatus.BAD_REQUEST);

		assertThat(problem.getDetail()).isEqualTo("Le paramètre « sort » est obligatoire");
	}

	@Test
	void otherClientErrors_getAMessagePerStatus() {
		assertThat(handle(new RuntimeException(), HttpStatus.NOT_FOUND).getDetail()).isEqualTo("Ressource introuvable");
		assertThat(handle(new RuntimeException(), HttpStatus.METHOD_NOT_ALLOWED).getDetail())
				.isEqualTo("Méthode HTTP non autorisée pour cette ressource");
		assertThat(handle(new RuntimeException(), HttpStatus.NOT_ACCEPTABLE).getDetail())
				.isEqualTo("Format de réponse non supporté");
		assertThat(handle(new RuntimeException(), HttpStatus.UNSUPPORTED_MEDIA_TYPE).getDetail())
				.isEqualTo("Type de contenu non supporté");
		assertThat(handle(new RuntimeException(), HttpStatus.CONFLICT).getDetail())
				.isEqualTo("Requête invalide");
	}

	@Test
	void serverError_getsTheGenericMessage() {
		ProblemDetail problem = handle(new IllegalStateException("boom"), HttpStatus.SERVICE_UNAVAILABLE);

		assertThat(problem.getDetail()).isEqualTo("Une erreur interne est survenue, veuillez réessayer plus tard");
	}

	@Test
	void bodyThatIsNotAProblem_andNonServletRequest_stillGiveAProblem() {
		ProblemDetail problem = handle(new RuntimeException(), null, HttpStatus.BAD_REQUEST, mock(WebRequest.class));

		assertThat(problem.getStatus()).isEqualTo(400);
		assertThat(problem.getDetail()).isEqualTo("Requête invalide");
		assertThat(problem.getInstance()).isNull();
	}
}
