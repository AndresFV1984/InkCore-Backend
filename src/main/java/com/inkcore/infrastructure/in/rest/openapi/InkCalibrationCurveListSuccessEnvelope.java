package com.inkcore.infrastructure.in.rest.openapi;

import com.inkcore.infrastructure.in.rest.envelope.ApiHeaders;
import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkCalibrationCurveEntity;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Schema;

import java.time.Instant;
import java.util.List;

@Schema(name = "InkCalibrationCurveListSuccessEnvelope", description = "Listado de curvas de calibración CPC")
public record InkCalibrationCurveListSuccessEnvelope(
        @Schema(description = "Metadatos de la respuesta")
        ApiHeaders headers,
        @Schema(description = "Marca de tiempo UTC", example = "2026-11-13T17:00:00Z")
        Instant timestamp,
        @ArraySchema(schema = @Schema(implementation = InkCalibrationCurveEntity.class))
        List<InkCalibrationCurveEntity> data
) {
}
