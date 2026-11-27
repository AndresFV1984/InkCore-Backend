package com.inkcore.infrastructure.in.rest.devices;

final class DeviceSwaggerExamples {

    static final String DEVICE_ID = "access-device-seed-001";
    static final String MAP_ID = "access-map-seed-001";

    static final String REGISTER_BODY = """
            {
              "name": "Portería principal",
              "description": "Terminal Hikvision DS-K1T320MFX",
              "location": "Recepción",
              "model": "DS-K1T320MFX",
              "serialNumber": null,
              "ipAddress": "192.168.1.64",
              "port": 80,
              "protocol": "http",
              "verifyTls": false,
              "username": "admin",
              "password": "DevicePassword123!",
              "timezone": "America/Bogota",
              "attendanceMode": "manual_auto",
              "defaultDirection": "check_in",
              "webhookEnabled": true,
              "webhookBaseUrl": "https://inkcore.example.com/InkCore-backend",
              "schedules": [
                {
                  "status": "check_in",
                  "startTime": "06:00",
                  "endTime": "10:00",
                  "daysOfWeek": [1, 2, 3, 4, 5],
                  "active": true
                },
                {
                  "status": "check_out",
                  "startTime": "16:00",
                  "endTime": "21:00",
                  "daysOfWeek": [1, 2, 3, 4, 5],
                  "active": true
                }
              ]
            }
            """;

    static final String UPDATE_BODY = """
            {
              "name": "Portería principal",
              "description": "Terminal Hikvision DS-K1T320MFX",
              "location": "Recepción",
              "model": "DS-K1T320MFX",
              "serialNumber": null,
              "ipAddress": "192.168.1.64",
              "port": 80,
              "protocol": "http",
              "verifyTls": false,
              "username": "admin",
              "password": null,
              "timezone": "America/Bogota",
              "attendanceMode": "manual_auto",
              "defaultDirection": "check_in",
              "webhookEnabled": true,
              "webhookBaseUrl": "https://inkcore.example.com/InkCore-backend",
              "schedules": [
                {
                  "status": "check_in",
                  "startTime": "06:00",
                  "endTime": "10:00",
                  "daysOfWeek": [1, 2, 3, 4, 5],
                  "active": true
                }
              ]
            }
            """;

    static final String TEST_CONNECTION_BODY = """
            {
              "ipAddress": "192.168.1.64",
              "port": 80,
              "protocol": "http",
              "verifyTls": false,
              "username": "admin",
              "password": "DevicePassword123!"
            }
            """;

    static final String REGISTER_USER_BODY = """
            {
              "userId": "seed-cfg-9f1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c",
              "employeeNo": "1001",
              "consentAt": "2026-11-20T15:00:00Z",
              "consentNote": "Consentimiento biométrico registrado en recepción",
              "credentials": [
                {
                  "credentialType": "card",
                  "cardNo": "12345678",
                  "faceObjectKey": null,
                  "fingerprintSlots": null,
                  "rawMetaJson": null
                }
              ]
            }
            """;

    static final String UPDATE_USER_BODY = """
            {
              "employeeNo": "1001",
              "consentAt": "2026-11-20T15:00:00Z",
              "consentNote": "Consentimiento actualizado"
            }
            """;

