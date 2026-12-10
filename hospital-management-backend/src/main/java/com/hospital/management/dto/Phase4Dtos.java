package com.hospital.management.dto;

import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpSpecialistReferral;
import com.hospital.management.entity.NursingLineTracker;
import com.hospital.management.entity.NursingProgressNote;
import java.time.LocalDateTime;

public class Phase4Dtos {

    public record SafetyProfileRequest(
        String drugAllergies,
        String foodAllergies,
        String fallRiskLevel,
        String isolationPrecautions,
        String codeStatus
    ) {}

    public record NursingProgressNoteRequest(
        String ipid,
        String noteType,
        String dataText,
        String actionText,
        String responseText,
        Integer morseFallScore,
        Integer bradenScore,
        LocalDateTime recordedAt
    ) {}

    public record NursingProgressNoteResponse(
        Long id,
        String ipid,
        String patientName,
        String wardName,
        String bedNumber,
        String noteType,
        String dataText,
        String actionText,
        String responseText,
        Integer morseFallScore,
        Integer bradenScore,
        String recordedByNurse,
        LocalDateTime recordedAt
    ) {
        public static NursingProgressNoteResponse from(NursingProgressNote n) {
            IpAdmission adm = n.getIpAdmission();
            String pName = adm != null && adm.getPatient() != null
                ? (adm.getPatient().getFirstName() + " " + (adm.getPatient().getLastName() != null ? adm.getPatient().getLastName() : "")).trim()
                : "";
            return new NursingProgressNoteResponse(
                n.getId(),
                n.getIpid(),
                pName,
                adm != null ? adm.getWardName() : null,
                adm != null ? adm.getBedNumber() : null,
                n.getNoteType(),
                n.getDataText(),
                n.getActionText(),
                n.getResponseText(),
                n.getMorseFallScore(),
                n.getBradenScore(),
                n.getRecordedByNurse(),
                n.getRecordedAt()
            );
        }
    }

    public record NursingLineRequest(
        String ipid,
        String lineType,
        String site,
        String gaugeOrSize,
        LocalDateTime insertedAt,
        LocalDateTime dueReplacementAt,
        String notes
    ) {}

    public record NursingLineResponse(
        Long id,
        String ipid,
        String patientName,
        String wardName,
        String bedNumber,
        String lineType,
        String site,
        String gaugeOrSize,
        LocalDateTime insertedAt,
        LocalDateTime dueReplacementAt,
        boolean overdue,
        LocalDateTime removedAt,
        String insertedBy,
        String removedBy,
        String status,
        String notes
    ) {
        public static NursingLineResponse from(NursingLineTracker l) {
            IpAdmission adm = l.getIpAdmission();
            String pName = adm != null && adm.getPatient() != null
                ? (adm.getPatient().getFirstName() + " " + (adm.getPatient().getLastName() != null ? adm.getPatient().getLastName() : "")).trim()
                : "";
            boolean overdue = "ACTIVE".equalsIgnoreCase(l.getStatus())
                && l.getDueReplacementAt() != null
                && l.getDueReplacementAt().isBefore(LocalDateTime.now());
            return new NursingLineResponse(
                l.getId(),
                l.getIpid(),
                pName,
                adm != null ? adm.getWardName() : null,
                adm != null ? adm.getBedNumber() : null,
                l.getLineType(),
                l.getSite(),
                l.getGaugeOrSize(),
                l.getInsertedAt(),
                l.getDueReplacementAt(),
                overdue,
                l.getRemovedAt(),
                l.getInsertedBy(),
                l.getRemovedBy(),
                l.getStatus(),
                l.getNotes()
            );
        }
    }

    public record NursingDischargeClearanceRequest(
        Boolean ivLinesRemoved,
        Boolean finalVitalsRecorded,
        Boolean medsAndDietExplained,
        String remarks
    ) {}

    public record SpecialistReferralRequest(
        String requestingDoctor,
        String targetSpecialty,
        String targetDoctor,
        String urgency,
        String reason
    ) {}

    public record SpecialistReferralReplyRequest(
        String status,
        String consultantReply
    ) {}

    public record SpecialistReferralResponse(
        Long id,
        String referralCode,
        String ipid,
        String patientName,
        String wardName,
        String bedNumber,
        String requestingDoctor,
        String targetSpecialty,
        String targetDoctor,
        String urgency,
        String reason,
        String consultantReply,
        String status,
        String repliedBy,
        LocalDateTime repliedAt,
        LocalDateTime createdAt
    ) {
        public static SpecialistReferralResponse from(IpSpecialistReferral r) {
            IpAdmission adm = r.getIpAdmission();
            String pName = adm != null && adm.getPatient() != null
                ? (adm.getPatient().getFirstName() + " " + (adm.getPatient().getLastName() != null ? adm.getPatient().getLastName() : "")).trim()
                : "";
            return new SpecialistReferralResponse(
                r.getId(),
                r.getReferralCode(),
                r.getIpid(),
                pName,
                adm != null ? adm.getWardName() : null,
                adm != null ? adm.getBedNumber() : null,
                r.getRequestingDoctor(),
                r.getTargetSpecialty(),
                r.getTargetDoctor(),
                r.getUrgency(),
                r.getReason(),
                r.getConsultantReply(),
                r.getStatus(),
                r.getRepliedBy(),
                r.getRepliedAt(),
                r.getCreatedAt()
            );
        }
    }
}
