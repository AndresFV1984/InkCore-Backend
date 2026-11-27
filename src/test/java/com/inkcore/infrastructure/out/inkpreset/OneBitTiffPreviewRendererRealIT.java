package com.inkcore.infrastructure.out.inkpreset;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Smoke local: miniatura JPEG de un TIFF CTP real en Downloads.
 */
class OneBitTiffPreviewRendererRealIT {

    private static final Path SAMPLE = Path.of(
            System.getProperty("user.home"),
            "Downloads",
            "1. montaje entrega de resultados-M (C)00.TIF"
    );

    static boolean hasSample() {
        return Files.isRegularFile(SAMPLE);
    }

    @Test
    @EnabledIf("hasSample")
    void rendersPngFastWithInkPreserve() throws Exception {
        long t0 = System.currentTimeMillis();
        byte[] png = OneBitTiffPreviewRenderer.renderJpeg(SAMPLE, 0);
        long ms = System.currentTimeMillis() - t0;
        System.out.println("preview bytes=" + png.length + " ms=" + ms);
        assertThat(png.length).isGreaterThan(400);
        // PNG magic
        assertThat(png[0] & 0xFF).isEqualTo(0x89);
        assertThat(png[1] & 0xFF).isEqualTo(0x50);
        assertThat(png[2] & 0xFF).isEqualTo(0x4E);
        assertThat(png[3] & 0xFF).isEqualTo(0x47);
        assertThat(ms).as("preview should stay interactive with ink-preserving downsample").isLessThan(12_000L);
        Files.write(Path.of("target", "sep-preview-smoke.png"), png);
    }
}
