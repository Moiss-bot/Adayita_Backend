package com.adayita.caja.dto;
import com.fasterxml.jackson.databind.JsonNode;
import java.time.Instant;
import java.util.UUID;

public record ReaperturaCajaResponse(UUID operationKey, UUID cierreOperationKey, Long cajaId,
        Long usuarioId, String usuarioNombre, String motivo, Instant solicitada,
        Instant confirmada, JsonNode cierreAnterior) {}
