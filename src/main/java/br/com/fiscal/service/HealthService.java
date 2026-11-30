package br.com.fiscal.service;

import br.com.fiscal.repository.HealthRepository;

import org.springframework.stereotype.Service;

@Service
public class HealthService {
    private final HealthRepository repository;

    public HealthService(HealthRepository repository) {
        this.repository = repository;
    }

    public boolean available() {
        return repository.available();
    }
}
