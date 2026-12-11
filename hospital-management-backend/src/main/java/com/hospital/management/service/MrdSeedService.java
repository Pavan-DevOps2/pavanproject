package com.hospital.management.service;

import com.hospital.management.entity.MrdDeficiencyTemplate;
import com.hospital.management.entity.MrdIcdCode;
import com.hospital.management.entity.MrdRackLocation;
import com.hospital.management.repository.MrdDeficiencyTemplateRepository;
import com.hospital.management.repository.MrdIcdCodeRepository;
import com.hospital.management.repository.MrdRackLocationRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class MrdSeedService {

    private final MrdRackLocationRepository rackRepository;
    private final MrdDeficiencyTemplateRepository templateRepository;
    private final MrdIcdCodeRepository icdCodeRepository;

    public MrdSeedService(
        MrdRackLocationRepository rackRepository,
        MrdDeficiencyTemplateRepository templateRepository,
        MrdIcdCodeRepository icdCodeRepository
    ) {
        this.rackRepository = rackRepository;
        this.templateRepository = templateRepository;
        this.icdCodeRepository = icdCodeRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(50)
    @Transactional
    public void seedMrdDefaults() {
        seedRacks();
        seedDeficiencyTemplates();
        seedIcdCodes();
    }

    private void seedRacks() {
        record RackSeed(String code, String room, String label, String shelves, int capacity, String notes) {}
        List<RackSeed> seeds = List.of(
            new RackSeed("RACK-A1", "Active MRD Vault", "Rack A-01 (General IP)", "S1 - S5", 300, "Active inpatient case sheets (Current Year)"),
            new RackSeed("RACK-A2", "Active MRD Vault", "Rack A-02 (General IP)", "S1 - S5", 300, "Active inpatient case sheets (Current Year)"),
            new RackSeed("RACK-B1", "Active MRD Vault", "Rack B-01 (OBG & Peds)", "S1 - S4", 250, "Obstetrics, Birth & Pediatric records"),
            new RackSeed("RACK-MLC", "Strong Room (Locked)", "Rack MLC-01 (Medico-Legal)", "S1 - S4", 200, "Locked custody for MLC & Court-hold records"),
            new RackSeed("RACK-ARC1", "Basement Archive", "Archive Bay C-01", "S1 - S6", 500, "Long-term archived & Death/MCCD files")
        );
        for (RackSeed s : seeds) {
            if (rackRepository.existsByRackCodeIgnoreCase(s.code())) continue;
            MrdRackLocation r = new MrdRackLocation();
            r.setRackCode(s.code());
            r.setRoomName(s.room());
            r.setRackLabel(s.label());
            r.setShelfRange(s.shelves());
            r.setCapacity(s.capacity());
            r.setNotes(s.notes());
            r.setActive(true);
            rackRepository.save(r);
        }
    }

    private void seedDeficiencyTemplates() {
        record TplSeed(String code, String name, String category, boolean mandatory, int dueDays, int order) {}
        List<TplSeed> seeds = List.of(
            new TplSeed("DEF-ADM", "Admission Sheet & Demographics Signed", "CLINICAL", true, 2, 10),
            new TplSeed("DEF-CONSENT-GEN", "General & Informed Consent Form Signed", "CONSENT", true, 2, 20),
            new TplSeed("DEF-HP", "Initial History & Physical Examination Note", "CLINICAL", true, 3, 30),
            new TplSeed("DEF-PROGRESS", "Daily Doctor Progress & Round Notes Complete", "CLINICAL", true, 3, 40),
            new TplSeed("DEF-CONSENT-PROC", "Procedure / Surgery / Anesthesia Consent", "CONSENT", false, 2, 50),
            new TplSeed("DEF-OPNOTE", "Operative / Procedure Note Signed", "CLINICAL", false, 3, 60),
            new TplSeed("DEF-NURSING-MAR", "Nursing Vitals, Care Plan & MAR Chart", "NURSING", true, 2, 70),
            new TplSeed("DEF-DIAG", "Verified Lab & Radiology Reports Attached", "DIAGNOSTIC", true, 3, 80),
            new TplSeed("DEF-DSUM", "Final Discharge Summary Signed by Consultant", "DISCHARGE", true, 2, 90),
            new TplSeed("DEF-BILL-CLR", "Final Billing & Clearance Slip Attached", "BILLING", true, 2, 100)
        );
        for (TplSeed s : seeds) {
            if (templateRepository.existsByItemCodeIgnoreCase(s.code())) continue;
            MrdDeficiencyTemplate t = new MrdDeficiencyTemplate();
            t.setItemCode(s.code());
            t.setItemName(s.name());
            t.setCategory(s.category());
            t.setMandatory(s.mandatory());
            t.setDefaultDueDays(s.dueDays());
            t.setDisplayOrder(s.order());
            t.setActive(true);
            templateRepository.save(t);
        }
    }

    private void seedIcdCodes() {
        record IcdSeed(String code, String title, String chapter, String category) {}
        List<IcdSeed> seeds = List.of(
            new IcdSeed("A09", "Infectious gastroenteritis and colitis, unspecified", "I - Infectious Diseases", "DIAGNOSIS"),
            new IcdSeed("A90", "Dengue fever [classical dengue]", "I - Infectious Diseases", "DIAGNOSIS"),
            new IcdSeed("A91", "Dengue haemorrhagic fever", "I - Infectious Diseases", "DIAGNOSIS"),
            new IcdSeed("A01.0", "Typhoid fever", "I - Infectious Diseases", "DIAGNOSIS"),
            new IcdSeed("B54", "Unspecified malaria", "I - Infectious Diseases", "DIAGNOSIS"),
            new IcdSeed("E11.9", "Type 2 diabetes mellitus without complications", "IV - Endocrine & Metabolic", "DIAGNOSIS"),
            new IcdSeed("E11.65", "Type 2 diabetes mellitus with hyperglycaemia", "IV - Endocrine & Metabolic", "DIAGNOSIS"),
            new IcdSeed("I10", "Essential (primary) hypertension", "IX - Circulatory System", "DIAGNOSIS"),
            new IcdSeed("I21.9", "Acute myocardial infarction, unspecified", "IX - Circulatory System", "DIAGNOSIS"),
            new IcdSeed("I50.9", "Heart failure, unspecified", "IX - Circulatory System", "DIAGNOSIS"),
            new IcdSeed("I63.9", "Cerebral infarction, unspecified", "IX - Circulatory System", "DIAGNOSIS"),
            new IcdSeed("J06.9", "Acute upper respiratory infection, unspecified", "X - Respiratory System", "DIAGNOSIS"),
            new IcdSeed("J18.9", "Pneumonia, unspecified", "X - Respiratory System", "DIAGNOSIS"),
            new IcdSeed("J44.1", "Chronic obstructive pulmonary disease with acute exacerbation", "X - Respiratory System", "DIAGNOSIS"),
            new IcdSeed("J45.9", "Asthma, unspecified", "X - Respiratory System", "DIAGNOSIS"),
            new IcdSeed("K35.8", "Acute appendicitis, other and unspecified", "XI - Digestive System", "DIAGNOSIS"),
            new IcdSeed("K80.2", "Calculus of gallbladder without cholecystitis", "XI - Digestive System", "DIAGNOSIS"),
            new IcdSeed("N17.9", "Acute kidney failure, unspecified", "XIV - Genitourinary System", "DIAGNOSIS"),
            new IcdSeed("N18.9", "Chronic kidney disease, unspecified", "XIV - Genitourinary System", "DIAGNOSIS"),
            new IcdSeed("N20.0", "Calculus of kidney", "XIV - Genitourinary System", "DIAGNOSIS"),
            new IcdSeed("N39.0", "Urinary tract infection, site not specified", "XIV - Genitourinary System", "DIAGNOSIS"),
            new IcdSeed("O80", "Single spontaneous delivery", "XV - Pregnancy & Childbirth", "DIAGNOSIS"),
            new IcdSeed("O82", "Single delivery by caesarean section", "XV - Pregnancy & Childbirth", "DIAGNOSIS"),
            new IcdSeed("P07.3", "Other preterm infants", "XVI - Perinatal Conditions", "DIAGNOSIS"),
            new IcdSeed("R50.9", "Fever, unspecified", "XVIII - Symptoms & Signs", "DIAGNOSIS"),
            new IcdSeed("S06.0", "Concussion / Traumatic head injury", "XIX - Injury & Poisoning", "DIAGNOSIS"),
            new IcdSeed("S72.0", "Fracture of neck of femur", "XIX - Injury & Poisoning", "DIAGNOSIS"),
            new IcdSeed("S82.2", "Fracture of shaft of tibia", "XIX - Injury & Poisoning", "DIAGNOSIS"),
            new IcdSeed("T30.0", "Burn of unspecified body region, unspecified degree", "XIX - Injury & Poisoning", "DIAGNOSIS"),
            new IcdSeed("T50.9", "Poisoning by other and unspecified drugs and biological substances", "XIX - Injury & Poisoning", "DIAGNOSIS"),
            new IcdSeed("V89.2", "Person injured in unspecified motor-vehicle accident, traffic", "XX - External Causes", "EXTERNAL_CAUSE"),
            new IcdSeed("W19", "Unspecified fall", "XX - External Causes", "EXTERNAL_CAUSE"),
            new IcdSeed("X85", "Assault by drugs, medicaments and biological substances", "XX - External Causes", "EXTERNAL_CAUSE"),
            new IcdSeed("Y09", "Assault by unspecified means", "XX - External Causes", "EXTERNAL_CAUSE"),
            new IcdSeed("0FT44ZZ", "Laparoscopic Cholecystectomy", "Surgical Procedures", "PROCEDURE"),
            new IcdSeed("0DTJ4ZZ", "Laparoscopic Appendectomy", "Surgical Procedures", "PROCEDURE"),
            new IcdSeed("10D00Z1", "Cesarean Delivery (LSCS)", "Obstetric Procedures", "PROCEDURE"),
            new IcdSeed("5A1D70Z", "Hemodialysis", "Renal Procedures", "PROCEDURE")
        );
        for (IcdSeed s : seeds) {
            if (icdCodeRepository.existsByIcdCodeIgnoreCase(s.code())) continue;
            MrdIcdCode c = new MrdIcdCode();
            c.setIcdCode(s.code());
            c.setTitle(s.title());
            c.setChapter(s.chapter());
            c.setCategory(s.category());
            c.setActive(true);
            icdCodeRepository.save(c);
        }
    }
}