    static final String DEVICE = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "deviceId": "access-device-seed-001",
                "companyId": "company-seed-001",
                "name": "Portería principal",
                "description": "Terminal demo Hikvision DS-K1T320MFX",
                "location": "Recepción",
                "model": "DS-K1T320MFX",
                "serialNumber": null,
                "firmwareVersion": null,
                "ipAddress": "192.168.1.64",
                "port": 80,
                "protocol": "http",
                "verifyTls": false,
                "username": "admin",
                "timezone": "America/Bogota",
                "attendanceMode": "manual_auto",
                "defaultDirection": "check_in",
                "webhookEnabled": true,
                "webhookBaseUrl": "https://inkcore.example.com/InkCore-backend",
                "schedules": [
                  {
                    "scheduleId": "access-sched-seed-001",
                    "deviceId": "access-device-seed-001",
                    "companyId": "company-seed-001",
                    "status": "check_in",
                    "startTime": "06:00",
                    "endTime": "10:00",
                    "daysOfWeek": [1, 2, 3, 4, 5],
                    "active": true
                  }
                ],
                "status": "unknown",
                "lastSeenAt": null,
                "lastEventAt": null,
                "lastSyncAt": null,
                "active": true,
                "createdBy": "seed-cfg-9f1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c",
                "createdAt": "2026-11-20T12:00:00Z",
                "updatedAt": "2026-11-20T12:00:00Z"
              }
            }
            """;

    static final String CREATED = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 201,
                "code": "CREATED",
                "description": "Device registered"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "deviceId": "access-device-seed-001",
                "companyId": "company-seed-001",
                "name": "Portería principal",
                "description": "Terminal Hikvision DS-K1T320MFX",
                "location": "Recepción",
                "model": "DS-K1T320MFX",
                "serialNumber": null,
                "firmwareVersion": null,
                "ipAddress": "192.168.1.64",
                "port": 80,
                "protocol": "http",
                "verifyTls": false,
                "username": "admin",
                "timezone": "America/Bogota",
                "attendanceMode": "manual_auto",
                "defaultDirection": "check_in",
                "webhookEnabled": true,
                "webhookBaseUrl": "https://inkcore.example.com/InkCore-backend",
                "schedules": [],
                "status": "unknown",
                "lastSeenAt": null,
                "lastEventAt": null,
                "lastSyncAt": null,
                "active": true,
                "createdBy": "seed-cfg-9f1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c",
                "createdAt": "2026-11-20T20:00:00Z",
                "updatedAt": "2026-11-20T20:00:00Z"
              }
            }
            """;

    static final String LIST = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "items": [
                  {
                    "deviceId": "access-device-seed-001",
                    "companyId": "company-seed-001",
                    "name": "Portería principal",
                    "description": "Terminal demo Hikvision DS-K1T320MFX",
                    "location": "Recepción",
                    "model": "DS-K1T320MFX",
                    "serialNumber": null,
                    "firmwareVersion": null,
                    "ipAddress": "192.168.1.64",
                    "port": 80,
                    "protocol": "http",
                    "verifyTls": false,
                    "username": "admin",
                    "timezone": "America/Bogota",
                    "attendanceMode": "manual_auto",
                    "defaultDirection": "check_in",
                    "webhookEnabled": true,
                    "webhookBaseUrl": null,
                    "schedules": [],
                    "status": "unknown",
                    "lastSeenAt": null,
                    "lastEventAt": null,
                    "lastSyncAt": null,
                    "active": true,
                    "createdBy": "seed-cfg-9f1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c",
                    "createdAt": "2026-11-20T12:00:00Z",
                    "updatedAt": "2026-11-20T12:00:00Z"
                  }
                ],
                "page": 0,
                "size": 20,
                "totalElements": 1,
                "totalPages": 1
              }
            }
            """;

    static final String PROBE = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "online": true,
                "serialNumber": "DS-K1T320MFX-123456",
                "firmwareVersion": "V4.5.0"
              }
            }
            """;

    static final String WEBHOOK_INFO = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "webhookUrl": "https://inkcore.example.com/InkCore-backend/hikvision/events/seed-webhook-token-access-device-001",
                "webhookToken": "seed-webhook-token-access-device-001",
                "webhookEnabled": true
              }
            }
            """;

    static final String LOGS = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "items": [
                  {
                    "logId": "d7e8f9a0-b1c2-4344-d5e6-f7a8b9c0d1e2",
                    "deviceId": "access-device-seed-001",
                    "companyId": "company-seed-001",
                    "action": "test_connection",
                    "success": true,
                    "message": "ISAPI reachable",
                    "createdAt": "2026-11-20T19:55:00Z"
                  },
                  {
                    "logId": "e8f9a0b1-c2d3-4455-e6f7-a8b9c0d1e2f3",
                    "deviceId": "access-device-seed-001",
                    "companyId": "company-seed-001",
                    "action": "apply_config",
                    "success": true,
                    "message": "Webhook + schedules applied",
                    "createdAt": "2026-11-20T19:56:00Z"
                  }
                ],
                "page": 0,
                "size": 20,
                "totalElements": 2,
                "totalPages": 1
              }
            }
            """;

    static final String EVENTS = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "items": [
                  {
                    "eventId": "attendance-event-seed-001",
                    "deviceId": "access-device-seed-001",
                    "companyId": "company-seed-001",
                    "employeeNo": "1001",
                    "userId": "seed-cfg-9f1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c",
                    "employeeName": "Operario Demo",
                    "eventTime": "2026-11-20T13:05:00Z",
                    "attendanceStatus": "check_in",
                    "verifyMode": "cardOrFace",
                    "receivedVia": "webhook",
                    "createdAt": "2026-11-20T13:05:01Z"
                  }
                ],
                "page": 0,
                "size": 20,
                "totalElements": 1,
                "totalPages": 1
              }
            }
            """;

    static final String USER_MAP = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "mapId": "access-map-seed-001",
                "deviceId": "access-device-seed-001",
                "companyId": "company-seed-001",
                "userId": "seed-cfg-9f1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c",
                "employeeNo": "1001",
                "syncStatus": "pending",
                "lastError": null,
                "syncedAt": null,
                "consentAt": "2026-11-20T15:00:00Z",
                "consentNote": "Consentimiento biométrico registrado en recepción",
                "createdAt": "2026-11-20T15:00:00Z",
                "updatedAt": "2026-11-20T15:00:00Z"
              }
            }
            """;

    static final String USER_CREATED = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 201,
                "code": "CREATED",
                "description": "Device user enrolled"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "mapId": "access-map-seed-001",
                "deviceId": "access-device-seed-001",
                "companyId": "company-seed-001",
                "userId": "seed-cfg-9f1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c",
                "employeeNo": "1001",
                "syncStatus": "pending",
                "lastError": null,
                "syncedAt": null,
                "consentAt": "2026-11-20T15:00:00Z",
                "consentNote": "Consentimiento biométrico registrado en recepción",
                "createdAt": "2026-11-20T20:00:00Z",
                "updatedAt": "2026-11-20T20:00:00Z"
              }
            }
            """;

    static final String USERS_LIST = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "items": [
                  {
                    "mapId": "access-map-seed-001",
                    "deviceId": "access-device-seed-001",
                    "companyId": "company-seed-001",
                    "userId": "seed-cfg-9f1a2b3c4d5e6f7a8b9c0d1e2f3a4b5c",
                    "employeeNo": "1001",
                    "syncStatus": "synced",
                    "lastError": null,
                    "syncedAt": "2026-11-20T15:10:00Z",
                    "consentAt": "2026-11-20T15:00:00Z",
                    "consentNote": "Consentimiento biométrico registrado en recepción",
                    "createdAt": "2026-11-20T15:00:00Z",
                    "updatedAt": "2026-11-20T15:10:00Z"
                  }
                ],
                "page": 0,
                "size": 20,
                "totalElements": 1,
                "totalPages": 1
              }
            }
            """;

    static final String APPLY_CONFIG = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "webhook": "ok",
                "schedules": "ok",
                "time": "ok"
              }
            }
            """;

    static final String SYNC_TIME = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "status": "synced"
              }
            }
            """;

    static final String SYNC_EVENTS = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "ingested": 3
              }
            }
            """;

    static final String OPEN_DOOR = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "status": "opened"
              }
            }
            """;

    static final String DELETED = """
            {
              "headers": {
                "correlationId": "a1b2c3d4-e5f6-7890-abcd-ef1234567890",
                "statusCode": 200,
                "code": "OK",
                "description": "OK"
              },
              "timestamp": "2026-11-20T20:00:00Z",
              "data": {
                "status": "deleted"
              }
            }
            """;

    private DeviceSwaggerExamples() {
    }
}
