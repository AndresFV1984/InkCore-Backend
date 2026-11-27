package com.inkcore.domain.paper.model;

import com.inkcore.domain.productionorder.model.OutsourcedFulfillmentStatus;
import com.inkcore.domain.productionorder.model.ProductionOrderStatus;
import com.inkcore.domain.station.model.StationProcessStatus;

import java.util.Locale;

/**
 * Estado de un remanente de papel.
 * <p>
 * Se alinea con la etapa de <strong>corte de papel</strong> en Estación
 * (pendiente / en proceso / terminado → {@link #PENDING} / {@link #IN_PROGRESS_CUTTING} /
 * {@link #AVAILABLE}). Si el corte está tercerizado, solo {@link #IN_PROGRESS}
 * (enviado al proveedor) y {@link #AVAILABLE} (Finalizado proveedor).
 * {@link #INACTIVE} es solo para baja manual del administrador.
 */
public enum PaperRemnantStatus {

    PENDING,
    PAUSED,
    UNDER_REVIEW,
    IN_PROGRESS,
    IN_PROGRESS_PREPRESS,
    IN_PROGRESS_CUTTING,
    IN_PROGRESS_PRINTING,
    IN_PROGRESS_FINISHED_PRODUCTS,
    IN_PROGRESS_FINISHING,
    /** Corte terminado (planta) o Finalizado proveedor (tercerizado): reutilizable. */
    AVAILABLE,
    ANULADA,
    /** Baja manual (antes {@code state=false}); no usable en corte. */
    INACTIVE;

    public String getWireValue() {
        return name();
    }

    public boolean isUsableInCutting() {
        return this == AVAILABLE;
    }

    /** Compatibilidad con el boolean legacy {@code state}. */
    public boolean toLegacyState() {
        return this == AVAILABLE;
    }

    public static PaperRemnantStatus fromWire(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("status del remanente es obligatorio");
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT);
        if ("COMPLETED".equals(normalized) || "FINALIZADA".equals(normalized)) {
            return AVAILABLE;
        }
        if ("ACTIVE".equals(normalized) || "TRUE".equals(normalized) || "DISPONIBLE".equals(normalized)) {
            return AVAILABLE;
        }
        if ("FALSE".equals(normalized) || "INACTIVE".equals(normalized) || "INACTIVO".equals(normalized)) {
            return INACTIVE;
        }
        if (ProductionOrderStatus.isAnuladaAlias(normalized)) {
            return ANULADA;
        }
        for (PaperRemnantStatus status : values()) {
            if (status.name().equals(normalized)) {
                return status;
            }
        }
        throw new IllegalArgumentException("status de remanente inválido: " + raw);
    }

    /**
     * Mapea el estado de la OP origen al del remanente.
     * Finalizada ({@code COMPLETED}) → {@link #AVAILABLE}.
     * Preferir {@link #fromStationCuttingStatus} / {@link #fromOutsourcedCuttingFulfillment}
     * cuando se conoce el avance de corte.
     */
    public static PaperRemnantStatus fromProductionOrderStatus(ProductionOrderStatus orderStatus) {
        if (orderStatus == null) {
            return AVAILABLE;
        }
        if (orderStatus == ProductionOrderStatus.COMPLETED) {
            return AVAILABLE;
        }
        return fromWire(orderStatus.getWireValue());
    }

    public static PaperRemnantStatus fromProductionOrderStatusWire(String orderStatusWire) {
        if (orderStatusWire == null || orderStatusWire.isBlank()) {
            return AVAILABLE;
        }
        return fromProductionOrderStatus(ProductionOrderStatus.fromWire(orderStatusWire));
    }

    /**
     * Corte tercerizado: enviado al proveedor → {@link #IN_PROGRESS};
     * Finalizado proveedor → {@link #AVAILABLE}; aún no enviado → {@link #PENDING}.
     */
    public static PaperRemnantStatus fromOutsourcedCuttingFulfillment(OutsourcedFulfillmentStatus status) {
        if (status == null || status == OutsourcedFulfillmentStatus.PENDING) {
            return PENDING;
        }
        if (status == OutsourcedFulfillmentStatus.COMPLETED) {
            return AVAILABLE;
        }
        // DISPATCHED | IN_PROGRESS (enviado / en proceso en proveedor)
        return IN_PROGRESS;
    }

    /**
     * Columna Kanban de corte en Estación (planta).
     */
    public static PaperRemnantStatus fromStationCuttingStatus(StationProcessStatus status) {
        if (status == null || status == StationProcessStatus.PENDIENTE) {
            return PENDING;
        }
        if (status == StationProcessStatus.TERMINADO) {
            return AVAILABLE;
        }
        return IN_PROGRESS_CUTTING;
    }

    public static PaperRemnantStatus fromLegacyState(Boolean state) {
        if (state == null || state) {
            return AVAILABLE;
        }
        return INACTIVE;
    }
}
