package com.drdo.game.coordinnates;

import jakarta.validation.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(ConstraintViolationException.class) // list-level validation on the bulk endpoint
    public ProblemDetail handleConstraintViolation(ConstraintViolationException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }


    @ExceptionHandler(MetDataNotFoundException.class)
    public ProblemDetail handleNotFound(MetDataNotFoundException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, ex.getMessage());
    }

    @ExceptionHandler(BadRequestException.class)
    public ProblemDetail handleBadRequest(BadRequestException ex) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, ex.getMessage());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleIntegrity(DataIntegrityViolationException ex) {
        Throwable root = ex.getMostSpecificCause();

        HttpStatus status = HttpStatus.CONFLICT;
        String detail = "Database constraint violated";

        if (root instanceof org.postgresql.util.PSQLException pg && pg.getServerErrorMessage() != null) {
            var sem = pg.getServerErrorMessage();
            switch (String.valueOf(sem.getSQLState())) {
                case "23505" -> detail = "Record already exists (constraint: " + sem.getConstraint() + ")";
                case "23502" -> { status = HttpStatus.BAD_REQUEST; detail = "Missing value for column: " + sem.getColumn(); }
                case "23503" -> { status = HttpStatus.BAD_REQUEST; detail = "Referenced record does not exist"; }
                case "23514" -> { status = HttpStatus.BAD_REQUEST; detail = "Value out of allowed range"; }
                default -> { }
            }
        }
        return ProblemDetail.forStatusAndDetail(status, detail);
    }
}
