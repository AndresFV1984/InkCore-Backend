package com.inkcore.infrastructure.out.persistence.cutrate.adapter;

import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.ports.out.CutRateRepositoryPort;
import com.inkcore.domain.shared.PageQuery;
import com.inkcore.domain.shared.PageResult;
import com.inkcore.infrastructure.out.persistence.cutrate.entity.CutRateEntity;
import com.inkcore.infrastructure.out.persistence.cutrate.repository.JpaCutRateRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
public class CutRatePersistenceAdapter implements CutRateRepositoryPort {

    private final JpaCutRateRepository repository;

    public CutRatePersistenceAdapter(JpaCutRateRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public CutRate save(CutRate cutRate) {
        CutRateEntity entity = repository.findById(cutRate.getCutRateId()).orElseGet(CutRateEntity::new);
        entity.setCutRateId(cutRate.getCutRateId());
        entity.setCompanyId(cutRate.getCompanyId());
        entity.setName(cutRate.getName());
        entity.setMinSizesPerSheet(cutRate.getMinSizesPerSheet());
        entity.setMaxSizesPerSheet(cutRate.getMaxSizesPerSheet());
        entity.setCutValue(cutRate.getCutValue());
        entity.setState(cutRate.isState());
        entity.setPaperTypeId(cutRate.getPaperTypeId());
        entity.setPackageUnit(cutRate.getPackageUnit());
        entity.setSheetsFrom(cutRate.getSheetsFrom());
        entity.setSheetsTo(cutRate.getSheetsTo());
        entity.setCreationDate(cutRate.getCreationDate());
        return toDomain(repository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CutRate> findById(String cutRateId) {
        if (cutRateId == null || cutRateId.isBlank()) {
            return Optional.empty();
        }
        return repository.findById(cutRateId.trim()).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public PageResult<CutRate> findPageByCompanyId(String companyId, Boolean state, PageQuery pageQuery) {
        PageRequest pageable = PageRequest.of(
                pageQuery.page(),
                pageQuery.size(),
                Sort.by(Sort.Order.asc("minSizesPerSheet"), Sort.Order.asc("name"))
        );
        Page<CutRateEntity> page = state == null
                ? repository.findAllByCompanyId(companyId, pageable)
                : repository.findAllByCompanyIdAndState(companyId, state, pageable);
        return new PageResult<>(
                page.getContent().stream().map(this::toDomain).toList(),
                pageQuery.page(),
                pageQuery.size(),
                page.getTotalElements()
        );
    }

    @Override
    @Transactional(readOnly = true)
    public List<CutRate> findAllByCompanyId(String companyId) {
        if (companyId == null || companyId.isBlank()) {
            return List.of();
        }
        return repository.findAllByCompanyIdOrderByMinSizesPerSheetAsc(companyId.trim()).stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    @Transactional
    public void delete(String cutRateId) {
        repository.deleteById(cutRateId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isReferenced(String cutRateId) {
        return cutRateId != null && repository.isReferencedByPaperRows(cutRateId);
    }

    @Override
    @Transactional
    public void flush() {
        repository.flush();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByCompanyIdAndNameIgnoreCase(String companyId, String name, String excludeCutRateId) {
        if (companyId == null || name == null) {
            return false;
        }
        return repository.existsByCompanyIdAndNameIgnoreCaseExcluding(
                companyId.trim(),
                name.trim(),
                excludeCutRateId == null ? "" : excludeCutRateId
        );
    }

    private CutRate toDomain(CutRateEntity entity) {
        return CutRate.reconstitute(
                entity.getCutRateId(),
                entity.getCompanyId(),
                entity.getName(),
                entity.getMinSizesPerSheet(),
                entity.getMaxSizesPerSheet(),
                entity.getCutValue(),
                entity.isState(),
                entity.getCreationDate(),
                entity.getPaperTypeId(),
                entity.getPackageUnit(),
                entity.getSheetsFrom(),
                entity.getSheetsTo()
        );
    }
}
