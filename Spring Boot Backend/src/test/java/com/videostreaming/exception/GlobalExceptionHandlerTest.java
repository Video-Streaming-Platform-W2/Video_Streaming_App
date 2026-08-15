package com.videostreaming.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.videostreaming.dto.ApiResponse;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.dao.DataRetrievalFailureException;

class GlobalExceptionHandlerTest {

    @Test
    void returnsAgeRestrictionAsForbiddenWithUsefulMessage() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        ResponseEntity<ApiResponse<Object>> response = handler.handleAccessDenied(
                new AccessDeniedException("This content is not available for the selected profile"));

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
        assertFalse(response.getBody().getSuccess());
        assertEquals("This content is not available for the selected profile",
                response.getBody().getMessage());
    }

    @Test
    void hidesJdbcAndSqlDetailsFromClientResponse() {
        GlobalExceptionHandler handler = new GlobalExceptionHandler();
        ResponseEntity<ApiResponse<Object>> response = handler.handleDataAccess(
                new DataRetrievalFailureException(
                        "JDBC exception executing SQL [select secret from missing_table]"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertFalse(response.getBody().getSuccess());
        assertEquals("Database operation failed. Please try again.",
                response.getBody().getMessage());
    }
}
