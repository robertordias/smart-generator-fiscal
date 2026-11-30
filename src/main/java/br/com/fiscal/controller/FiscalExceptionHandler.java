package br.com.fiscal.controller;

import br.com.fiscal.dto.response.ErrorResponse;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.LinkedHashMap;

@RestControllerAdvice(assignableTypes = FiscalController.class)
public class FiscalExceptionHandler {
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public ErrorResponse conflict() {
        return new ErrorResponse(
                "Cadastro, vigência ou chave já existente; consulte o recurso antes de tentar"
                        + " novamente");
    }

    @ExceptionHandler(ResponseStatusException.class)
    public org.springframework.http.ResponseEntity<ErrorResponse> businessError(
            ResponseStatusException ex) {
        return org.springframework.http.ResponseEntity.status(ex.getStatusCode())
                .body(
                        new ErrorResponse(
                                ex.getReason() == null
                                        ? "Recurso não encontrado ou indisponível"
                                        : ex.getReason()));
    }

    @ExceptionHandler(org.springframework.web.bind.MethodArgumentNotValidException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse validationError(
            org.springframework.web.bind.MethodArgumentNotValidException ex) {
        var fields = new LinkedHashMap<String, String>();
        ex.getBindingResult()
                .getFieldErrors()
                .forEach(
                        e ->
                                fields.putIfAbsent(
                                        e.getField(),
                                        e.getDefaultMessage() == null
                                                ? "Valor inválido"
                                                : e.getDefaultMessage()));
        return new ErrorResponse("Revise os campos informados", fields);
    }
}
