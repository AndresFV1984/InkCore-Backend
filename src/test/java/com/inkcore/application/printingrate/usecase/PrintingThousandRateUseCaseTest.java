package com.inkcore.application.printingrate.usecase;

import com.inkcore.domain.printingrate.exception.PrintingThousandRateConflictException;
import com.inkcore.domain.printingrate.model.PrintingInkType;
import com.inkcore.domain.printingrate.model.PrintingThousandRate;
import com.inkcore.domain.printingrate.ports.out.PrintingThousandRateRepositoryPort;
import com.inkcore.domain.productionorder.model.FlipType;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PrintingThousandRateUseCaseTest {

    private static final class InMemoryRepo implements PrintingThousandRateRepositoryPort {
        final Map<String, PrintingThousandRate> rows = new LinkedHashMap<>();

        public PrintingThousandRate save(PrintingThousandRate rate) {
            rows.put(rate.printingThousandRateId(), rate);
            return rate;
        }

        public Optional<PrintingThousandRate> findById(String rateId) {
            return Optional.ofNullable(rows.get(rateId));
        }

        public List<PrintingThousandRate> findAllByCompanyId(String companyId) {
            return new ArrayList<>(rows.values());
        }

        public void delete(String rateId) {
            rows.remove(rateId);
        }

        public boolean isReferenced(String rateId) {
            return false;
        }

        public void flush() {
        }
    }

    private final InMemoryRepo repo = new InMemoryRepo();
    private final PrintingThousandRateUseCase useCase = new PrintingThousandRateUseCase(repo, null);

    private static PrintingThousandRateUseCase.TierItem t(Integer from, Integer to) {
        return new PrintingThousandRateUseCase.TierItem(null, from, to, new BigDecimal("1000"));
    }

    private PrintingThousandRateUseCase.GroupCommand cmd(String name, PrintingInkType ink, FlipType flip) {
        return new PrintingThousandRateUseCase.GroupCommand(null, ink, flip, name, true,
                List.of(t(1, 2000), t(2001, null)), List.of(), false);
    }

    @Test
    void permiteVariasTarifasActivasPorTipoYVolteo() {
        useCase.save("c1", cmd("Básico", PrintingInkType.BASIC, FlipType.NO_FLIP));
        assertDoesNotThrow(() -> useCase.save("c1", cmd("Básico pinza", PrintingInkType.BASIC, FlipType.GRIPPER_FLIP)));
        assertDoesNotThrow(() -> useCase.save("c1", cmd("Pantone", PrintingInkType.PANTONE, FlipType.NO_FLIP)));
        assertDoesNotThrow(() -> useCase.save("c1", cmd("Otra", PrintingInkType.BASIC, FlipType.NO_FLIP)));
        assertEquals(8, repo.rows.size());
        // El nombre sí debe ser único dentro del mismo tipo y volteo.
        PrintingThousandRateConflictException ex = assertThrows(PrintingThousandRateConflictException.class,
                () -> useCase.save("c1", cmd("otra", PrintingInkType.BASIC, FlipType.NO_FLIP)));
        assertEquals("PRINTING_THOUSAND_RATE_NAME_CONFLICT", ex.getCode());
    }

    private PrintingThousandRateUseCase.GroupCommand preferida(String name, FlipType flip) {
        return new PrintingThousandRateUseCase.GroupCommand(null, PrintingInkType.BASIC, flip, name, true,
                List.of(t(1, null)), List.of(), false, true);
    }

    @Test
    void unaTarifaPreferidaPorTipoDeTinta() {
        useCase.save("c1", preferida("Básico", FlipType.NO_FLIP));
        useCase.save("c1", preferida("Básico", FlipType.GRIPPER_FLIP));
        assertTrue(repo.rows.values().stream().allMatch(PrintingThousandRate::preferred));
        // Otra tarifa preferida del mismo tipo desmarca la anterior (todos sus volteos).
        useCase.save("c1", preferida("Básico 2027", FlipType.SQUARE_FLIP));
        assertTrue(repo.rows.values().stream()
                .allMatch(r -> r.preferred() == r.name().equals("Básico 2027")));
        // Guardar sin indicar preferida conserva la marca.
        PrintingThousandRate escuadra = repo.rows.values().stream()
                .filter(r -> r.name().equals("Básico 2027")).findFirst().orElseThrow();
        useCase.save("c1", new PrintingThousandRateUseCase.GroupCommand(escuadra.rateGroupId(), PrintingInkType.BASIC,
                FlipType.SQUARE_FLIP, "Básico 2027", true,
                List.of(new PrintingThousandRateUseCase.TierItem(escuadra.printingThousandRateId(), 1, null,
                        new BigDecimal("5000"))), List.of(), false));
        assertTrue(repo.rows.get(escuadra.printingThousandRateId()).preferred());
    }

    @Test
    void laPrimeraTarifaDeCadaTipoQuedaPreferida() {
        useCase.save("c1", cmd("Básico", PrintingInkType.BASIC, FlipType.NO_FLIP));
        useCase.save("c1", cmd("Básico", PrintingInkType.BASIC, FlipType.GRIPPER_FLIP));
        useCase.save("c1", cmd("Otra básica", PrintingInkType.BASIC, FlipType.SQUARE_FLIP));
        useCase.save("c1", cmd("Pantone", PrintingInkType.PANTONE, FlipType.NO_FLIP));
        assertTrue(repo.rows.values().stream()
                .allMatch(r -> r.preferred() == !r.name().equals("Otra básica")));
    }

    @Test
    void permiteElMismoNombreEnPinzaYEscuadra() {
        useCase.save("c1", cmd("Básico volteo", PrintingInkType.BASIC, FlipType.GRIPPER_FLIP));
        assertDoesNotThrow(() -> useCase.save("c1", cmd("Básico volteo", PrintingInkType.BASIC, FlipType.SQUARE_FLIP)));
    }

    @Test
    void rechazaTramosConHuecos() {
        assertThrows(PrintingThousandRateConflictException.class, () -> PrintingThousandRateUseCase
                .requireContinuousTiers(List.of(t(1, 1000), t(1200, null))));
        assertThrows(PrintingThousandRateConflictException.class, () -> PrintingThousandRateUseCase
                .requireContinuousTiers(List.of(t(1, 1000))));
    }
}
