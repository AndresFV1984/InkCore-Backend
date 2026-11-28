package com.inkcore.application.productionorder.usecase;

import com.inkcore.domain.paper.model.Paper;
import com.inkcore.domain.paper.ports.out.PaperRepositoryPort;
import com.inkcore.domain.papertype.model.PaperType;
import com.inkcore.domain.papertype.ports.out.PaperTypeRepositoryPort;
import com.inkcore.domain.productionorder.model.Plate;
import com.inkcore.domain.productionorder.model.PlateMounting;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlateMountingValidatorTest {

    private static final String COMPANY = "company-1";

    private PaperTypeRepositoryPort typeRepository;
    private PaperRepositoryPort paperRepository;
    private PlateMountingValidator validator;

    @BeforeEach
    void setUp() {
        typeRepository = mock(PaperTypeRepositoryPort.class);
        paperRepository = mock(PaperRepositoryPort.class);
        validator = new PlateMountingValidator(typeRepository, paperRepository);
        when(typeRepository.findById("type-ok")).thenReturn(Optional.of(type("type-ok", true)));
        when(typeRepository.findById("type-off")).thenReturn(Optional.of(type("type-off", false)));
        when(paperRepository.findById("paper-ok")).thenReturn(Optional.of(paper("paper-ok", "type-ok", "150", true)));
        when(paperRepository.findById("paper-off")).thenReturn(Optional.of(paper("paper-off", "type-off", "150", false)));
        when(paperRepository.findById("paper-200")).thenReturn(Optional.of(paper("paper-200", "type-ok", "200", true)));
    }

    @Test
    void sinMontaje_noValidaNada() {
        List<String> errors = validate(plateInput("p1", null), Map.of());
        assertTrue(errors.isEmpty(), errors.toString());
        assertNull(PlateMountingValidator.toMounting(null));
        assertNull(PlateMountingValidator.toMounting(
                new UpdateProductionOrderPrepressCommand.PlateMountingInput(null, null, null, null, " ", null, null, null)));
    }

    @Test
    void montajeValido_aceptaCeroEnSangradoYSeparacion() {
        List<String> errors = validate(plateInput("p1", mounting("140", "215", "0", "0", "type-ok", "150", "YES", "paper-ok")), Map.of());
        assertTrue(errors.isEmpty(), errors.toString());
    }

    @Test
    void reglasDeValores() {
        List<String> errors = validate(plateInput("p1", mounting("0", null, "-1", "-0.5", null, "0", "QUIZAS", null)), Map.of());
        assertTrue(errors.stream().anyMatch(e -> e.startsWith("plates[0].mounting.mountSize")), errors.toString());
        assertTrue(errors.stream().anyMatch(e -> e.startsWith("plates[0].mounting.mountWidthMm")), errors.toString());
        assertTrue(errors.stream().anyMatch(e -> e.startsWith("plates[0].mounting.bleedMm")), errors.toString());
        assertTrue(errors.stream().anyMatch(e -> e.startsWith("plates[0].mounting.pieceGapMm")), errors.toString());
        assertTrue(errors.stream().anyMatch(e -> e.startsWith("plates[0].mounting.paperGrammage")), errors.toString());
        assertTrue(errors.stream().anyMatch(e -> e.startsWith("plates[0].mounting.coatedFilter")), errors.toString());
    }

    @Test
    void tipoYPapelDeben_existirEnLaCompania() {
        when(paperRepository.findById("paper-other")).thenReturn(Optional.of(
                Paper.reconstitute("paper-other", "company-2", "X", BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, "cm",
                        false, false, null, null, null, true, LocalDate.of(2026, 1, 1), LocalDateTime.of(2026, 1, 1, 0, 0))));
        List<String> errors = validate(plateInput("p1", mounting("140", "215", "3", "0", "type-missing", "150", "ALL", "paper-other")), Map.of());
        assertTrue(errors.contains("plates[0].mounting.paperTypeId: tipo de papel no encontrado"), errors.toString());
        assertTrue(errors.contains("plates[0].mounting.suggestedPaperId: papel no encontrado"), errors.toString());
    }

    @Test
    void inactivos_soloSiYaEstabanGuardados() {
        var input = plateInput("p1", mounting("140", "215", "3", "0", "type-off", "150", "ALL", "paper-off"));
        List<String> nuevos = validate(input, Map.of());
        assertEquals(2, nuevos.size(), nuevos.toString());
        assertTrue(nuevos.stream().allMatch(e -> e.contains("inactivo")), nuevos.toString());

        Plate persisted = new Plate();
        persisted.setPlateId("p1");
        persisted.setMounting(new PlateMounting(new BigDecimal("140"), new BigDecimal("215"), new BigDecimal("3"),
                BigDecimal.ZERO, "type-off", new BigDecimal("150"), PlateMounting.CoatedFilter.ALL, "paper-off"));
        List<String> guardados = validate(input, Map.of("p1", persisted));
        assertTrue(guardados.isEmpty(), guardados.toString());
    }

    @Test
    void papelSugeridoNuevo_debeCoincidirConTipoYGramaje() {
        List<String> errors = validate(plateInput("p1", mounting("140", "215", "3", "0", "type-ok", "150", "ALL", "paper-200")), Map.of());
        assertEquals(List.of("plates[0].mounting.suggestedPaperId: el papel no tiene el gramaje elegido"), errors);
    }

    private List<String> validate(UpdateProductionOrderPrepressCommand.PlateInput input, Map<String, Plate> persisted) {
        List<String> errors = new ArrayList<>();
        validator.validate(List.of(input), COMPANY, persisted, errors);
        return errors;
    }

    private static UpdateProductionOrderPrepressCommand.PlateMountingInput mounting(
            String w, String h, String bleed, String gap, String typeId, String grammage, String coated, String paperId
    ) {
        return new UpdateProductionOrderPrepressCommand.PlateMountingInput(
                dec(w), dec(h), dec(bleed), dec(gap), typeId, dec(grammage), coated, paperId);
    }

    private static UpdateProductionOrderPrepressCommand.PlateInput plateInput(
            String plateId, UpdateProductionOrderPrepressCommand.PlateMountingInput mounting
    ) {
        return new UpdateProductionOrderPrepressCommand.PlateInput(
                plateId, "4 COLORES", null, 1000, 2, new BigDecimal("50"), new BigDecimal("35"), "m-1",
                100, 4, null, null, false, null, false, null, null, null, null, mounting);
    }

    private static BigDecimal dec(String value) {
        return value == null ? null : new BigDecimal(value);
    }

    private static PaperType type(String id, boolean active) {
        return PaperType.reconstitute(id, COMPANY, "Tipo " + id, active, LocalDate.of(2026, 1, 1));
    }

    private static Paper paper(String id, String typeId, String grammage, boolean active) {
        return Paper.reconstitute(id, COMPANY, "Papel " + id, new BigDecimal(grammage),
                        new BigDecimal("70"), new BigDecimal("100"), "cm", true, false, null, null, null, active,
                        LocalDate.of(2026, 1, 1), LocalDateTime.of(2026, 1, 1, 0, 0))
                .withPaperTypeId(typeId);
    }
}
