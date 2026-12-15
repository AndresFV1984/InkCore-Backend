package com.inkcore.infrastructure.out.persistence.postpressrate.adapter;

import com.inkcore.domain.postpressrate.model.PostpressThousandRate;
import com.inkcore.domain.postpressrate.ports.out.PostpressThousandRateRepositoryPort;
import com.inkcore.domain.productionorder.model.PostpressType;
import com.inkcore.infrastructure.out.persistence.postpressrate.entity.PostpressThousandRateEntity;
import com.inkcore.infrastructure.out.persistence.postpressrate.repository.JpaPostpressThousandRateRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
public class PostpressThousandRatePersistenceAdapter implements PostpressThousandRateRepositoryPort {

    private final JpaPostpressThousandRateRepository repository;

    public PostpressThousandRatePersistenceAdapter(JpaPostpressThousandRateRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public PostpressThousandRate save(PostpressThousandRate rate) {
        PostpressThousandRateEntity entity = repository.findById(rate.postpressThousandRateId())
                .orElseGet(PostpressThousandRateEntity::new);
        entity.setPostpressThousandRateId(rate.postpressThousandRateId());
        entity.setRateGroupId(rate.rateGroupId());
        entity.setCompanyId(rate.companyId());
        entity.setPostpressType(rate.postpressType().name());
        entity.setCatalogItemId(rate.catalogItemId());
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
    public Optional<PostpressThousandRate> findById(String rateId) {
        if (rateId == null || rateId.isBlank()) {
            return Optional.empty();
        }
        return repository.findById(rateId.trim()).map(PostpressThousandRatePersistenceAdapter::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PostpressThousandRate> findAllByCompanyId(String companyId, PostpressType type) {
        if (companyId == null || companyId.isBlank()) {
            return List.of();
        }
        List<PostpressThousandRateEntity> rows = type == null
                ? repository.findAllByCompanyIdOrderByNameAscUnitsFromAsc(companyId.trim())
                : repository.findAllByCompanyIdAndPostpressTypeOrderByNameAscUnitsFromAsc(companyId.trim(), type.name());
        return rows.stream().map(PostpressThousandRatePersistenceAdapter::toDomain).toList();
    }

    @Override
    @Transactional
    public void delete(String rateId) {
        repository.deleteById(rateId);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean isReferenced(String rateId) {
        return rateId != null && repository.isReferencedByPostpressLines(rateId);
    }

    @Override
    @Transactional
    public void flush() {
        repository.flush();
    }

    private static PostpressThousandRate toDomain(PostpressThousandRateEntity e) {
        return new PostpressThousandRate(
                e.getPostpressThousandRateId(),
                e.getRateGroupId(),
                e.getCompanyId(),
                PostpressType.fromValue(e.getPostpressType()),
                e.getCatalogItemId(),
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
