package com.inkcore.domain.papertype.ports.out;

import com.inkcore.domain.papertype.model.PaperType;

import java.util.List;
import java.util.Optional;

public interface PaperTypeRepositoryPort {

    PaperType save(PaperType paperType);

    Optional<PaperType> findById(String paperTypeId);

    /** Todos los tipos de la compañía (activos e inactivos), ordenados por nombre. */
    List<PaperType> findAllByCompanyId(String companyId);

    /** Nombre repetido en la compañía, sin distinguir mayúsculas ni espacios al inicio o al final. */
    boolean existsByCompanyIdAndName(String companyId, String name, String excludePaperTypeId);

    /** Cantidad de papeles que usan el tipo. */
    long countPapersUsing(String paperTypeId);

    void deleteById(String paperTypeId);
}
