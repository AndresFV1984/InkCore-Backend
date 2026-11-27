package com.inkcore.application.accessdevice;

import com.inkcore.domain.accessdevice.model.AccessDevice;
import com.inkcore.domain.accessdevice.model.AttendanceEvent;
import com.inkcore.domain.accessdevice.ports.out.AttendanceEventRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.DeviceUserMapRepositoryPort;
import com.inkcore.domain.accessdevice.ports.out.AccessDeviceRepositoryPort;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class HikvisionWebhookEventProcessor {

    private static final Pattern EMPLOYEE_PATTERN = Pattern.compile("employeeNo[\"\\s:>]+([^\"<\\s,]+)", Pattern.CASE_INSENSITIVE);
    private static final Pattern TIME_PATTERN = Pattern.compile("dateTime[\"\\s:>]+([^\"<\\s,]+)", Pattern.CASE_INSENSITIVE);

    private final AttendanceEventRepositoryPort eventRepository;
    private final DeviceUserMapRepositoryPort userMapRepository;
    private final AccessDeviceRepositoryPort deviceRepository;
    private final DeviceSyncLogger syncLogger;
    private final ObjectMapper objectMapper;
    private final Clock clock;

    public HikvisionWebhookEventProcessor(
            AttendanceEventRepositoryPort eventRepository,
            DeviceUserMapRepositoryPort userMapRepository,
            AccessDeviceRepositoryPort deviceRepository,
            DeviceSyncLogger syncLogger,
            ObjectMapper objectMapper,
            Clock clock
    ) {
        this.eventRepository = eventRepository;
        this.userMapRepository = userMapRepository;
        this.deviceRepository = deviceRepository;
        this.syncLogger = syncLogger;
        this.objectMapper = objectMapper;
        this.clock = clock;
    }

    public void processWebhook(AccessDevice device, String rawBody) {
        Instant now = Instant.now(clock);
        try {
            ParsedEvent parsed = parse(rawBody);
            if (parsed == null) {
                syncLogger.log(device.getDeviceId(), device.getCompanyId(), "webhook", false, "Payload no reconocido", Map.of());
                return;
            }
            persistEvent(device, parsed, rawBody, "webhook", now);
            deviceRepository.save(device.withLastEventAt(parsed.eventTime() != null ? parsed.eventTime() : now, now));
            // Marcaje ya queda en attendance_events; no duplicar éxito en bitácora.
        } catch (RuntimeException ex) {
            syncLogger.log(device.getDeviceId(), device.getCompanyId(), "webhook", false, ex.getMessage(), Map.of("rawLength", rawBody == null ? 0 : rawBody.length()));
            throw ex;
        }
    }

    public int ingestPollPayload(AccessDevice device, List<Map<String, Object>> rawEvents) {
        int count = 0;
        Instant now = Instant.now(clock);
        for (Map<String, Object> item : rawEvents) {
            String raw = String.valueOf(item.getOrDefault("raw", ""));
            ParsedEvent parsed = parse(raw);
            if (parsed != null) {
                persistEvent(device, parsed, raw, "poll", now);
                count++;
            }
        }
        return count;
    }

    private void persistEvent(AccessDevice device, ParsedEvent parsed, String rawBody, String receivedVia, Instant now) {
        Instant eventTime = parsed.eventTime() != null ? parsed.eventTime() : now;
        if (eventRepository.findByDeviceIdEmployeeNoAndEventTime(device.getDeviceId(), parsed.employeeNo(), eventTime).isPresent()) {
            return;
        }
        String userId = userMapRepository.findByDeviceIdAndEmployeeNo(device.getDeviceId(), parsed.employeeNo())
                .map(com.inkcore.domain.accessdevice.model.DeviceUserMap::getUserId)
                .orElse(null);
        Map<String, Object> payload = new HashMap<>();
        payload.put("raw", truncate(rawBody));
        AttendanceEvent event = AttendanceEvent.createNew(
                device.getDeviceId(),
                device.getCompanyId(),
                parsed.employeeNo(),
                userId,
                parsed.employeeName(),
                eventTime,
                mapAttendanceStatus(device),
                parsed.verifyMode(),
                null,
                null,
                parsed.serialNo(),
                null,
                payload,
                receivedVia,
                now
        );
        eventRepository.save(event);
    }

    private static String mapAttendanceStatus(AccessDevice device) {
        return device.getDefaultDirection() != null ? device.getDefaultDirection() : "unknown";
    }

    private ParsedEvent parse(String rawBody) {
        if (rawBody == null || rawBody.isBlank()) {
            return null;
        }
        try {
            JsonNode root = objectMapper.readTree(rawBody);
            JsonNode eventNode = root.has("AccessControllerEvent") ? root.get("AccessControllerEvent") : root;
            String employeeNo = text(eventNode, "employeeNo");
            if (employeeNo == null) {
                employeeNo = extract(EMPLOYEE_PATTERN, rawBody);
            }
            if (employeeNo == null) {
                return null;
            }
            String dateTime = text(eventNode, "dateTime");
            if (dateTime == null) {
                dateTime = extract(TIME_PATTERN, rawBody);
            }
            Instant eventTime = parseInstant(dateTime);
            String name = text(eventNode, "name");
            String verifyMode = text(eventNode, "verifyMode");
            Long serialNo = eventNode.has("serialNo") ? eventNode.get("serialNo").asLong() : null;
            return new ParsedEvent(employeeNo, name, eventTime, verifyMode, serialNo);
        } catch (Exception ignored) {
            String employeeNo = extract(EMPLOYEE_PATTERN, rawBody);
            if (employeeNo == null) {
                return null;
            }
            return new ParsedEvent(employeeNo, null, parseInstant(extract(TIME_PATTERN, rawBody)), null, null);
        }
    }

    private static String text(JsonNode node, String field) {
        if (node == null || !node.has(field) || node.get(field).isNull()) {
            return null;
        }
        String value = node.get(field).asText();
        return value.isBlank() ? null : value;
    }

    private static Instant parseInstant(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Instant.parse(value);
        } catch (Exception ex) {
            try {
                return java.time.OffsetDateTime.parse(value).toInstant();
            } catch (Exception ignored) {
                return null;
            }
        }
    }

    private static String extract(Pattern pattern, String body) {
        Matcher matcher = pattern.matcher(body);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return null;
    }

    private static String truncate(String raw) {
        if (raw == null) {
            return null;
        }
        return raw.length() > 4000 ? raw.substring(0, 4000) : raw;
    }

    private record ParsedEvent(String employeeNo, String employeeName, Instant eventTime, String verifyMode, Long serialNo) {
    }
}