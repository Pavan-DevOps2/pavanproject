package com.hospital.management.service;

import com.hospital.management.dto.OtDtos.*;
import com.hospital.management.entity.OtEquipmentMaster;
import com.hospital.management.entity.OtProcedureMaster;
import com.hospital.management.entity.OtRoom;
import com.hospital.management.entity.ServiceCategory;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.OtEquipmentMasterRepository;
import com.hospital.management.repository.OtProcedureMasterRepository;
import com.hospital.management.repository.OtRoomRepository;
import com.hospital.management.repository.ServiceCategoryRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class OtMasterService {

    private static final Set<String> VALID_ROOM_TYPES = Set.of("MAJOR", "MINOR", "EMERGENCY", "SEPTIC", "DAYCARE");
    private static final Set<String> VALID_ROOM_STATUSES = Set.of("AVAILABLE", "IN_USE", "CLEANING", "FUMIGATION", "MAINTENANCE");
    private static final Set<String> VALID_COMPLEXITY = Set.of("MINOR", "INTERMEDIATE", "MAJOR", "SUPER_SPECIALTY");
    private static final Set<String> VALID_BILLING_MODES = Set.of("PACKAGE", "ITEMIZED", "AAROGYASRI", "EHS", "INSURANCE");
    private static final Set<String> VALID_EQUIP_CATS = Set.of("EQUIPMENT", "CSSD_TRAY");
    private static final Set<String> VALID_EQUIP_STATUSES = Set.of("AVAILABLE", "IN_USE", "STERILIZING", "MAINTENANCE");

    private final OtRoomRepository roomRepository;
    private final OtProcedureMasterRepository procedureRepository;
    private final OtEquipmentMasterRepository equipmentRepository;
    private final ServiceCategoryRepository serviceCategoryRepository;
    private final ServiceMasterRepository serviceMasterRepository;

    public OtMasterService(
        OtRoomRepository roomRepository,
        OtProcedureMasterRepository procedureRepository,
        OtEquipmentMasterRepository equipmentRepository,
        ServiceCategoryRepository serviceCategoryRepository,
        ServiceMasterRepository serviceMasterRepository
    ) {
        this.roomRepository = roomRepository;
        this.procedureRepository = procedureRepository;
        this.equipmentRepository = equipmentRepository;
        this.serviceCategoryRepository = serviceCategoryRepository;
        this.serviceMasterRepository = serviceMasterRepository;
    }

    // ---- OT Rooms ----

    @Transactional(readOnly = true)
    public List<OtRoomResponse> listRooms(String q, boolean activeOnly) {
        return roomRepository.search(trimToNull(q), activeOnly).stream()
            .map(OtRoomResponse::from)
            .toList();
    }

    @Transactional
    public OtRoomResponse createRoom(OtRoomRequest req) {
        String code = req.roomCode().trim().toUpperCase(Locale.ROOT);
        String name = req.roomName().trim();
        if (roomRepository.existsByRoomCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "OT room code already exists: " + code);
        }
        if (roomRepository.existsByRoomNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "OT room name already exists: " + name);
        }
        OtRoom r = new OtRoom();
        applyRoom(r, req, code, name);
        r.setActive(req.active() == null || req.active());
        return OtRoomResponse.from(roomRepository.save(r));
    }

    @Transactional
    public OtRoomResponse updateRoom(Long id, OtRoomRequest req) {
        OtRoom r = roomRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT room not found: " + id));
        String code = req.roomCode().trim().toUpperCase(Locale.ROOT);
        String name = req.roomName().trim();
        roomRepository.findByRoomCodeIgnoreCase(code)
            .filter(other -> !other.getId().equals(id))
            .ifPresent(other -> {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "OT room code already exists: " + code);
            });
        applyRoom(r, req, code, name);
        if (req.active() != null) r.setActive(req.active());
        return OtRoomResponse.from(roomRepository.save(r));
    }

    @Transactional
    public OtRoomResponse updateRoomStatus(Long id, String status) {
        OtRoom r = roomRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT room not found: " + id));
        String norm = status == null ? "" : status.trim().toUpperCase(Locale.ROOT);
        if (!VALID_ROOM_STATUSES.contains(norm)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid OT room status: " + status);
        }
        r.setStatus(norm);
        return OtRoomResponse.from(roomRepository.save(r));
    }

    @Transactional
    public OtRoomResponse toggleRoomActive(Long id) {
        OtRoom r = roomRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT room not found: " + id));
        r.setActive(!r.isActive());
        return OtRoomResponse.from(roomRepository.save(r));
    }

    private void applyRoom(OtRoom r, OtRoomRequest req, String code, String name) {
        String roomType = req.roomType().trim().toUpperCase(Locale.ROOT);
        if (!VALID_ROOM_TYPES.contains(roomType)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid OT room type: " + req.roomType());
        }
        String status = trimToNull(req.status()) != null ? req.status().trim().toUpperCase(Locale.ROOT) : "AVAILABLE";
        if (!VALID_ROOM_STATUSES.contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid OT room status: " + status);
        }
        r.setRoomCode(code);
        r.setRoomName(name);
        r.setRoomType(roomType);
        r.setFloor(trimToNull(req.floor()));
        r.setSpecialty(trimToNull(req.specialty()));
        r.setStatus(status);
        r.setHourlyRate(req.hourlyRate());
        r.setTurnoverMinutes(req.turnoverMinutes() != null ? req.turnoverMinutes() : 30);
        r.setHepaCertified(req.hepaCertified() == null || req.hepaCertified());
    }

    // ---- Procedures ----

    @Transactional(readOnly = true)
    public List<OtProcedureResponse> listProcedures(String q, String specialty, boolean activeOnly) {
        return procedureRepository.search(trimToNull(q), trimToNull(specialty), activeOnly).stream()
            .map(OtProcedureResponse::from)
            .toList();
    }

    @Transactional
    public OtProcedureResponse createProcedure(OtProcedureRequest req) {
        String code = req.procedureCode().trim().toUpperCase(Locale.ROOT);
        if (procedureRepository.existsByProcedureCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Procedure code already exists: " + code);
        }
        OtProcedureMaster p = new OtProcedureMaster();
        applyProcedure(p, req, code);
        p.setActive(req.active() == null || req.active());
        OtProcedureMaster saved = procedureRepository.save(p);
        upsertLinkedService(saved, ensureSurgeryCategory());
        return OtProcedureResponse.from(saved);
    }

    @Transactional
    public OtProcedureResponse updateProcedure(Long id, OtProcedureRequest req) {
        OtProcedureMaster p = procedureRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT procedure not found: " + id));
        String code = req.procedureCode().trim().toUpperCase(Locale.ROOT);
        procedureRepository.findByProcedureCodeIgnoreCase(code)
            .filter(other -> !other.getId().equals(id))
            .ifPresent(other -> {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Procedure code already exists: " + code);
            });
        applyProcedure(p, req, code);
        if (req.active() != null) p.setActive(req.active());
        OtProcedureMaster saved = procedureRepository.save(p);
        upsertLinkedService(saved, ensureSurgeryCategory());
        return OtProcedureResponse.from(saved);
    }

    @Transactional
    public OtProcedureResponse toggleProcedureActive(Long id) {
        OtProcedureMaster p = procedureRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT procedure not found: " + id));
        p.setActive(!p.isActive());
        OtProcedureMaster saved = procedureRepository.save(p);
        upsertLinkedService(saved, ensureSurgeryCategory());
        return OtProcedureResponse.from(saved);
    }

    @Transactional
    public int syncProceduresToServices() {
        ServiceCategory surgCat = ensureSurgeryCategory();
        int count = 0;
        for (OtProcedureMaster proc : procedureRepository.findAll()) {
            upsertLinkedService(proc, surgCat);
            count++;
        }
        return count;
    }

    private ServiceCategory ensureSurgeryCategory() {
        return serviceCategoryRepository.findByCodeIgnoreCase("SURG")
            .orElseGet(() -> {
                ServiceCategory c = new ServiceCategory();
                c.setCode("SURG");
                c.setName("Surgery & Operation Theater");
                c.setDescription("Surgical procedures, OT suites, anesthesia, and surgical packages");
                c.setDisplayOrder(6);
                c.setActive(true);
                return serviceCategoryRepository.save(c);
            });
    }

    private void upsertLinkedService(OtProcedureMaster proc, ServiceCategory surgCat) {
        if (surgCat == null) return;
        ServiceMaster svc = serviceMasterRepository.findByCodeIgnoreCase(proc.getProcedureCode())
            .orElseGet(ServiceMaster::new);
        if (svc.getId() == null) {
            svc.setCode(proc.getProcedureCode());
            svc.setCategory(surgCat);
            svc.setTaxPercent(BigDecimal.ZERO);
            svc.setFeeType("Cash");
        }
        svc.setName(proc.getName());
        svc.setOpRate(proc.getOpRate());
        svc.setIpGeneralRate(proc.getIpGeneralRate());
        svc.setIpSpecialRate(proc.getIpSpecialRate());
        svc.setIpIcuRate(proc.getIpIcuRate());
        svc.setActive(proc.isActive());
        serviceMasterRepository.save(svc);
    }

    private void applyProcedure(OtProcedureMaster p, OtProcedureRequest req, String code) {
        String complexity = req.complexity().trim().toUpperCase(Locale.ROOT);
        if (!VALID_COMPLEXITY.contains(complexity)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid complexity: " + req.complexity());
        }
        String billingMode = req.billingMode().trim().toUpperCase(Locale.ROOT);
        if (!VALID_BILLING_MODES.contains(billingMode)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid billing mode: " + req.billingMode());
        }
        p.setProcedureCode(code);
        p.setName(req.name().trim());
        p.setSpecialty(req.specialty().trim());
        p.setIcdPcsCode(trimToNull(req.icdPcsCode()));
        p.setComplexity(complexity);
        p.setDefaultDurationMinutes(req.defaultDurationMinutes());
        p.setDefaultAnesthesiaType(req.defaultAnesthesiaType().trim().toUpperCase(Locale.ROOT));
        p.setBillingMode(billingMode);
        p.setOpRate(req.opRate());
        p.setIpGeneralRate(req.ipGeneralRate());
        p.setIpSpecialRate(req.ipSpecialRate());
        p.setIpIcuRate(req.ipIcuRate());
        p.setSurgeonFeePercent(req.surgeonFeePercent() != null ? req.surgeonFeePercent() : new BigDecimal("45.00"));
        p.setAnesthetistFeePercent(req.anesthetistFeePercent() != null ? req.anesthetistFeePercent() : new BigDecimal("20.00"));
        p.setOtRoomFeePercent(req.otRoomFeePercent() != null ? req.otRoomFeePercent() : new BigDecimal("35.00"));
        p.setRequiresBlood(Boolean.TRUE.equals(req.requiresBlood()));
        p.setDefaultBloodUnits(req.defaultBloodUnits() != null ? req.defaultBloodUnits() : 0);
        p.setPrepInstructions(trimToNull(req.prepInstructions()));
    }

    // ---- Equipment & CSSD Trays ----

    @Transactional(readOnly = true)
    public List<OtEquipmentResponse> listEquipment(String q, String category, boolean activeOnly) {
        return equipmentRepository.search(trimToNull(q), trimToNull(category), activeOnly).stream()
            .map(OtEquipmentResponse::from)
            .toList();
    }

    @Transactional
    public OtEquipmentResponse createEquipment(OtEquipmentRequest req) {
        String code = req.equipmentCode().trim().toUpperCase(Locale.ROOT);
        if (equipmentRepository.existsByEquipmentCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Equipment/CSSD code already exists: " + code);
        }
        OtEquipmentMaster e = new OtEquipmentMaster();
        applyEquipment(e, req, code);
        e.setActive(req.active() == null || req.active());
        return OtEquipmentResponse.from(equipmentRepository.save(e));
    }

    @Transactional
    public OtEquipmentResponse updateEquipment(Long id, OtEquipmentRequest req) {
        OtEquipmentMaster e = equipmentRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT equipment not found: " + id));
        String code = req.equipmentCode().trim().toUpperCase(Locale.ROOT);
        equipmentRepository.findByEquipmentCodeIgnoreCase(code)
            .filter(other -> !other.getId().equals(id))
            .ifPresent(other -> {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Equipment/CSSD code already exists: " + code);
            });
        applyEquipment(e, req, code);
        if (req.active() != null) e.setActive(req.active());
        return OtEquipmentResponse.from(equipmentRepository.save(e));
    }

    @Transactional
    public OtEquipmentResponse toggleEquipmentActive(Long id) {
        OtEquipmentMaster e = equipmentRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "OT equipment not found: " + id));
        e.setActive(!e.isActive());
        return OtEquipmentResponse.from(equipmentRepository.save(e));
    }

    private void applyEquipment(OtEquipmentMaster e, OtEquipmentRequest req, String code) {
        String cat = req.category().trim().toUpperCase(Locale.ROOT);
        if (!VALID_EQUIP_CATS.contains(cat)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid equipment category: " + req.category());
        }
        String status = trimToNull(req.status()) != null ? req.status().trim().toUpperCase(Locale.ROOT) : "AVAILABLE";
        if (!VALID_EQUIP_STATUSES.contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid equipment status: " + status);
        }
        e.setEquipmentCode(code);
        e.setName(req.name().trim());
        e.setCategory(cat);
        e.setTotalQuantity(req.totalQuantity());
        e.setSterilizationBatch(trimToNull(req.sterilizationBatch()));
        e.setLoadNumber(trimToNull(req.loadNumber()));
        e.setSterilizationDate(req.sterilizationDate());
        e.setSterilizationExpiry(req.sterilizationExpiry());
        e.setStatus(status);
        e.setNotes(trimToNull(req.notes()));
    }

    public static String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }
}
