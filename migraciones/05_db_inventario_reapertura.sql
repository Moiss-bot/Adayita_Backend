-- Ejecutar exclusivamente en db_inventario.
BEGIN;
CREATE TABLE IF NOT EXISTS public.inventario_reaperturas (
    operation_key uuid PRIMARY KEY,
    inventario_id bigint NOT NULL REFERENCES public.inventarios(id),
    cierre_operation_key uuid NOT NULL UNIQUE,
    usuario_id bigint NOT NULL,
    fecha_registro timestamptz NOT NULL DEFAULT now(),
    cierre_anterior jsonb NOT NULL
);
COMMIT;
