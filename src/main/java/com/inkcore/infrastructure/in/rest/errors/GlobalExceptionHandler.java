package com.inkcore.infrastructure.in.rest.errors;

import com.inkcore.domain.accessdevice.exception.DeviceConnectionException;
import com.inkcore.domain.accessdevice.exception.DeviceSerialAlreadyExistsException;
import com.inkcore.domain.accessdevice.exception.InvalidWebhookTokenException;
import com.inkcore.domain.bankaccount.exception.BankAccountAlreadyExistsException;
import com.inkcore.domain.client.exception.ClientAlreadyExistsException;
import com.inkcore.domain.cutlayout.exception.CutLayoutAlreadyExistsException;
import com.inkcore.domain.cutrate.exception.CutRateConflictException;
import com.inkcore.domain.postpressrate.exception.PostpressThousandRateConflictException;
import com.inkcore.domain.printingrate.exception.PrintingThousandRateConflictException;
import com.inkcore.domain.papertype.exception.PaperTypeConflictException;
import com.inkcore.domain.objectstorage.exception.InvalidObjectKeyException;
import com.inkcore.domain.objectstorage.exception.ObjectStorageAccessDeniedException;
import com.inkcore.domain.objectstorage.exception.ObjectStorageUnavailableException;
import com.inkcore.domain.assemblyprice.exception.AssemblyPriceAlreadyExistsException;
import com.inkcore.domain.thousandrate.exception.ThousandRateAlreadyExistsException;
import com.inkcore.domain.platetype.exception.PlateTypeAlreadyExistsException;
import com.inkcore.domain.machine.exception.MachineAlreadyExistsException;
import com.inkcore.domain.paper.exception.PaperAlreadyExistsException;
import com.inkcore.domain.colorconversion.exception.ColorConversionFailedException;
import com.inkcore.domain.colorconversion.exception.ConversionIntegrityException;
import com.inkcore.domain.colorconversion.exception.GhostscriptNotAvailableException;
import com.inkcore.domain.colorconversion.exception.IccProfileNotFoundException;
import com.inkcore.domain.colorconversion.exception.UnsupportedColorFileException;
import com.inkcore.domain.inkestimation.exception.InkEstimationBusyException;
import com.inkcore.domain.inkestimation.exception.InkEstimationFailedException;
import com.inkcore.domain.inkestimation.exception.InkFileTooLargeException;
import com.inkcore.domain.inkestimation.exception.UnsupportedInkFileException;
import com.inkcore.domain.finish.exception.FinishAlreadyExistsException;
import com.inkcore.domain.finishingprocess.exception.FinishingProcessAlreadyExistsException;
import com.inkcore.domain.productionorder.exception.ProductionOrderBusinessRuleException;
import com.inkcore.domain.station.exception.StationBusinessRuleException;
import com.inkcore.domain.order.exception.InsufficientAvailabilityException;
import com.inkcore.domain.order.exception.OrderBusinessRuleException;
import com.inkcore.domain.order.exception.OrderConflictException;
import com.inkcore.domain.productionorder.exception.ProductionOrderNotDeletableException;
import com.inkcore.domain.productionorder.exception.ProductionOrderVersionConflictException;
import com.inkcore.domain.seller.exception.SellerAlreadyExistsException;
import com.inkcore.domain.supplier.exception.SupplierAlreadyExistsException;
import com.inkcore.domain.shared.exception.DomainException;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import com.inkcore.domain.user.exception.AccountDisabledException;
import com.inkcore.domain.user.exception.AccountLockedException;
import com.inkcore.domain.user.exception.InvalidCredentialsException;
import com.inkcore.domain.user.exception.InvalidRefreshTokenException;
import com.inkcore.domain.user.exception.PasswordExpiredException;
import com.inkcore.domain.user.exception.UserAlreadyExistsException;
import com.inkcore.domain.user.exception.UserLockedException;
import com.inkcore.domain.user.exception.UserNotFoundException;
import com.inkcore.infrastructure.in.rest.envelope.ApiErrorEnvelope;
import com.inkcore.infrastructure.in.rest.envelope.ApiResponseFactory;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.catalina.connector.ClientAbortException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.validation.FieldError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.async.AsyncRequestNotUsableException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.NoHandlerFoundException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.io.IOException;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final ApiResponseFactory responseFactory;

    public GlobalExceptionHandler(ApiResponseFactory responseFactory) {
        this.responseFactory = responseFactory;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorEnvelope> handleValidation(
            MethodArgumentNotValidException ex,
            HttpServletRequest request
    ) {
        List<String> errors = ex.getBindingResult().getFieldErrors().stream()
                .map(this::formatFieldError)
                .toList();
        return responseFactory.error(request, HttpStatus.BAD_REQUEST, "Datos inválidos", errors);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorEnvelope> handleUnreadable(
            HttpMessageNotReadableException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(request, HttpStatus.BAD_REQUEST, "Solicitud inválida", null);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ApiErrorEnvelope> handleMethodNotAllowed(
            HttpRequestMethodNotSupportedException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(request, HttpStatus.METHOD_NOT_ALLOWED, "Método HTTP no permitido", null);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ApiErrorEnvelope> handleUnsupportedMediaType(
            HttpMediaTypeNotSupportedException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(request, HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Content-Type no soportado", null);
    }

    @ExceptionHandler({NoHandlerFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ApiErrorEnvelope> handleNotFoundRoute(
            Exception ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(request, HttpStatus.NOT_FOUND, "Recurso no encontrado", null);
    }

    @ExceptionHandler(UserAlreadyExistsException.class)
    public ResponseEntity<ApiErrorEnvelope> handleUserExists(
            UserAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(ClientAlreadyExistsException.class)
    public ResponseEntity<ApiErrorEnvelope> handleClientExists(
            ClientAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(SellerAlreadyExistsException.class)
    public ResponseEntity<ApiErrorEnvelope> handleSellerExists(
            SellerAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(SupplierAlreadyExistsException.class)
    public ResponseEntity<ApiErrorEnvelope> handleSupplierExists(
            SupplierAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(BankAccountAlreadyExistsException.class)
    public ResponseEntity<ApiErrorEnvelope> handleBankAccountExists(
            BankAccountAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(DeviceSerialAlreadyExistsException.class)
    public ResponseEntity<ApiErrorEnvelope> handleDeviceSerialExists(
            DeviceSerialAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(request, HttpStatus.CONFLICT, ex.getMessage(), List.of(ex.getCode()));
    }

    @ExceptionHandler(DeviceConnectionException.class)
    public ResponseEntity<ApiErrorEnvelope> handleDeviceConnection(
            DeviceConnectionException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(request, HttpStatus.BAD_GATEWAY, ex.getMessage(), List.of(ex.getCode()));
    }

    @ExceptionHandler(InvalidWebhookTokenException.class)
    public ResponseEntity<ApiErrorEnvelope> handleInvalidWebhook(
            InvalidWebhookTokenException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(request, HttpStatus.NOT_FOUND, ex.getMessage(), List.of(ex.getCode()));
    }

    @ExceptionHandler(FinishAlreadyExistsException.class)
    public ResponseEntity<ApiErrorEnvelope> handleFinishExists(
            FinishAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(CutLayoutAlreadyExistsException.class)
    public ResponseEntity<ApiErrorEnvelope> handleCutLayoutExists(
            CutLayoutAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(PaperTypeConflictException.class)
    public ResponseEntity<ApiErrorEnvelope> handlePaperTypeConflict(
            PaperTypeConflictException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(CutRateConflictException.class)
    public ResponseEntity<ApiErrorEnvelope> handleCutRateConflict(
            CutRateConflictException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(PrintingThousandRateConflictException.class)
    public ResponseEntity<ApiErrorEnvelope> handlePrintingThousandRateConflict(
            PrintingThousandRateConflictException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(PostpressThousandRateConflictException.class)
    public ResponseEntity<ApiErrorEnvelope> handlePostpressThousandRateConflict(
            PostpressThousandRateConflictException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(PlateTypeAlreadyExistsException.class)
    public ResponseEntity<ApiErrorEnvelope> handlePlateTypeExists(
            PlateTypeAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(MachineAlreadyExistsException.class)
    public ResponseEntity<ApiErrorEnvelope> handleMachineExists(
            MachineAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(PaperAlreadyExistsException.class)
    public ResponseEntity<ApiErrorEnvelope> handlePaperExists(
            PaperAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(AssemblyPriceAlreadyExistsException.class)
    public ResponseEntity<ApiErrorEnvelope> handleAssemblyPriceExists(
            AssemblyPriceAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(ThousandRateAlreadyExistsException.class)
    public ResponseEntity<ApiErrorEnvelope> handleThousandRateExists(
            ThousandRateAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(FinishingProcessAlreadyExistsException.class)
    public ResponseEntity<ApiErrorEnvelope> handleFinishingProcessExists(
            FinishingProcessAlreadyExistsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(ConversionIntegrityException.class)
    public ResponseEntity<ApiErrorEnvelope> handleConversionIntegrity(
            ConversionIntegrityException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.UNPROCESSABLE_ENTITY,
                ex.getMessage(),
                List.of(ex.getCode(), "INTEGRITY_GUARANTEE_FAILED")
        );
    }

    @ExceptionHandler({
            UnsupportedColorFileException.class,
            IccProfileNotFoundException.class,
            GhostscriptNotAvailableException.class,
            ColorConversionFailedException.class,
            UnsupportedInkFileException.class,
            InkEstimationFailedException.class
    })
    public ResponseEntity<ApiErrorEnvelope> handleColorConversionDomain(
            DomainException ex,
            HttpServletRequest request
    ) {
        HttpStatus status = (ex instanceof UnsupportedColorFileException || ex instanceof UnsupportedInkFileException)
                ? HttpStatus.BAD_REQUEST
                : HttpStatus.UNPROCESSABLE_ENTITY;
        return responseFactory.error(
                request,
                status,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(InkFileTooLargeException.class)
    public ResponseEntity<ApiErrorEnvelope> handleInkFileTooLarge(
            InkFileTooLargeException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.PAYLOAD_TOO_LARGE,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(InkEstimationBusyException.class)
    public ResponseEntity<ApiErrorEnvelope> handleInkEstimationBusy(
            InkEstimationBusyException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.TOO_MANY_REQUESTS,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<ApiErrorEnvelope> handleMaxUpload(
            MaxUploadSizeExceededException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.PAYLOAD_TOO_LARGE,
                "El archivo supera el tamaño máximo permitido",
                null
        );
    }

    @ExceptionHandler(InvalidCredentialsException.class)
    public ResponseEntity<ApiErrorEnvelope> handleInvalidCredentials(
            InvalidCredentialsException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.UNAUTHORIZED,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(UserLockedException.class)
    public ResponseEntity<ApiErrorEnvelope> handleUserLocked(
            UserLockedException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.UNAUTHORIZED,
                ex.getMessage(),
                List.of(ex.getCode(), "remainingMinutes=" + ex.getRemainingMinutes())
        );
    }

    @ExceptionHandler({AccountLockedException.class})
    public ResponseEntity<ApiErrorEnvelope> handleAccountLocked(
            AccountLockedException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.UNAUTHORIZED,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(PasswordExpiredException.class)
    public ResponseEntity<ApiErrorEnvelope> handlePasswordExpired(
            PasswordExpiredException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.UNAUTHORIZED,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(InvalidRefreshTokenException.class)
    public ResponseEntity<ApiErrorEnvelope> handleInvalidRefreshToken(
            InvalidRefreshTokenException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.UNAUTHORIZED,
                ex.getMessage(),
                List.of(ex.getCode(), "Requiere nueva autenticación")
        );
    }

    @ExceptionHandler(UserNotFoundException.class)
    public ResponseEntity<ApiErrorEnvelope> handleUserNotFound(
            UserNotFoundException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(AccountDisabledException.class)
    public ResponseEntity<ApiErrorEnvelope> handleDisabled(
            AccountDisabledException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.FORBIDDEN,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ApiErrorEnvelope> handleAccessDenied(
            AccessDeniedException ex,
            HttpServletRequest request
    ) {
        String message = ex.getMessage() == null || ex.getMessage().isBlank()
                ? "Sin permiso para el recurso"
                : ex.getMessage();
        return responseFactory.error(
                request,
                HttpStatus.FORBIDDEN,
                message,
                null
        );
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorEnvelope> handleNotFound(
            ResourceNotFoundException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.NOT_FOUND,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler({
            ProductionOrderVersionConflictException.class,
            OptimisticLockingFailureException.class
    })
    public ResponseEntity<ApiErrorEnvelope> handleProductionOrderVersionConflict(
            Exception ex,
            HttpServletRequest request
    ) {
        String message = ex instanceof ProductionOrderVersionConflictException conflict
                ? conflict.getMessage()
                : "La orden fue modificada por otro usuario";
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                message,
                List.of("PRODUCTION_ORDER_VERSION_CONFLICT")
        );
    }

    @ExceptionHandler(ProductionOrderNotDeletableException.class)
    public ResponseEntity<ApiErrorEnvelope> handleProductionOrderNotDeletable(
            ProductionOrderNotDeletableException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.UNPROCESSABLE_ENTITY,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(ProductionOrderBusinessRuleException.class)
    public ResponseEntity<ApiErrorEnvelope> handleProductionOrderBusinessRule(
            ProductionOrderBusinessRuleException ex,
            HttpServletRequest request
    ) {
        List<String> errors = ex.getErrors().isEmpty() ? List.of(ex.getCode()) : ex.getErrors();
        return responseFactory.error(
                request,
                HttpStatus.UNPROCESSABLE_ENTITY,
                ex.getMessage() == null || ex.getMessage().isBlank()
                        ? "Regla de negocio incumplida"
                        : ex.getMessage(),
                errors
        );
    }

    @ExceptionHandler(StationBusinessRuleException.class)
    public ResponseEntity<ApiErrorEnvelope> handleStationBusinessRule(
            StationBusinessRuleException ex,
            HttpServletRequest request
    ) {
        List<String> errors = ex.getErrors().isEmpty() ? List.of(ex.getCode()) : ex.getErrors();
        return responseFactory.error(
                request,
                HttpStatus.UNPROCESSABLE_ENTITY,
                ex.getMessage() == null || ex.getMessage().isBlank()
                        ? "Regla de negocio de estación incumplida"
                        : ex.getMessage(),
                errors
        );
    }

    @ExceptionHandler(OrderBusinessRuleException.class)
    public ResponseEntity<ApiErrorEnvelope> handleOrderBusinessRule(
            OrderBusinessRuleException ex,
            HttpServletRequest request
    ) {
        List<String> errors = ex.getErrors().isEmpty() ? List.of(ex.getCode()) : ex.getErrors();
        return responseFactory.error(
                request,
                HttpStatus.UNPROCESSABLE_ENTITY,
                ex.getMessage() == null || ex.getMessage().isBlank()
                        ? "Regla de negocio de pedidos incumplida"
                        : ex.getMessage(),
                errors
        );
    }

    @ExceptionHandler(InsufficientAvailabilityException.class)
    public ResponseEntity<ApiErrorEnvelope> handleInsufficientAvailability(
            InsufficientAvailabilityException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.UNPROCESSABLE_ENTITY,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(OrderConflictException.class)
    public ResponseEntity<ApiErrorEnvelope> handleOrderConflict(
            OrderConflictException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                ex.getMessage() == null || ex.getMessage().isBlank()
                        ? "Conflicto en pedidos / cuentas por cobrar"
                        : ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(InvalidObjectKeyException.class)
    public ResponseEntity<ApiErrorEnvelope> handleInvalidObjectKey(
            InvalidObjectKeyException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.BAD_REQUEST,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(ObjectStorageAccessDeniedException.class)
    public ResponseEntity<ApiErrorEnvelope> handleObjectStorageAccessDenied(
            ObjectStorageAccessDeniedException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.FORBIDDEN,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(ObjectStorageUnavailableException.class)
    public ResponseEntity<ApiErrorEnvelope> handleObjectStorageUnavailable(
            ObjectStorageUnavailableException ex,
            HttpServletRequest request
    ) {
        log.warn("Object storage no disponible en {}: {}", request.getRequestURI(), ex.getMessage());
        return responseFactory.error(
                request,
                HttpStatus.SERVICE_UNAVAILABLE,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(DomainException.class)
    public ResponseEntity<ApiErrorEnvelope> handleDomain(
            DomainException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.UNPROCESSABLE_ENTITY,
                ex.getMessage(),
                List.of(ex.getCode())
        );
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<ApiErrorEnvelope> handleIllegalArgument(
            IllegalArgumentException ex,
            HttpServletRequest request
    ) {
        return responseFactory.error(
                request,
                HttpStatus.BAD_REQUEST,
                ex.getMessage(),
                null
        );
    }

    @ExceptionHandler(org.springframework.dao.DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorEnvelope> handleDataIntegrity(
            org.springframework.dao.DataIntegrityViolationException ex,
            HttpServletRequest request
    ) {
        log.error("Data integrity error on {}", request.getRequestURI(), ex);
        return responseFactory.error(
                request,
                HttpStatus.CONFLICT,
                "No se pudo persistir el cambio (restricción de datos). Revise occurredAt, intervalos abiertos o claves duplicadas.",
                List.of("DATA_INTEGRITY_VIOLATION")
        );
    }

    @ExceptionHandler(org.springframework.dao.DataAccessException.class)
    public ResponseEntity<ApiErrorEnvelope> handleDataAccess(
            org.springframework.dao.DataAccessException ex,
            HttpServletRequest request
    ) {
        log.error("Data access error on {}", request.getRequestURI(), ex);
        return responseFactory.error(
                request,
                HttpStatus.SERVICE_UNAVAILABLE,
                "Servicio de datos no disponible",
                null
        );
    }

    @ExceptionHandler({
            AsyncRequestNotUsableException.class,
            ClientAbortException.class
    })
    public void handleClientDisconnected(Exception ex, HttpServletRequest request) {
        // Swagger UI / navegador cancelan peticiones duplicadas o lentas (p. ej. /v3/api-docs en frío).
        if (log.isDebugEnabled()) {
            log.debug("Cliente desconectado en {}: {}", request.getRequestURI(), ex.getMessage());
        }
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorEnvelope> handleGeneric(
            Exception ex,
            HttpServletRequest request
    ) {
        if (isClientDisconnected(ex)) {
            if (log.isDebugEnabled()) {
                log.debug("Cliente desconectado en {}: {}", request.getRequestURI(), ex.getMessage());
            }
            return null;
        }
        log.error("Unhandled error on {}", request.getRequestURI(), ex);
        return responseFactory.error(
                request,
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Error interno del servidor",
                null
        );
    }

    private static boolean isClientDisconnected(Throwable ex) {
        for (Throwable current = ex; current != null; current = current.getCause()) {
            if (current instanceof AsyncRequestNotUsableException
                    || current instanceof ClientAbortException) {
                return true;
            }
            if (current instanceof IOException io && isBenignClientDisconnect(io)) {
                return true;
            }
        }
        return false;
    }

    private static boolean isBenignClientDisconnect(IOException ex) {
        String message = ex.getMessage();
        if (message == null || message.isBlank()) {
            return false;
        }
        String normalized = message.toLowerCase();
        return normalized.contains("broken pipe")
                || normalized.contains("connection reset")
                || normalized.contains("anulado una conexión");
    }

    private String formatFieldError(FieldError error) {
        return error.getField() + ": " + error.getDefaultMessage();
    }
}
