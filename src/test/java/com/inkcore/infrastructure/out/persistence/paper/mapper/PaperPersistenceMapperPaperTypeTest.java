package com.inkcore.infrastructure.out.persistence.paper.mapper;

import com.inkcore.domain.paper.model.Paper;
import com.inkcore.infrastructure.in.rest.papers.PaperResponse;
import com.inkcore.infrastructure.out.persistence.paper.entity.PaperEntity;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PaperPersistenceMapperPaperTypeTest {

    private final PaperPersistenceMapper mapper = new PaperPersistenceMapper();

    private static Paper bond60() {
        return Paper.createNew(
                "company-1", "BOND 60", new BigDecimal("60"), new BigDecimal("70"), new BigDecimal("100"), "cm",
                false, false, null, null, null, true,
                LocalDate.of(2026, 11, 28), LocalDateTime.of(2026, 11, 28, 10, 0));
    }

    @Test
    void persistsAndReloadsPaperType() {
        PaperEntity entity = mapper.toNewPaperEntity(bond60().withPaperTypeId("t-bond"));
        assertEquals("t-bond", entity.getPaperTypeId());

        Paper reloaded = mapper.toPaperDomain(entity);
        assertEquals("t-bond", reloaded.getPaperTypeId());
        assertEquals("BOND 60", reloaded.getName(), "el tipo no altera el nombre");

        PaperResponse response = PaperResponse.from(reloaded, Map.of("t-bond", "BOND"));
        assertEquals("t-bond", response.paperTypeId());
        assertEquals("BOND", response.paperTypeName());
    }

    @Test
    void legacyPaperWithoutTypeKeepsNull() {
        PaperEntity entity = mapper.toNewPaperEntity(bond60());
        assertNull(entity.getPaperTypeId());
        Paper reloaded = mapper.toPaperDomain(entity);
        assertNull(reloaded.getPaperTypeId());
        assertNull(PaperResponse.from(reloaded, Map.of()).paperTypeName());
    }

    @Test
    void updateKeepsPaperType() {
        Paper typed = bond60().withPaperTypeId("t-bond");
        Paper updated = typed.update(
                "BOND 60", new BigDecimal("60"), new BigDecimal("70"), new BigDecimal("100"), "cm",
                false, false, null, null, null, false, LocalDateTime.of(2026, 11, 29, 10, 0));
        assertEquals("t-bond", updated.getPaperTypeId());
    }
}
