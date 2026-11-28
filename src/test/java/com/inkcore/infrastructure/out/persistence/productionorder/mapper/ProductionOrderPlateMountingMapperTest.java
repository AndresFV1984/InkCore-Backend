package com.inkcore.infrastructure.out.persistence.productionorder.mapper;

import com.inkcore.domain.productionorder.model.Plate;
import com.inkcore.domain.productionorder.model.PlateMounting;
import com.inkcore.infrastructure.out.persistence.productionorder.entity.ProductionOrderPlateEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProductionOrderPlateMountingMapperTest {

    private final ProductionOrderPersistenceMapper mapper = new ProductionOrderPersistenceMapper();
    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 28, 10, 0);

    private static Plate plate() {
        Plate plate = new Plate();
        plate.setCompanyId("company-1");
        plate.setProductionOrderId("op-1");
        plate.setColors("4 COLORES");
        plate.setQuantity(5000);
        return plate;
    }

    @Test
    void guardaYRecargaElMontaje() {
        Plate plate = plate();
        PlateMounting mounting = new PlateMounting(new BigDecimal("140"), new BigDecimal("215"), new BigDecimal("3"),
                BigDecimal.ZERO, "type-1", new BigDecimal("150"), PlateMounting.CoatedFilter.YES, "paper-1");
        plate.setMounting(mounting);

        ProductionOrderPlateEntity entity = mapper.toEntity(plate, NOW);
        assertEquals("YES", entity.getMountCoatedFilter());
        assertEquals("paper-1", entity.getSuggestedPaperId());

        Plate reloaded = mapper.toDomain(entity);
        assertEquals(mounting, reloaded.getMounting());
    }

    @Test
    void registroAntiguoSinMontajeQuedaEnNulo() {
        ProductionOrderPlateEntity entity = mapper.toEntity(plate(), NOW);
        assertNull(entity.getBleedMm());
        assertNull(entity.getMountCoatedFilter());
        assertNull(mapper.toDomain(entity).getMounting());
    }
}
