package com.example.AuthApp.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.util.Map;

@RestControllerAdvice
public class GlobalErrorHandler {

    @ExceptionHandler(NoResourceFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, Object> handleNoResource(NoResourceFoundException ex, HttpServletRequest req) {
        return Map.of(
                "status", 404,
                "error", "Not Found",
                "message", "No handler for " + req.getRequestURI(),
                "path", req.getRequestURI()
        );
    }
}
