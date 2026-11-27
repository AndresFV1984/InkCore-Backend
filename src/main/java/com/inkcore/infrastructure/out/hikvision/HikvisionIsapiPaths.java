package com.inkcore.infrastructure.out.hikvision;

/**
 * Rutas ISAPI (Hikvision). Algunas varían por firmware; revisar contra el manual del modelo.
 */
public final class HikvisionIsapiPaths {

    private HikvisionIsapiPaths() {
    }

  /** GET: información del dispositivo. */
    public static final String DEVICE_INFO = "/ISAPI/System/deviceInfo";

    /** GET: comprobar conectividad / heartbeat. */
    public static final String SYSTEM_STATUS = "/ISAPI/System/status";

    /**
     * PUT: sincronizar hora.
     * TODO: confirmar payload XML/JSON según firmware DS-K1T320MFX.
     */
    public static final String SYSTEM_TIME = "/ISAPI/System/time";

    /**
     * POST: puerta remota.
     * TODO: validar door index y XML para control de acceso.
     */
    public static final String REMOTE_CONTROL_DOOR = "/ISAPI/AccessControl/RemoteControl/door/1";

    /**
     * GET/POST: eventos de acceso.
     * TODO: endpoint exacto puede ser AcsEvent o event fetch; ajustar con hardware real.
     */
    public static final String ACCESS_EVENTS = "/ISAPI/AccessControl/AcsEvent?format=json";

    /**
     * POST: empleado / persona.
     * TODO: revisar UserInfo/Record vs EmployeeNo en firmware actual.
     */
    public static final String USER_INFO_RECORD = "/ISAPI/AccessControl/UserInfo/Record?format=json";

    public static final String USER_INFO_DELETE = "/ISAPI/AccessControl/UserInfo/Delete?format=json";

    /**
     * PUT: parámetros de asistencia.
     * TODO: ruta puede variar en terminales de asistencia vs control de acceso puro.
     */
    public static final String ATTENDANCE_CONFIG = "/ISAPI/AccessControl/attendance/cfg";
}