package com.inkcore.domain.productionorder.model;

import java.util.Locale;

/**
 * Cómo se obtienen los tamaños por pliego y el valor corte de una fila de Corte.
 * <ul>
 *   <li>{@code MANUAL}: despiece elegido del catálogo (comportamiento original).</li>
 *   <li>{@code AUTO}: se calcula a partir del formato del papel y el tamaño hoja de Preprensa,
 *       y el valor corte sale de Tarifas de corte.</li>
 * </ul>
 */
public enum PaperRowLayoutMode {
    MANUAL,
    AUTO;

    /** Null o vacío = MANUAL, para no cambiar el comportamiento de clientes existentes. */
    public static PaperRowLayoutMode fromApiValue(String value) {
        if (value == null || value.isBlank()) {
            return MANUAL;
        }
        try {
            return PaperRowLayoutMode.valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("layoutMode debe ser MANUAL o AUTO");
        }
    }
}
