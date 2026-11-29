-- Ampliación 18094: ejecutar manualmente sobre el destino autorizado y respaldado.
-- No contiene UPDATE, DELETE, valores por defecto, ni una edad almacenada.
BEGIN;
DO $$ BEGIN
 IF current_database() IN ('postgres','template0','template1') OR current_database() LIKE '%irongym%'
 THEN RAISE EXCEPTION 'Usar únicamente la copia autorizada; no aplicar sobre bases protegidas'; END IF;
END $$;
ALTER TABLE public.usuarios ADD COLUMN IF NOT EXISTS fecha_nacimiento date;
ALTER TABLE public.usuarios ADD COLUMN IF NOT EXISTS celular varchar(9);
DO $$ BEGIN
 IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid='public.usuarios'::regclass AND conname='ck_usuarios_celular_formato') THEN
  ALTER TABLE public.usuarios ADD CONSTRAINT ck_usuarios_celular_formato
   CHECK (celular IS NULL OR celular ~ '^9[0-9]{8}$');
 END IF;
END $$;
COMMENT ON COLUMN public.usuarios.fecha_nacimiento IS 'Fecha de nacimiento informada; edad calculada en Java con America/Lima.';
COMMENT ON COLUMN public.usuarios.celular IS 'Celular peruano de nueve dígitos, conservado como texto; NULL para datos no registrados.';
COMMIT;
