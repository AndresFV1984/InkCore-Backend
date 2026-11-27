package com.inkcore.application.inkpreset;

import com.inkcore.domain.inkpreset.model.PressGeometry;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class InkPresetGeometryPersistenceTest {

    @Test
    void toGeometryMap_persistsOverridesNeededToReopenOp() {
        PressGeometry geometry = new PressGeometry(32, 720.0, 10.0, 5.0, 90, true);

        Map<String, Object> geo = InkPresetApplicationService.toGeometryMap(geometry);

        assertThat(geo)
                .containsEntry("zones", 32)
                .containsEntry("usableWidthMm", 720.0)
                .containsEntry("gripperMarginMm", 10.0)
                .containsEntry("sideMarginMm", 5.0)
                .containsEntry("rotationDegrees", 90)
                .containsEntry("reverseZoneOrder", true);
    }
}
