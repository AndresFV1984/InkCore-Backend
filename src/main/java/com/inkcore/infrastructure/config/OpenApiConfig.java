package com.inkcore.infrastructure.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityScheme;
import io.swagger.v3.oas.models.servers.Server;
import io.swagger.v3.oas.models.tags.Tag;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

/**
 * OpenAPI / Swagger UI.
 * <p>
 * {@code Info.description} va vacío (el detalle está en cada {@code @Operation}).
 * Los {@code Tag} llevan una descripción corta de una línea junto al nombre del grupo.
 */
@Configuration
public class OpenApiConfig {

    @Value("${server.servlet.context-path:/InkCore-backend}")
    private String contextPath;

    @Bean
    OpenAPI inkCoreOpenApi() {
        final String scheme = "bearerAuth";
        String basePath = contextPath == null || contextPath.isBlank() ? "" : contextPath;
        return new OpenAPI()
                .info(new Info()
                        .title("InkCore API")
                        .description("")
                        .version("0.0.92")
                        .contact(new Contact().name("InkCore").email("admin@indicolors.com")))
                .servers(List.of(
                        new Server().url(basePath).description("Context path local")
                ))
                .tags(List.of(
                        new Tag().name("Autenticación").description("Login y refresh de tokens"),
                        new Tag().name("Usuarios").description("Gestión de usuarios"),
                        new Tag().name("Clientes").description(
                                "CRUD de clientes; creditDays (Net N) alimenta dueDate de CxC al abrir deuda."),
                        new Tag().name("Proveedores").description("Gestión de proveedores"),
                        new Tag().name("Empresas").description("Catálogo de empresas"),
                        new Tag().name("Configuración").description(
                                "Parámetros generales de la aplicación por compañía (ej. refile de corte cutTrimMm)"),
                        new Tag().name("Vendedores").description("Gestión de vendedores"),
                        new Tag().name("Cuentas bancarias").description("Gestión de cuentas bancarias"),
                        new Tag().name("Terminados").description("Gestión de terminados"),
                        new Tag().name("Acabados").description("Gestión de acabados"),
                        new Tag().name("Papeles").description(
                                "Catálogo (acceptsRemnants + minRemnant), precios, despieces, stock y remanentes "
                                        + "(status alineado a corte de papel; AVAILABLE usable en corte)."),
                        new Tag().name("Tipos de papel").description(
                                "Agrupa los papeles del mismo material (ej. BOND) con distinto gramaje o formato"),
                        new Tag().name("Despieces").description("Catálogo de despieces / patrones de corte"),
                        new Tag().name("Tarifas de corte").description(
                                "Valor del corte por tamaños por pliego, tipo de papel (null = todos), unidad de "
                                        + "empaque y tramos de pliegos (cobro acumulado). /quote simula el cobro."),
                        new Tag().name("Tipos de plancha").description("Catálogo de tipos de plancha"),
                        new Tag().name("Precios de montaje").description("Catálogo de precios de montaje"),
                        new Tag().name("Tarifas por millar").description("Catálogo de tarifas por millar"),
                        new Tag().name("Tarifas por millar postprensa").description(
                                "Tarifas por millar de Terminados y Acabados: tramos de tamaños buenos con valor por "
                                        + "millar (cobro acumulado), por ítem del catálogo o genéricas (catalogItemId null). "
                                        + "Varias activas por ítem; una preferida (preferred) que la OP usa por defecto."),
                        new Tag().name("Tarifas por millar de impresión").description(
                                "Tarifas por millar de Impresión por tipo de tinta (BASIC|PANTONE) y volteo: tramos de "
                                        + "hojas impresas (cobro acumulado). Una preferida por tipo de tinta. En la OP, "
                                        + "printingThousandRateId (Color básico) y pantonePrintingThousandRateId (Pantone)."),
                        new Tag().name("Máquinas").description(
                                "Catálogo por fase/CPC: preferred, setupMinutes, inkZones/usableWidthMm "
                                        + "(obligatorios si impresion-preajuste) y costo/hora"),
                        new Tag().name("Mermas").description(
                                "Rangos y default de merma por proceso; activo/inactivo por proceso. "
                                        + "Pliegos de arranque (makeready) se envían en corte/impresión de la OP "
                                        + "(plannedMakereadyQuantity)."),
                        new Tag().name("Órdenes de producción").description(
                                "Wizard OP (OP-{n}). GET detalle = agregado completo (solo lectura); "
                                        + "GET list = cabecera + tercerización/preprensa ligera "
                                        + "(totalToCharge = quoted_price). Primer IN_PROGRESS* congela baseline "
                                        + "(cost-baseline-lines / estimatesFrozenAt). Costos reales: actual-cost-lines. "
                                        + "Preprensa/corte/impresión/terminados/acabados: outsourcedItemUsages por "
                                        + "plateId×catalogItemId (__plate__ = solo plancha). "
                                        + "Terminados/acabados: machineUsages por plateId×catalogItemId "
                                        + "(merma plannedWastePercentage por slot). "
                                        + "Tercerización PENDING→DISPATCHED→IN_PROGRESS→COMPLETED. "
                                        + "IN_PROGRESS* crea customer_orders (ODP/ABN). ANULADA reemplaza CANCELLED."),
                        new Tag().name("Estación").description(
                                "Bitácora de planta: inbox, eventos, intervalos y reportes. "
                                        + "complete-if-ready y admin-close-stages solo ADMIN "
                                        + "(no auto-finaliza al operar). occurredAt sin zona (sin Z)."),
                        new Tag().name("Reportes").description("Rentabilidad real de órdenes de producción"),
                        new Tag().name("Pedidos").description(
                                "Ledgers comerciales: ENT-{n}, LIQ-{n}, ADN-{n}; documentos CxC (1 ENT/ADN → 1 CxC). "
                                        + "Pagos con paymentConcept + cxcDocumentId; aplicaciones y saldo a favor. "
                                        + "Series ODP / ENT / CXC / ABN / LIQ / RC independientes. "
                                        + "receiptNumber (RC-{n}) indica que la LIQ salió de un recibo de caja."),
                        new Tag().name("Cuentas por cobrar").description(
                                "GET /documents = 1 fila por CxC (ENT|ADN); GET / = resumen 1:1 por OP (legado). "
                                        + "cxcNumber CXC, odpNumber ODP, sourceNumber ENT|ADN. Solo lectura."),
                        new Tag().name("Recibos de caja").description(
                                "Pago de un cliente repartido entre varias de sus CxC (RC-{n}): una LIQ abono por "
                                        + "CxC, todo o nada. Anular el recibo revierte cada LIQ vigente."),
                        new Tag().name("Conversión de color").description("Conversión RGB→CMYK (ICC / LittleCMS)"),
                        new Tag().name("Estimación de tinta").description("Estimación de consumo de tinta CMYK/spot"),
                        new Tag().name("Archivos estimación tinta").description(
                                "Presign PUT y URLs firmadas para inkEstimation en OP"),
                        new Tag().name("Preajuste de tinta CPC").description(
                                "Perfiles CPC (prensa/papel), jobs por OP y feedback de aperturas/densidades"),
                        new Tag().name("Terminales de acceso").description(
                                "Hikvision: CRUD, webhookBaseUrl, apply-config, sync, marcajes y bitácora "
                                        + "(device_sync_logs). Webhook /hikvision/events/{token} está oculto."),
                        new Tag().name("Roles").description("Catálogo de roles"),
                        new Tag().name("Permisos").description("Catálogo de permisos")
                ))
                .components(new Components().addSecuritySchemes(scheme,
                        new SecurityScheme()
                                .name(scheme)
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("""
                                        1) POST /api/v1/users/login
                                        2) Copiar headers.token (quitar el prefijo "Bearer ")
                                        3) Pegar aquí solo el JWT
                                        """)));
    }
}
