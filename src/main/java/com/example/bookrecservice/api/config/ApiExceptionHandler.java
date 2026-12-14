package com.example.bookrecservice.api.config;

import com.example.bookrecservice.api.dto.ParameterError;
import com.example.bookrecservice.api.service.InvalidRequestException;
import jakarta.persistence.EntityExistsException;
import jakarta.persistence.EntityNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import java.net.URI;
import java.util.ArrayList;
import java.util.List;

/**
 * The only place that turns errors into responses. Every error is an RFC 9457 problem; no stack trace and no
 * internal text goes to the client.
 */
@NullMarked
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    private static final String INVALID_REQUEST = "Request is invalid";

    @ExceptionHandler(InvalidRequestException.class)
    public ResponseEntity<Object> handleInvalidRequest(InvalidRequestException exception, HttpServletRequest request) {
        return badRequest(exception.getErrors(), request);
    }

    @ExceptionHandler(EntityNotFoundException.class)
    public ResponseEntity<Object> handleNotFound(EntityNotFoundException exception, HttpServletRequest request) {
        return problem(HttpStatus.NOT_FOUND, exception.getMessage(), request);
    }

    @ExceptionHandler(EntityExistsException.class)
    public ResponseEntity<Object> handleExists(EntityExistsException exception, HttpServletRequest request) {
        return problem(HttpStatus.CONFLICT, exception.getMessage(), request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleDataIntegrity(DataIntegrityViolationException exception, HttpServletRequest request) {

        logger.warn("Request conflicts with existing data: " + exception.getMostSpecificCause().getMessage());

        return problem(HttpStatus.CONFLICT, "The request conflicts with existing data", request);

    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<Object> handleUnauthorized(HttpServletRequest request) {
        return problem(HttpStatus.UNAUTHORIZED, "A valid bearer token is required", request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleForbidden(HttpServletRequest request) {
        return problem(HttpStatus.FORBIDDEN, "Access is denied", request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(Exception exception, HttpServletRequest request) {

        logger.error("Unexpected error on " + request.getRequestURI(), exception);

        return problem(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error", request);

    }

    @Override
    protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {

        List<ParameterError> errors = new ArrayList<>();

        for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
            errors.add(new ParameterError(fieldError.getField(), fieldMessage(fieldError)));
        }

        for (ObjectError globalError : exception.getBindingResult().getGlobalErrors()) {
            errors.add(new ParameterError(globalError.getObjectName(), globalError.getDefaultMessage()));
        }

        return badRequest(errors, request);

    }

    @Override
    protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception,
                                                                  HttpHeaders headers, HttpStatusCode status,
                                                                  WebRequest request) {
        return badRequest(List.of(new ParameterError("body", "must be valid JSON with values of the right types")),
                request);
    }

    @Override
    protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException exception, HttpHeaders headers,
                                                        HttpStatusCode status, WebRequest request) {

        String parameter = exception instanceof MethodArgumentTypeMismatchException mismatch
                ? mismatch.getName()
                : exception.getPropertyName();

        return badRequest(List.of(new ParameterError(parameter, "has the wrong type")), request);

    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(Exception exception, @Nullable Object body,
                                                             HttpHeaders headers,
                                                             HttpStatusCode statusCode, WebRequest request) {

        ResponseEntity<Object> response = super.handleExceptionInternal(exception, body, headers, statusCode, request);

        if (response != null && response.getBody() instanceof ProblemDetail problem && problem.getInstance() == null
                && request instanceof ServletWebRequest servletRequest) {
            problem.setInstance(URI.create(servletRequest.getRequest().getRequestURI()));
        }

        return response;

    }

    private static String fieldMessage(FieldError fieldError) {
        return fieldError.isBindingFailure() ? "has the wrong type" : fieldError.getDefaultMessage();
    }

    private ResponseEntity<Object> badRequest(List<ParameterError> errors, WebRequest request) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, INVALID_REQUEST);
        problem.setProperty("errors", errors);

        return handleExceptionInternal(new IllegalArgumentException(INVALID_REQUEST), problem, new HttpHeaders(),
                HttpStatus.BAD_REQUEST, request);

    }

    private ResponseEntity<Object> badRequest(List<ParameterError> errors, HttpServletRequest request) {
        return badRequest(errors, new ServletWebRequest(request));
    }

    private ResponseEntity<Object> problem(HttpStatus status, String detail, HttpServletRequest request) {

        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);

        return handleExceptionInternal(new IllegalStateException(detail), problem, new HttpHeaders(), status,
                new ServletWebRequest(request));

    }

}
