package com.inkcore.application.papertype.usecase;

import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.papertype.exception.PaperTypeConflictException;
import com.inkcore.domain.papertype.model.PaperType;
import com.inkcore.domain.papertype.ports.out.PaperTypeRepositoryPort;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** Casos de uso del catálogo Tipos de papel. La empresa siempre se toma del token. */
@Service
public class PaperTypeUseCases {

    private final PaperTypeRepositoryPort repository;
    private final AuthenticatedCompanyResolver companyResolver;
    private final Clock clock;

    public PaperTypeUseCases(
            PaperTypeRepositoryPort repository,
            AuthenticatedCompanyResolver companyResolver,
            Clock clock
    ) {
        this.repository = repository;
        this.companyResolver = companyResolver;
        this.clock = clock;
    }

    @Transactional
    public PaperType create(String name, Boolean state, Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        PaperType candidate = PaperType.createNew(
                companyId, name, Objects.requireNonNullElse(state, true), LocalDate.now(clock));
        requireUniqueName(candidate);
        return repository.save(candidate);
    }

    @Transactional
    public PaperType update(String paperTypeId, String name, Boolean state, Authentication authentication) {
        PaperType existing = requireOwned(paperTypeId, authentication);
        PaperType updated = existing.update(name, Objects.requireNonNullElse(state, existing.isState()));
        requireUniqueName(updated);
        return repository.save(updated);
    }

    /** Solo se borra un tipo que ningún papel usa; si está en uso, se puede inactivar. */
    @Transactional
    public void delete(String paperTypeId, Authentication authentication) {
        PaperType existing = requireOwned(paperTypeId, authentication);
        long papers = repository.countPapersUsing(existing.getPaperTypeId());
        if (papers > 0) {
            throw PaperTypeConflictException.inUse(existing.getName(), papers);
        }
        repository.deleteById(existing.getPaperTypeId());
    }

    @Transactional(readOnly = true)
    public List<PaperType> list(Boolean state, Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        return repository.findAllByCompanyId(companyId).stream()
                .filter(type -> state == null || type.isState() == state)
                .toList();
    }

    @Transactional(readOnly = true)
    public PaperType get(String paperTypeId, Authentication authentication) {
        return requireOwned(paperTypeId, authentication);
    }

    /** Nombre por id de todos los tipos de la compañía (para mostrar el tipo en Papeles). */
    @Transactional(readOnly = true)
    public Map<String, String> namesById(Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        return repository.findAllByCompanyId(companyId).stream()
                .collect(Collectors.toMap(PaperType::getPaperTypeId, PaperType::getName, (a, b) -> a));
    }

    private PaperType requireOwned(String paperTypeId, Authentication authentication) {
        String companyId = companyResolver.resolveCompanyId(authentication);
        return repository.findById(paperTypeId)
                .filter(type -> companyId.equals(type.getCompanyId()))
                .orElseThrow(() -> new ResourceNotFoundException("PAPER_TYPE_NOT_FOUND", "Tipo de papel no encontrado"));
    }

    private void requireUniqueName(PaperType candidate) {
        if (repository.existsByCompanyIdAndName(
                candidate.getCompanyId(), candidate.getName(), candidate.getPaperTypeId())) {
            throw PaperTypeConflictException.duplicateName(candidate.getName());
        }
    }
}
