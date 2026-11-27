package com.inkcore.infrastructure.in.rest.productionorders;

import com.inkcore.infrastructure.in.rest.productionorders.ProductionOrderRequests.PlateRequest;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProductionOrderPlateRequestValidationTest {

    private static Validator validator;

    @BeforeAll
    static void setUp() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
    }

    @Test
    void aceptaDescripcionDeExactamente100Caracteres() {
        Set<ConstraintViolation<PlateRequest>> violations = validator.validate(plateWithDetail("a".repeat(100)));

        assertTrue(violations.isEmpty());
    }

    @Test
    void rechazaDescripcionDeMasDe100Caracteres() {
        Set<ConstraintViolation<PlateRequest>> violations = validator.validate(plateWithDetail("a".repeat(101)));

        assertEquals(1, violations.size());
        ConstraintViolation<PlateRequest> violation = violations.iterator().next();
        assertEquals("detail", violation.getPropertyPath().toString());
        assertTrue(violation.getMessage().contains("100"));
    }

    @Test
    void aceptaDetalleAusente() {
        Set<ConstraintViolation<PlateRequest>> violations = validator.validate(plateWithDetail(null));

        assertTrue(violations.isEmpty());
    }

    private static PlateRequest plateWithDetail(String detail) {
        return new PlateRequest(
                null, "4 COLORES", null, 1000, 4,
                null, null, null, null, null,
                detail,
                null, null, null, null, null,
                null, null, null
        );
    }
}
