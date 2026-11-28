package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.paper.model.Paper;
import com.inkcore.domain.paper.ports.out.PaperRepositoryPort;
import com.inkcore.domain.papertype.model.PaperType;
import com.inkcore.domain.papertype.ports.out.PaperTypeRepositoryPort;
import com.inkcore.domain.productionorder.model.Plate;
import com.inkcore.domain.productionorder.model.PlateMounting;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Valida los datos del asistente de montaje de un registro de planchas.
 * <p>
 * El montaje es opcional: sin él, el guardado manual no cambia. Un tipo o papel inactivo solo se acepta
 * si es el que el registro ya tenía guardado (se sigue mostrando donde ya se usó).
 */
@Component
public class PlateMountingValidator {

    private final PaperTypeRepositoryPort paperTypeRepository;
    private final PaperRepositoryPort paperRepository;

    public PlateMountingValidator(PaperTypeRepositoryPort paperTypeRepository, PaperRepositoryPort paperRepository) {
        this.paperTypeRepository = paperTypeRepository;
        this.paperRepository = paperRepository;
    }

    /** Convierte la entrada del API en el valor de dominio; {@code null} si no trae datos. */
    public static PlateMounting toMounting(UpdateProductionOrderPrepressCommand.PlateMountingInput input) {
        if (input == null) {
            return null;
        }
        PlateMounting mounting = new PlateMounting(
                input.mountWidthMm(),
                input.mountHeightMm(),
                input.bleedMm(),
                input.pieceGapMm(),
                trimToNull(input.paperTypeId()),
                input.paperGrammage(),
                PlateMounting.CoatedFilter.parse(input.coatedFilter()),
                trimToNull(input.suggestedPaperId())
        );
        return mounting.isEmpty() ? null : mounting;
    }

    public void validate(
            List<UpdateProductionOrderPrepressCommand.PlateInput> plates,
            String companyId,
            Map<String, Plate> persistedById,
            List<String> errors
    ) {
        for (int i = 0; i < plates.size(); i++) {
            var input = plates.get(i);
            PlateMounting mounting = toMounting(input.mounting());
            if (mounting == null) {
                continue;
            }
            String prefix = "plates[" + i + "].mounting";
            errors.addAll(mounting.violations(prefix));

            String plateId = trimToNull(input.plateId());
            Plate persisted = plateId == null ? null : persistedById.get(plateId);
            PlateMounting saved = persisted == null ? null : persisted.getMounting();

            if (mounting.paperTypeId() != null) {
                PaperType type = paperTypeRepository.findById(mounting.paperTypeId()).orElse(null);
                boolean keepsSaved = saved != null && mounting.paperTypeId().equals(saved.paperTypeId());
                if (type == null || !companyId.equals(type.getCompanyId())) {
                    errors.add(prefix + ".paperTypeId: tipo de papel no encontrado");
                } else if (!type.isState() && !keepsSaved) {
                    errors.add(prefix + ".paperTypeId: el tipo de papel " + type.getName() + " está inactivo");
                }
            }

            if (mounting.suggestedPaperId() != null) {
                Paper paper = paperRepository.findById(mounting.suggestedPaperId()).orElse(null);
                boolean keepsSaved = saved != null && mounting.suggestedPaperId().equals(saved.suggestedPaperId());
                if (paper == null || !companyId.equals(paper.getCompanyId())) {
                    errors.add(prefix + ".suggestedPaperId: papel no encontrado");
                    continue;
                }
                if (keepsSaved) {
                    // El catálogo pudo cambiar después; no bloquear un registro que ya lo tenía.
                    continue;
                }
                if (!paper.isState()) {
                    errors.add(prefix + ".suggestedPaperId: el papel " + paper.getName() + " está inactivo");
                }
                if (mounting.paperTypeId() != null && !Objects.equals(mounting.paperTypeId(), paper.getPaperTypeId())) {
                    errors.add(prefix + ".suggestedPaperId: el papel no es del tipo elegido");
                }
                if (mounting.paperGrammage() != null && paper.getGrammage() != null
                        && mounting.paperGrammage().compareTo(paper.getGrammage()) != 0) {
                    errors.add(prefix + ".suggestedPaperId: el papel no tiene el gramaje elegido");
                }
            }
        }
    }

    private static String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
