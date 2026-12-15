package com.inkcore.application.postpressrate.usecase;

import com.inkcore.domain.postpressrate.exception.PostpressThousandRateConflictException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PostpressThousandRateUseCaseRulesTest {

    private static PostpressThousandRateUseCase.TierItem t(Integer from, Integer to) {
        return new PostpressThousandRateUseCase.TierItem(null, from, to, new BigDecimal("1000"));
    }

    @Test
    void aceptaTramosContinuosQueTerminanSinLimite() {
        assertDoesNotThrow(() -> PostpressThousandRateUseCase.requireContinuousTiers(
                List.of(t(1, 1000), t(1001, 5000), t(5001, null))));
    }

    @Test
    void rechazaHuecosYUltimoConLimite() {
        assertThrows(PostpressThousandRateConflictException.class, () -> PostpressThousandRateUseCase
                .requireContinuousTiers(List.of(t(1, 1000), t(1200, null))));
        assertThrows(PostpressThousandRateConflictException.class, () -> PostpressThousandRateUseCase
                .requireContinuousTiers(List.of(t(1, 1000))));
    }
}
