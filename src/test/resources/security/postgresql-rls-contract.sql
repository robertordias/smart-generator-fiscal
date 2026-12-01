-- Execute somente em banco de teste isolado após Flyway, conectado como migrator.
-- A transação é revertida; dados reais não devem ser usados para esse teste.
BEGIN;
INSERT INTO issuer(id,tenant_id,cnpj,name,municipality) VALUES
 ('11111111-1111-1111-1111-111111111111','aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa','11111111000111','Synthetic A','3550308'),
 ('22222222-2222-2222-2222-222222222222','bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb','22222222000122','Synthetic B','3550308');
SET LOCAL ROLE fiscal_app;
SELECT set_config('app.tenant_id','aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaaa',true),
 set_config('app.issuer_id','11111111-1111-1111-1111-111111111111',true),set_config('app.all_companies','false',true);
DO $$ BEGIN
 IF (SELECT count(*) FROM issuer) <> 1 THEN RAISE EXCEPTION 'RLS tenant isolation failed'; END IF;
 IF EXISTS(SELECT 1 FROM issuer WHERE name='Synthetic B') THEN RAISE EXCEPTION 'Other tenant visible'; END IF;
 BEGIN
  INSERT INTO issuer(id,tenant_id,cnpj,name,municipality) VALUES('33333333-3333-3333-3333-333333333333','bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb','33333333000133','Forbidden','3550308');
  RAISE EXCEPTION 'RLS permitted cross-tenant INSERT';
 EXCEPTION WHEN insufficient_privilege THEN NULL; END;
END $$;
SELECT set_config('app.tenant_id','bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',true),set_config('app.issuer_id','22222222-2222-2222-2222-222222222222',true);
DO $$ BEGIN
 IF (SELECT count(*) FROM issuer) <> 1 OR EXISTS(SELECT 1 FROM issuer WHERE name='Synthetic A') THEN RAISE EXCEPTION 'RLS context switch failed'; END IF;
END $$;
ROLLBACK;
BEGIN;
SET LOCAL ROLE fiscal_app;
DO $$ BEGIN IF EXISTS(SELECT 1 FROM issuer) THEN RAISE EXCEPTION 'Context leaked across transaction'; END IF; END $$;
ROLLBACK;
SELECT 'RLS contract passed' AS result;
