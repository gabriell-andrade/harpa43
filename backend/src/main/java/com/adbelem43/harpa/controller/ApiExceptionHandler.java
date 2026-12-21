package com.adbelem43.harpa.controller;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import com.adbelem43.harpa.service.HymnNotFoundException;
import com.adbelem43.harpa.service.InvalidHymnNumberException;

@RestControllerAdvice
public class ApiExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

	@ExceptionHandler(HymnNotFoundException.class)
	public ProblemDetail handleNotFound(HymnNotFoundException ex) {
		return problem(HttpStatus.NOT_FOUND, "Hino não encontrado",
				"Não existe hino com o número " + ex.getNumber() + ".");
	}

	@ExceptionHandler(InvalidHymnNumberException.class)
	public ProblemDetail handleInvalidNumber(InvalidHymnNumberException ex) {
		return invalidNumber(ex.getReceived());
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	public ProblemDetail handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
		return invalidNumber(String.valueOf(ex.getValue()));
	}

	@ExceptionHandler(Exception.class)
	public ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
		if (ex instanceof ErrorResponse errorResponse) {
			// Erros do próprio Spring (404 de recurso, 405 etc.) mantêm o status original, sem log de erro.
			return ResponseEntity.status(errorResponse.getStatusCode())
					.headers(errorResponse.getHeaders())
					.body(errorResponse.getBody());
		}
		log.error("Erro inesperado", ex);
		return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
				.body(problem(HttpStatus.INTERNAL_SERVER_ERROR, "Erro interno",
						"Ocorreu um erro inesperado. Tente novamente."));
	}

	private static ProblemDetail invalidNumber(String received) {
		return problem(HttpStatus.BAD_REQUEST, "Número de hino inválido",
				"O número do hino deve ser um inteiro positivo. Recebido: " + received + ".");
	}

	private static ProblemDetail problem(HttpStatus status, String title, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		return problem;
	}
}
