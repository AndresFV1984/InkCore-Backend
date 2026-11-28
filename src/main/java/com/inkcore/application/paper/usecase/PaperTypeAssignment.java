package com.inkcore.application.paper.usecase;

import com.inkcore.domain.papertype.model.PaperType;
import com.inkcore.domain.papertype.ports.out.PaperTypeRepositoryPort;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import org.springframework.stereotype.Component;

/**
 * Reglas del tipo de papel al crear o editar un Papel:
 * <ul>
 *   <li>Al crear es obligatorio.</li>
 *   <li>Al editar no se puede quitar un tipo ya asignado; un papel antiguo sin tipo puede seguir
 *       actualizándose (p. ej. activar / inactivar) mientras no se le asigne uno.</li>
 *   <li>El tipo debe existir y ser de la misma compañía. Un tipo inactivo solo se conserva si el
 *       papel ya lo tenía; no se puede asignar uno inactivo.</li>
 * </ul>
 */
@Component
public class PaperTypeAssignment {

    private final PaperTypeRepositoryPort paperTypeRepository;

    public PaperTypeAssignment(PaperTypeRepositoryPort paperTypeRepository) {
        this.paperTypeRepository = paperTypeRepository;
    }

    public String forCreate(String companyId, String requestedPaperTypeId) {
        String requested = blankToNull(requestedPaperTypeId);
        if (requested == null) {
            throw new IllegalArgumentException("El tipo de papel es obligatorio");
        }
        return resolve(companyId, requested, null);
    }

    public String forUpdate(String companyId, String requestedPaperTypeId, String currentPaperTypeId) {
        String requested = blankToNull(requestedPaperTypeId);
        String current = blankToNull(currentPaperTypeId);
        if (requested == null) {
            if (current != null) {
                throw new IllegalArgumentException("El tipo de papel es obligatorio; no se puede quitar");
            }
            return null;
        }
        return resolve(companyId, requested, current);
    }

    private String resolve(String companyId, String requested, String current) {
        PaperType type = paperTypeRepository.findById(requested)
                .filter(found -> companyId.equals(found.getCompanyId()))
                .orElseThrow(() -> new ResourceNotFoundException("PAPER_TYPE_NOT_FOUND", "Tipo de papel no encontrado"));
        if (!type.isState() && !type.getPaperTypeId().equals(current)) {
            throw new IllegalArgumentException("El tipo de papel \"" + type.getName() + "\" está inactivo");
        }
        return type.getPaperTypeId();
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
