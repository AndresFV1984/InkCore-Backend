package com.inkcore.infrastructure.in.rest.devices;

import com.inkcore.application.accessdevice.usecase.ProcessHikvisionWebhookUseCase;
import com.inkcore.infrastructure.in.rest.envelope.ApiResponseFactory;
import com.inkcore.infrastructure.in.rest.envelope.ApiSuccessEnvelope;
import io.swagger.v3.oas.annotations.Hidden;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@Hidden
public class HikvisionWebhookController {

    private final ProcessHikvisionWebhookUseCase processHikvisionWebhookUseCase;
    private final ApiResponseFactory responseFactory;

    public HikvisionWebhookController(
            ProcessHikvisionWebhookUseCase processHikvisionWebhookUseCase,
            ApiResponseFactory responseFactory
    ) {
        this.processHikvisionWebhookUseCase = processHikvisionWebhookUseCase;
        this.responseFactory = responseFactory;
    }

    @PostMapping(value = "/hikvision/events/{deviceToken}", consumes = MediaType.ALL_VALUE)
    public ResponseEntity<ApiSuccessEnvelope<Map<String, String>>> receive(
            @PathVariable String deviceToken,
            @RequestBody(required = false) String body,
            HttpServletRequest httpRequest
    ) {
        processHikvisionWebhookUseCase.execute(deviceToken, body == null ? "" : body);
        return responseFactory.success(httpRequest, HttpStatus.OK, Map.of("status", "accepted"));
    }
}