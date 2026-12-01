package br.com.fiscal.service;

import br.com.fiscal.model.AuditModels.RequestEvent;
import br.com.fiscal.repository.SecurityAuditRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SecurityAuditService {
    private final SecurityAuditRepository repository;

    public SecurityAuditService(SecurityAuditRepository repository) {
        this.repository = repository;
    }

    /** A failed business transaction must not roll back the request/security trail. */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(RequestEvent event) {
        try (var ignored = br.com.fiscal.security.tenant.TenantContext.use(event.actor())) {
            repository.insert(event);
        }
    }
}
