package com.carati.web.api;

import com.carati.service.ShopException;
import com.carati.web.api.ApiDtos.ErrorDto;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

/**
 * Turns errors from the REST API into clean JSON, like the Express error-handler middleware:
 *   validation failed      -> 400 with every message
 *   business rule said no  -> 409 (for example: the piece was just reserved)
 */
@RestControllerAdvice(basePackageClasses = ApiController.class)
public class ApiExceptionHandler {

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorDto> invalid(MethodArgumentNotValidException e) {
        List<String> details = e.getBindingResult().getFieldErrors().stream()
                .map(f -> f.getField() + ": " + f.getDefaultMessage())
                .toList();
        return ResponseEntity.badRequest().body(new ErrorDto(400, "Validation failed", details));
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorDto> unreadable(HttpMessageNotReadableException e) {
        return ResponseEntity.badRequest().body(new ErrorDto(400, "The request body is not valid JSON", List.of()));
    }

    @ExceptionHandler(ShopException.class)
    public ResponseEntity<ErrorDto> rule(ShopException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(new ErrorDto(409, e.getMessage(), List.of()));
    }

    @ExceptionHandler(OptimisticLockingFailureException.class)
    public ResponseEntity<ErrorDto> conflict(OptimisticLockingFailureException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .body(new ErrorDto(409, "Someone changed this at the same moment; try again", List.of()));
    }
}
