package com.findit.exception;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.*;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handlesApiException() {
        var response = handler.handleApi(ApiException.badRequest("Invalid input"));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid input", response.getBody().get("message"));
    }

    @Test
    void handlesResponseStatusException() {
        var response = handler.handleStatus(
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Not found"));
        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals("Not found", response.getBody().get("message"));
    }

    @Test
    void handlesBadCredentials() {
        var response = handler.handleBadCreds(new BadCredentialsException("wrong"));
        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertEquals("Invalid email or password", response.getBody().get("message"));
    }

    @Test
    void handlesDisabledUser() {
        var response = handler.handleDisabled(new DisabledException("disabled"));
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    void handlesAccessDenied() {
        var response = handler.handleAccessDenied(new AccessDeniedException("denied"));
        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    void handlesIllegalArgument() {
        var response = handler.handleIllegalArg(new IllegalArgumentException("Invalid value"));
        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
        assertEquals("Invalid value", response.getBody().get("message"));
    }

    @Test
    void handlesGenericException() {
        var response = handler.handleGeneric(new Exception("internal"));
        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("An unexpected error occurred.", response.getBody().get("message"));
    }

    @Test
    void responseContainsTimestampAndErrorDetails() {
        var response = handler.handleApi(ApiException.notFound("Missing"));
        assertNotNull(response.getBody().get("timestamp"));
        assertEquals(404, response.getBody().get("status"));
        assertEquals("Not Found", response.getBody().get("error"));
    }
}
