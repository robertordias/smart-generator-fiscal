-- PostgreSQL RLS/triggers are tested against PostgreSQL, not emulated as a false guarantee in H2.
CREATE INDEX audit_user_history ON security_audit(actor_user_id,occurred_at);
