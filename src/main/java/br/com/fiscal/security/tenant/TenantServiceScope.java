package br.com.fiscal.security.tenant;

import br.com.fiscal.model.AuthModels.Account;

import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class TenantServiceScope {
    @Around("execution(public * br.com.fiscal.service..*(..)) && args(account,..)")
    public Object scoped(ProceedingJoinPoint invocation, Account account) throws Throwable {
        try (var ignored = TenantContext.use(account)) {
            return invocation.proceed();
        }
    }
}
