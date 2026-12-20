-- Ejecutar exclusivamente en db_caja, después de 01_db_caja.sql.
BEGIN;
CREATE TABLE IF NOT EXISTS public.caja_reaperturas (
    operation_key uuid PRIMARY KEY,
    caja_id bigint NOT NULL REFERENCES public.cajas(id),
    cierre_operation_key uuid NOT NULL UNIQUE,
    usuario_id bigint NOT NULL,
    usuario_nombre varchar(100) NOT NULL,
    motivo varchar(250) NOT NULL CHECK (length(trim(motivo))>0),
    solicitada timestamptz NOT NULL DEFAULT now(),
    confirmada timestamptz,
    cierre_anterior jsonb NOT NULL
);
CREATE UNIQUE INDEX IF NOT EXISTS uq_caja_reapertura_pendiente
    ON public.caja_reaperturas(caja_id) WHERE confirmada IS NULL;
COMMIT;
