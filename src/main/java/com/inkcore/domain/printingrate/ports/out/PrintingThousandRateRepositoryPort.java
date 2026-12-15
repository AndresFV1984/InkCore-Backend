package com.inkcore.domain.printingrate.ports.out;

import com.inkcore.domain.printingrate.model.PrintingThousandRate;

import java.util.List;
import java.util.Optional;

public interface PrintingThousandRateRepositoryPort {

    PrintingThousandRate save(PrintingThousandRate rate);

    Optional<PrintingThousandRate> findById(String rateId);

    /** Tarifas de la compañía (activas e inactivas). */
    List<PrintingThousandRate> findAllByCompanyId(String companyId);

    void delete(String rateId);

    /** True si algún registro tiro/retiro de Impresión de una OP guarda este tramo. */
    boolean isReferenced(String rateId);

    void flush();
}
