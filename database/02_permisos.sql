-- Solo base nueva y vacía autorizada; psql -v app_role=ihg_app -v marca=IRON_GYM_INSTALL_<32hex>
BEGIN;
DO $$ BEGIN
 IF current_database() IN ('postgres','template0','template1') OR current_database() LIKE '%irongym%' OR EXISTS(SELECT 1 FROM usuarios) THEN RAISE EXCEPTION 'Destino no vacío o protegido'; END IF;
END $$;
SELECT :'marca' ~ '^IRON_GYM_INSTALL_[a-f0-9]{32}$' AS marca_valida \gset
\if :marca_valida
\else
 SELECT 1/0;
\endif
SELECT format('REVOKE CONNECT ON DATABASE %I FROM PUBLIC',current_database()) \gexec
SELECT format('GRANT CONNECT ON DATABASE %I TO %I',current_database(),:'app_role') \gexec
GRANT USAGE ON SCHEMA public TO :"app_role";
GRANT SELECT,INSERT,UPDATE,DELETE ON ALL TABLES IN SCHEMA public TO :"app_role";
GRANT USAGE,SELECT ON ALL SEQUENCES IN SCHEMA public TO :"app_role";
SELECT format('COMMENT ON DATABASE %I IS %L',current_database(),:'marca') \gexec
COMMIT;
