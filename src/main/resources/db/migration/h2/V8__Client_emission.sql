CREATE TABLE client_emission_settings (
 tenant_id UUID NOT NULL, issuer_id UUID NOT NULL,
 version INTEGER NOT NULL, enabled BOOLEAN NOT NULL DEFAULT FALSE,
 settings_json TEXT NOT NULL, updated_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(tenant_id,issuer_id),
 FOREIGN KEY(tenant_id,issuer_id) REFERENCES issuer(tenant_id,id)
);
CREATE TABLE client_emission_draft (
 draft_id UUID PRIMARY KEY, tenant_id UUID NOT NULL, issuer_id UUID NOT NULL,
 settings_version INTEGER NOT NULL, request_key VARCHAR(80) NOT NULL,
 request_hash VARCHAR(64) NOT NULL, created_by VARCHAR(100) NOT NULL,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 UNIQUE(tenant_id,request_key), FOREIGN KEY(draft_id) REFERENCES draft(id),
 FOREIGN KEY(tenant_id,issuer_id) REFERENCES issuer(tenant_id,id)
);
