package com.smartplacement.coding;

import java.util.stream.Collectors;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice(basePackageClasses = CodeExecutionController.class)
public class CodeExecutionExceptionHandler {

    @ExceptionHandler(CodeExecutionDisabledException.class)
    public ResponseEntity<ProblemDetail> handleCodeExecutionDisabled() {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Code execution is temporarily disabled");
    }

    @ExceptionHandler(InvalidCodeExecutionRequestException.class)
    public ResponseEntity<ProblemDetail> handleInvalidRequest(InvalidCodeExecutionRequestException exception) {
        return problem(HttpStatus.BAD_REQUEST, exception.getMessage());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ProblemDetail> handleValidation(MethodArgumentNotValidException exception) {
        String detail = exception.getBindingResult().getFieldErrors().stream()
                .map(error -> error.getField() + ": " + error.getDefaultMessage())
                .collect(Collectors.joining("; "));
        return problem(HttpStatus.BAD_REQUEST, detail);
    }

    @ExceptionHandler(PistonExecutionTimeoutException.class)
    public ResponseEntity<ProblemDetail> handlePistonTimeout() {
        return problem(HttpStatus.GATEWAY_TIMEOUT, "Code execution service timed out");
    }

    @ExceptionHandler(PistonRequestRejectedException.class)
    public ResponseEntity<ProblemDetail> handlePistonRequestRejected() {
        return problem(HttpStatus.BAD_GATEWAY, "Code execution service rejected the execution request");
    }

    @ExceptionHandler(PistonUnavailableException.class)
    public ResponseEntity<ProblemDetail> handlePistonUnavailable() {
        return problem(HttpStatus.SERVICE_UNAVAILABLE, "Code execution service is unavailable");
    }

    private ResponseEntity<ProblemDetail> problem(HttpStatus status, String detail) {
        return ResponseEntity.status(status)
                .body(ProblemDetail.forStatusAndDetail(status, detail));
    }
}
