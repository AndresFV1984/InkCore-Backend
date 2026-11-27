package com.inkcore.domain.inkpreset.coverage;

import java.nio.file.Path;

/**
 * Adaptador de fuente → cobertura interna 0.0–1.0 por zona/separación.
 * Cada implementación declara su {@link DeclaredCoverageScale}; no hay heurística de escala.
 */
public interface CoverageSource {

    String id();

    DeclaredCoverageScale declaredScale();

    boolean supports(Path file, String contentTypeHint);

    CoverageSheet load(Path file) throws Exception;
}
