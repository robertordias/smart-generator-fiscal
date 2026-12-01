CREATE TABLE office_membership (
 user_id UUID NOT NULL, tenant_id UUID NOT NULL, role VARCHAR(30) NOT NULL,
 permissions_json TEXT NOT NULL DEFAULT '[]', all_companies BOOLEAN NOT NULL DEFAULT FALSE,
 active BOOLEAN NOT NULL DEFAULT TRUE, PRIMARY KEY(user_id,tenant_id),
 FOREIGN KEY(user_id) REFERENCES app_user(id)
);
CREATE TABLE company_membership (
 user_id UUID NOT NULL, tenant_id UUID NOT NULL, issuer_id UUID NOT NULL,
 role VARCHAR(30) NOT NULL, permissions_json TEXT NOT NULL DEFAULT '[]',
 active BOOLEAN NOT NULL DEFAULT TRUE, PRIMARY KEY(user_id,tenant_id,issuer_id),
 FOREIGN KEY(user_id) REFERENCES app_user(id),
 FOREIGN KEY(tenant_id,issuer_id) REFERENCES issuer(tenant_id,id)
);
CREATE TABLE oidc_identity (
 issuer VARCHAR(255) NOT NULL, subject VARCHAR(255) NOT NULL, user_id UUID NOT NULL,
 created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,
 PRIMARY KEY(issuer,subject), UNIQUE(user_id,issuer), FOREIGN KEY(user_id) REFERENCES app_user(id)
);
INSERT INTO office_membership(user_id,tenant_id,role,all_companies)
 SELECT id,tenant_id,'ADMIN',TRUE FROM app_user WHERE role='GESTOR';
INSERT INTO company_membership(user_id,tenant_id,issuer_id,role,permissions_json)
 SELECT id,tenant_id,issuer_id,'OPERATOR','["audit:read"]' FROM app_user WHERE role='CLIENTE' AND issuer_id IS NOT NULL;
CREATE INDEX company_membership_scope ON company_membership(tenant_id,issuer_id,user_id);
