package com.rafaSilva27.wordyApp.exceptions;


import com.rafaSilva27.wordyApp.response.ApiResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {


    @ExceptionHandler
    public ResponseEntity<ApiResponse> handleUserNotFoundException(UserNotFoundException ex){
        return ResponseEntity.status(
                HttpStatus.NOT_FOUND
        ). body(new ApiResponse(ex.getMessage(), null));
    }

    @ExceptionHandler
    public ResponseEntity<ApiResponse> handleAlreadyExistsException(AlreadyExistsException ex){
        return ResponseEntity.status(
                HttpStatus.CONFLICT
        ).body(new ApiResponse(ex.getMessage(), null));


    }
}
