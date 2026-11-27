package com.inkcore.domain.inkpreset.model;

/**
 * Geometría de máquina para dividir el pliego en zonas de tinta.
 * Nada hardcodeado de GTO: todo viene del perfil.
 *
 * @param zones               número de tornillos / zonas (p. ej. 16)
 * @param usableWidthMm       ancho útil cubierto por las N zonas (p. ej. 520 mm → 32,5 mm/zona a 16)
 * @param gripperMarginMm     pinza en mm desde Y=0 tras rotación (excluida del promedio; marcas en esa franja no cuentan)
 * @param sideMarginMm        margen lateral no imprimible por lado (simétrico); el TIFF se asume = usable + 2·side
 * @param rotationDegrees     0 / 90 / 180 / 270: qué lado del TIFF queda en el eje de zonas (ancho)
 * @param reverseZoneOrder    si true, zona 1 queda al lado opuesto (espejo del perfil / panel)
 */
public record PressGeometry(
        int zones,
        double usableWidthMm,
        double gripperMarginMm,
        double sideMarginMm,
        int rotationDegrees,
        boolean reverseZoneOrder
) {
    public PressGeometry {
        if (zones < 1) {
            throw new IllegalArgumentException("zones must be >= 1");
        }
        if (!(usableWidthMm > 0)) {
            throw new IllegalArgumentException("usableWidthMm must be > 0");
        }
        if (gripperMarginMm < 0 || sideMarginMm < 0) {
            throw new IllegalArgumentException("margins must be >= 0");
        }
        int rot = ((rotationDegrees % 360) + 360) % 360;
        if (rot != 0 && rot != 90 && rot != 180 && rot != 270) {
            throw new IllegalArgumentException("rotationDegrees must be 0/90/180/270");
        }
        rotationDegrees = rot;
    }

    /** Perfil base Heidelberg GTO VP 52 (valores a confirmar en máquina). */
    public static PressGeometry gtoVp52Defaults() {
        return new PressGeometry(16, 520.0, 0.0, 0.0, 0, false);
    }
}
