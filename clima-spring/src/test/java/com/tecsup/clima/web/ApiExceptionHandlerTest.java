package com.tecsup.clima.web;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.server.ResponseStatusException;

class ApiExceptionHandlerTest {

    @Test
    void elMotivoDeUnResponseStatusExceptionLlegaComoMensaje() {
        ResponseEntity<Map<String, Object>> respuesta = new ApiExceptionHandler()
            .estado(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contrasena incorrectos."));

        assertEquals(401, respuesta.getStatusCode().value());
        assertEquals("Correo o contrasena incorrectos.", respuesta.getBody().get("mensaje"));
        assertEquals("Unauthorized", respuesta.getBody().get("error"));
    }
}
