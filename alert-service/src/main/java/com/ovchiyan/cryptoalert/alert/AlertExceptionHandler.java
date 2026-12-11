package com.ovchiyan.cryptoalert.alert;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Turns our own exceptions into ProblemDetail responses.
 * Spring MVC's own errors (bad JSON, missing minutes) are handled by Spring Boot, because
 * spring.mvc.problemdetails.enabled is true.
 */
@RestControllerAdvice
public class AlertExceptionHandler {

    @ExceptionHandler(InvalidAlertException.class)
    public ProblemDetail badRequest(InvalidAlertException e) {
        return problem(HttpStatus.BAD_REQUEST, "Invalid alert request", e.getMessage());
    }

    @ExceptionHandler(AlertNotFoundException.class)
    public ProblemDetail notFound(AlertNotFoundException e) {
        return problem(HttpStatus.NOT_FOUND, "Alert not found", e.getMessage());
    }

    @ExceptionHandler(AlertStateException.class)
    public ProblemDetail conflict(AlertStateException e) {
        return problem(HttpStatus.CONFLICT, "Action not allowed in this state", e.getMessage());
    }

    private ProblemDetail problem(HttpStatus status, String title, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setTitle(title);
        return problem;
    }
}
