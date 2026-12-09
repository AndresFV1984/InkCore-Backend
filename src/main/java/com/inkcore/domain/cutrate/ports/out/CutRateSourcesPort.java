package com.inkcore.domain.cutrate.ports.out;

import java.util.List;
import java.util.Map;

/**
 * Fuentes de solo lectura para Tarifas de corte. No modifica Precios papel: solo consulta los
 * valores distintos de "Empaque (pliegos)" de los precios de proveedor activos.
 */
public interface CutRateSourcesPort {

    /** Unidades de empaque distintas de los precios de proveedor activos de la compañía, ascendentes. */
    List<Integer> activePackageUnits(String companyId);

    /**
     * Unidades de empaque de los precios de proveedor activos agrupadas por el tipo de papel del papel
     * (papeles activos con tipo asignado): paperTypeId → empaques ascendentes.
     */
    Map<String, List<Integer>> activePackageUnitsByPaperType(String companyId);
}
