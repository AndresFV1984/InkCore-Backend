package com.inkcore.infrastructure.in.rest.devices;

import com.inkcore.domain.accessdevice.ports.out.HikvisionDevicePort.DeviceProbeResult;
import io.swagger.v3.oas.annotations.media.Schema;

@Schema(name = "DeviceProbeResponse", description = "Resultado de probe ISAPI")
public record DeviceProbeResponse(
        @Schema(example = "true")
        boolean online,
        @Schema(example = "DS-K1T320MFX-123456")
        String serialNumber,
        @Schema(example = "V4.5.0")
        String firmwareVersion
) {

    public static DeviceProbeResponse from(DeviceProbeResult result) {
        return new DeviceProbeResponse(result.online(), result.serialNumber(), result.firmwareVersion());
    }
}
