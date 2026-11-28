package com.inkcore.application.machine.usecase;

import com.inkcore.domain.machine.exception.MachineAlreadyExistsException;
import com.inkcore.domain.machine.model.Machine;
import com.inkcore.domain.machine.model.MachineType;
import com.inkcore.domain.machine.model.PrintSheetLimits;
import com.inkcore.domain.machine.ports.out.MachineRepositoryPort;
import com.inkcore.domain.shared.exception.ResourceNotFoundException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;

@Service
public class UpdateMachineUseCase {

    private final MachineRepositoryPort machineRepository;
    private final MachineSupport support;
    private final Clock clock;

    public UpdateMachineUseCase(MachineRepositoryPort machineRepository, MachineSupport support, Clock clock) {
        this.machineRepository = machineRepository;
        this.support = support;
        this.clock = clock;
    }

    @Transactional
    public Machine execute(UpdateMachineCommand command, Authentication authentication) {
        String companyId = support.companyId(authentication);
        String userId = support.userId(authentication);
        Machine existing = machineRepository.findById(command.machineId())
                .orElseThrow(() -> new ResourceNotFoundException("MACHINE_NOT_FOUND", "Máquina no encontrada"));
        support.requireSameCompany(existing.getCompanyId(), companyId);
        String name = command.name() == null ? "" : command.name().trim();
        if (name.isBlank()) {
            throw new IllegalArgumentException("El nombre es obligatorio");
        }
        if (machineRepository.existsByCompanyIdAndNameIgnoreCaseExcludingId(companyId, name, existing.getMachineId())) {
            throw new MachineAlreadyExistsException(name);
        }
        MachineType type = MachineType.fromApiValue(command.machineType());
        boolean preferred = resolvePreferred(existing, type, command.preferred(), command.state());
        Integer setupMinutes = command.setupMinutes() != null
                ? command.setupMinutes()
                : existing.getSetupMinutes();
        Integer inkZones = command.inkZones() != null
                ? command.inkZones()
                : existing.getInkZones();
        BigDecimal usableWidthMm = command.usableWidthMm() != null
                ? command.usableWidthMm()
                : existing.getUsableWidthMm();
        Machine updated = existing.update(
                name,
                type,
                command.manufacturer(),
                command.model(),
                command.purchaseCost(),
                command.usefulLifeYears(),
                command.annualMaintenanceCost(),
                command.monthlyOperatorCost(),
                command.energyCostPerHour(),
                command.productiveHoursPerYear(),
                setupMinutes,
                inkZones,
                usableWidthMm,
                // Reemplazo completo: omitir un límite lo borra (la hoja mínima es opcional).
                new PrintSheetLimits(
                        command.maxSheetWidthMm(), command.maxSheetHeightMm(),
                        command.minSheetWidthMm(), command.minSheetHeightMm(),
                        command.gripperMarginMm(), command.sideMarginMm(), command.tailMarginMm()),
                preferred,
                command.state(),
                LocalDateTime.now(clock)
        );
        if (updated.isPreferred()) {
            // Impresión y CPC comparten la preferida: se limpian todos los tipos del grupo.
            for (String groupType : type.preferredGroupApiValues()) {
                machineRepository.clearPreferredForType(companyId, groupType, updated.getMachineId());
            }
        }
        return machineRepository.save(updated, userId);
    }

    private static boolean resolvePreferred(
            Machine existing,
            MachineType type,
            Boolean requested,
            boolean state
    ) {
        if (!state) {
            return false;
        }
        if (requested != null) {
            return requested;
        }
        // Si cambia de tipo, no arrastrar preferred a ciegas: mantiene el valor actual
        // solo si sigue en el mismo tipo (impresión y CPC cuentan como el mismo).
        if (!existing.getMachineType().sharesPreferredWith(type)) {
            return false;
        }
        return existing.isPreferred();
    }
}
