package com.inkcore.application.productionorder.usecase;

import com.inkcore.application.paper.usecase.PaperPricingSettings;
import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.cutlayout.model.CutLayout;
import com.inkcore.domain.cutlayout.ports.out.CutLayoutRepositoryPort;
import com.inkcore.domain.companysettings.ports.out.CompanySettingsRepositoryPort;
import com.inkcore.domain.cutrate.model.CutRate;
import com.inkcore.domain.cutrate.ports.out.CutRateRepositoryPort;
import com.inkcore.domain.productionorder.model.PaperRowLayoutMode;
import com.inkcore.domain.paper.model.Paper;
import com.inkcore.domain.paper.model.PaperCutLayout;
import com.inkcore.domain.paper.model.PaperRemnant;
import com.inkcore.domain.paper.model.PaperSupplierPrice;
import com.inkcore.domain.paper.model.PriceRule;
import com.inkcore.domain.paper.ports.out.PaperCutLayoutRepositoryPort;
import com.inkcore.domain.paper.ports.out.PaperRemnantRepositoryPort;
import com.inkcore.domain.paper.ports.out.PaperRepositoryPort;
import com.inkcore.domain.paper.ports.out.PaperSupplierPriceRepositoryPort;
import com.inkcore.domain.productionorder.model.PaperRow;
import com.inkcore.domain.productionorder.model.Plate;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.ports.out.ProductionOrderRepositoryPort;
import com.inkcore.domain.user.ports.out.UserRepositoryPort;
import com.inkcore.domain.wastesettings.model.CompanyWasteSettings;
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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class UpdateProductionOrderPaperCuttingUseCaseTest {

    private static final Instant FIXED_NOW = Instant.parse("2026-08-22T12:00:00Z");

    @Mock ProductionOrderRepositoryPort repository;
    @Mock AuthenticatedCompanyResolver companyResolver;
    @Mock PaperRepositoryPort paperRepository;
    @Mock PaperSupplierPriceRepositoryPort paperPriceRepository;
    @Mock PaperCutLayoutRepositoryPort paperCutLayoutRepository;
    @Mock CutLayoutRepositoryPort cutLayoutRepository;
    @Mock UserRepositoryPort userRepository;
    @Mock ProductionOrderCostingCoordinator costing;
    @Mock PaperRemnantStockSync remnantStockSync;
    @Mock PaperRemnantRepositoryPort remnantRepository;
    @Mock CutRateRepositoryPort cutRateRepository;
    @Mock CompanySettingsRepositoryPort companySettingsRepository;

    private UpdateProductionOrderPaperCuttingUseCase useCase;

    @BeforeEach
    void setUp() {
        // Despiece manual también se cobra con Tarifas de corte: tarifa general por defecto
        // ("Todos los tipos", empaque 500, 1 a 99 tamaños, un tramo sin límite). Cada prueba puede reemplazarla.
        org.mockito.Mockito.lenient().when(cutRateRepository.findAllByCompanyId("company-1")).thenReturn(List.of(
                CutRate.reconstitute("rate-default", "company-1", "General", 1, 99,
                        new BigDecimal("10000.00"), true, LocalDate.of(2026, 1, 1), null, 500, 1, null)));
        ProductionOrderSupport support = new ProductionOrderSupport(
                repository,
                companyResolver,
                Clock.fixed(FIXED_NOW, ZoneOffset.UTC)
        );
        useCase = new UpdateProductionOrderPaperCuttingUseCase(
                support,
                new ProductionOrderOperatorsApplier(userRepository),
                new OutsourcedStagesApplier(
                        org.mockito.Mockito.mock(
                                com.inkcore.application.station.StationOrderProgressService.class),
                        org.mockito.Mockito.mock(PaperRemnantStatusSync.class)),
                org.mockito.Mockito.mock(OutsourcedItemUsagesApplier.class),
                paperRepository,
                paperPriceRepository,
                paperCutLayoutRepository,
                cutLayoutRepository,
                new PaperPricingSettings(30, new BigDecimal("19"), true),
                costing,
                remnantStockSync,
                remnantRepository,
                new PaperRowAutoLayoutApplier(cutRateRepository, companySettingsRepository)
        );
    }

    @Test
    void execute_autoLayout_calculatesSizesPerSheetAndTakesCutRate() {
        var auth = new UsernamePasswordAuthenticationToken("user-1", "n/a", List.of());
        when(companyResolver.resolveCompanyId(auth)).thenReturn("company-1");
        when(companyResolver.resolveUserId(auth)).thenReturn("user-1");
        when(costing.resolveCutPercentage(eq("company-1"), any(), anyBoolean()))
                .thenReturn(new BigDecimal("2.00"));
        when(costing.settingsFor("company-1")).thenReturn(CompanyWasteSettings.initialSuggestion("company-1"));
        when(costing.afterCutting(any(), any(), any())).thenAnswer(inv -> inv.getArgument(0));

        ProductionOrder order = baseOrder();
        order.getPlates().get(0).setSheetWidthCm(new BigDecimal("35"));
        order.getPlates().get(0).setSheetHeightCm(new BigDecimal("50"));
        when(repository.findById("order-1")).thenReturn(Optional.of(order));
        when(repository.save(any(ProductionOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        stubPaperCatalog("papel-1", "Bond", false, "sup-1", new BigDecimal("900"), true);
        when(companySettingsRepository.findByCompanyId("company-1")).thenReturn(Optional.empty());
        // Tarifas migradas: "Todos los tipos", empaque 500, un tramo de 1 pliego en adelante.
        when(cutRateRepository.findAllByCompanyId("company-1")).thenReturn(List.of(
                CutRate.reconstitute("rate-1", "company-1", "Corte 1 a 2", 1, 2,
                        new BigDecimal("8000.00"), true, LocalDate.of(2026, 1, 1), null, 500, null, null),
                CutRate.reconstitute("rate-2", "company-1", "Corte 3 a 4", 3, 4,
                        new BigDecimal("10000.00"), true, LocalDate.of(2026, 1, 1), null, 500, null, null)
        ));

        useCase.execute(
                "order-1",
                command(List.of(autoRow(false, null))),
                auth
        );

        ArgumentCaptor<ProductionOrder> captor = ArgumentCaptor.forClass(ProductionOrder.class);
        verify(repository).save(captor.capture());
        PaperRow saved = captor.getValue().getPaperRows().get(0);
        assertEquals(PaperRowLayoutMode.AUTO, saved.getLayoutMode());
        assertEquals(4, saved.getPiecesPerSheet());
        assertEquals("rate-2", saved.getCutRateId());
        assertEquals(0, new BigDecimal("10000.00").compareTo(saved.getCutValue()));
        assertEquals("35x50cm", saved.getCutLayoutSize());
        assertEquals(null, saved.getCutLayoutId());
        assertEquals(0, BigDecimal.ZERO.compareTo(saved.getTrimMmSnapshot()));
        // 250 tamaños buenos ÷ 4 = 63 pliegos netos (+ merma) = 0,13 empaques de 500 → 1.300;
        // el cobro mínimo es 1 empaque del primer tramo = 10.000.
        assertTrue(saved.getCalculatedSheetsCount() >= 63);
        assertEquals(0, new BigDecimal("10000").compareTo(saved.getTotalCutValue()));
        assertEquals(Boolean.TRUE, saved.getCutBreakdown().get("minimumApplied"));
        assertEquals(Boolean.TRUE, saved.getCutBreakdown().get("allTypes"));
        assertEquals(500, saved.getCutBreakdown().get("packageUnit"));
    }

    @Test
    void execute_autoLayout_tieredCharge_usesPaperTypeTiersAndStoresBreakdown() {
        var auth = new UsernamePasswordAuthenticationToken("user-1", "n/a", List.of());
        when(companyResolver.resolveCompanyId(auth)).thenReturn("company-1");
        when(companyResolver.resolveUserId(auth)).thenReturn("user-1");
        when(costing.resolveCutPercentage(eq("company-1"), any(), anyBoolean())).thenReturn(new BigDecimal("2.00"));
        when(costing.settingsFor("company-1")).thenReturn(CompanyWasteSettings.initialSuggestion("company-1"));
        when(costing.afterCutting(any(), any(), any())).thenAnswer(inv -> inv.getArgument(0));

        ProductionOrder order = baseOrder();
        order.getPlates().get(0).setSheetWidthCm(new BigDecimal("35"));
        order.getPlates().get(0).setSheetHeightCm(new BigDecimal("50"));
        when(repository.findById("order-1")).thenReturn(Optional.of(order));
        when(repository.save(any(ProductionOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        Paper typed = Paper.reconstitute(
                "papel-1", "company-1", "BOND 75", new BigDecimal("75"),
                new BigDecimal("70"), new BigDecimal("100"), "cm", false, false, null, null, null, true,
                LocalDate.of(2026, 1, 1), LocalDateTime.of(2026, 1, 1, 0, 0)).withPaperTypeId("bond");
        when(paperRepository.findById("papel-1")).thenReturn(Optional.of(typed));
        when(paperPriceRepository.findByPaperId("company-1", "papel-1")).thenReturn(List.of(
                price("price-1", "papel-1", "sup-1", new BigDecimal("900"), true)));
        when(companySettingsRepository.findByCompanyId("company-1")).thenReturn(Optional.empty());
        LocalDate day = LocalDate.of(2026, 12, 4);
        when(cutRateRepository.findAllByCompanyId("company-1")).thenReturn(List.of(
                // "Todos los tipos": no se mezcla con los tramos propios de BOND.
                CutRate.reconstitute("all-1", "company-1", "Todos 1+", 1, 10, new BigDecimal("1.00"), true, day,
                        null, 500, 1, null),
                CutRate.reconstitute("bond-1", "company-1", "BOND 1-20", 1, 10, new BigDecimal("10000.00"), true, day,
                        "bond", 500, 1, 20),
                CutRate.reconstitute("bond-2", "company-1", "BOND 21+", 1, 10, new BigDecimal("200000.00"), true, day,
                        "bond", 500, 21, null)
        ));

        useCase.execute("order-1", command(List.of(autoRow(false, null))), auth);

        ArgumentCaptor<ProductionOrder> captor = ArgumentCaptor.forClass(ProductionOrder.class);
        verify(repository).save(captor.capture());
        PaperRow saved = captor.getValue().getPaperRows().get(0);
        int sheets = saved.getCalculatedSheetsCount();
        // Tramo 1: 20 pliegos = 0,04 empaques × 10.000; tramo 2: (pliegos − 20) ÷ 500 × 200.000.
        BigDecimal expected = new BigDecimal("400").add(new BigDecimal(sheets - 20).multiply(new BigDecimal("400")))
                .setScale(0, java.math.RoundingMode.HALF_UP);
        assertEquals(0, expected.compareTo(saved.getTotalCutValue()), "pliegos=" + sheets + " total=" + saved.getTotalCutValue());
        assertEquals("bond", saved.getCutPaperTypeId());
        assertEquals("bond-1", saved.getCutRateId());
        assertEquals(Boolean.FALSE, saved.getCutBreakdown().get("allTypes"));
        assertEquals(2, ((List<?>) saved.getCutBreakdown().get("tiers")).size());
    }

    @Test
    void execute_autoLayout_withPricesButNoRate_rejectsAndDoesNotChargeZero() {
        var auth = new UsernamePasswordAuthenticationToken("user-1", "n/a", List.of());
        when(companyResolver.resolveCompanyId(auth)).thenReturn("company-1");
        when(costing.resolveCutPercentage(eq("company-1"), any(), anyBoolean())).thenReturn(new BigDecimal("2.00"));
        when(costing.settingsFor("company-1")).thenReturn(CompanyWasteSettings.initialSuggestion("company-1"));

        ProductionOrder order = baseOrder();
        order.getPlates().get(0).setSheetWidthCm(new BigDecimal("35"));
        order.getPlates().get(0).setSheetHeightCm(new BigDecimal("50"));
        when(repository.findById("order-1")).thenReturn(Optional.of(order));
        stubPaperCatalog("papel-1", "Bond", false, "sup-1", new BigDecimal("900"), true);
        when(companySettingsRepository.findByCompanyId("company-1")).thenReturn(Optional.empty());
        when(cutRateRepository.findAllByCompanyId("company-1")).thenReturn(List.of());

        var ex = org.junit.jupiter.api.Assertions.assertThrows(
                com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException.class,
                () -> useCase.execute("order-1", command(List.of(autoRow(false, null))), auth)
        );
        assertTrue(ex.getMessage().contains("empaque de 500"), ex.getMessage());
        assertTrue(ex.getMessage().contains("4 tamaños por pliego"), ex.getMessage());
        verify(repository, org.mockito.Mockito.never()).save(any(ProductionOrder.class));
    }

    @Test
    void execute_autoLayout_withoutMatchingRate_rejectsWhenCutIsCharged() {
        var auth = new UsernamePasswordAuthenticationToken("user-1", "n/a", List.of());
        when(companyResolver.resolveCompanyId(auth)).thenReturn("company-1");
        when(costing.resolveCutPercentage(eq("company-1"), any(), anyBoolean()))
                .thenReturn(new BigDecimal("2.00"));

        ProductionOrder order = baseOrder();
        order.getPlates().get(0).setSheetWidthCm(new BigDecimal("35"));
        order.getPlates().get(0).setSheetHeightCm(new BigDecimal("50"));
        when(repository.findById("order-1")).thenReturn(Optional.of(order));

        when(costing.settingsFor("company-1")).thenReturn(CompanyWasteSettings.initialSuggestion("company-1"));
        stubPaperCatalogWithoutPrices("papel-1");
        when(companySettingsRepository.findByCompanyId("company-1")).thenReturn(Optional.empty());

        // Papel sin precio de proveedor y sin datos guardados: no se calcula (mensaje de papel no disponible).
        var ex = org.junit.jupiter.api.Assertions.assertThrows(
                com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException.class,
                () -> useCase.execute("order-1", command(List.of(autoRow(false, null))), auth)
        );
        assertTrue(ex.getMessage().contains("ya no está en el catálogo de papeles activos"), ex.getMessage());
    }

    @Test
    void execute_autoLayout_withoutSheetSizeInPrepress_rejects() {
        var auth = new UsernamePasswordAuthenticationToken("user-1", "n/a", List.of());
        when(companyResolver.resolveCompanyId(auth)).thenReturn("company-1");
        when(costing.resolveCutPercentage(eq("company-1"), any(), anyBoolean()))
                .thenReturn(BigDecimal.ZERO);
        when(repository.findById("order-1")).thenReturn(Optional.of(baseOrder()));
        stubPaperCatalogWithoutPrices("papel-1");

        var ex = org.junit.jupiter.api.Assertions.assertThrows(
                com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException.class,
                () -> useCase.execute("order-1", command(List.of(autoRow(false, null))), auth)
        );
        assertTrue(ex.getMessage().contains("tamaño hoja"));
    }

    private static UpdateProductionOrderPaperCuttingCommand.PaperRowInput autoRow(
            boolean clientSuppliesPaper,
            Boolean isPaperCut
    ) {
        return new UpdateProductionOrderPaperCuttingCommand.PaperRowInput(
                null, "plate-srv-1", null, "plate-srv-1",
                false, null, clientSuppliesPaper,
                "papel-1", "sup-1", null, null, null,
                isPaperCut, null, null, null, null, null, "AUTO"
        );
    }

    private void stubPaperCatalogWithoutPrices(String paperId) {
        Paper paper = Paper.reconstitute(
                paperId, "company-1", "Bond", new BigDecimal("75"),
                new BigDecimal("70"), new BigDecimal("100"), "cm",
                false, false, null, null, null, true,
                LocalDate.of(2026, 1, 1), LocalDateTime.of(2026, 1, 1, 0, 0)
        );
        when(paperRepository.findById(paperId)).thenReturn(Optional.of(paper));
    }

    @Test
    void execute_persistsCatalogSnapshotsEvenWhenClientSuppliesCutPaper() {
        var auth = new UsernamePasswordAuthenticationToken("user-1", "n/a", List.of());
        when(companyResolver.resolveCompanyId(auth)).thenReturn("company-1");
        when(companyResolver.resolveUserId(auth)).thenReturn("user-1");
        when(costing.resolveCutPercentage(eq("company-1"), any(), anyBoolean()))
                .thenReturn(BigDecimal.ZERO);
        when(costing.afterCutting(any(), any(), any())).thenAnswer(inv -> inv.getArgument(0));

        ProductionOrder order = baseOrder();
        when(repository.findById("order-1")).thenReturn(Optional.of(order));
        when(repository.save(any(ProductionOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        stubPaperCatalog("papel-1", "Bond", false, "sup-1", new BigDecimal("120"), true);
        when(paperCutLayoutRepository.findByPaperId("company-1", "papel-1")).thenReturn(List.of(
                paperCut("pcl-1", "papel-1", "corte-1")
        ));
        when(cutLayoutRepository.findById("corte-1")).thenReturn(Optional.of(cutLayout("corte-1", "2x2", 4)));

        useCase.execute(
                "order-1",
                command(List.of(new UpdateProductionOrderPaperCuttingCommand.PaperRowInput(
                        null, "plate-srv-1", null, "plate-srv-1",
                        false, null, true,
                        "papel-1", "sup-1", "corte-1", null, null,
                        true, 100, null, null, null, null
                ))),
                auth
        );

        ArgumentCaptor<ProductionOrder> captor = ArgumentCaptor.forClass(ProductionOrder.class);
        verify(repository).save(captor.capture());
        PaperRow saved = captor.getValue().getPaperRows().get(0);
        assertEquals("plate-srv-1", saved.getPlateId());
        assertEquals("papel-1", saved.getPaperId());
        assertEquals("sup-1", saved.getSupplierId());
        assertEquals(0, new BigDecimal("120").compareTo(saved.getSheetValue()));
        assertEquals(500, saved.getPackageUnit());
        assertEquals("Bond", saved.getPaperName());
        assertEquals("70x100cm", saved.getPaperSize());
        assertEquals("corte-1", saved.getCutLayoutId());
        assertEquals("2x2", saved.getCutLayoutName());
        assertEquals(4, saved.getPiecesPerSheet());
        assertEquals(0, new BigDecimal("50.00").compareTo(saved.getCutValue()));
        assertEquals(Boolean.FALSE, saved.getCoatedSnapshot());
        assertNotNull(saved.getFreightPerSheetSnapshot());
        assertEquals(PriceRule.PREFERRED, saved.getPriceRule());
        // Cliente suministra: cobro papel 0 y costo planta 0
        assertEquals(0, BigDecimal.ZERO.compareTo(saved.getPlantSheetCost()));
        assertEquals(0, BigDecimal.ZERO.compareTo(saved.getTotalPlantPaperValue()));
    }

    @Test
    void execute_withRemnant_keepsListSheetValueAndSnapshotsPlantCostFromUnitCost() {
        var auth = new UsernamePasswordAuthenticationToken("user-1", "n/a", List.of());
        when(companyResolver.resolveCompanyId(auth)).thenReturn("company-1");
        when(companyResolver.resolveUserId(auth)).thenReturn("user-1");
        when(costing.resolveCutPercentage(eq("company-1"), any(), anyBoolean()))
                .thenReturn(new BigDecimal("2.00"));
        when(costing.settingsFor("company-1")).thenReturn(CompanyWasteSettings.initialSuggestion("company-1"));
        when(costing.afterCutting(any(), any(), any())).thenAnswer(inv -> inv.getArgument(0));

        ProductionOrder order = baseOrder();
        when(repository.findById("order-1")).thenReturn(Optional.of(order));
        when(repository.save(any(ProductionOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        stubPaperCatalog("papel-1", "Bond", false, "sup-1", new BigDecimal("1000"), true);
        when(paperCutLayoutRepository.findByPaperId("company-1", "papel-1")).thenReturn(List.of(
                paperCut("pcl-1", "papel-1", "corte-1")
        ));
        when(cutLayoutRepository.findById("corte-1")).thenReturn(Optional.of(cutLayout("corte-1", "2x2", 4)));
        when(remnantRepository.findById("rem-1")).thenReturn(Optional.of(
                PaperRemnant.reconstitute(
                        "rem-1", "company-1", "papel-1",
                        new BigDecimal("35"), new BigDecimal("50"), "cm",
                        new BigDecimal("20"), new BigDecimal("20"), new BigDecimal("420.00"),
                        null, null, LocalDate.of(2026, 1, 1), "retazo",
                        com.inkcore.domain.paper.model.PaperRemnantStatus.AVAILABLE,
                        LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0)
                )
        ));

        useCase.execute(
                "order-1",
                command(List.of(new UpdateProductionOrderPaperCuttingCommand.PaperRowInput(
                        null, "plate-srv-1", null, "plate-srv-1",
                        false, null, false,
                        "papel-1", "sup-1", "corte-1", null, null,
                        null, null, null, null, null, "rem-1"
                ))),
                auth
        );

        ArgumentCaptor<ProductionOrder> captor = ArgumentCaptor.forClass(ProductionOrder.class);
        verify(repository).save(captor.capture());
        PaperRow saved = captor.getValue().getPaperRows().get(0);
        assertEquals("rem-1", saved.getPaperRemnantId());
        assertEquals(0, new BigDecimal("1000").compareTo(saved.getSheetValue()));
        assertEquals(0, new BigDecimal("420.00").compareTo(saved.getPlantSheetCost()));
        assertNotNull(saved.getTotalPaperValue());
        assertNotNull(saved.getTotalPlantPaperValue());
        assertTrue(saved.getTotalPlantPaperValue().compareTo(saved.getTotalPaperValue()) < 0);
    }

    @Test
    void execute_usesPreferredPriceWhenSupplierIdMissing() {
        var auth = new UsernamePasswordAuthenticationToken("user-1", "n/a", List.of());
        when(companyResolver.resolveCompanyId(auth)).thenReturn("company-1");
        when(companyResolver.resolveUserId(auth)).thenReturn("user-1");
        when(costing.resolveCutPercentage(eq("company-1"), any(), anyBoolean()))
                .thenReturn(new BigDecimal("2.00"));
        when(costing.settingsFor("company-1")).thenReturn(CompanyWasteSettings.initialSuggestion("company-1"));
        when(costing.afterCutting(any(), any(), any())).thenAnswer(inv -> inv.getArgument(0));

        ProductionOrder order = baseOrder();
        when(repository.findById("order-1")).thenReturn(Optional.of(order));
        when(repository.save(any(ProductionOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        Paper paper = Paper.reconstitute(
                "papel-1", "company-1", "Bond", new BigDecimal("75"),
                new BigDecimal("70"), new BigDecimal("100"), "cm",
                false, false, null, null, null, true,
                LocalDate.of(2026, 1, 1), LocalDateTime.of(2026, 1, 1, 0, 0)
        );
        when(paperRepository.findById("papel-1")).thenReturn(Optional.of(paper));
        when(paperPriceRepository.findByPaperId("company-1", "papel-1")).thenReturn(List.of(
                price("p-low", "papel-1", "sup-low", new BigDecimal("80"), false),
                price("p-pref", "papel-1", "sup-pref", new BigDecimal("150"), true)
        ));
        when(paperCutLayoutRepository.findByPaperId("company-1", "papel-1")).thenReturn(List.of(
                paperCut("pcl-1", "papel-1", "corte-1")
        ));
        when(cutLayoutRepository.findById("corte-1")).thenReturn(Optional.of(cutLayout("corte-1", "2x2", 4)));

        useCase.execute(
                "order-1",
                command(List.of(new UpdateProductionOrderPaperCuttingCommand.PaperRowInput(
                        null, "plate-srv-1", null, "plate-srv-1",
                        false, null, false,
                        "papel-1", null, "corte-1", null, null,
                        null, null, null, null, null, null
                ))),
                auth
        );

        ArgumentCaptor<ProductionOrder> captor = ArgumentCaptor.forClass(ProductionOrder.class);
        verify(repository).save(captor.capture());
        PaperRow saved = captor.getValue().getPaperRows().get(0);
        assertEquals("sup-pref", saved.getSupplierId());
        assertEquals(0, new BigDecimal("150").compareTo(saved.getSheetValue()));
        assertEquals(0, new BigDecimal("150").compareTo(saved.getPlantSheetCost()));
        assertEquals(PriceRule.PREFERRED, saved.getPriceRule());
        assertNotNull(saved.getCalculatedSheetsCount());
        assertNotNull(saved.getTotalPaperValue());
        assertEquals(0, saved.getTotalPaperValue().compareTo(saved.getTotalPlantPaperValue()));
        assertNotNull(saved.getTotalCutValue());
        // Despiece manual: corte por Tarifas de corte (65 pliegos ÷ 500 < 1 empaque → mínimo del primer tramo).
        assertEquals(0, new BigDecimal("10000").compareTo(saved.getTotalCutValue()));
        assertNotNull(saved.getCutBreakdown());
        assertEquals("rate-default", saved.getCutRateId());
    }

    @Test
    void execute_selectsBestCostSupplierWhenPriceRuleProvided() {
        var auth = new UsernamePasswordAuthenticationToken("user-1", "n/a", List.of());
        when(companyResolver.resolveCompanyId(auth)).thenReturn("company-1");
        when(companyResolver.resolveUserId(auth)).thenReturn("user-1");
        when(costing.resolveCutPercentage(eq("company-1"), any(), anyBoolean()))
                .thenReturn(new BigDecimal("2.00"));
        when(costing.settingsFor("company-1")).thenReturn(CompanyWasteSettings.initialSuggestion("company-1"));
        when(costing.afterCutting(any(), any(), any())).thenAnswer(inv -> inv.getArgument(0));

        ProductionOrder order = baseOrder();
        when(repository.findById("order-1")).thenReturn(Optional.of(order));
        when(repository.save(any(ProductionOrder.class))).thenAnswer(inv -> inv.getArgument(0));

        stubPaperCatalog("papel-1", "Bond", true, "sup-expensive", new BigDecimal("200"), true);
        when(paperPriceRepository.findByPaperId("company-1", "papel-1")).thenReturn(List.of(
                price("p-exp", "papel-1", "sup-expensive", new BigDecimal("200"), true),
                price("p-cheap", "papel-1", "sup-cheap", new BigDecimal("100"), false)
        ));
        when(paperCutLayoutRepository.findById("pcl-1")).thenReturn(Optional.of(
                paperCut("pcl-1", "papel-1", "corte-1")
        ));
        when(cutLayoutRepository.findById("corte-1")).thenReturn(Optional.of(cutLayout("corte-1", "2x2", 4)));

        useCase.execute(
                "order-1",
                command(List.of(new UpdateProductionOrderPaperCuttingCommand.PaperRowInput(
                        null, "plate-srv-1", null, "plate-srv-1",
                        false, null, false,
                        "papel-1", null, null, "pcl-1", "BEST_COST",
                        null, null, null, null, new BigDecimal("2.00"), null
                ))),
                auth
        );

        ArgumentCaptor<ProductionOrder> captor = ArgumentCaptor.forClass(ProductionOrder.class);
        verify(repository).save(captor.capture());
        PaperRow saved = captor.getValue().getPaperRows().get(0);
        assertEquals("sup-cheap", saved.getSupplierId());
        assertEquals(PriceRule.BEST_COST, saved.getPriceRule());
        assertEquals("corte-1", saved.getCutLayoutId());
        assertEquals(4, saved.getPiecesPerSheetSnapshot());
        assertEquals(Boolean.TRUE, saved.getCoatedSnapshot());
        assertTrue(saved.getNetSheets().compareTo(BigDecimal.ZERO) > 0);
        assertNotNull(saved.getTotalSheets());
        assertNotNull(saved.getCostPerPiece());
        assertTrue(saved.getTotalPaperValue().compareTo(BigDecimal.ZERO) > 0);
    }

    private static ProductionOrder baseOrder() {
        ProductionOrder order = ProductionOrder.reconstitute();
        order.setProductionOrderId("order-1");
        order.setCompanyId("company-1");
        order.setVersion(2L);
        Plate plate = new Plate();
        plate.setPlateId("plate-srv-1");
        plate.setQuantity(1000);
        plate.setCavities(4);
        plate.setGoodSizes(250);
        order.setPlates(List.of(plate));
        return order;
    }

    private static UpdateProductionOrderPaperCuttingCommand command(
            List<UpdateProductionOrderPaperCuttingCommand.PaperRowInput> rows
    ) {
        return new UpdateProductionOrderPaperCuttingCommand(
                2L, false, 2, true, null, null, "%", BigDecimal.ZERO, rows, null, null, null, null
        );
    }

    private void stubPaperCatalog(
            String paperId,
            String paperName,
            boolean coated,
            String supplierId,
            BigDecimal sheetValue,
            boolean preferred
    ) {
        Paper paper = Paper.reconstitute(
                paperId, "company-1", paperName, new BigDecimal("75"),
                new BigDecimal("70"), new BigDecimal("100"), "cm",
                coated, false, null, null, null, true,
                LocalDate.of(2026, 1, 1), LocalDateTime.of(2026, 1, 1, 0, 0)
        );
        when(paperRepository.findById(paperId)).thenReturn(Optional.of(paper));
        when(paperPriceRepository.findByPaperId("company-1", paperId)).thenReturn(List.of(
                price("price-1", paperId, supplierId, sheetValue, preferred)
        ));
    }

    private static PaperCutLayout paperCut(String id, String paperId, String cutLayoutId) {
        return PaperCutLayout.reconstitute(
                id, "company-1", paperId, cutLayoutId,
                "vertical", new BigDecimal("2.00"), null, true,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0)
        );
    }

    private static CutLayout cutLayout(String id, String name, int pieces) {
        return CutLayout.reconstitute(
                id, "company-1", name,
                new BigDecimal("35"), new BigDecimal("50"), "cm",
                pieces, new BigDecimal("50.00"), true, LocalDate.of(2026, 1, 1)
        );
    }

    private static PaperSupplierPrice price(
            String id,
            String paperId,
            String supplierId,
            BigDecimal sheetValue,
            boolean preferred
    ) {
        return PaperSupplierPrice.reconstitute(
                id, "company-1", paperId, supplierId,
                sheetValue, 500, BigDecimal.ZERO, null, null, null,
                LocalDate.of(2026, 1, 1), preferred, true, sheetValue,
                LocalDateTime.of(2026, 1, 1, 0, 0), LocalDateTime.of(2026, 1, 1, 0, 0)
        );
    }
}
