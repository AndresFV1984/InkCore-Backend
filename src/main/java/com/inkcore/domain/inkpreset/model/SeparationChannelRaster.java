package com.inkcore.domain.inkpreset.model;

import java.util.Objects;

/**
 * Raster de un canal de tinta (proceso o spot), cobertura ya normalizada
 * a {@code float} en [0..1] por píxel (0 = sin tinta, 1 = 100%).
 * <p>
 * Para TIFF 1-bit: 1 → cobertura 1.0, 0 → 0.0 (o la polaridad invertida
 * según metadatos del RIP; el lector normaliza antes de construir este record).
 */
public final class SeparationChannelRaster {
    private final String channelKey;
    private final String displayName;
    private final boolean spot;
    private final int widthPx;
    private final int heightPx;
    private final float[] coverage01;

    public SeparationChannelRaster(
            String channelKey,
            String displayName,
            boolean spot,
            int widthPx,
            int heightPx,
            float[] coverage01
    ) {
        if (channelKey == null || channelKey.isBlank()) {
            throw new IllegalArgumentException("channelKey required");
        }
        if (widthPx < 1 || heightPx < 1) {
            throw new IllegalArgumentException("raster size invalid");
        }
        Objects.requireNonNull(coverage01, "coverage01");
        if (coverage01.length != widthPx * heightPx) {
            throw new IllegalArgumentException(
                    "coverage01 length " + coverage01.length + " != " + (widthPx * heightPx)
            );
        }
        this.channelKey = channelKey.trim();
        this.displayName = displayName == null || displayName.isBlank() ? this.channelKey : displayName.trim();
        this.spot = spot;
        this.widthPx = widthPx;
        this.heightPx = heightPx;
        this.coverage01 = coverage01;
    }

    public String channelKey() {
        return channelKey;
    }

    public String displayName() {
        return displayName;
    }

    public boolean spot() {
        return spot;
    }

    public int widthPx() {
        return widthPx;
    }

    public int heightPx() {
        return heightPx;
    }

    /** Índice fila-mayor: {@code y * width + x}. */
    public float coverageAt(int x, int y) {
        return coverage01[y * widthPx + x];
    }

    public float[] coverage01() {
        return coverage01;
    }
}
