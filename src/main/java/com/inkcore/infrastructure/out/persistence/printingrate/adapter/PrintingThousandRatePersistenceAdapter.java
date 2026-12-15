package com.inkcore.infrastructure.out.persistence.printingrate.adapter;

import com.inkcore.domain.printingrate.model.PrintingInkType;
import com.inkcore.domain.printingrate.model.PrintingThousandRate;
import com.inkcore.domain.printingrate.ports.out.PrintingThousandRateRepositoryPort;
import com.inkcore.domain.productionorder.model.FlipType;
import com.inkcore.infrastructure.out.persistence.printingrate.entity.PrintingThousandRateEntity;
import com.inkcore.infrastructure.out.persistence.printingrate.repository.JpaPrintingThousandRateRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
public class PrintingThousandRatePersistenceAdapter implements PrintingThousandRateRepositoryPort {

    private final JpaPrintingThousandRateRepository repository;

    public PrintingThousandRatePersistenceAdapter(JpaPrintingThousandRateRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public PrintingThousandRate save(PrintingThousandRate rate) {
        PrintingThousandRateEntity entity = repository.findById(rate.printingThousandRateId())
                .orElseGet(PrintingThousandRateEntity::new);
        entity.setPrintingThousandRateId(rate.printingThousandRateId());
        entity.setRateGroupId(rate.rateGroupId());
        entity.setCompanyId(rate.companyId());
        entity.setInkType(rate.inkType().name());
        entity.setFlipType(rate.flipType().name());
        entity.setName(rate.name());
        entity.setUnitsFrom(rate.unitsFrom());
        entity.setUnitsTo(rate.unitsTo());
        entity.setValuePerThousand(rate.valuePerThousand());
        entity.setState(rate.state());
        entity.setPreferred(rate.preferred());
        entity.setCreationDate(rate.creationDate());
        return toDomain(repository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PrintingThousandRate> findById(String rateId) {
        if (rateId == null || rateId.isBlank()) {
            return Optional.empty();
        }
        return repository.findById(rateId.trim()).map(PrintingThousandRatePersistenceAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PrintingThousandRate> findAllByCompanyId(String companyId) {
        if (companyId == null || companyId.isBlank()) {
            return List.of();
        }
        return repository.findAllByCompanyIdOrderByNameAscUnitsFromAsc(companyId.trim()).stream()
                .map(PrintingThousandRatePersistenceAdapter::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public void delete(String rateId) {
        repository.deleteById(rateId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isReferenced(String rateId) {
        return rateId != null && repository.isReferencedByPrintEntries(rateId);
    }

    @Override
    @Transactional
    public void flush() {
        repository.flush();
    }

    private static PrintingThousandRate toDomain(PrintingThousandRateEntity e) {
        return new PrintingThousandRate(
                e.getPrintingThousandRateId(),
                e.getRateGroupId(),
                e.getCompanyId(),
                PrintingInkType.fromValue(e.getInkType()),
                FlipType.fromValue(e.getFlipType()),
                e.getName(),
                e.getUnitsFrom(),
                e.getUnitsTo(),
                e.getValuePerThousand(),
                e.isState(),
                e.getCreationDate(),
                e.isPreferred()
        );
    }
}
