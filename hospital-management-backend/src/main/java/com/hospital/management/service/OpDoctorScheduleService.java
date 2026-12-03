package com.hospital.management.service;

import com.hospital.management.dto.OpDepartmentResponse;
import com.hospital.management.dto.OpDoctorScheduleRequest;
import com.hospital.management.dto.OpDoctorScheduleResponse;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.entity.OpDoctorSchedule;
import com.hospital.management.repository.OpDepartmentRepository;
import com.hospital.management.repository.OpDoctorScheduleRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Service
public class OpDoctorScheduleService {

    private static final Set<String> VALID_DAYS = Set.of(
        "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY", "SUNDAY", "ALL"
    );

    private final OpDoctorScheduleRepository scheduleRepository;
    private final OpDepartmentRepository departmentRepository;

    public OpDoctorScheduleService(
        OpDoctorScheduleRepository scheduleRepository,
        OpDepartmentRepository departmentRepository
    ) {
        this.scheduleRepository = scheduleRepository;
        this.departmentRepository = departmentRepository;
    }

    @Transactional(readOnly = true)
    public List<OpDoctorScheduleResponse> list(
        Long departmentId,
        String specialization,
        String dayOfWeek,
        boolean includeInactive
    ) {
        List<OpDoctorSchedule> rows = includeInactive
            ? scheduleRepository.findAllByOrderByDepartment_NameAscDayOfWeekAscUnitNameAscDoctorNameAsc()
            : scheduleRepository.findByActiveTrueOrderByDepartment_NameAscDayOfWeekAscUnitNameAscDoctorNameAsc();

        String normSpec = trimToNull(specialization);
        String normDay = trimToNull(dayOfWeek) != null ? normalizeDay(dayOfWeek) : null;

        return rows.stream()
            .filter(r -> departmentId == null || (r.getDepartment() != null && departmentId.equals(r.getDepartment().getId())))
            .filter(r -> normSpec == null || (r.getDepartment() != null && r.getDepartment().getName().equalsIgnoreCase(normSpec)))
            .filter(r -> normDay == null
                || "ALL".equalsIgnoreCase(r.getDayOfWeek())
                || normDay.equalsIgnoreCase(r.getDayOfWeek()))
            .map(OpDoctorScheduleResponse::from)
            .toList();
    }

    @Transactional
    public synchronized List<OpDoctorScheduleResponse> create(OpDoctorScheduleRequest request) {
        OpDepartment dept = departmentRepository.findById(request.departmentId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OP department not found"));

        String doctorName = request.doctorName().trim();
        String unitName = request.unitName().trim();
        List<String> targetDays = resolveRequestedDays(request);
        boolean active = request.active() == null || Boolean.TRUE.equals(request.active());

        List<OpDoctorSchedule> toSave = new ArrayList<>();
        for (String day : targetDays) {
            boolean duplicate = scheduleRepository
                .existsByDepartment_IdAndDoctorNameIgnoreCaseAndUnitNameIgnoreCaseAndDayOfWeekIgnoreCase(
                    dept.getId(), doctorName, unitName, day
                );
            if (duplicate) {
                if (targetDays.size() == 1) {
                    throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        doctorName + " is already assigned to " + unitName + " on " + day + " in " + dept.getName()
                    );
                }
                continue;
            }
            OpDoctorSchedule s = new OpDoctorSchedule();
            s.setDepartment(dept);
            s.setDoctorName(doctorName);
            s.setUnitName(unitName);
            s.setDayOfWeek(day);
            s.setConsultationFee(request.consultationFee());
            s.setActive(active);
            toSave.add(s);
        }

        if (toSave.isEmpty()) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Selected doctor, unit, and day mapping(s) already exist"
            );
        }

        ensureDoctorListedInDepartment(dept, doctorName);
        return scheduleRepository.saveAll(toSave).stream()
            .map(OpDoctorScheduleResponse::from)
            .toList();
    }

    @Transactional
    public synchronized OpDoctorScheduleResponse update(Long id, OpDoctorScheduleRequest request) {
        OpDoctorSchedule existing = scheduleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor schedule not found"));
        OpDepartment dept = departmentRepository.findById(request.departmentId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OP department not found"));

        String doctorName = request.doctorName().trim();
        String unitName = request.unitName().trim();
        List<String> targetDays = resolveRequestedDays(request);
        String day = targetDays.get(0);

        boolean duplicate = scheduleRepository
            .existsByDepartment_IdAndDoctorNameIgnoreCaseAndUnitNameIgnoreCaseAndDayOfWeekIgnoreCaseAndIdNot(
                dept.getId(), doctorName, unitName, day, id
            );
        if (duplicate) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                doctorName + " is already assigned to " + unitName + " on " + day + " in " + dept.getName()
            );
        }

        existing.setDepartment(dept);
        existing.setDoctorName(doctorName);
        existing.setUnitName(unitName);
        existing.setDayOfWeek(day);
        existing.setConsultationFee(request.consultationFee());
        if (request.active() != null) {
            existing.setActive(request.active());
        }
        ensureDoctorListedInDepartment(dept, doctorName);
        return OpDoctorScheduleResponse.from(scheduleRepository.save(existing));
    }

    @Transactional
    public synchronized OpDoctorScheduleResponse toggleStatus(Long id) {
        OpDoctorSchedule existing = scheduleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor schedule not found"));
        existing.setActive(!existing.isActive());
        return OpDoctorScheduleResponse.from(scheduleRepository.save(existing));
    }

    @Transactional
    public synchronized void delete(Long id) {
        OpDoctorSchedule existing = scheduleRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Doctor schedule not found"));
        scheduleRepository.delete(existing);
    }

    private List<String> resolveRequestedDays(OpDoctorScheduleRequest request) {
        Set<String> days = new LinkedHashSet<>();
        if (request.days() != null) {
            for (String d : request.days()) {
                if (d != null && !d.isBlank()) {
                    days.add(normalizeDay(d));
                }
            }
        }
        if (days.isEmpty() && request.dayOfWeek() != null && !request.dayOfWeek().isBlank()) {
            days.add(normalizeDay(request.dayOfWeek()));
        }
        if (days.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one day of week is required");
        }
        if (days.contains("ALL") && days.size() > 1) {
            return List.of("ALL");
        }
        return new ArrayList<>(days);
    }

    private String normalizeDay(String raw) {
        String upper = raw.trim().toUpperCase();
        if (!VALID_DAYS.contains(upper)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid day of week: " + raw + ". Allowed: MONDAY..SUNDAY or ALL"
            );
        }
        return upper;
    }

    private void ensureDoctorListedInDepartment(OpDepartment dept, String doctorName) {
        List<String> existingDocs = new ArrayList<>(OpDepartmentResponse.parseDoctors(dept.getDoctors()));
        boolean present = existingDocs.stream().anyMatch(d -> d.equalsIgnoreCase(doctorName));
        if (!present) {
            existingDocs.add(doctorName);
            dept.setDoctors(String.join(", ", existingDocs));
            departmentRepository.save(dept);
        }
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
