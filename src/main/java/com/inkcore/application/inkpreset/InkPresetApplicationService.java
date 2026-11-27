package com.inkcore.application.inkpreset;

import com.inkcore.application.shared.AuthenticatedCompanyResolver;
import com.inkcore.domain.inkpreset.calc.CalibrationCurveLearner;
import com.inkcore.domain.inkpreset.calc.CalibrationCurveLearner.Observation;
import com.inkcore.domain.inkpreset.calc.InkKeyConverter;
import com.inkcore.domain.inkpreset.calc.InkKeyConverter.ChannelCurve;
import com.inkcore.domain.inkpreset.calc.InkKeyConverter.ConverterConfig;
import com.inkcore.domain.inkpreset.calc.InkKeyConverter.InkKeyResult;
import com.inkcore.domain.inkpreset.calc.InkKeyConverter.LutPoint;
import com.inkcore.domain.inkpreset.calc.ZoneBinResampler;
import com.inkcore.domain.inkpreset.calc.ZoneCoverageCalculator;
import com.inkcore.domain.inkpreset.coverage.DeclaredCoverageScale;
import com.inkcore.domain.inkpreset.model.ChannelZoneCoverage;
import com.inkcore.domain.inkpreset.model.PresetSourceKind;
import com.inkcore.domain.inkpreset.model.PressGeometry;
import com.inkcore.domain.inkpreset.model.SeparationChannelRaster;
import com.inkcore.domain.inkpreset.model.ZoneCoverageResult;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort.LoadOptions;
import com.inkcore.domain.inkpreset.ports.out.PresetSeparationSourcePort.LoadedSeparations;
import com.inkcore.domain.inkpreset.service.PresetSourceResolver;
import com.inkcore.domain.machine.model.Machine;
import com.inkcore.domain.machine.model.MachineType;
import com.inkcore.domain.machine.ports.out.MachineRepositoryPort;
import com.inkcore.domain.productionorder.model.ProductionOrder;
import com.inkcore.domain.productionorder.ports.out.ProductionOrderRepositoryPort;
import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkCalibrationCurveEntity;
import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPaperProfileEntity;
import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPresetFeedbackEntity;
import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPresetJobEntity;
import com.inkcore.infrastructure.out.persistence.inkpreset.entity.InkPressProfileEntity;
import com.inkcore.infrastructure.out.persistence.inkpreset.repository.InkCalibrationCurveJpaRepository;
import com.inkcore.infrastructure.out.persistence.inkpreset.repository.InkPaperProfileJpaRepository;
import com.inkcore.infrastructure.out.persistence.inkpreset.repository.InkPresetFeedbackJpaRepository;
import com.inkcore.infrastructure.out.persistence.inkpreset.repository.InkPresetJobJpaRepository;
import com.inkcore.infrastructure.out.persistence.inkpreset.repository.InkPressProfileJpaRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class InkPresetApplicationService {

    private final AuthenticatedCompanyResolver companyResolver;
    private final PresetSourceResolver sourceResolver;
    private final ProductionOrderRepositoryPort productionOrderRepository;
    private final MachineRepositoryPort machineRepository;
    private final InkPressProfileJpaRepository pressRepo;
    private final InkPaperProfileJpaRepository paperRepo;
    private final InkCalibrationCurveJpaRepository curveRepo;
    private final InkPresetJobJpaRepository jobRepo;
    private final InkPresetFeedbackJpaRepository feedbackRepo;

    public InkPresetApplicationService(
            AuthenticatedCompanyResolver companyResolver,
            PresetSourceResolver sourceResolver,
            ProductionOrderRepositoryPort productionOrderRepository,
            MachineRepositoryPort machineRepository,
            InkPressProfileJpaRepository pressRepo,
            InkPaperProfileJpaRepository paperRepo,
            InkCalibrationCurveJpaRepository curveRepo,
            InkPresetJobJpaRepository jobRepo,
            InkPresetFeedbackJpaRepository feedbackRepo
    ) {
        this.companyResolver = companyResolver;
        this.sourceResolver = sourceResolver;
        this.productionOrderRepository = productionOrderRepository;
        this.machineRepository = machineRepository;
        this.pressRepo = pressRepo;
        this.paperRepo = paperRepo;
        this.curveRepo = curveRepo;
        this.jobRepo = jobRepo;
        this.feedbackRepo = feedbackRepo;
    }

    public List<InkPressProfileEntity> listPressProfiles(Authentication auth) {
        return pressRepo.findByCompanyIdOrderByNameAsc(companyResolver.resolveCompanyId(auth));
    }

    @Transactional
    public InkPressProfileEntity createPressProfile(
            String name,
            String machineId,
            int zones,
            double usableWidthMm,
            Double gripperMarginMm,
            Double sideMarginMm,
            Integer rotationDegrees,
            Boolean reverseZoneOrder,
            Double panelScaleMin,
            Double panelScaleMax,
            Authentication auth
    ) {
        String companyId = companyResolver.resolveCompanyId(auth);
        String resolvedMachineId = null;
        String resolvedName = name == null || name.isBlank() ? null : name.trim();
        Integer resolvedZones = null;
        BigDecimal resolvedWidthMm = null;
        if (machineId != null && !machineId.isBlank()) {
            Machine machine = requireImpresionMachine(machineId.trim(), companyId);
            resolvedMachineId = machine.getMachineId();
            if (resolvedName == null) {
                resolvedName = machine.getName();
            }
            if (pressRepo.findByCompanyIdAndMachineId(companyId, resolvedMachineId).isPresent()) {
                throw new IllegalArgumentException("Ya existe un perfil CPC para esa máquina");
            }
            // Geometría CPC nace en el catálogo de máquinas.
            resolvedZones = machine.getInkZones();
            resolvedWidthMm = machine.getUsableWidthMm();
        }
        InkPressProfileEntity e = new InkPressProfileEntity();
        e.setId(UUID.randomUUID().toString());
        e.setCompanyId(companyId);
        e.setMachineId(resolvedMachineId);
        e.setName(resolvedName == null ? "Máquina CPC" : resolvedName);
        e.setZones(resolvedZones != null && resolvedZones >= 1
                ? resolvedZones
                : (zones < 1 ? 16 : zones));
        e.setUsableWidthMm(resolvedWidthMm != null && resolvedWidthMm.compareTo(BigDecimal.ZERO) > 0
                ? resolvedWidthMm
                : BigDecimal.valueOf(usableWidthMm <= 0 ? 520 : usableWidthMm));
        e.setGripperMarginMm(BigDecimal.valueOf(gripperMarginMm == null ? 0 : Math.max(0, gripperMarginMm)));
        e.setSideMarginMm(BigDecimal.valueOf(sideMarginMm == null ? 0 : Math.max(0, sideMarginMm)));
        int rot = rotationDegrees == null ? 0 : rotationDegrees;
        if (rot != 0 && rot != 90 && rot != 180 && rot != 270) {
            throw new IllegalArgumentException("rotationDegrees debe ser 0/90/180/270");
        }
        e.setRotationDegrees(rot);
        e.setReverseZoneOrder(Boolean.TRUE.equals(reverseZoneOrder));
        e.setUnitColorOrder(List.of("C", "M", "Y", "K"));
        e.setPanelScaleMin(BigDecimal.valueOf(panelScaleMin == null ? 2 : panelScaleMin));
        e.setPanelScaleMax(BigDecimal.valueOf(panelScaleMax == null ? 16 : panelScaleMax));
        e.setActive(true);
        e.setCreatedAt(Instant.now());
        return pressRepo.save(e);
    }

    private Machine requireImpresionMachine(String machineId, String companyId) {
        Machine machine = machineRepository.findById(machineId)
                .orElseThrow(() -> new IllegalArgumentException("Máquina no encontrada"));
        if (machine.getCompanyId() == null || !machine.getCompanyId().equals(companyId)) {
            throw new IllegalArgumentException("Máquina no encontrada");
        }
        if (machine.getMachineType() != MachineType.IMPRESION_PREAJUSTE) {
            throw new IllegalArgumentException(
                    "El perfil CPC solo aplica a máquinas de la subetapa Impresión · Preajuste CPC"
            );
        }
        if (!machine.isState()) {
            throw new IllegalArgumentException("La máquina está inactiva");
        }
        return machine;
    }

    public List<InkPaperProfileEntity> listPaperProfiles(Authentication auth) {
        return paperRepo.findByCompanyIdOrderByPaperAsc(companyResolver.resolveCompanyId(auth));
    }

    @Transactional
    public InkPaperProfileEntity createPaperProfile(
            String inkPressProfileId,
            String paper,
            String ink,
            Authentication auth
    ) {
        String companyId = companyResolver.resolveCompanyId(auth);
        InkPressProfileEntity press = pressRepo.findByIdAndCompanyId(inkPressProfileId, companyId)
                .orElseThrow(() -> new IllegalArgumentException("Perfil de máquina no encontrado"));
        InkPaperProfileEntity e = new InkPaperProfileEntity();
        e.setId(UUID.randomUUID().toString());
        e.setCompanyId(companyId);
        e.setInkPressProfileId(press.getId());
        e.setPaper(paper == null || paper.isBlank() ? "Papel" : paper.trim());
        e.setInk(ink == null || ink.isBlank() ? "Tinta" : ink.trim());
        e.setActive(true);
        e.setCreatedAt(Instant.now());
        paperRepo.save(e);
        for (String ch : List.of("C", "M", "Y", "K")) {
            InkCalibrationCurveEntity curve = new InkCalibrationCurveEntity();
            curve.setId(UUID.randomUUID().toString());
            curve.setInkPaperProfileId(e.getId());
            curve.setChannel(ch);
            Map<String, Object> p0 = new LinkedHashMap<>();
            p0.put("coverage01", 0);
            p0.put("openingPercent", 0);
            Map<String, Object> p1 = new LinkedHashMap<>();
            p1.put("coverage01", 1);
            p1.put("openingPercent", 100);
            curve.setPoints(List.of(p0, p1));
            curve.setBaseValue(BigDecimal.ZERO);
            curve.setVersion(1);
            curve.setCreatedAt(Instant.now());
            curveRepo.save(curve);
        }
        return e;
    }

    public List<InkCalibrationCurveEntity> listCurves(String paperProfileId, Authentication auth) {
        String companyId = companyResolver.resolveCompanyId(auth);
        InkPaperProfileEntity paper = paperRepo.findByIdAndCompanyId(paperProfileId, companyId)
                .orElseThrow(() -> new IllegalArgumentException("Perfil tinta/papel no encontrado"));
        return curveRepo.findByInkPaperProfileIdOrderByChannelAscVersionDesc(paper.getId());
    }

    public List<InkPresetJobEntity> listJobs(Authentication auth, String productionOrderId, String q) {
        String companyId = companyResolver.resolveCompanyId(auth);
        if (productionOrderId != null && !productionOrderId.isBlank()) {
            requireProductionOrder(productionOrderId.trim(), companyId);
            List<InkPresetJobEntity> jobs = jobRepo.findByCompanyIdAndProductionOrderIdOrderByCreatedAtDesc(
                    companyId, productionOrderId.trim()
            );
            if (q == null || q.isBlank()) {
                return jobs;
            }
            String needle = q.trim().toLowerCase();
            return jobs.stream()
                    .filter(j -> j.getJobName() != null && j.getJobName().toLowerCase().contains(needle))
                    .toList();
        }
        if (q != null && !q.isBlank()) {
            return jobRepo.findByCompanyIdAndJobNameContainingIgnoreCaseOrderByCreatedAtDesc(companyId, q.trim());
        }
        return jobRepo.findByCompanyIdOrderByCreatedAtDesc(companyId);
    }

    public InkPresetJobEntity getJob(String id, Authentication auth) {
        String companyId = companyResolver.resolveCompanyId(auth);
        return jobRepo.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new IllegalArgumentException("Job de preajuste no encontrado"));
    }

    @Transactional
    public void deleteJob(String id, Authentication auth) {
        String companyId = companyResolver.resolveCompanyId(auth);
        InkPresetJobEntity job = jobRepo.findByIdAndCompanyId(id, companyId)
                .orElseThrow(() -> new IllegalArgumentException("Job de preajuste no encontrado"));
        feedbackRepo.deleteByInkPresetJobId(job.getId());
        jobRepo.delete(job);
    }

    /**
     * Miniatura PNG de un TIFF 1-bit (o página) para orientar rotación / inspección.
     * {@code maxEdgePx} controla nitidez (card ~960, inspección ~4096).
     * Región normalizada opcional para detalle local al zoom. Requiere JWT; no persiste.
     */
    public byte[] renderSeparationPreviewPng(
            MultipartFile file,
            Integer pageOneBased,
            Integer maxEdgePx,
            Double regionX,
            Double regionY,
            Double regionW,
            Double regionH,
            Authentication auth
    ) throws Exception {
        companyResolver.resolveCompanyId(auth);
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Debe enviar un archivo de separación");
        }
        String name = file.getOriginalFilename() == null
                ? ""
                : file.getOriginalFilename().toLowerCase(Locale.ROOT);
        String ct = file.getContentType() == null ? "" : file.getContentType().toLowerCase(Locale.ROOT);
        if (!(name.endsWith(".tif") || name.endsWith(".tiff") || ct.contains("tif"))) {
            throw new IllegalArgumentException("La vista previa de orientación solo aplica a TIFF 1-bit");
        }
        int page = pageOneBased == null || pageOneBased < 1 ? 0 : pageOneBased - 1;
        int edge = com.inkcore.infrastructure.out.inkpreset.OneBitTiffPreviewRenderer.clampMaxEdge(maxEdgePx);
        com.inkcore.infrastructure.out.inkpreset.OneBitTiffPreviewRenderer.NormalizedRegion region = null;
        if (regionX != null && regionY != null && regionW != null && regionH != null) {
            region = new com.inkcore.infrastructure.out.inkpreset.OneBitTiffPreviewRenderer.NormalizedRegion(
                    regionX, regionY, regionW, regionH
            );
        }
        // CTP ~1–2 MB: bytes en RAM (seekable) evita temp file en disco.
        byte[] bytes = file.getBytes();
        return com.inkcore.infrastructure.out.inkpreset.OneBitTiffPreviewRenderer.renderJpeg(
                bytes, page, edge, region
        );
    }

    /**
     * Overrides de geometría por OP/archivo (TIFF no trae pinza/rotación).
     * Null = usar valores del perfil de prensa.
     */
    public record GeometryOverrides(
            Double gripperMarginMm,
            Double sideMarginMm,
            Integer rotationDegrees,
            Boolean reverseZoneOrder
    ) {
        public static GeometryOverrides none() {
            return new GeometryOverrides(null, null, null, null);
        }
    }

    public InkPresetJobEntity createJob(
            MultipartFile file,
            String machineProfileId,
            String inkPaperProfileId,
            Integer page,
            String jobName,
            String productionOrderId,
            String colorPlanchaId,
            Authentication auth
    ) throws Exception {
        return createJob(
                file == null ? List.of() : List.of(file),
                machineProfileId,
                inkPaperProfileId,
                page,
                jobName,
                productionOrderId,
                colorPlanchaId,
                null,
                GeometryOverrides.none(),
                auth
        );
    }

    public InkPresetJobEntity createJob(
            MultipartFile file,
            String machineProfileId,
            String inkPaperProfileId,
            Integer page,
            String jobName,
            String productionOrderId,
            String colorPlanchaId,
            DeclaredCoverageScale ppfCoverageScale,
            Authentication auth
    ) throws Exception {
        return createJob(
                file == null ? List.of() : List.of(file),
                machineProfileId,
                inkPaperProfileId,
                page,
                jobName,
                productionOrderId,
                colorPlanchaId,
                ppfCoverageScale,
                GeometryOverrides.none(),
                auth
        );
    }

    public InkPresetJobEntity createJob(
            List<MultipartFile> files,
            String machineProfileId,
            String inkPaperProfileId,
            Integer page,
            String jobName,
            String productionOrderId,
            String colorPlanchaId,
            DeclaredCoverageScale ppfCoverageScale,
            Authentication auth
    ) throws Exception {
        return createJob(
                files,
                machineProfileId,
                inkPaperProfileId,
                page,
                jobName,
                productionOrderId,
                colorPlanchaId,
                ppfCoverageScale,
                GeometryOverrides.none(),
                auth
        );
    }

    @Transactional
    public InkPresetJobEntity createJob(
            List<MultipartFile> files,
            String machineProfileId,
            String inkPaperProfileId,
            Integer page,
            String jobName,
            String productionOrderId,
            String colorPlanchaId,
            DeclaredCoverageScale ppfCoverageScale,
            GeometryOverrides geometryOverrides,
            Authentication auth
    ) throws Exception {
        String companyId = companyResolver.resolveCompanyId(auth);
        String userId = companyResolver.resolveUserId(auth);
        if (productionOrderId == null || productionOrderId.isBlank()) {
            throw new IllegalArgumentException("productionOrderId es obligatorio");
        }
        List<MultipartFile> uploads = normalizeUploads(files);
        if (uploads.isEmpty()) {
            throw new IllegalArgumentException("Debe enviar al menos un archivo de separación");
        }
        String orderId = productionOrderId.trim();
        requireProductionOrder(orderId, companyId);
        // Una OP conserva un solo preajuste: reemplaza los anteriores al crear.
        for (InkPresetJobEntity previous :
                jobRepo.findByCompanyIdAndProductionOrderIdOrderByCreatedAtDesc(companyId, orderId)) {
            feedbackRepo.deleteByInkPresetJobId(previous.getId());
            jobRepo.delete(previous);
        }
        InkPressProfileEntity press = pressRepo.findByIdAndCompanyId(machineProfileId, companyId)
                .orElseThrow(() -> new IllegalArgumentException("Perfil de máquina no encontrado"));
        InkPaperProfileEntity paper = paperRepo.findByIdAndCompanyId(inkPaperProfileId, companyId)
                .orElseThrow(() -> new IllegalArgumentException("Perfil tinta/papel no encontrado"));
        if (!paper.getInkPressProfileId().equals(press.getId())) {
            throw new IllegalArgumentException("El perfil tinta/papel no pertenece al perfil de máquina");
        }

        DeclaredCoverageScale scale = ppfCoverageScale == null
                ? DeclaredCoverageScale.PERCENT_0_100
                : ppfCoverageScale;
        LoadOptions baseLoadOptions = new LoadOptions(page == null || page < 1 ? 1 : page, 72, scale);
        List<Path> temps = new ArrayList<>(uploads.size());
        try {
            List<LoadedSeparations> parts = new ArrayList<>(uploads.size());
            for (MultipartFile upload : uploads) {
                Path tmp = Files.createTempFile(
                        "inkpreset-",
                        "-" + sanitize(upload.getOriginalFilename())
                );
                temps.add(tmp);
                upload.transferTo(tmp);
                // Conservar nombre original: sanitize del temp pierde "(C)/(M)/(Y)/(K)" del RIP.
                LoadOptions loadOptions = baseLoadOptions.withOriginalFileName(upload.getOriginalFilename());
                parts.add(sourceResolver.resolveAndLoad(tmp, upload.getContentType(), loadOptions));
            }
            LoadedSeparations loaded = mergeLoadedSeparations(parts);
            GeometryOverrides geo =
                    geometryOverrides == null ? GeometryOverrides.none() : geometryOverrides;
            double gripper = geo.gripperMarginMm() != null
                    ? Math.max(0, geo.gripperMarginMm())
                    : press.getGripperMarginMm().doubleValue();
            double side = geo.sideMarginMm() != null
                    ? Math.max(0, geo.sideMarginMm())
                    : press.getSideMarginMm().doubleValue();
            int rotation = geo.rotationDegrees() != null
                    ? geo.rotationDegrees()
                    : press.getRotationDegrees();
            boolean reverse = geo.reverseZoneOrder() != null
                    ? geo.reverseZoneOrder()
                    : press.isReverseZoneOrder();
            PressGeometry geometry = new PressGeometry(
                    press.getZones(),
                    press.getUsableWidthMm().doubleValue(),
                    gripper,
                    side,
                    rotation,
                    reverse
            );
            ZoneCoverageResult coverage = resolveZoneCoverage(loaded, geometry);
            ConverterConfig config = buildConverterConfig(paper.getId(), press, coverage);
            InkKeyResult keys = InkKeyConverter.convert(coverage, config);

            String joinedNames = uploads.stream()
                    .map(MultipartFile::getOriginalFilename)
                    .filter(Objects::nonNull)
                    .filter(n -> !n.isBlank())
                    .collect(Collectors.joining(" + "));
            if (joinedNames.isBlank()) {
                joinedNames = "upload";
            }

            InkPresetJobEntity job = new InkPresetJobEntity();
            job.setId(UUID.randomUUID().toString());
            job.setCompanyId(companyId);
            job.setProductionOrderId(orderId);
            if (colorPlanchaId != null && !colorPlanchaId.isBlank()) {
                job.setColorPlanchaId(colorPlanchaId.trim());
            }
            job.setJobName(jobName == null || jobName.isBlank() ? joinedNames : jobName.trim());
            job.setFileName(joinedNames);
            job.setSourceKind(loaded.kind().name());
            job.setPage(page == null || page < 1 ? 1 : page);
            job.setInkPressProfileId(press.getId());
            job.setInkPaperProfileId(paper.getId());
            job.setCalibrated(config.calibrated());
            Map<String, Object> coverageMap = toCoverageMap(coverage);
            // Persiste overrides de esta carga (pinza/laterales/rotación) para reabrir la OP.
            coverageMap.put("geometry", toGeometryMap(geometry));
            job.setCoverageJson(coverageMap);
            job.setKeyValuesJson(toKeysMap(keys));
            job.setWarningsJson(keys.warnings());
            job.setCreatedBy(userId);
            job.setCreatedAt(Instant.now());
            return jobRepo.save(job);
        } finally {
            for (Path tmp : temps) {
                Files.deleteIfExists(tmp);
            }
        }
    }

    static List<MultipartFile> normalizeUploads(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            return List.of();
        }
        List<MultipartFile> out = new ArrayList<>();
        for (MultipartFile file : files) {
            if (file != null && !file.isEmpty()) {
                out.add(file);
            }
        }
        return out;
    }

    /**
     * Une separaciones de varios TIFF (p. ej. C/M/Y/K sueltos del RIP).
     * Rechaza claves de canal duplicadas o tamaños de raster incompatibles.
     */
    static LoadedSeparations mergeLoadedSeparations(List<LoadedSeparations> parts) {
        if (parts == null || parts.isEmpty()) {
            throw new IllegalArgumentException("Sin separaciones cargadas");
        }
        if (parts.size() == 1) {
            return parts.get(0);
        }
        LinkedHashMap<String, SeparationChannelRaster> byKey = new LinkedHashMap<>();
        List<String> warnings = new ArrayList<>();
        PresetSourceKind kind = parts.get(0).kind();
        boolean zone1Left = parts.get(0).zone1OnSheetLeft();
        Optional<List<ChannelZoneCoverage>> direct = Optional.empty();
        Integer expectW = null;
        Integer expectH = null;

        for (LoadedSeparations part : parts) {
            if (part.kind().priority() < kind.priority()) {
                kind = part.kind();
            }
            warnings.addAll(part.warnings());
            if (part.directZoneCoverages().isPresent()) {
                if (direct.isEmpty()) {
                    direct = part.directZoneCoverages();
                    zone1Left = part.zone1OnSheetLeft();
                } else {
                    List<ChannelZoneCoverage> mergedDirect = new ArrayList<>(direct.get());
                    mergedDirect.addAll(part.directZoneCoverages().get());
                    direct = Optional.of(List.copyOf(mergedDirect));
                }
            }
            for (SeparationChannelRaster ch : part.channels()) {
                if (expectW == null) {
                    expectW = ch.widthPx();
                    expectH = ch.heightPx();
                } else if (ch.widthPx() != expectW || ch.heightPx() != expectH) {
                    throw new IllegalArgumentException(
                            "Los TIFF de separación deben compartir tamaño de raster; "
                                    + ch.channelKey() + " es " + ch.widthPx() + "x" + ch.heightPx()
                                    + " vs " + expectW + "x" + expectH
                    );
                }
                String key = ch.channelKey().trim().toUpperCase(Locale.ROOT);
                if (byKey.containsKey(key)) {
                    throw new IllegalArgumentException(
                            "Canal duplicado '" + key + "' en los archivos de separación"
                    );
                }
                byKey.put(key, ch);
            }
        }
        if (byKey.isEmpty() && direct.isEmpty()) {
            throw new IllegalArgumentException("TIFF sin canales de separación");
        }
        if (byKey.size() > 1) {
            warnings.removeIf(w -> w != null && w.contains("un solo canal"));
        } else if (byKey.size() == 1) {
            warnings.add("Solo un canal tras unir archivos; verifique C/M/Y/K del RIP.");
        }
        return new LoadedSeparations(
                kind,
                List.copyOf(byKey.values()),
                warnings,
                Optional.empty(),
                direct,
                zone1Left
        );
    }

    /**
     * Metadatos PPF: aplica SheetLay + reverse de máquina, re-binning a N tornillos
     * (promedio por zona) y no re-muestrea con márgenes de imagen.
     */
    private ZoneCoverageResult resolveZoneCoverage(LoadedSeparations loaded, PressGeometry geometry) {
        if (loaded.directZoneCoverages().isPresent()) {
            List<String> warnings = new ArrayList<>(loaded.warnings());
            int zones = geometry.zones();
            // SheetLay /Right o reverseZoneOrder de máquina invierten; ambos juntos se anulan.
            boolean reverseForMachine =
                    (!loaded.zone1OnSheetLeft()) != geometry.reverseZoneOrder();

            List<ChannelZoneCoverage> adapted = new ArrayList<>();
            for (ChannelZoneCoverage ch : loaded.directZoneCoverages().get()) {
                double[] cov = ch.zoneCoverage01();
                if (cov.length != zones) {
                    warnings.add(
                            "Separación '" + ch.displayName() + "': " + cov.length
                                    + " muestras → promedio a " + zones + " zonas de máquina."
                    );
                }
                if (reverseForMachine) {
                    cov = ZoneBinResampler.reverseInPlaceCopy(cov);
                }
                cov = ZoneBinResampler.toZoneCount(cov, zones);
                double sum = 0;
                double min = 1;
                double max = 0;
                for (double v : cov) {
                    sum += v;
                    min = Math.min(min, v);
                    max = Math.max(max, v);
                }
                adapted.add(new ChannelZoneCoverage(
                        ch.channelKey(),
                        ch.displayName(),
                        ch.spot(),
                        cov,
                        zones == 0 ? 0 : sum / zones,
                        zones == 0 ? 0 : min,
                        zones == 0 ? 0 : max
                ));
            }
            boolean zone1Left = loaded.zone1OnSheetLeft() != geometry.reverseZoneOrder();
            return new ZoneCoverageResult(
                    loaded.kind(),
                    zones,
                    8,
                    zones,
                    zone1Left,
                    adapted,
                    warnings
            );
        }
        return ZoneCoverageCalculator.calculate(
                loaded.kind(), geometry, loaded.channels(), loaded.warnings()
        );
    }

    private void requireProductionOrder(String productionOrderId, String companyId) {
        ProductionOrder order = productionOrderRepository.findSummaryById(productionOrderId)
                .orElseThrow(() -> new IllegalArgumentException("Orden de producción no encontrada"));
        if (order.getCompanyId() == null || !order.getCompanyId().equals(companyId)) {
            throw new IllegalArgumentException("Orden de producción no encontrada");
        }
    }

    @Transactional
    public InkPresetFeedbackEntity addFeedback(
            String jobId,
            Map<String, Object> finalValues,
            Map<String, Object> densities,
            String notes,
            boolean learn,
            Authentication auth
    ) {
        String companyId = companyResolver.resolveCompanyId(auth);
        String userId = companyResolver.resolveUserId(auth);
        InkPresetJobEntity job = jobRepo.findByIdAndCompanyId(jobId, companyId)
                .orElseThrow(() -> new IllegalArgumentException("Job no encontrado"));
        Instant now = Instant.now();
        InkPresetFeedbackEntity fb = new InkPresetFeedbackEntity();
        fb.setId(UUID.randomUUID().toString());
        fb.setInkPresetJobId(job.getId());
        fb.setFinalValuesJson(finalValues == null ? Map.of() : finalValues);
        fb.setMeasuredDensitiesJson(densities);
        fb.setNotes(notes);
        fb.setCreatedBy(userId);
        fb.setCreatedAt(now);
        feedbackRepo.save(fb);

        // Persiste aperturas ajustadas en el job (lo que ve producción/estación).
        applyFinalOpeningsToJob(job, finalValues);
        job.setCalibrated(true);
        job.setAdjustedBy(userId);
        job.setAdjustedAt(now);
        jobRepo.save(job);

        if (learn) {
            learnFromFeedback(job, finalValues);
        }
        return fb;
    }

    @Transactional(readOnly = true)
    public List<InkPresetFeedbackEntity> listFeedback(String jobId, Authentication auth) {
        String companyId = companyResolver.resolveCompanyId(auth);
        jobRepo.findByIdAndCompanyId(jobId, companyId)
                .orElseThrow(() -> new IllegalArgumentException("Job no encontrado"));
        return feedbackRepo.findByInkPresetJobIdOrderByCreatedAtDesc(jobId);
    }

    /**
     * Aplica {@code finalValues} (canal → lista de aperturas %) sobre {@code key_values_json}.
     */
    @SuppressWarnings("unchecked")
    private void applyFinalOpeningsToJob(InkPresetJobEntity job, Map<String, Object> finalValues) {
        if (finalValues == null || finalValues.isEmpty()) {
            return;
        }
        Map<String, Object> keys = job.getKeyValuesJson();
        if (keys == null) {
            return;
        }
        Object channelsObj = keys.get("channels");
        if (!(channelsObj instanceof List<?> channelList) || channelList.isEmpty()) {
            return;
        }
        for (Object chObj : channelList) {
            if (!(chObj instanceof Map<?, ?> rawCh)) {
                continue;
            }
            Map<String, Object> ch = (Map<String, Object>) rawCh;
            String channelKey = String.valueOf(ch.get("channelKey"));
            Object finalsObj = finalValues.get(channelKey);
            if (finalsObj == null) {
                // Tolerar claves en mayúsculas/minúsculas.
                for (Map.Entry<String, Object> e : finalValues.entrySet()) {
                    if (e.getKey() != null && e.getKey().equalsIgnoreCase(channelKey)) {
                        finalsObj = e.getValue();
                        break;
                    }
                }
            }
            if (!(finalsObj instanceof List<?> finZones)) {
                continue;
            }
            Object zonesObj = ch.get("zones");
            if (!(zonesObj instanceof List<?> zones) || zones.isEmpty()) {
                continue;
            }
            int n = Math.min(zones.size(), finZones.size());
            for (int i = 0; i < n; i++) {
                Object zObj = zones.get(i);
                Object finObj = finZones.get(i);
                if (!(zObj instanceof Map<?, ?> rawZ) || !(finObj instanceof Number num)) {
                    continue;
                }
                Map<String, Object> z = (Map<String, Object>) rawZ;
                double opening = Math.max(0, Math.min(100, num.doubleValue()));
                z.put("openingPercent", opening);
                Object coverageObj = z.get("coverage01");
                double coverage = coverageObj instanceof Number c ? c.doubleValue() : 0;
                z.put("emptyZone", opening <= 0 && coverage <= 0.0001);
                z.put("highCoverage", coverage >= 0.85);
            }
        }
        // Nueva referencia para que Hibernate marque dirty el JSONB.
        job.setKeyValuesJson(new LinkedHashMap<>(keys));
    }

    private void learnFromFeedback(InkPresetJobEntity job, Map<String, Object> finalValues) {
        if (finalValues == null || finalValues.isEmpty()) {
            return;
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> coverage = job.getCoverageJson();
        Object channelsObj = coverage.get("channels");
        if (!(channelsObj instanceof List<?> channelList)) {
            return;
        }
        for (Object chObj : channelList) {
            if (!(chObj instanceof Map<?, ?> ch)) continue;
            String channel = String.valueOf(ch.get("channelKey"));
            Object zonesObj = ch.get("zoneCoverage01");
            Object finalsObj = finalValues.get(channel);
            if (!(zonesObj instanceof List<?> covZones) || !(finalsObj instanceof List<?> finZones)) {
                continue;
            }
            List<Observation> samples = new ArrayList<>();
            int n = Math.min(covZones.size(), finZones.size());
            for (int i = 0; i < n; i++) {
                double cov = ((Number) covZones.get(i)).doubleValue();
                double fin = ((Number) finZones.get(i)).doubleValue();
                samples.add(new Observation(cov, fin, 1.0));
            }
            InkCalibrationCurveEntity latest = curveRepo
                    .findFirstByInkPaperProfileIdAndChannelOrderByVersionDesc(job.getInkPaperProfileId(), channel)
                    .orElse(null);
            List<LutPoint> prev = latest == null
                    ? List.of(new LutPoint(0, 0), new LutPoint(1, 100))
                    : mapPoints(latest.getPoints());
            List<LutPoint> learned = CalibrationCurveLearner.learn(prev, samples);
            int nextVer = curveRepo.maxVersion(job.getInkPaperProfileId(), channel) + 1;
            InkCalibrationCurveEntity neu = new InkCalibrationCurveEntity();
            neu.setId(UUID.randomUUID().toString());
            neu.setInkPaperProfileId(job.getInkPaperProfileId());
            neu.setChannel(channel);
            neu.setPoints(unmapPoints(learned));
            neu.setBaseValue(latest == null ? BigDecimal.ZERO : latest.getBaseValue());
            neu.setVersion(nextVer);
            neu.setCreatedAt(Instant.now());
            curveRepo.save(neu);
        }
    }

    private ConverterConfig buildConverterConfig(
            String paperProfileId,
            InkPressProfileEntity press,
            ZoneCoverageResult coverage
    ) {
        List<ChannelCurve> curves = new ArrayList<>();
        boolean anyCalibrated = false;
        for (ChannelZoneCoverage ch : coverage.channels()) {
            var latest = curveRepo.findFirstByInkPaperProfileIdAndChannelOrderByVersionDesc(
                    paperProfileId, ch.channelKey()
            );
            if (latest.isPresent()) {
                InkCalibrationCurveEntity e = latest.get();
                curves.add(new ChannelCurve(
                        ch.channelKey(),
                        mapPoints(e.getPoints()),
                        e.getBaseValue().doubleValue()
                ));
                if (e.getVersion() > 1) {
                    anyCalibrated = true;
                }
            } else {
                curves.add(new ChannelCurve(
                        ch.channelKey(),
                        List.of(new LutPoint(0, 0), new LutPoint(1, 100)),
                        0
                ));
            }
        }
        return new ConverterConfig(
                curves,
                press.getPanelScaleMin().doubleValue(),
                press.getPanelScaleMax().doubleValue(),
                0.85,
                anyCalibrated
        );
    }

    private static List<LutPoint> mapPoints(List<Map<String, Object>> points) {
        List<LutPoint> out = new ArrayList<>();
        if (points == null) {
            return List.of(new LutPoint(0, 0), new LutPoint(1, 100));
        }
        for (Map<String, Object> p : points) {
            double c = ((Number) p.getOrDefault("coverage01", 0)).doubleValue();
            double o = ((Number) p.getOrDefault("openingPercent", 0)).doubleValue();
            out.add(new LutPoint(c, o));
        }
        return out;
    }

    private static List<Map<String, Object>> unmapPoints(List<LutPoint> points) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (LutPoint p : points) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("coverage01", p.coverage01());
            m.put("openingPercent", p.openingPercent());
            out.add(m);
        }
        return out;
    }

    private static Map<String, Object> toCoverageMap(ZoneCoverageResult coverage) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("sourceKind", coverage.sourceKind().name());
        root.put("zones", coverage.zones());
        root.put("zone1OnOperatorLeft", coverage.zone1OnOperatorLeft());
        root.put("imageWidthPx", coverage.imageWidthPx());
        root.put("imageHeightPx", coverage.imageHeightPx());
        List<Map<String, Object>> channels = new ArrayList<>();
        for (ChannelZoneCoverage ch : coverage.channels()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("channelKey", ch.channelKey());
            m.put("displayName", ch.displayName());
            m.put("spot", ch.spot());
            m.put("zoneCoverage01", toList(ch.zoneCoverage01()));
            m.put("globalMean01", ch.globalMean01());
            m.put("min01", ch.min01());
            m.put("max01", ch.max01());
            channels.add(m);
        }
        root.put("channels", channels);
        root.put("warnings", coverage.warnings());
        return root;
    }

    /** Embebido en coverage_json.geometry para reabrir la OP desde BD. */
    static Map<String, Object> toGeometryMap(PressGeometry geometry) {
        Map<String, Object> geo = new LinkedHashMap<>();
        geo.put("zones", geometry.zones());
        geo.put("usableWidthMm", geometry.usableWidthMm());
        geo.put("gripperMarginMm", geometry.gripperMarginMm());
        geo.put("sideMarginMm", geometry.sideMarginMm());
        geo.put("rotationDegrees", geometry.rotationDegrees());
        geo.put("reverseZoneOrder", geometry.reverseZoneOrder());
        return geo;
    }

    private static Map<String, Object> toKeysMap(InkKeyResult keys) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("calibrated", keys.calibrated());
        root.put("panelScaleMin", keys.panelScaleMin());
        root.put("panelScaleMax", keys.panelScaleMax());
        List<Map<String, Object>> channels = new ArrayList<>();
        for (var ch : keys.channels()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("channelKey", ch.channelKey());
            m.put("displayName", ch.displayName());
            m.put("spot", ch.spot());
            List<Map<String, Object>> zones = new ArrayList<>();
            for (var z : ch.zones()) {
                Map<String, Object> zm = new LinkedHashMap<>();
                zm.put("coverage01", z.coverage01());
                zm.put("openingPercent", z.openingPercent());
                zm.put("panelBars", z.panelBars());
                zm.put("emptyZone", z.emptyZone());
                zm.put("highCoverage", z.highCoverage());
                zones.add(zm);
            }
            m.put("zones", zones);
            channels.add(m);
        }
        root.put("channels", channels);
        root.put("warnings", keys.warnings());
        return root;
    }

    private static List<Double> toList(double[] arr) {
        List<Double> list = new ArrayList<>(arr.length);
        for (double v : arr) {
            list.add(v);
        }
        return list;
    }

    private static String sanitize(String name) {
        if (name == null || name.isBlank()) {
            return "bin";
        }
        return name.replaceAll("[^a-zA-Z0-9._-]", "_");
    }
}
