package br.com.fiscal.security.tenant;

import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.*;

import javax.sql.DataSource;

@Configuration
@ConditionalOnProperty(name = "APP_RLS_ENABLED", havingValue = "true")
public class TenantDataSourceConfiguration {
    @Bean
    static BeanPostProcessor tenantDataSources() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String name) {
                // Flyway's separately configured migration DataSource is deliberately not wrapped.
                if (bean instanceof DataSource source
                        && name.equals("dataSource")
                        && !(source instanceof TenantDataSource))
                    return new TenantDataSource(source);
                return bean;
            }
        };
    }
}
