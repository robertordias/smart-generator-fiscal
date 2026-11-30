ALTER TABLE nfse_document ADD COLUMN first_transmitted_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE nfse_document ADD COLUMN transmitted_by VARCHAR(100);
ALTER TABLE nfse_document ADD COLUMN transmitted_user_id UUID;

ALTER TABLE nfse_audit ADD COLUMN actor_user_id UUID;
ALTER TABLE nfse_audit ADD COLUMN actor_role VARCHAR(20);
ALTER TABLE nfse_audit ADD COLUMN request_id UUID;
ALTER TABLE nfse_audit ADD COLUMN issuer_id UUID;
ALTER TABLE nfse_audit ADD COLUMN draft_id UUID;
ALTER TABLE nfse_audit ADD COLUMN environment VARCHAR(20);
ALTER TABLE nfse_audit ADD COLUMN document_created_at TIMESTAMP WITH TIME ZONE;
ALTER TABLE nfse_audit ADD COLUMN document_created_by VARCHAR(100);
ALTER TABLE nfse_audit ADD COLUMN amount DECIMAL(18,2);
ALTER TABLE nfse_audit ADD COLUMN competence DATE;
ALTER TABLE nfse_audit ADD COLUMN dps_id VARCHAR(45);
ALTER TABLE nfse_audit ADD COLUMN series VARCHAR(5);
ALTER TABLE nfse_audit ADD COLUMN dps_number BIGINT;
ALTER TABLE nfse_audit ADD COLUMN certificate_id UUID;
ALTER TABLE nfse_audit ADD COLUMN official_number VARCHAR(30);

-- Recover only facts already known in old records; never invent a transmitting user/time.
UPDATE nfse_audit SET
 issuer_id=(SELECT n.issuer_id FROM nfse_document n WHERE n.id=nfse_audit.document_id AND n.tenant_id=nfse_audit.tenant_id),
 draft_id=(SELECT n.draft_id FROM nfse_document n WHERE n.id=nfse_audit.document_id AND n.tenant_id=nfse_audit.tenant_id),
 environment=(SELECT n.environment FROM nfse_document n WHERE n.id=nfse_audit.document_id AND n.tenant_id=nfse_audit.tenant_id),
 document_created_at=(SELECT n.created_at FROM nfse_document n WHERE n.id=nfse_audit.document_id AND n.tenant_id=nfse_audit.tenant_id),
 document_created_by=(SELECT n.created_by FROM nfse_document n WHERE n.id=nfse_audit.document_id AND n.tenant_id=nfse_audit.tenant_id),
 actor_user_id=(SELECT u.id FROM app_user u WHERE u.tenant_id=nfse_audit.tenant_id AND u.email=nfse_audit.actor);
CREATE INDEX nfse_audit_tenant_date ON nfse_audit(tenant_id,occurred_at,id);
CREATE INDEX nfse_audit_document_date ON nfse_audit(tenant_id,document_id,occurred_at,id);
CREATE INDEX nfse_audit_request ON nfse_audit(request_id);

CREATE TABLE security_audit (
 id UUID PRIMARY KEY,
 occurred_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 request_id UUID NOT NULL,
 tenant_id UUID,
 issuer_id UUID,
 actor_user_id UUID,
 actor VARCHAR(100),
 actor_role VARCHAR(20),
 resource_id UUID,
 http_method VARCHAR(10) NOT NULL,
 route VARCHAR(160) NOT NULL,
 http_status INTEGER NOT NULL,
 outcome VARCHAR(20) NOT NULL,
 duration_ms BIGINT NOT NULL,
 CHECK(http_status BETWEEN 100 AND 599),
 CHECK(duration_ms>=0)
);
CREATE INDEX security_audit_tenant_date ON security_audit(tenant_id,occurred_at,id);
CREATE INDEX security_audit_request ON security_audit(request_id);
