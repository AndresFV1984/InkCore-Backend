package com.inkcore.domain.productionorder.service;

import com.inkcore.domain.productionorder.model.DiscountType;
import com.inkcore.domain.productionorder.model.FlipType;
import com.inkcore.domain.productionorder.model.OutsourcedStage;
import com.inkcore.domain.productionorder.model.PaperRow;
import com.inkcore.domain.productionorder.model.Plate;
import com.inkcore.domain.productionorder.model.PostpressLine;
import com.inkcore.domain.productionorder.model.PostpressRecord;
import com.inkcore.domain.productionorder.model.PostpressType;
import com.inkcore.domain.productionorder.model.PrintConfig;
import com.inkcore.domain.productionorder.model.PrintEntry;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.model.ProductionOrderStage;
import com.inkcore.domain.productionorder.model.StageDiscount;
import com.inkcore.domain.thousandrate.model.ThousandRate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Cálculos de servidor de la Orden de Producción. Todos los importes se
 * devuelven con escala 2 y redondeo HALF_UP.
 */
public final class ProductionOrderCalculator {

    private static final int MONEY_SCALE = 2;
    private static final int THOUSANDS_SCALE = 2;
    private static final int RAW_SCALE = 6;
    private static final Pattern FIRST_INTEGER = Pattern.compile("\\d+");

    private ProductionOrderCalculator() {
    }

    /**
     * Pliegos buenos = cantidad / cavidades (división entera). Sin cavidades no
     * hay dato calculable.
     */
    public static Integer calculateGoodSizes(Integer quantity, Integer cavities) {
        if (quantity == null || cavities == null || cavities == 0) {
            return null;
        }
        return quantity / cavities;
    }

    public static BigDecimal calculatePlateTotalValue(BigDecimal platePrice, Integer platesCount) {
        BigDecimal price = platePrice == null ? BigDecimal.ZERO : platePrice;
        int count = platesCount == null ? 1 : platesCount;
        return money(price.multiply(BigDecimal.valueOf(count)));
    }

    public static BigDecimal calculateTotalPlatesValue(List<Plate> plates) {
        if (plates == null || plates.isEmpty()) {
            return money(BigDecimal.ZERO);
        }
        BigDecimal total = BigDecimal.ZERO;
        for (Plate plate : plates) {
            if (plate.getTotalValue() != null) {
                total = total.add(plate.getTotalValue());
            }
        }
        return money(total);
    }

    /**
     * Pliegos necesarios = techo((pliegos buenos + margen) / piezas por pliego).
     */
    public static Integer calculateSheets(Integer goodSizes, Integer piecesPerSheet, Integer roundingMargin) {
        if (goodSizes == null || piecesPerSheet == null || piecesPerSheet == 0) {
            return null;
        }
        int margin = roundingMargin == null ? 0 : roundingMargin;
        BigDecimal numerator = BigDecimal.valueOf((long) goodSizes + margin);
        return numerator
                .divide(BigDecimal.valueOf(piecesPerSheet), 0, RoundingMode.CEILING)
                .intValue();
    }

    public static BigDecimal calculateLineTotal(Integer units, BigDecimal unitValue) {
        if (units == null || unitValue == null) {
            return money(BigDecimal.ZERO);
        }
        return money(unitValue.multiply(BigDecimal.valueOf(units)));
    }

