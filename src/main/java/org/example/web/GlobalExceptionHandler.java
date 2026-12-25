package org.example.web;

import org.example.dto.ErrorResponse;
import org.example.service.AlreadyRunningException;
import org.example.storage.StorageException;
import org.springframework.http.HttpStatus;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse badRequest(IllegalArgumentException e) {
        return new ErrorResponse(e.getMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse unreadableBody(HttpMessageNotReadableException e) {
        return new ErrorResponse("Некорректное тело запроса: " + e.getMessage());
    }

    @ExceptionHandler(AlreadyRunningException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse conflict(AlreadyRunningException e) {
        return new ErrorResponse(e.getMessage());
    }

    @ExceptionHandler(StorageException.class)
    @ResponseStatus(HttpStatus.INTERNAL_SERVER_ERROR)
    public ErrorResponse storageError(StorageException e) {
        return new ErrorResponse(e.getMessage());
    }
}
