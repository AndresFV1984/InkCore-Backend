package com.inkcore.infrastructure.out.persistence.papertype.adapter;

import com.inkcore.domain.papertype.model.PaperType;
import com.inkcore.domain.papertype.ports.out.PaperTypeRepositoryPort;
import com.inkcore.infrastructure.out.persistence.papertype.entity.PaperTypeEntity;
import com.inkcore.infrastructure.out.persistence.papertype.repository.JpaPaperTypeRepository;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Component
public class PaperTypePersistenceAdapter implements PaperTypeRepositoryPort {

    private final JpaPaperTypeRepository repository;

    public PaperTypePersistenceAdapter(JpaPaperTypeRepository repository) {
        this.repository = repository;
    }

    @Override
    @Transactional
    public PaperType save(PaperType paperType) {
        PaperTypeEntity entity = repository.findById(paperType.getPaperTypeId()).orElseGet(PaperTypeEntity::new);
        entity.setPaperTypeId(paperType.getPaperTypeId());
        entity.setCompanyId(paperType.getCompanyId());
        entity.setName(paperType.getName());
        entity.setState(paperType.isState());
        entity.setCreationDate(paperType.getCreationDate());
        return toDomain(repository.save(entity));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<PaperType> findById(String paperTypeId) {
        if (paperTypeId == null || paperTypeId.isBlank()) {
            return Optional.empty();
        }
        return repository.findById(paperTypeId.trim()).map(this::toDomain);
    }

    @Override
    @Transactional(readOnly = true)
    public List<PaperType> findAllByCompanyId(String companyId) {
        if (companyId == null || companyId.isBlank()) {
            return List.of();
        }
        return repository.findAllByCompanyIdOrderByNameAsc(companyId.trim()).stream().map(this::toDomain).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public boolean existsByCompanyIdAndName(String companyId, String name, String excludePaperTypeId) {
        if (companyId == null || name == null) {
            return false;
        }
        return repository.existsByCompanyIdAndNameIgnoreCaseExcluding(
                companyId.trim(), name.trim(), excludePaperTypeId == null ? "" : excludePaperTypeId);
    }

    @Override
    @Transactional(readOnly = true)
    public long countPapersUsing(String paperTypeId) {
        return paperTypeId == null ? 0 : repository.countPapersUsing(paperTypeId);
    }

    @Override
    @Transactional
    public void deleteById(String paperTypeId) {
        repository.deleteById(paperTypeId);
    }

    private PaperType toDomain(PaperTypeEntity entity) {
        return PaperType.reconstitute(
                entity.getPaperTypeId(),
                entity.getCompanyId(),
                entity.getName(),
                entity.isState(),
                entity.getCreationDate()
        );
    }
}