    /**
     * Millares facturables según las reglas de la tarifa: por debajo del tope
     * mínimo se cobra {@code minThousand}; por encima se redondea hacia arriba
     * solo si la parte decimal alcanza {@code decimalThreshold}.
     */
    public static BigDecimal calculateThousands(Integer units, ThousandRate rate) {
        if (rate == null || units == null || units <= 0) {
            return BigDecimal.ZERO.setScale(THOUSANDS_SCALE, RoundingMode.HALF_UP);
        }
        if (units < rate.getMinThresholdUnits()) {
            return rate.getMinThousand().setScale(THOUSANDS_SCALE, RoundingMode.HALF_UP);
        }
        BigDecimal raw = BigDecimal.valueOf(units)
                .divide(BigDecimal.valueOf(rate.getThousandUnit()), RAW_SCALE, RoundingMode.HALF_UP);
        BigDecimal floor = raw.setScale(0, RoundingMode.FLOOR);
        BigDecimal fraction = raw.subtract(floor);
        BigDecimal threshold = rate.getDecimalThreshold() == null
                ? BigDecimal.ZERO
                : rate.getDecimalThreshold();
        BigDecimal thousands = fraction.compareTo(threshold) >= 0 && fraction.signum() > 0
                ? floor.add(BigDecimal.ONE)
                : floor;
        return thousands.setScale(THOUSANDS_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Precio unitario del millar según el volteo elegido; si el volteo no tiene
     * precio configurado se cae al precio base de la tarifa.
     */
    public static BigDecimal resolveFlipPrice(
            FlipType flipType,
            BigDecimal basePrice,
            BigDecimal gripperFlipPrice,
            BigDecimal squareFlipPrice
    ) {
        BigDecimal fallback = basePrice == null ? BigDecimal.ZERO : basePrice;
        if (flipType == null || flipType == FlipType.NO_FLIP) {
            return fallback;
        }
        BigDecimal selected = flipType == FlipType.GRIPPER_FLIP ? gripperFlipPrice : squareFlipPrice;
        return selected == null ? fallback : selected;
    }

    public static BigDecimal calculatePrintingPrice(BigDecimal thousands, BigDecimal flipPrice) {
        if (thousands == null || flipPrice == null) {
            return money(BigDecimal.ZERO);
        }
        return money(thousands.multiply(flipPrice));
    }

    /**
     * Precio de una línea de Terminados/Acabados antes del costo mínimo.
     */
    public static BigDecimal calculatePostpressPrice(
            BigDecimal valuePerCm2,
            BigDecimal areaFactor,
            Integer goodSizes
    ) {
        if (valuePerCm2 == null || areaFactor == null || goodSizes == null) {
            return money(BigDecimal.ZERO);
        }
        return money(valuePerCm2.multiply(areaFactor).multiply(BigDecimal.valueOf(goodSizes)));
    }

    public static boolean appliesMinCost(BigDecimal calculatedPrice, BigDecimal minCost) {
        return minCost != null
                && calculatedPrice != null
                && calculatedPrice.compareTo(minCost) < 0;
    }

    /**
     * Extrae el número de tintas de etiquetas como {@code "4"} o
     * {@code "4 COLORES"}. Devuelve null cuando no es interpretable.
     */
    public static Integer parseColorCount(String colors) {
        if (colors == null || colors.isBlank()) {
            return null;
        }
        Matcher matcher = FIRST_INTEGER.matcher(colors);
        if (!matcher.find()) {
            return null;
        }
        return Integer.valueOf(matcher.group());
    }

    /**
     * Tiro + retiro debe igualar los colores de la plancha. Si los colores no
     * son numéricos no se puede validar y se acepta la entrada.
     */
    public static boolean inkCountsMatchColors(int shotsInkCount, int reverseInkCount, String colors) {
        return inkCountsMatchColors(shotsInkCount, reverseInkCount, colors, false);
    }

    /**
     * Sin volteo los colores de la plancha van todos en un lado (tiro + retiro = colores). Con volteo la hoja
     * vuelve a pasar con la misma plancha: tiro y retiro llevan cada uno los colores de la plancha (los que no
     * se imprimen en la OP se deshabilitan, sin cambiar la cantidad).
     */
    public static boolean inkCountsMatchColors(int shotsInkCount, int reverseInkCount, String colors,
                                               boolean withFlip) {
        Integer expected = parseColorCount(colors);
        if (expected == null) {
            return true;
        }
        if (withFlip) {
            return shotsInkCount == expected && reverseInkCount == expected;
        }
        return shotsInkCount + reverseInkCount == expected;
    }

    public static BigDecimal money(BigDecimal value) {
        return value == null
                ? BigDecimal.ZERO.setScale(MONEY_SCALE, RoundingMode.HALF_UP)
                : value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    public static BigDecimal nullSafe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    /**
     * Aplica un descuento porcentual o de monto fijo, sin dejar el total negativo.
     */
    public static BigDecimal applyDiscount(BigDecimal base, String discountType, BigDecimal discountValue) {
        BigDecimal amount = nullSafe(base);
        if (discountType == null || discountValue == null || discountValue.signum() <= 0) {
            return money(amount);
        }
        BigDecimal discount = "%".equals(discountType)
                ? amount.multiply(discountValue).divide(BigDecimal.valueOf(100), RAW_SCALE, RoundingMode.HALF_UP)
                : discountValue;
        BigDecimal result = amount.subtract(discount);
        return money(result.signum() < 0 ? BigDecimal.ZERO : result);
    }

    /**
     * Total a cobrar de la OP (panel Cobro): subtotal por etapa → descuento de esa
     * etapa → descuento global de cobro. Alineado con el Cobro del front.
     * No incluye adicionales negociados ({@link #calculateAmountToCollect}).
     * {@code null} si aún no hay datos de costo cargados.
     */
    public static BigDecimal calculateTotalToCharge(ProductionOrder order) {
        if (order == null) {
            return null;
        }
        boolean hasCostData = order.getPrepress() != null
                || (order.getPaperRows() != null && !order.getPaperRows().isEmpty())
                || (order.getPrints() != null && !order.getPrints().isEmpty())
                || (order.getPostpressRecords() != null && !order.getPostpressRecords().isEmpty())
                || hasEnabledOutsourced(order)
                || order.getBilling() != null;
        if (!hasCostData) {
            return null;
        }

        BigDecimal prepress = resolveStageCharge(
                order,
                ProductionOrderStage.PREPRESS,
                () -> {
                    BigDecimal amount = BigDecimal.ZERO;
                    if (order.getPrepress() != null && order.getPrepress().getTotalPlatesValue() != null) {
                        amount = amount.add(order.getPrepress().getTotalPlatesValue());
                        amount = amount.add(nullSafe(order.getPrepress().getDesignCost()));
                        amount = amount.add(nullSafe(order.getPrepress().getAssemblyPriceCost()));
                        amount = applyDiscount(
                                amount,
                                DiscountType.toValue(order.getPrepress().getPrepressDiscountType()),
                                order.getPrepress().getPrepressDiscountValue()
                        );
                    }
                    return amount;
                },
                false
        );

        BigDecimal cutting = resolveStageCharge(
                order,
                ProductionOrderStage.CUTTING,
                () -> {
                    BigDecimal amount = BigDecimal.ZERO;
                    if (order.getPaperRows() != null) {
                        for (PaperRow row : order.getPaperRows()) {
                            amount = amount.add(nullSafe(row.getTotalPaperValue()));
                            amount = amount.add(nullSafe(row.getTotalCutValue()));
                        }
                    }
                    return applyStageDiscount(order, ProductionOrderStage.CUTTING, amount);
                },
                true
        );

        BigDecimal printing = resolveStageCharge(
                order,
                ProductionOrderStage.PRINTING,
                () -> {
                    BigDecimal amount = BigDecimal.ZERO;
                    DiscountType printingDiscountType = null;
                    BigDecimal printingDiscountValue = null;
                    if (order.getPrints() != null) {
                        for (PrintConfig print : order.getPrints()) {
                            if (print.getEntries() != null) {
                                for (PrintEntry entry : print.getEntries()) {
                                    amount = amount.add(nullSafe(entry.getBasicPrintingPrice()));
                                    amount = amount.add(nullSafe(entry.getPantonePrintingPrice()));
                                    amount = amount.add(nullSafe(entry.getPantoneInkChargePrice()));
                                }
                            }
                            amount = amount.add(nullSafe(print.getSherpaTestPrice()));
                            if (printingDiscountType == null
                                    && (print.getPrintingDiscountType() != null
                                    || (print.getPrintingDiscountValue() != null
                                    && print.getPrintingDiscountValue().signum() > 0))) {
                                printingDiscountType = print.getPrintingDiscountType();
                                printingDiscountValue = print.getPrintingDiscountValue();
                            }
                        }
                    }
                    return applyDiscount(
                            amount,
                            DiscountType.toValue(printingDiscountType),
                            printingDiscountValue
                    );
                },
                false
        );

        BigDecimal finished = resolveStageCharge(
                order,
                ProductionOrderStage.FINISHED_PRODUCTS,
                () -> applyStageDiscount(
                        order,
                        ProductionOrderStage.FINISHED_PRODUCTS,
                        sumPostpressCharged(order, PostpressType.FINISHED_PRODUCT)
                ),
                true
        );

        BigDecimal finishing = resolveStageCharge(
                order,
                ProductionOrderStage.FINISHING_PROCESSES,
                () -> applyStageDiscount(
                        order,
                        ProductionOrderStage.FINISHING_PROCESSES,
                        sumPostpressCharged(order, PostpressType.FINISHING_PROCESS)
                ),
                true
        );

        BigDecimal total = prepress.add(cutting).add(printing).add(finished).add(finishing);
        if (order.getBilling() != null) {
            total = applyDiscount(
                    total,
                    DiscountType.toValue(order.getBilling().getBillingDiscountType()),
                    order.getBilling().getBillingDiscountValue()
            );
        }
        return money(total);
    }

    private static BigDecimal sumPostpressCharged(ProductionOrder order, PostpressType type) {
        BigDecimal sum = BigDecimal.ZERO;
        if (order.getPostpressRecords() == null) {
            return sum;
        }
        for (PostpressRecord record : order.getPostpressRecords()) {
            if (record.getType() != type || record.getLines() == null) {
                continue;
            }
            for (PostpressLine line : record.getLines()) {
                sum = sum.add(nullSafe(line.getChargedPrice()));
            }
        }
        return sum;
    }

    /**
     * Si la etapa está tercerizada y enabled, usa sellPrice (y opcionalmente el
     * descuento de etapa). Si no, usa el cobro interno.
     */
    private static BigDecimal resolveStageCharge(
            ProductionOrder order,
            ProductionOrderStage stage,
            java.util.function.Supplier<BigDecimal> internalCharge,
            boolean applyStageDiscountWhenOutsourced
    ) {
        OutsourcedStage outsourced = findEnabledOutsourced(order, stage);
        if (outsourced != null) {
            BigDecimal sell = outsourced.resolveSellPrice();
            if (applyStageDiscountWhenOutsourced) {
                return applyStageDiscount(order, stage, sell);
            }
            if (stage == ProductionOrderStage.PREPRESS && order.getPrepress() != null) {
                return applyDiscount(
                        sell,
                        DiscountType.toValue(order.getPrepress().getPrepressDiscountType()),
                        order.getPrepress().getPrepressDiscountValue()
                );
            }
            if (stage == ProductionOrderStage.PRINTING) {
                DiscountType printingDiscountType = null;
                BigDecimal printingDiscountValue = null;
                if (order.getPrints() != null) {
                    for (PrintConfig print : order.getPrints()) {
                        if (printingDiscountType == null
                                && (print.getPrintingDiscountType() != null
                                || (print.getPrintingDiscountValue() != null
                                && print.getPrintingDiscountValue().signum() > 0))) {
                            printingDiscountType = print.getPrintingDiscountType();
                            printingDiscountValue = print.getPrintingDiscountValue();
                        }
                    }
                }
                return applyDiscount(sell, DiscountType.toValue(printingDiscountType), printingDiscountValue);
            }
            return money(sell);
        }
        return money(internalCharge.get());
    }

    private static boolean hasEnabledOutsourced(ProductionOrder order) {
        if (order.getOutsourcedStages() == null) {
            return false;
        }
        for (OutsourcedStage row : order.getOutsourcedStages()) {
            if (row != null && row.isEnabled()) {
                return true;
            }
        }
        return false;
    }

    private static OutsourcedStage findEnabledOutsourced(ProductionOrder order, ProductionOrderStage stage) {
        if (order.getOutsourcedStages() == null || stage == null) {
            return null;
        }
        for (OutsourcedStage row : order.getOutsourcedStages()) {
            if (row != null && row.isEnabled() && stage == row.getStage()) {
                return row;
            }
        }
        return null;
    }

    private static BigDecimal applyStageDiscount(
            ProductionOrder order,
            ProductionOrderStage stage,
            BigDecimal subtotal
    ) {
        StageDiscount discount = findStageDiscount(order, stage);
        if (discount == null) {
            return money(subtotal);
        }
        return applyDiscount(
                subtotal,
                DiscountType.toValue(discount.getDiscountType()),
                discount.getDiscountValue()
        );
    }

    private static StageDiscount findStageDiscount(ProductionOrder order, ProductionOrderStage stage) {
        if (order.getStageDiscounts() == null || stage == null) {
            return null;
        }
        for (StageDiscount discount : order.getStageDiscounts()) {
            if (discount != null && stage == discount.getStage()) {
                return discount;
            }
        }
        return null;
    }

    /**
     * Lo que el cliente debe pagar: total del panel Cobro más adicionales negociados vigentes.
     * {@code null} solo cuando no hay costeo y tampoco hay adicionales.
     */
    public static BigDecimal calculateAmountToCollect(ProductionOrder order) {
        if (order == null) {
            return null;
        }
        BigDecimal production = calculateTotalToCharge(order);
        BigDecimal additions = money(order.getNegotiatedAdditionsTotal());
        if (production == null && additions.signum() == 0) {
            return null;
        }
        return money(production).add(additions);
    }
}
