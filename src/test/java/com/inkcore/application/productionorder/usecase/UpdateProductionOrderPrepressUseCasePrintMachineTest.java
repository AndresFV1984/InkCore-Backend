package com.inkcore.application.productionorder.usecase;

import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.assemblyprice.ports.out.AssemblyPriceRepositoryPort;
import com.inkcore.domain.machine.model.Machine;
import com.inkcore.domain.machine.model.MachineType;
import com.inkcore.domain.machine.model.PrintSheetLimits;
import com.inkcore.domain.machine.ports.out.MachineRepositoryPort;
import com.inkcore.domain.platetype.ports.out.PlateTypeRepositoryPort;
import com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException;
import com.inkcore.domain.productionorder.model.Plate;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.ports.out.CostBaselineLineRepositoryPort;
import com.inkcore.domain.productionorder.ports.out.ProductionOrderRepositoryPort;
import com.inkcore.domain.user.ports.out.UserRepositoryPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Máquina de impresión por registro de planchas: obligatoriedad solo en registros nuevos,
 * validación del tamaño hoja contra los límites de la máquina y conservación de datos al guardar y releer.
 */
@ExtendWith(MockitoExtension.class)
class UpdateProductionOrderPrepressUseCasePrintMachineTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-11-26T12:00:00Z");
    private static final String COMPANY = "company-1";

    @Mock ProductionOrderRepositoryPort repository;
    @Mock AuthenticatedCompanyResolver companyResolver;
    @Mock UserRepositoryPort userRepository;
    @Mock PlateTypeRepositoryPort plateTypeRepository;
    @Mock MachineRepositoryPort machineRepository;
    @Mock AssemblyPriceRepositoryPort assemblyPriceRepository;
    @Mock ProductionOrderCostingCoordinator costing;
    @Mock CostBaselineLineRepositoryPort baselineLineRepository;

    private UpdateProductionOrderPrepressUseCase useCase;
    private UsernamePasswordAuthenticationToken auth;

    @BeforeEach
    void setUp() {
        ProductionOrderSupport support = new ProductionOrderSupport(
                repository, companyResolver, Clock.fixed(FIXED_NOW, ZoneOffset.UTC));
        useCase = new UpdateProductionOrderPrepressUseCase(
                support,
                new ProductionOrderOperatorsApplier(userRepository),
                new OutsourcedStagesApplier(
                        mock(com.inkcore.application.station.StationOrderProgressService.class),
                        mock(PaperRemnantStatusSync.class)),
                mock(OutsourcedItemUsagesApplier.class),
                plateTypeRepository,
                machineRepository,
                assemblyPriceRepository,
                costing,
                baselineLineRepository,
                mock(SyncFrozenPlateBaselines.class),
                new PlateMountingValidator(mock(com.inkcore.domain.papertype.ports.out.PaperTypeRepositoryPort.class), mock(com.inkcore.domain.paper.ports.out.PaperRepositoryPort.class))
        );
        auth = new UsernamePasswordAuthenticationToken("user-1", "n/a", List.of());
        when(companyResolver.resolveCompanyId(auth)).thenReturn(COMPANY);
        when(companyResolver.resolveUserId(auth)).thenReturn("user-1");
    }

    private ProductionOrder stubOrder(Plate... persisted) {
        ProductionOrder order = ProductionOrder.reconstitute();
        order.setProductionOrderId("order-1");
        order.setCompanyId(COMPANY);
        order.setVersion(2L);
        order.setPlates(List.of(persisted));
        when(repository.findById("order-1")).thenReturn(Optional.of(order));
        return order;
    }

    private void stubSave() {
        when(repository.save(any(ProductionOrder.class))).thenAnswer(inv -> inv.getArgument(0));
        when(costing.afterPrepress(any(), any(), any())).thenAnswer(inv -> inv.getArgument(0));
    }

    private static Plate persistedPlate(String plateId, String printMachineId) {
        Plate plate = new Plate();
        plate.setPlateId(plateId);
        plate.setQuantity(1000);
        plate.setPrintMachineId(printMachineId);
        return plate;
    }

    private static Machine machine(
            String id, MachineType type, boolean active, PrintSheetLimits limits, String company
    ) {
        return Machine.reconstitute(
                id, company, "Maquina " + id, type, null, null,
                new BigDecimal("100000"), new BigDecimal("10"), BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, new BigDecimal("1600"), new BigDecimal("50"), 0,
                type == MachineType.IMPRESION_PREAJUSTE ? 16 : null,
                type == MachineType.IMPRESION_PREAJUSTE ? new BigDecimal("520") : null,
                limits, false, active,
                LocalDate.of(2026, 1, 1), LocalDateTime.of(2026, 1, 1, 0, 0));
    }

    private static PrintSheetLimits maxLimits() {
        return new PrintSheetLimits(new BigDecimal("520"), new BigDecimal("360"), null, null);
    }

    private static UpdateProductionOrderPrepressCommand.PlateInput plate(
            String plateId, String machineId, String widthCm, String heightCm
    ) {
        return new UpdateProductionOrderPrepressCommand.PlateInput(
                plateId, "4 COLORES", null, 1000, 4,
                widthCm == null ? null : new BigDecimal(widthCm),
                heightCm == null ? null : new BigDecimal(heightCm),
                machineId, 0, 4, "Frente", null, true, null, false, null,
                "Plancha", "70x100cm", new BigDecimal("1000")
        );
    }

    private static UpdateProductionOrderPrepressCommand command(
            UpdateProductionOrderPrepressCommand.PlateInput... plates
    ) {
        return new UpdateProductionOrderPrepressCommand(
                2L, true, "Diseño", null, false, null, false, null, null, null,
                false, false, false, false, null, null, false, null, null,
                List.of(plates), null, null, null, null
        );
    }

    private List<String> errorsOf(ProductionOrderBusinessRuleException ex) {
        return ex.getErrors();
    }

    // ── Obligatoriedad ──────────────────────────────────────────────────────

    @Test
    void newPlateWithoutMachineIsRejected() {
        stubOrder();
        var ex = assertThrows(ProductionOrderBusinessRuleException.class,
                () -> useCase.execute("order-1", command(plate("new-1", null, "35", "50")), auth));
        assertTrue(errorsOf(ex).stream().anyMatch(e -> e.startsWith("plates[0].printMachineId")), errorsOf(ex).toString());
        verify(repository, never()).save(any());
    }

    @Test
    void blankMachineCountsAsMissing() {
        stubOrder();
        assertThrows(ProductionOrderBusinessRuleException.class,
                () -> useCase.execute("order-1", command(plate("new-1", "   ", "35", "50")), auth));
    }

    @Test
    void legacyPlateWithoutMachineIsNotBlocked() {
        stubOrder(persistedPlate("legacy-1", null));
        stubSave();
        useCase.execute("order-1", command(plate("legacy-1", null, "70", "100")), auth);

        ArgumentCaptor<ProductionOrder> saved = ArgumentCaptor.forClass(ProductionOrder.class);
        verify(repository).save(saved.capture());
        assertNull(saved.getValue().getPlates().get(0).getPrintMachineId());
    }

    @Test
    void legacyPlateCannotDropAMachineItAlreadyHas() {
        stubOrder(persistedPlate("p-1", "m-1"));
        assertThrows(ProductionOrderBusinessRuleException.class,
                () -> useCase.execute("order-1", command(plate("p-1", null, "35", "50")), auth));
    }

    // ── Existencia, tipo y estado de la máquina ─────────────────────────────

    @Test
    void unknownMachineIsRejected() {
        stubOrder();
        when(machineRepository.findById("nope")).thenReturn(Optional.empty());
        var ex = assertThrows(ProductionOrderBusinessRuleException.class,
                () -> useCase.execute("order-1", command(plate("new-1", "nope", "35", "50")), auth));
        assertTrue(errorsOf(ex).get(0).contains("no encontrada"));
    }

    @Test
    void machineFromAnotherCompanyIsRejected() {
        stubOrder();
        when(machineRepository.findById("m-x")).thenReturn(Optional.of(
                machine("m-x", MachineType.IMPRESION, true, PrintSheetLimits.NONE, "other-company")));
        assertThrows(ProductionOrderBusinessRuleException.class,
                () -> useCase.execute("order-1", command(plate("new-1", "m-x", "35", "50")), auth));
    }

    @Test
    void nonPrintingMachineIsRejected() {
        stubOrder();
        when(machineRepository.findById("m-cut")).thenReturn(Optional.of(
                machine("m-cut", MachineType.CORTE_PAPEL, true, PrintSheetLimits.NONE, COMPANY)));
        var ex = assertThrows(ProductionOrderBusinessRuleException.class,
                () -> useCase.execute("order-1", command(plate("new-1", "m-cut", "35", "50")), auth));
        assertTrue(errorsOf(ex).get(0).contains("máquina de impresión"));
    }

    @Test
    void bothPrintingTypesAreAccepted() {
        stubOrder();
        stubSave();
        when(machineRepository.findById("m-off")).thenReturn(Optional.of(
                machine("m-off", MachineType.IMPRESION, true, PrintSheetLimits.NONE, COMPANY)));
        when(machineRepository.findById("m-cpc")).thenReturn(Optional.of(
                machine("m-cpc", MachineType.IMPRESION_PREAJUSTE, true, PrintSheetLimits.NONE, COMPANY)));
        useCase.execute("order-1",
                command(plate("a", "m-off", "35", "50"), plate("b", "m-cpc", "35", "50")), auth);
    }

    @Test
    void inactiveMachineIsRejectedForNewPlates() {
        stubOrder();
        when(machineRepository.findById("m-off")).thenReturn(Optional.of(
                machine("m-off", MachineType.IMPRESION, false, PrintSheetLimits.NONE, COMPANY)));
        var ex = assertThrows(ProductionOrderBusinessRuleException.class,
                () -> useCase.execute("order-1", command(plate("new-1", "m-off", "35", "50")), auth));
        assertTrue(errorsOf(ex).get(0).contains("inactiva"));
    }

    @Test
    void inactiveMachineIsKeptOnPlatesThatAlreadyUsedIt() {
        stubOrder(persistedPlate("p-1", "m-off"));
        stubSave();
        when(machineRepository.findById("m-off")).thenReturn(Optional.of(
                machine("m-off", MachineType.IMPRESION, false, PrintSheetLimits.NONE, COMPANY)));
        useCase.execute("order-1", command(plate("p-1", "m-off", "35", "50")), auth);

        ArgumentCaptor<ProductionOrder> saved = ArgumentCaptor.forClass(ProductionOrder.class);
        verify(repository).save(saved.capture());
        assertEquals("m-off", saved.getValue().getPlates().get(0).getPrintMachineId());
    }

    @Test
    void switchingAnExistingPlateToAnInactiveMachineIsRejected() {
        stubOrder(persistedPlate("p-1", "m-old"));
        when(machineRepository.findById("m-off")).thenReturn(Optional.of(
                machine("m-off", MachineType.IMPRESION, false, PrintSheetLimits.NONE, COMPANY)));
        assertThrows(ProductionOrderBusinessRuleException.class,
                () -> useCase.execute("order-1", command(plate("p-1", "m-off", "35", "50")), auth));
    }

    // ── Validación del tamaño hoja ──────────────────────────────────────────

    @Test
    void sheetAboveMaximumIsRejectedWithSizeAndLimit() {
        stubOrder();
        when(machineRepository.findById("m-gto")).thenReturn(Optional.of(
                machine("m-gto", MachineType.IMPRESION_PREAJUSTE, true, maxLimits(), COMPANY)));
        var ex = assertThrows(ProductionOrderBusinessRuleException.class,
                () -> useCase.execute("order-1", command(plate("new-1", "m-gto", "70", "100")), auth));
        String message = errorsOf(ex).get(0);
        assertTrue(message.startsWith("plates[0].printMachineId"), message);
        assertTrue(message.contains("700 × 1000 mm"), message);
        assertTrue(message.contains("520 × 360 mm"), message);
        verify(repository, never()).save(any());
    }

    @Test
    void sheetBelowMinimumIsRejected() {
        stubOrder();
        var limits = new PrintSheetLimits(
                new BigDecimal("520"), new BigDecimal("360"), new BigDecimal("210"), new BigDecimal("148"));
        when(machineRepository.findById("m-gto")).thenReturn(Optional.of(
                machine("m-gto", MachineType.IMPRESION, true, limits, COMPANY)));
        var ex = assertThrows(ProductionOrderBusinessRuleException.class,
                () -> useCase.execute("order-1", command(plate("new-1", "m-gto", "10", "10")), auth));
        assertTrue(errorsOf(ex).get(0).contains("menor que la hoja mínima"));
    }

    @Test
    void rotatedSheetWithinLimitsIsAccepted() {
        stubOrder();
        stubSave();
        when(machineRepository.findById("m-gto")).thenReturn(Optional.of(
                machine("m-gto", MachineType.IMPRESION, true, maxLimits(), COMPANY)));
        // 30 × 50 cm gira a 500 × 300 mm: cabe en 520 × 360.
        useCase.execute("order-1", command(plate("new-1", "m-gto", "30", "50")), auth);
    }

    @Test
    void machineWithoutLimitsAcceptsAnySheetSize() {
        stubOrder();
        stubSave();
        when(machineRepository.findById("m-off")).thenReturn(Optional.of(
                machine("m-off", MachineType.IMPRESION, true, PrintSheetLimits.NONE, COMPANY)));
        useCase.execute("order-1", command(plate("new-1", "m-off", "200", "300")), auth);
    }

    @Test
    void errorsAreReportedPerPlate() {
        stubOrder();
        when(machineRepository.findById("m-gto")).thenReturn(Optional.of(
                machine("m-gto", MachineType.IMPRESION, true, maxLimits(), COMPANY)));
        var ex = assertThrows(ProductionOrderBusinessRuleException.class, () -> useCase.execute("order-1",
                command(plate("ok", "m-gto", "35", "50"), plate("bad", "m-gto", "70", "100")), auth));
        assertEquals(1, errorsOf(ex).size());
        assertTrue(errorsOf(ex).get(0).startsWith("plates[1].printMachineId"));
    }

    // ── Guardar y volver a leer ─────────────────────────────────────────────

    @Test
    void persistsMachineAndSheetSizeSoTheyCanBeReadBack() {
        stubOrder();
        stubSave();
        when(machineRepository.findById("m-gto")).thenReturn(Optional.of(
                machine("m-gto", MachineType.IMPRESION_PREAJUSTE, true, maxLimits(), COMPANY)));
        useCase.execute("order-1", command(plate("new-1", "m-gto", "33.3", "48.3")), auth);

        ArgumentCaptor<ProductionOrder> saved = ArgumentCaptor.forClass(ProductionOrder.class);
        verify(repository).save(saved.capture());
        Plate persisted = saved.getValue().getPlates().get(0);
        assertEquals("m-gto", persisted.getPrintMachineId());
        assertEquals(0, new BigDecimal("33.3").compareTo(persisted.getSheetWidthCm()));
        assertEquals(0, new BigDecimal("48.3").compareTo(persisted.getSheetHeightCm()));
    }
}
