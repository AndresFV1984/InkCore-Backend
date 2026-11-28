package com.inkcore.infrastructure.out.persistence.productionorder.mapper;

import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderResponse;
import com.inkcore.infrastructure.out.persistence.productionorder.entity.ProductionOrderEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class ProductionOrderPieceSizeMapperTest {

    private final ProductionOrderPersistenceMapper mapper = new ProductionOrderPersistenceMapper();

    private static ProductionOrder order() {
        return ProductionOrder.createNew("company-1", "OP-1", "client-1", "Brochure", null, null, 1000,
                null, null, "user-1", LocalDateTime.of(2026, 11, 28, 10, 0));
    }

    @Test
    void guardaYRecargaLaMedidaFinalSinIntercambiarla() {
        ProductionOrder order = order();
        order.applyFinalPieceSize(new BigDecimal("215.5"), new BigDecimal("280"), true);

        ProductionOrderEntity entity = mapper.toNewEntity(order);
        assertEquals(new BigDecimal("215.50"), entity.getFinalWidthMm());
        assertEquals(new BigDecimal("280.00"), entity.getFinalHeightMm());

        ProductionOrder reloaded = mapper.toDomain(entity);
        assertEquals(new BigDecimal("215.50"), reloaded.getFinalWidthMm());
        assertEquals(new BigDecimal("280.00"), reloaded.getFinalHeightMm());

        ProductionOrderResponse response = ProductionOrderResponse.from(reloaded);
        assertEquals(new BigDecimal("215.50"), response.finalWidthMm());
        assertEquals(new BigDecimal("280.00"), response.finalHeightMm());
    }

    @Test
    void ordenAntiguaSinMedidaQuedaEnNulo() {
        ProductionOrderEntity entity = mapper.toNewEntity(order());
        assertNull(entity.getFinalWidthMm());
        ProductionOrder reloaded = mapper.toDomain(entity);
        assertNull(reloaded.getFinalWidthMm());
        assertNull(ProductionOrderResponse.from(reloaded).finalHeightMm());
    }
}
