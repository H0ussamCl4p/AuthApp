package com.example.AuthApp.api;

import com.example.AuthApp.exception.WrongCurrentPasswordException;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class ApiErrorHandler {

    @ExceptionHandler(WrongCurrentPasswordException.class)
    public ResponseEntity<Map<String, Object>> handleWrongCurrentPassword(WrongCurrentPasswordException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", Instant.now().toString());
        body.put("code", 401);
        body.put("error", "Unauthorized");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(401).body(body);
    }
}
