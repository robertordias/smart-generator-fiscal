package br.com.fiscal.controller;

import br.com.fiscal.dto.response.HealthResponse;
import br.com.fiscal.service.HealthService;

import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class HealthController {
    private final HealthService service;

    public HealthController(HealthService service) {
        this.service = service;
    }

    @GetMapping("/health")
    public ResponseEntity<HealthResponse> health() {
        boolean available = service.available();
        return ResponseEntity.status(available ? 200 : 503)
                .cacheControl(CacheControl.noStore())
                .body(new HealthResponse(available ? "UP" : "DOWN"));
    }
}
