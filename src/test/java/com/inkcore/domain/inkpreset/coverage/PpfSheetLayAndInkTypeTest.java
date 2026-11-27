package com.inkcore.domain.inkpreset.coverage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class PpfSheetLayAndInkTypeTest {

    @Test
    void sheetLayRightIsNotLeft() {
        List<String> warnings = new ArrayList<>();
        assertThat(SyntheticHdmPpfCoverageSource.resolveSheetLayLeft(
                "/CIP3AdmSheetLay /Right def", warnings
        )).isFalse();
        assertThat(SyntheticHdmPpfCoverageSource.resolveSheetLayLeft(
                "/CIP3AdmSheetLay /Left def", warnings
        )).isTrue();
    }

    @Test
    void spotDependsOnInkTypeNotPantoneName(@TempDir Path dir) throws Exception {
        Path ppf = dir.resolve("names.ppf");
        Files.writeString(ppf, """
                /CIP3AdmSheetLay /Left def
                CIP3BeginSeparation
                /CIP3InkName (PMS 485) def
                /CIP3InkType /Process def
                /HDMZoneCoverageValue [ 10 10 10 10 ] def
                CIP3EndSeparation
                CIP3BeginSeparation
                /CIP3InkName (Cyan) def
                /CIP3InkType /Spot def
                /HDMZoneCoverageValue [ 20 20 20 20 ] def
                CIP3EndSeparation
                """, StandardCharsets.ISO_8859_1);

        CoverageSheet sheet = new SyntheticHdmPpfCoverageSource().load(ppf);
        assertThat(sheet.separations()).hasSize(2);
        assertThat(sheet.separations().get(0).displayName()).isEqualTo("PMS 485");
        assertThat(sheet.separations().get(0).spot()).isFalse();
        assertThat(sheet.separations().get(1).displayName()).isEqualTo("Cyan");
        assertThat(sheet.separations().get(1).spot()).isTrue();
    }

    @Test
    void configuredUint8ScaleNormalizes255ToOne(@TempDir Path dir) throws Exception {
        Path ppf = dir.resolve("u8.ppf");
        Files.writeString(ppf, """
                CIP3BeginSeparation
                /CIP3InkName (Cyan) def
                /CIP3InkType /Process def
                /HDMZoneCoverageValue [ 0 127.5 255 ] def
                CIP3EndSeparation
                """, StandardCharsets.ISO_8859_1);

        CoverageSheet sheet = new SyntheticHdmPpfCoverageSource()
                .load(ppf, DeclaredCoverageScale.UINT8_0_255);
        assertThat(sheet.scaleUsed()).isEqualTo(DeclaredCoverageScale.UINT8_0_255);
        double[] cov = sheet.separations().get(0).coverage01();
        assertThat(cov[0]).isEqualTo(0.0);
        assertThat(cov[1]).isEqualTo(0.5);
        assertThat(cov[2]).isEqualTo(1.0);
    }

    @Test
    void fileDeclaredScaleOverridesConfigured() {
        List<String> warnings = new ArrayList<>();
        DeclaredCoverageScale scale = SyntheticHdmPpfCoverageSource.resolveScale(
                "/InkCoreCoverageScale (fraction) def",
                DeclaredCoverageScale.PERCENT_0_100,
                warnings
        );
        assertThat(scale).isEqualTo(DeclaredCoverageScale.FRACTION_0_1);
        assertThat(warnings).isNotEmpty();
    }
}
