package com.hospital.management.dto;

import com.hospital.management.entity.NursingHandoverItem;
import com.hospital.management.entity.NursingShiftHandover;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record ShiftHandoverResponse(
    Long id,
    String handoverCode,
    LocalDate shiftDate,
    String shiftType,
    String wardName,
    String outgoingNurse,
    String incomingNurse,
    LocalDateTime submittedAt,
    LocalDateTime acknowledgedAt,
    int admittedCount,
    int criticalCount,
    String wardSummaryNotes,
    String status,
    List<HandoverPatientItemDto> items
) {
    public static ShiftHandoverResponse from(NursingShiftHandover h) {
        List<HandoverPatientItemDto> itemDtos = h.getItems() == null
            ? List.of()
            : h.getItems().stream().map(HandoverPatientItemDto::from).toList();
        return new ShiftHandoverResponse(
            h.getId(),
            h.getHandoverCode(),
            h.getShiftDate(),
            h.getShiftType(),
            h.getWardName(),
            h.getOutgoingNurse(),
            h.getIncomingNurse(),
            h.getSubmittedAt(),
            h.getAcknowledgedAt(),
            h.getAdmittedCount(),
            h.getCriticalCount(),
            h.getWardSummaryNotes(),
            h.getStatus(),
            itemDtos
        );
    }

    public record HandoverPatientItemDto(
        Long id,
        String ipid,
        String bedNumber,
        String patientName,
        String doctor,
        String latestVitalsSummary,
        String activeDietSummary,
        int pendingTasksCount,
        int dueMedsCount,
        String situation,
        String background,
        String assessment,
        String recommendation
    ) {
        public static HandoverPatientItemDto from(NursingHandoverItem i) {
            return new HandoverPatientItemDto(
                i.getId(),
                i.getIpid(),
                i.getBedNumber(),
                i.getPatientName(),
                i.getDoctor(),
                i.getLatestVitalsSummary(),
                i.getActiveDietSummary(),
                i.getPendingTasksCount(),
                i.getDueMedsCount(),
                i.getSituation(),
                i.getBackground(),
                i.getAssessment(),
                i.getRecommendation()
            );
        }
    }

    public record HandoverUpdateRequest(
        String wardSummaryNotes,
        List<HandoverItemPatch> items
    ) {}

    public record HandoverItemPatch(
        Long itemId,
        String situation,
        String background,
        String assessment,
        String recommendation
    ) {}
}
