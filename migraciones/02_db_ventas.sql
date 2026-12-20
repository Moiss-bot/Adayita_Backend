-- Ejecutar conectado a la base db_ventas, con servicios detenidos y backup.
BEGIN;
LOCK TABLE public.jornadas_venta IN ACCESS EXCLUSIVE MODE;
ALTER TABLE public.jornadas_venta ALTER COLUMN inventario_id DROP NOT NULL;

-- Retirar exclusivamente la unicidad anterior de fecha (nombres variables de Hibernate).
DO $$
DECLARE r record;
BEGIN
    FOR r IN
        SELECT c.conname
        FROM pg_constraint c JOIN pg_attribute a ON a.attrelid=c.conrelid
        WHERE c.conrelid='public.jornadas_venta'::regclass AND c.contype='u'
            AND a.attname='fecha' AND c.conkey=ARRAY[a.attnum]
    LOOP
        EXECUTE format('ALTER TABLE public.jornadas_venta DROP CONSTRAINT %I', r.conname);
    END LOOP;
    -- Algunos esquemas antiguos usan un índice único autónomo, no una constraint.
    FOR r IN
        SELECT ns.nspname, cl.relname
        FROM pg_index i
        JOIN pg_class cl ON cl.oid=i.indexrelid
        JOIN pg_namespace ns ON ns.oid=cl.relnamespace
        JOIN pg_attribute a ON a.attrelid=i.indrelid AND a.attnum=i.indkey[0]
        WHERE i.indrelid='public.jornadas_venta'::regclass AND i.indisunique
            AND NOT i.indisprimary AND i.indnkeyatts=1 AND i.indnatts=1
            AND i.indpred IS NULL AND i.indexprs IS NULL AND a.attname='fecha'
            AND NOT EXISTS (SELECT 1 FROM pg_constraint c WHERE c.conindid=i.indexrelid)
    LOOP
        EXECUTE format('DROP INDEX %I.%I', r.nspname,r.relname);
    END LOOP;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_jornadas_ventas_fecha
    ON public.jornadas_venta (fecha) WHERE inventario_id IS NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uq_jornadas_una_activa
    ON public.jornadas_venta ((1)) WHERE estado IN ('ABIERTA','CIERRE_EN_PROCESO');

COMMIT;
