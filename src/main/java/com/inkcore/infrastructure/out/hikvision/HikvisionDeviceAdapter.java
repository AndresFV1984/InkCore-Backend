package com.inkcore.infrastructure.out.hikvision;

import com.inkcore.domain.accessdevice.model.DeviceConnectionParams;
import com.inkcore.domain.accessdevice.model.DeviceUserMap;
import com.inkcore.domain.accessdevice.ports.out.HikvisionDevicePort;
import org.apache.hc.core5.http.ContentType;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class HikvisionDeviceAdapter implements HikvisionDevicePort {

    private static final Pattern SERIAL_PATTERN = Pattern.compile(
            "<serialNumber>([^<]+)</serialNumber>",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern FIRMWARE_PATTERN = Pattern.compile(
            "<firmwareVersion>([^<]+)</firmwareVersion>",
            Pattern.CASE_INSENSITIVE
    );

    private final HikvisionIsapiClient client;

    public HikvisionDeviceAdapter(HikvisionIsapiClient client) {
        this.client = client;
    }

    @Override
    public DeviceProbeResult probe(DeviceConnectionParams params) {
        String body = client.get(params, HikvisionIsapiPaths.SYSTEM_STATUS);
        return new DeviceProbeResult(true, extract(SERIAL_PATTERN, body), extract(FIRMWARE_PATTERN, body), body);
    }

    @Override
    public DeviceProbeResult probeDeviceInfo(DeviceConnectionParams params) {
        String body = client.get(params, HikvisionIsapiPaths.DEVICE_INFO);
        return new DeviceProbeResult(true, extract(SERIAL_PATTERN, body), extract(FIRMWARE_PATTERN, body), body);
    }

    @Override
    public void syncTime(DeviceConnectionParams params, String timezone) {
        // TODO: payload XML conforme al manual ISAPI del terminal
        String body = "<Time><timeZone>" + escapeXml(timezone) + "</timeZone></Time>";
        client.put(params, HikvisionIsapiPaths.SYSTEM_TIME, body, ContentType.APPLICATION_XML);
    }

    @Override
    public void openDoor(DeviceConnectionParams params, int doorIndex) {
        String path = HikvisionIsapiPaths.REMOTE_CONTROL_DOOR.replace("/door/1", "/door/" + doorIndex);
        client.put(params, path, "<RemoteControlDoor><cmd>open</cmd></RemoteControlDoor>", ContentType.APPLICATION_XML);
    }

    @Override
    public void applyAttendanceConfig(DeviceConnectionParams params, Map<String, Object> config) {
        // TODO: mapear config a XML/JSON ISAPI real
        String json = "{\"attendanceMode\":\"" + config.getOrDefault("attendanceMode", "manual_auto") + "\"}";
        client.put(params, HikvisionIsapiPaths.ATTENDANCE_CONFIG, json, ContentType.APPLICATION_JSON);
    }

    @Override
    public List<Map<String, Object>> fetchAccessEvents(DeviceConnectionParams params, Instant since) {
        // TODO: POST con rango de fechas según AcsEvent del firmware
        String body = client.get(params, HikvisionIsapiPaths.ACCESS_EVENTS);
        if (body == null || body.isBlank()) {
            return List.of();
        }
        return List.of(Map.of("raw", body, "since", since.toString()));
    }

    @Override
    public void upsertEmployee(DeviceConnectionParams params, DeviceUserMap map, Map<String, Object> employeePayload) {
        String json = """
                {
                  "UserInfo": {
                    "employeeNo": "%s",
                    "name": "%s",
                    "userType": "normal"
                  }
                }
                """.formatted(
                escapeJson(map.getEmployeeNo()),
                escapeJson(String.valueOf(employeePayload.getOrDefault("name", map.getEmployeeNo())))
        );
        client.post(params, HikvisionIsapiPaths.USER_INFO_RECORD, json, ContentType.APPLICATION_JSON);
    }

    @Override
    public void deleteEmployee(DeviceConnectionParams params, String employeeNo) {
        String json = "{\"UserInfoDelCond\":{\"EmployeeNoList\":[{\"employeeNo\":\"" + escapeJson(employeeNo) + "\"}]}}";
        client.put(params, HikvisionIsapiPaths.USER_INFO_DELETE, json, ContentType.APPLICATION_JSON);
    }

    private static String extract(Pattern pattern, String body) {
        if (body == null) {
            return null;
        }
        Matcher matcher = pattern.matcher(body);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    private static String escapeXml(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }

    private static String escapeJson(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}