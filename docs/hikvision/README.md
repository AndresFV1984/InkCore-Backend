# Hikvision / terminales de acceso (InkCore Backend)

Integración hexagonal para terminales Hikvision (modelo de referencia **DS-K1T320MFX**) vía **ISAPI** (digest auth) y webhook de eventos.

## Variables de entorno

| Variable | Descripción |
|----------|-------------|
| `DEVICE_SECRET_KEY` | 64 caracteres hex (32 bytes) para AES-256-GCM de contraseñas en `access_devices`. |
| `DEVICE_PUBLIC_BASE_URL` | URL pública del backend (incl. context path si aplica) para armar la URL del webhook en la UI. |
| `DEVICE_JOBS_ENABLED` | `true`/`false` — health check y poll de eventos (`AccessDeviceJobs`). |
| `DEVICE_HEALTH_CRON` | Cron Spring para ping ISAPI (default cada 5 min). |
| `DEVICE_EVENT_POLL_CRON` | Cron para sincronizar eventos por poll (default cada 10 min). |
| `DEVICE_CONNECT_TIMEOUT_MS` / `DEVICE_READ_TIMEOUT_MS` | Timeouts HTTP hacia el terminal. |

Ver también `.env.example`.

## API administrada

- Base: `/api/v1/devices` (JWT, rol **ADMINISTRADOR**).
- Webhook (sin JWT): `POST /hikvision/events/{webhook_token}`.

Las contraseñas del dispositivo **nunca** se devuelven en JSON. La biometría de empleados vive en `device_user_credentials`, no en `users`.

## Demo / seed

Flyway `V71` inserta `access-device-seed-001` con ciphertext placeholder. Tras desplegar, registrar la contraseña real desde la UI o actualizar el registro con `PUT /api/v1/devices/update/{id}`.

Clave de demo en `application.yaml` (`inkcore.devices.secret-key-hex`) — **cambiar en producción**.

## ISAPI

Cliente: `HikvisionIsapiClient` (Apache HttpClient 5, digest). Rutas en `HikvisionIsapiPaths`; las marcadas con `TODO` deben validarse contra el firmware del terminal.

## Esquema BD

Tablas Flyway `V71`–`V76`: `access_devices`, `device_attendance_schedules`, `device_user_map`, `device_user_credentials`, `attendance_events`, `device_sync_logs`.