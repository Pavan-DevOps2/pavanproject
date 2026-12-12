package com.hospital.management.service;

import com.hospital.management.entity.OtEquipmentMaster;
import com.hospital.management.entity.OtProcedureMaster;
import com.hospital.management.entity.OtRoom;
import com.hospital.management.repository.OtEquipmentMasterRepository;
import com.hospital.management.repository.OtProcedureMasterRepository;
import com.hospital.management.repository.OtRoomRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class OtSeedService {

    private final OtRoomRepository roomRepository;
    private final OtProcedureMasterRepository procedureRepository;
    private final OtEquipmentMasterRepository equipmentRepository;
    private final OtMasterService masterService;
    private JdbcTemplate jdbcTemplate;

    public OtSeedService(
        OtRoomRepository roomRepository,
        OtProcedureMasterRepository procedureRepository,
        OtEquipmentMasterRepository equipmentRepository,
        OtMasterService masterService
    ) {
        this.roomRepository = roomRepository;
        this.procedureRepository = procedureRepository;
        this.equipmentRepository = equipmentRepository;
        this.masterService = masterService;
    }

    @Autowired(required = false)
    public void setJdbcTemplate(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(48)
    @Transactional
    public void seedOtDefaults() {
        reconcileLegacyOtColumns();
        seedRooms();
        seedProcedures();
        seedEquipment();
        masterService.syncProceduresToServices();
    }

    /**
     * Relaxes NOT NULL legacy columns on ot_room / ot_procedure_master if those tables
     * existed prior to the new OT schema, and backfills new columns on existing rows.
     */
    private void reconcileLegacyOtColumns() {
        if (jdbcTemplate == null) return;
        try {
            Set<String> roomCols = fetchColumns("ot_room");
            if (roomCols.contains("c_arm_available")) {
                jdbcTemplate.execute("ALTER TABLE ot_room MODIFY COLUMN c_arm_available BIT(1) NULL DEFAULT 0");
            }
            if (roomCols.contains("laminar_flow")) {
                jdbcTemplate.execute("ALTER TABLE ot_room MODIFY COLUMN laminar_flow BIT(1) NULL DEFAULT 0");
            }
            if (roomCols.contains("laparoscopy_ready")) {
                jdbcTemplate.execute("ALTER TABLE ot_room MODIFY COLUMN laparoscopy_ready BIT(1) NULL DEFAULT 0");
            }
            if (roomCols.contains("ventilator_attached")) {
                jdbcTemplate.execute("ALTER TABLE ot_room MODIFY COLUMN ventilator_attached BIT(1) NULL DEFAULT 0");
            }
            if (roomCols.contains("name")) {
                jdbcTemplate.execute("ALTER TABLE ot_room MODIFY COLUMN name VARCHAR(100) NULL DEFAULT NULL");
            }
            if (roomCols.contains("speciality_scope")) {
                jdbcTemplate.execute("ALTER TABLE ot_room MODIFY COLUMN speciality_scope VARCHAR(100) NULL DEFAULT NULL");
            }
            if (roomCols.contains("name") && roomCols.contains("room_name")) {
                jdbcTemplate.update(
                    "UPDATE ot_room SET room_name = COALESCE(NULLIF(TRIM(name), ''), room_code) WHERE room_name IS NULL OR TRIM(room_name) = ''"
                );
            }
            if (roomCols.contains("room_type")) {
                jdbcTemplate.update(
                    "UPDATE ot_room SET room_type = CASE WHEN UPPER(room_code) LIKE '%MINOR%' THEN 'MINOR' WHEN UPPER(COALESCE(room_name,'')) LIKE '%EMERGENCY%' THEN 'EMERGENCY' ELSE 'MAJOR' END WHERE room_type IS NULL OR TRIM(room_type) = ''"
                );
            }
            if (roomCols.contains("floor_or_wing") && roomCols.contains("floor")) {
                jdbcTemplate.update(
                    "UPDATE ot_room SET floor = COALESCE(NULLIF(TRIM(floor), ''), NULLIF(TRIM(floor_or_wing), ''), '2nd Floor') WHERE floor IS NULL OR TRIM(floor) = ''"
                );
            }
            if (roomCols.contains("speciality_scope") && roomCols.contains("specialty")) {
                jdbcTemplate.update(
                    "UPDATE ot_room SET specialty = COALESCE(NULLIF(TRIM(specialty), ''), NULLIF(TRIM(speciality_scope), '')) WHERE specialty IS NULL OR TRIM(specialty) = ''"
                );
            }
            jdbcTemplate.update("UPDATE ot_room SET hourly_rate = 2500.00 WHERE hourly_rate IS NULL OR hourly_rate <= 0");
            jdbcTemplate.update("UPDATE ot_room SET turnover_minutes = 30 WHERE turnover_minutes IS NULL OR turnover_minutes <= 0");

            Set<String> procCols = fetchColumns("ot_procedure_master");
            if (procCols.contains("estimated_minutes")) {
                jdbcTemplate.execute("ALTER TABLE ot_procedure_master MODIFY COLUMN estimated_minutes INT NULL DEFAULT 60");
            }
            if (procCols.contains("speciality")) {
                jdbcTemplate.execute("ALTER TABLE ot_procedure_master MODIFY COLUMN speciality VARCHAR(80) NULL DEFAULT NULL");
            }
            if (procCols.contains("surgery_grade")) {
                jdbcTemplate.execute("ALTER TABLE ot_procedure_master MODIFY COLUMN surgery_grade VARCHAR(24) NULL DEFAULT NULL");
            }
            if (procCols.contains("speciality") && procCols.contains("specialty")) {
                jdbcTemplate.update(
                    "UPDATE ot_procedure_master SET specialty = COALESCE(NULLIF(TRIM(specialty), ''), NULLIF(TRIM(speciality), ''), 'General Surgery') WHERE specialty IS NULL OR TRIM(specialty) = ''"
                );
            }
            if (procCols.contains("surgery_grade") && procCols.contains("complexity")) {
                jdbcTemplate.update(
                    "UPDATE ot_procedure_master SET complexity = CASE WHEN UPPER(COALESCE(surgery_grade, '')) = 'SUPER_MAJOR' THEN 'SUPER_SPECIALTY' WHEN UPPER(COALESCE(surgery_grade, '')) IN ('MINOR', 'INTERMEDIATE', 'MAJOR') THEN UPPER(surgery_grade) ELSE 'MAJOR' END WHERE complexity IS NULL OR TRIM(complexity) = ''"
                );
            }
            if (procCols.contains("estimated_minutes") && procCols.contains("default_duration_minutes")) {
                jdbcTemplate.update(
                    "UPDATE ot_procedure_master SET default_duration_minutes = GREATEST(COALESCE(estimated_minutes, 60), 30) WHERE default_duration_minutes IS NULL OR default_duration_minutes <= 0"
                );
            }
            if (procCols.contains("default_anaesthesia") && procCols.contains("default_anesthesia_type")) {
                jdbcTemplate.update(
                    "UPDATE ot_procedure_master SET default_anesthesia_type = COALESCE(NULLIF(TRIM(default_anesthesia_type), ''), NULLIF(TRIM(default_anaesthesia), ''), 'GA') WHERE default_anesthesia_type IS NULL OR TRIM(default_anesthesia_type) = ''"
                );
            }
            jdbcTemplate.update(
                "UPDATE ot_procedure_master SET billing_mode = 'PACKAGE' WHERE billing_mode IS NULL OR TRIM(billing_mode) = ''"
            );
            if (procCols.contains("package_rate")) {
                jdbcTemplate.update(
                    "UPDATE ot_procedure_master SET ip_general_rate = package_rate WHERE (ip_general_rate IS NULL OR ip_general_rate <= 0) AND COALESCE(package_rate, 0) > 0"
                );
                jdbcTemplate.update(
                    "UPDATE ot_procedure_master SET ip_special_rate = ROUND(package_rate * 1.25, 2) WHERE (ip_special_rate IS NULL OR ip_special_rate <= 0) AND COALESCE(package_rate, 0) > 0"
                );
                jdbcTemplate.update(
                    "UPDATE ot_procedure_master SET ip_icu_rate = ROUND(package_rate * 1.50, 2) WHERE (ip_icu_rate IS NULL OR ip_icu_rate <= 0) AND COALESCE(package_rate, 0) > 0"
                );
            }
            jdbcTemplate.update("UPDATE ot_procedure_master SET surgeon_fee_percent = 45.00 WHERE surgeon_fee_percent IS NULL OR surgeon_fee_percent <= 0");
            jdbcTemplate.update("UPDATE ot_procedure_master SET anesthetist_fee_percent = 20.00 WHERE anesthetist_fee_percent IS NULL OR anesthetist_fee_percent <= 0");
            jdbcTemplate.update("UPDATE ot_procedure_master SET ot_room_fee_percent = 35.00 WHERE ot_room_fee_percent IS NULL OR ot_room_fee_percent <= 0");
            if (procCols.contains("billing_mode")) {
                jdbcTemplate.execute("ALTER TABLE ot_procedure_master MODIFY COLUMN billing_mode VARCHAR(24) NOT NULL DEFAULT 'PACKAGE'");
            }
            Set<String> caseCols = fetchColumns("ot_surgery_case");
            if (caseCols.contains("laterality")) {
                jdbcTemplate.execute("ALTER TABLE ot_surgery_case MODIFY COLUMN laterality VARCHAR(80) NOT NULL DEFAULT 'NA'");
            }
            if (caseCols.contains("billing_mode")) {
                jdbcTemplate.execute("ALTER TABLE ot_surgery_case MODIFY COLUMN billing_mode VARCHAR(24) NOT NULL DEFAULT 'PACKAGE'");
            }
        } catch (Exception ignored) {
            // Safe fallback on non-MySQL test databases (e.g. H2)
        }
    }

    private Set<String> fetchColumns(String tableName) {
        List<String> cols = jdbcTemplate.queryForList(
            "SELECT COLUMN_NAME FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?",
            String.class,
            tableName
        );
        Set<String> set = new HashSet<>();
        for (String c : cols) {
            if (c != null) set.add(c.toLowerCase());
        }
        return set;
    }

    private void seedRooms() {
        record RoomSeed(String code, String name, String type, String floor, String specialty, String rate, int turnover, boolean hepa) {}
        List<RoomSeed> seeds = List.of(
            new RoomSeed("OT-1", "Modular OT-1 (General & Laparoscopy)", "MAJOR", "2nd Floor", "General Surgery", "3000.00", 30, true),
            new RoomSeed("OT-2", "Modular OT-2 (Orthopedics & Joint)", "MAJOR", "2nd Floor", "Orthopedics", "3500.00", 35, true),
            new RoomSeed("OT-3", "OBG & Gynaecology OT-3", "MAJOR", "2nd Floor", "Gynaecology & Obstetrics", "2800.00", 30, true),
            new RoomSeed("OT-4", "Emergency & Trauma OT-4", "EMERGENCY", "1st Floor", "Emergency", "3200.00", 20, true),
            new RoomSeed("OT-5", "Septic / Infected OT-5", "SEPTIC", "2nd Floor", "General Surgery", "2500.00", 45, false),
            new RoomSeed("MINOR-OT", "Minor & Day-Care OT", "MINOR", "Ground Floor", "General Surgery", "1200.00", 15, false)
        );
        for (RoomSeed s : seeds) {
            if (roomRepository.existsByRoomCodeIgnoreCase(s.code())) continue;
            OtRoom r = new OtRoom();
            r.setRoomCode(s.code());
            r.setRoomName(s.name());
            r.setRoomType(s.type());
            r.setFloor(s.floor());
            r.setSpecialty(s.specialty());
            r.setStatus("AVAILABLE");
            r.setHourlyRate(new BigDecimal(s.rate()));
            r.setTurnoverMinutes(s.turnover());
            r.setHepaCertified(s.hepa());
            r.setActive(true);
            roomRepository.save(r);
        }
    }

    private void seedProcedures() {
        record ProcSeed(
            String code, String name, String spec, String icd, String comp,
            int dur, String anesth, String mode,
            String op, String ipGen, String ipSpl, String ipIcu,
            boolean blood, int units, String prep
        ) {}
        List<ProcSeed> seeds = List.of(
            new ProcSeed("OT-LAP-CHOL", "Laparoscopic Cholecystectomy", "General Surgery", "0FT44ZZ", "MAJOR", 90, "GA", "PACKAGE", "25000.00", "28000.00", "35000.00", "42000.00", false, 0, "8 hrs NPO, LFT & USG abdomen"),
            new ProcSeed("OT-APP-LAP", "Laparoscopic Appendicectomy", "General Surgery", "0DTJ4ZZ", "MAJOR", 75, "GA", "PACKAGE", "22000.00", "24000.00", "30000.00", "36000.00", false, 0, "6 hrs NPO, CBC & coagulation"),
            new ProcSeed("OT-HERNIA-MESH", "Inguinal Hernioplasty (Mesh Repair)", "General Surgery", "0YQ60ZZ", "INTERMEDIATE", 75, "SPINAL", "PACKAGE", "18000.00", "20000.00", "26000.00", "32000.00", false, 0, "6 hrs NPO, local site prep"),
            new ProcSeed("OT-LSCS", "Lower Segment Caesarean Section (LSCS)", "Gynaecology & Obstetrics", "10D00Z1", "MAJOR", 60, "SPINAL", "PACKAGE", "0.00", "25000.00", "32000.00", "40000.00", true, 1, "6 hrs NPO, CBC, Blood group & crossmatch 1 PRBC"),
            new ProcSeed("OT-TAH", "Total Abdominal Hysterectomy", "Gynaecology & Obstetrics", "0UT90ZZ", "MAJOR", 120, "CSE", "PACKAGE", "0.00", "32000.00", "40000.00", "48000.00", true, 2, "8 hrs NPO, bowel prep, reserve 2 PRBC"),
            new ProcSeed("OT-TKR", "Total Knee Replacement (TKR - Unilateral)", "Orthopedics", "0SRC0J9", "SUPER_SPECIALTY", 150, "CSE", "PACKAGE", "0.00", "85000.00", "105000.00", "125000.00", true, 2, "8 hrs NPO, PAC cardiac clearance, implant size check, 2 PRBC"),
            new ProcSeed("OT-ORIF-FEMUR", "ORIF / Intramedullary Nailing Femur", "Orthopedics", "0QS604Z", "MAJOR", 120, "SPINAL", "ITEMIZED", "0.00", "35000.00", "44000.00", "55000.00", true, 2, "6 hrs NPO, C-arm & ortho traction table, 2 PRBC"),
            new ProcSeed("OT-TONSIL", "Tonsillectomy & Adenoidectomy", "ENT", "0CTP0ZZ", "INTERMEDIATE", 60, "GA", "PACKAGE", "16000.00", "18000.00", "22000.00", "26000.00", false, 0, "6 hrs NPO, bleeding/clotting profile"),
            new ProcSeed("OT-URSL", "Ureteroscopic Lithotripsy (URSL)", "Urology", "0TC68ZZ", "INTERMEDIATE", 60, "SPINAL", "PACKAGE", "20000.00", "22000.00", "28000.00", "34000.00", false, 0, "6 hrs NPO, urine culture sterile, KUB imaging"),
            new ProcSeed("OT-PHACO-IOL", "Cataract Phacoemulsification with IOL", "Ophthalmology", "08DJ3ZZ", "MINOR", 45, "LOCAL", "PACKAGE", "15000.00", "16000.00", "20000.00", "24000.00", false, 0, "A-scan biometry, pupil dilation drops"),
            new ProcSeed("OT-MINOR-INC", "Incision & Drainage / Wound Debridement", "General Surgery", "0H9WXZZ", "MINOR", 30, "LOCAL", "ITEMIZED", "2500.00", "3000.00", "4000.00", "5000.00", false, 0, "Allergy check & tetanus prophylaxis")
        );
        for (ProcSeed s : seeds) {
            if (procedureRepository.existsByProcedureCodeIgnoreCase(s.code())) continue;
            OtProcedureMaster p = new OtProcedureMaster();
            p.setProcedureCode(s.code());
            p.setName(s.name());
            p.setSpecialty(s.spec());
            p.setIcdPcsCode(s.icd());
            p.setComplexity(s.comp());
            p.setDefaultDurationMinutes(s.dur());
            p.setDefaultAnesthesiaType(s.anesth());
            p.setBillingMode(s.mode());
            p.setOpRate(new BigDecimal(s.op()));
            p.setIpGeneralRate(new BigDecimal(s.ipGen()));
            p.setIpSpecialRate(new BigDecimal(s.ipSpl()));
            p.setIpIcuRate(new BigDecimal(s.ipIcu()));
            p.setRequiresBlood(s.blood());
            p.setDefaultBloodUnits(s.units());
            p.setPrepInstructions(s.prep());
            p.setActive(true);
            procedureRepository.save(p);
        }
    }

    private void seedEquipment() {
        record EqSeed(String code, String name, String cat, int qty, String batch, String notes) {}
        List<EqSeed> seeds = List.of(
            new EqSeed("EQ-CARM-01", "Digital C-Arm Image Intensifier", "EQUIPMENT", 2, null, "Orthopedic & Spine fluoroscopy"),
            new EqSeed("EQ-LAP-01", "HD Laparoscopy Tower & Insufflator", "EQUIPMENT", 2, null, "General Surgery & Gynaecology MIS"),
            new EqSeed("EQ-MICRO-01", "Zeiss Operating Microscope", "EQUIPMENT", 1, null, "Ophthalmology & ENT microsurgery"),
            new EqSeed("EQ-ANESTH-01", "Drager Anesthesia Workstation + Multipara", "EQUIPMENT", 5, null, "Central piped O2/N2O/Air/Vac"),
            new EqSeed("CSSD-LAP-SET", "Laparoscopic Basic Instrument Tray", "CSSD_TRAY", 4, "AUTO-2026-01", "Autoclaved 134C indicator verified"),
            new EqSeed("CSSD-GEN-SET", "Major General Surgery Instrument Tray", "CSSD_TRAY", 6, "AUTO-2026-02", "Autoclaved 134C indicator verified"),
            new EqSeed("CSSD-ORTHO-SET", "Orthopedic Power Drill & Bone Set", "CSSD_TRAY", 3, "AUTO-2026-03", "Autoclaved 134C indicator verified"),
            new EqSeed("CSSD-LSCS-SET", "Obstetric / LSCS Instrument Tray", "CSSD_TRAY", 4, "AUTO-2026-04", "Autoclaved 134C indicator verified")
        );
        LocalDate today = LocalDate.now();
        for (EqSeed s : seeds) {
            if (equipmentRepository.existsByEquipmentCodeIgnoreCase(s.code())) continue;
            OtEquipmentMaster e = new OtEquipmentMaster();
            e.setEquipmentCode(s.code());
            e.setName(s.name());
            e.setCategory(s.cat());
            e.setTotalQuantity(s.qty());
            e.setSterilizationBatch(s.batch());
            if ("CSSD_TRAY".equals(s.cat())) {
                e.setSterilizationDate(today);
                e.setSterilizationExpiry(today.plusDays(30));
            }
            e.setStatus("AVAILABLE");
            e.setNotes(s.notes());
            e.setActive(true);
            equipmentRepository.save(e);
        }
    }
}
