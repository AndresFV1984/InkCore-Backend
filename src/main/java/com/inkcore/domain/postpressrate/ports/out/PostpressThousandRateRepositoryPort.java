package com.inkcore.domain.postpressrate.ports.out;

import com.inkcore.domain.postpressrate.model.PostpressThousandRate;
import com.inkcore.domain.productionorder.model.PostpressType;

import java.util.List;
import java.util.Optional;

public interface PostpressThousandRateRepositoryPort {

    PostpressThousandRate save(PostpressThousandRate rate);

    Optional<PostpressThousandRate> findById(String rateId);

    /** Tarifas de la compañía (activas e inactivas); type null = las de Terminados y Acabados. */
    List<PostpressThousandRate> findAllByCompanyId(String companyId, PostpressType type);

    void delete(String rateId);

    /** True si alguna línea de Terminados/Acabados de una OP guarda este tramo. */
    boolean isReferenced(String rateId);

    void flush();
}
