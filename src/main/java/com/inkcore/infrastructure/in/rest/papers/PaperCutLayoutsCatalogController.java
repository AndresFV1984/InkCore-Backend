package com.inkcore.infrastructure.in.rest.papers;

import com.inkcore.application.paper.usecase.ListAllPaperCutLayoutsUseCase;
import com.inkcore.infrastructure.in.rest.envelope.ApiResponseFactory;
import com.inkcore.infrastructure.in.rest.envelope.ApiSuccessEnvelope;
import com.inkcore.infrastructure.in.rest.openapi.ApiErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.ApiSecuredErrorResponses;
import com.inkcore.infrastructure.in.rest.openapi.PaperCutLayoutListSuccessEnvelope;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Despieces de todos los papeles en una sola consulta. Va en su propia ruta para no chocar con
 * {@code /api/v1/papers/{paperId}}.
 */
@RestController
@RequestMapping("/api/v1/paper-cut-layouts")
@Tag(name = "Papeles", description = "Catálogo (acceptsRemnants + minRemnant), precios, despieces, stock y remanentes (status alineado a corte de papel; AVAILABLE usable en corte).")
@SecurityRequirement(name = "bearerAuth")
public class PaperCutLayoutsCatalogController {

    private final ListAllPaperCutLayoutsUseCase listAllUseCase;
    private final ApiResponseFactory responseFactory;

    public PaperCutLayoutsCatalogController(
            ListAllPaperCutLayoutsUseCase listAllUseCase,
            ApiResponseFactory responseFactory
    ) {
        this.listAllUseCase = listAllUseCase;
        this.responseFactory = responseFactory;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMINISTRADOR') or hasRole('OPERADOR')")
    @Operation(
            operationId = "listAllPaperCutLayouts",
            summary = "Lista los despieces asociados a todos los papeles de la empresa.",
            description = "Una fila por asociación papel↔despiece, con su paperId. Usar en OP corte para saber "
                    + "qué papeles tienen un despiece de cierta medida sin consultar papel por papel."
    )
    @ApiResponse(
            responseCode = "200",
            description = "Listado de despieces de todos los papeles",
            content = @Content(
                    mediaType = MediaType.APPLICATION_JSON_VALUE,
                    schema = @Schema(implementation = PaperCutLayoutListSuccessEnvelope.class)
            )
    )
    @ApiErrorResponses
    @ApiSecuredErrorResponses
    public ResponseEntity<ApiSuccessEnvelope<List<PaperNestedResponses.PaperCutLayoutResponse>>> listAll(
            @Parameter(description = "true = solo activos, false = solo inactivos; sin valor = todos", example = "true")
            @RequestParam(required = false) Boolean state,
            Authentication authentication,
            HttpServletRequest httpRequest
    ) {
        var layouts = listAllUseCase.execute(state, authentication);
        return responseFactory.okStandard(
                httpRequest, layouts.stream().map(PaperNestedResponses.PaperCutLayoutResponse::from).toList());
    }
}
