package com.inkcore.application.accessdevice;

import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.model.EncryptedDevicePassword;
import com.inkcore.domain.accessdevice.ports.out.AccessDeviceRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.AttendanceEventRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.DeviceUserMapRepositoryPort;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HikvisionWebhookEventProcessorTest {

    private static final Instant FIXED = Instant.parse("2026-07-01T12:00:00Z");

    @Mock
    private AttendanceEventRepositoryPort eventRepository;
    @Mock
    private DeviceUserMapRepositoryPort userMapRepository;
    @Mock
    private AccessDeviceRepositoryPort deviceRepository;
    @Mock
    private DeviceSyncLogger syncLogger;

    private HikvisionWebhookEventProcessor processor;

    @BeforeEach
    void setUp() {
        processor = new HikvisionWebhookEventProcessor(
                eventRepository,
                userMapRepository,
                deviceRepository,
                syncLogger,
                new ObjectMapper(),
                Clock.fixed(FIXED, ZoneOffset.UTC)
        );
        when(eventRepository.findByDeviceIdEmployeeNoAndEventTime(any(), any(), any())).thenReturn(Optional.empty());
    }

    @Test
    void parsesJsonWebhookAndPersists() {
        AccessDevice device = sampleDevice();
        String body = """
                {
                  "AccessControllerEvent": {
                    "employeeNo": "1001",
                    "name": "Andres",
                    "dateTime": "2026-07-01T11:59:00Z",
                    "verifyMode": "face"
                  }
                }
                """;
        processor.processWebhook(device, body);
        ArgumentCaptor<com.inkcore.domain.accessdevice.model.AttendanceEvent> captor =
                ArgumentCaptor.forClass(com.inkcore.domain.accessdevice.model.AttendanceEvent.class);
        verify(eventRepository).save(captor.capture());
        assertEquals("1001", captor.getValue().getEmployeeNo());
        assertEquals("webhook", captor.getValue().getReceivedVia());
    }

    private static AccessDevice sampleDevice() {
        byte[] zeros32 = new byte[32];
        byte[] iv = new byte[12];
        byte[] tag = new byte[16];
        EncryptedDevicePassword enc = new EncryptedDevicePassword(zeros32, iv, tag);
        return AccessDevice.reconstitute(
                "dev-1",
                "co-1",
                "Terminal",
                null,
                null,
                "DS-K1T320MFX",
                null,
                null,
                "192.168.1.64",
                80,
                "http",
                false,
                "admin",
                enc,
                "America/Bogota",
                "manual_auto",
                "check_in",
                "token",
                true,
                null,
                "unknown",
                null,
                null,
                null,
                14,
                200,
                true,
                null,
                FIXED,
                FIXED
        );
    }
}