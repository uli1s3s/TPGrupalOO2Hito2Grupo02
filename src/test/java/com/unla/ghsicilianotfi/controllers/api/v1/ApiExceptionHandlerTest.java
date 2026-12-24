package com.unla.ghsicilianotfi.controllers.api.v1;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ApiExceptionHandlerTest {

    @Test
    void handleResponseStatusIncluyeElMensajeEnElCuerpo() {
        ApiExceptionHandler handler = new ApiExceptionHandler();
        String mensaje = "No existe la unidad de venta con ID 999";

        ResponseEntity<Map<String, Object>> response = handler.handleResponseStatus(
                new ResponseStatusException(HttpStatus.NOT_FOUND, mensaje));

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
        assertEquals(mensaje, response.getBody().get("mensaje"));
        assertEquals(404, response.getBody().get("status"));
    }
}
