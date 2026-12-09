package com.inkcore.domain.cutrate.ports.out;

import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;

import java.util.List;
import java.util.Optional;

public interface CutRateRepositoryPort {

    CutRate save(CutRate cutRate);

    Optional<CutRate> findById(String cutRateId);

    PageResult<CutRate> findPageByCompanyId(String companyId, Boolean state, PageQuery pageQuery);

    /** Todas las tarifas de la compañía (activas e inactivas), ordenadas por "desde". */
    List<CutRate> findAllByCompanyId(String companyId);

    boolean existsByCompanyIdAndNameIgnoreCase(String companyId, String name, String excludeCutRateId);

    /** Elimina la tarifa (solo si ninguna fila de corte la referencia: ver {@link #isReferenced}). */
    void delete(String cutRateId);

    /** True si alguna fila de corte de una OP guarda esta tarifa (FK cut_rate_id). */
    boolean isReferenced(String cutRateId);

    /** Escribe los cambios pendientes (para respetar el nombre único al renombrar tramos). */
    void flush();
}
