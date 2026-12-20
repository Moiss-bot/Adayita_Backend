-- Ejecutar conectado a la base db_caja, con servicios detenidos y backup.
BEGIN;
LOCK TABLE public.cajas IN ACCESS EXCLUSIVE MODE;
ALTER TABLE public.cajas ADD COLUMN IF NOT EXISTS tipo VARCHAR(20) NOT NULL DEFAULT 'VENTAS';
-- Los registros previos corresponden a ventas con inventario.

-- Retirar exclusivamente la unicidad anterior de fecha (nombres variables de Hibernate).
DO $$
DECLARE r record;
BEGIN
    FOR r IN
        SELECT c.conname
        FROM pg_constraint c JOIN pg_attribute a ON a.attrelid=c.conrelid
        WHERE c.conrelid='public.cajas'::regclass AND c.contype='u'
            AND a.attname='fecha' AND c.conkey=ARRAY[a.attnum]
    LOOP
        EXECUTE format('ALTER TABLE public.cajas DROP CONSTRAINT %I', r.conname);
    END LOOP;
    -- Algunos esquemas antiguos usan un índice único autónomo, no una constraint.
    FOR r IN
        SELECT ns.nspname, cl.relname
        FROM pg_index i
        JOIN pg_class cl ON cl.oid=i.indexrelid
        JOIN pg_namespace ns ON ns.oid=cl.relnamespace
        JOIN pg_attribute a ON a.attrelid=i.indrelid AND a.attnum=i.indkey[0]
        WHERE i.indrelid='public.cajas'::regclass AND i.indisunique
            AND NOT i.indisprimary AND i.indnkeyatts=1 AND i.indnatts=1
            AND i.indpred IS NULL AND i.indexprs IS NULL AND a.attname='fecha'
            AND NOT EXISTS (SELECT 1 FROM pg_constraint c WHERE c.conindid=i.indexrelid)
    LOOP
        EXECUTE format('DROP INDEX %I.%I', r.nspname,r.relname);
    END LOOP;
END $$;

CREATE UNIQUE INDEX IF NOT EXISTS uq_cajas_ventas_fecha
    ON public.cajas (fecha) WHERE tipo = 'VENTAS';
CREATE UNIQUE INDEX IF NOT EXISTS uq_cajas_una_activa
    ON public.cajas ((1)) WHERE estado <> 'CERRADA';
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conrelid = 'public.cajas'::regclass AND conname = 'ck_cajas_tipo_sesion') THEN
        ALTER TABLE public.cajas ADD CONSTRAINT ck_cajas_tipo_sesion CHECK (
            (tipo = 'VENTAS') OR
            (tipo = 'COBRANZAS' AND inventario_id IS NULL AND cuartos_iniciales = 0 AND stock_minimo = 0)
        );
    END IF;
END $$;

COMMIT;
