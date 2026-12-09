package com.inkcore.infrastructure.out.persistence.cutrate.adapter;

import com.inkcore.domain.cutrate.ports.out.CutRateSourcesPort;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Lectura de los empaques de Precios papel para Tarifas de corte. Consulta de solo lectura: no
 * cambia el módulo de Precios papel (modelos, repositorios ni lógica).
 */
@Component
public class CutRateSourcesAdapter implements CutRateSourcesPort {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public List<Integer> activePackageUnits(String companyId) {
        if (companyId == null || companyId.isBlank()) {
            return List.of();
        }
        List<Number> rows = entityManager.createNativeQuery("""
                SELECT DISTINCT p.package_unit
                FROM indicolors.paper_supplier_prices p
                WHERE p.company_id = :companyId AND p.state = TRUE AND p.package_unit > 0
                ORDER BY p.package_unit
                """)
                .setParameter("companyId", companyId.trim())
                .getResultList();
        return rows.stream().map(Number::intValue).toList();
    }

    @Override
    @Transactional(readOnly = true)
    @SuppressWarnings("unchecked")
    public Map<String, List<Integer>> activePackageUnitsByPaperType(String companyId) {
        if (companyId == null || companyId.isBlank()) {
            return Map.of();
        }
        List<Object[]> rows = entityManager.createNativeQuery("""
                SELECT DISTINCT pa.paper_type_id, p.package_unit
                FROM indicolors.paper_supplier_prices p
                JOIN indicolors.papers pa ON pa.paper_id = p.paper_id AND pa.company_id = p.company_id
                WHERE p.company_id = :companyId AND p.state = TRUE AND p.package_unit > 0
                  AND pa.state = TRUE AND pa.paper_type_id IS NOT NULL
                ORDER BY pa.paper_type_id, p.package_unit
                """)
                .setParameter("companyId", companyId.trim())
                .getResultList();
        Map<String, List<Integer>> byType = new LinkedHashMap<>();
        for (Object[] row : rows) {
            byType.computeIfAbsent(String.valueOf(row[0]), k -> new ArrayList<>()).add(((Number) row[1]).intValue());
        }
        return byType;
    }
}
