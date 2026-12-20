-- Ejecutar exclusivamente en db_ventas, después de 02_db_ventas.sql.
BEGIN;
CREATE TABLE IF NOT EXISTS public.jornada_reaperturas (
    operation_key uuid PRIMARY KEY,
    caja_id bigint NOT NULL REFERENCES public.jornadas_venta(caja_id),
    cierre_operation_key uuid NOT NULL UNIQUE,
    fecha_registro timestamptz NOT NULL DEFAULT now(),
    cierre_anterior jsonb NOT NULL
);
COMMIT;
