package com.inkcore.infrastructure.in.rest.devices;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Schema(name = "RegisterDeviceUserRequest", description = "Enrolamiento de usuario InkCore en el terminal")
public record RegisterDeviceUserRequest(
        @NotBlank
        @Schema(description = "userId de InkCore", requiredMode = Schema.RequiredMode.REQUIRED)
        String userId,
        @NotBlank
        @Schema(description = "employeeNo en el terminal Hikvision", example = "1001",
                requiredMode = Schema.RequiredMode.REQUIRED)
        String employeeNo,
        @Schema(description = "Consentimiento biométrico (Ley 1581)")
        Instant consentAt,
        @Schema(example = "Consentimiento biométrico registrado en recepción")
        String consentNote,
        @Schema(description = "Credenciales a asociar (card/face/fingerprint)")
        List<CredentialRequest> credentials
) {

    @Schema(name = "DeviceCredentialRequest")
    public record CredentialRequest(
            @NotBlank
            @Schema(allowableValues = {"card", "face", "fingerprint", "password", "mixed"},
                    example = "card", requiredMode = Schema.RequiredMode.REQUIRED)
            String credentialType,
            @Schema(example = "12345678")
            String cardNo,
            @Schema(description = "Object key privado de la foto/plantilla facial")
            String faceObjectKey,
            Map<String, Object> fingerprintSlots,
            Map<String, Object> rawMetaJson
    ) {
    }
}
