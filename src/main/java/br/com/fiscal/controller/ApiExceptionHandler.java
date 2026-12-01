package br.com.fiscal.controller;

import br.com.fiscal.dto.response.ErrorResponse;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice(
        assignableTypes = {
            AuthController.class,
            BffAuthController.class,
            AccessAdministrationController.class,
            NfseController.class,
            ClientEmissionController.class,
            OfficeController.class
        })
public class ApiExceptionHandler {
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<ErrorResponse> business(ResponseStatusException ex) {
        return ResponseEntity.status(ex.getStatusCode())
                .body(
                        new ErrorResponse(
                                ex.getReason() == null
                                        ? "Recurso não encontrado"
                                        : ex.getReason()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse invalid(MethodArgumentNotValidException ex) {
        return new ErrorResponse(
                "Revise os campos obrigatórios: "
                        + ex.getBindingResult().getFieldErrors().stream()
                                .map(e -> e.getField())
                                .distinct()
                                .collect(java.util.stream.Collectors.joining(", ")));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse conflict() {
        return new ErrorResponse(
                "Uma configuração ou emissão com essa identificação já existe. Atualize a"
                        + " consulta");
    }
}
