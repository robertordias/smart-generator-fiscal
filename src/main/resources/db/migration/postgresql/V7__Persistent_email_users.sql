CREATE TABLE app_user (
 id UUID PRIMARY KEY,
 tenant_id UUID NOT NULL,
 email VARCHAR(100) NOT NULL UNIQUE,
 display_name VARCHAR(160) NOT NULL,
 password_hash VARCHAR(100) NOT NULL,
 role VARCHAR(20) NOT NULL CHECK (role IN ('GESTOR','CLIENTE')),
 issuer_id UUID,
 active BOOLEAN NOT NULL DEFAULT TRUE,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 CHECK (email = LOWER(TRIM(email))),
 CHECK (role <> 'CLIENTE' OR issuer_id IS NOT NULL),
 FOREIGN KEY (tenant_id,issuer_id) REFERENCES issuer(tenant_id,id)
);
