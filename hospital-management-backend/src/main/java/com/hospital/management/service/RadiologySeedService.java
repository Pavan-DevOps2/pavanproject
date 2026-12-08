package com.hospital.management.service;

import com.hospital.management.entity.RadiologyModality;
import com.hospital.management.entity.RadiologyReportTemplate;
import com.hospital.management.entity.RadiologyStudy;
import com.hospital.management.repository.RadiologyModalityRepository;
import com.hospital.management.repository.RadiologyReportTemplateRepository;
import com.hospital.management.repository.RadiologyStudyRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class RadiologySeedService {

    private final RadiologyModalityRepository modalityRepository;
    private final RadiologyStudyRepository studyRepository;
    private final RadiologyReportTemplateRepository templateRepository;
    private final RadiologyMasterService masterService;

    public RadiologySeedService(
        RadiologyModalityRepository modalityRepository,
        RadiologyStudyRepository studyRepository,
        RadiologyReportTemplateRepository templateRepository,
        RadiologyMasterService masterService
    ) {
        this.modalityRepository = modalityRepository;
        this.studyRepository = studyRepository;
        this.templateRepository = templateRepository;
        this.masterService = masterService;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(45)
    @Transactional
    public void seedRadiologyDefaults() {
        Map<String, RadiologyModality> mods = seedModalities();
        Map<String, RadiologyStudy> studies = seedStudies(mods);
        seedTemplates(studies);
        masterService.syncStudiesToServices();
    }

    private Map<String, RadiologyModality> seedModalities() {
        record ModSeed(String code, String name, String type, String room, int tat) {}
        List<ModSeed> seeds = List.of(
            new ModSeed("MOD-XRAY", "Digital X-Ray", "XRAY", "GF Room 101", 2),
            new ModSeed("MOD-USG", "Ultrasound / Doppler", "USG", "GF Room 102", 3),
            new ModSeed("MOD-CT", "64-Slice CT Scan", "CT", "Basement CT Suite", 4),
            new ModSeed("MOD-MRI", "1.5T MRI Scan", "MRI", "Basement MRI Suite", 6),
            new ModSeed("MOD-ECG", "12-Lead ECG", "ECG", "OP Diagnostics Room 2", 1),
            new ModSeed("MOD-ECHO", "2D Echocardiography", "ECHO", "Cardio Diagnostics", 3)
        );
        Map<String, RadiologyModality> map = new HashMap<>();
        for (ModSeed s : seeds) {
            RadiologyModality m = modalityRepository.findByModalityCodeIgnoreCase(s.code())
                .orElseGet(() -> {
                    RadiologyModality nm = new RadiologyModality();
                    nm.setModalityCode(s.code());
                    nm.setModalityName(s.name());
                    nm.setModalityType(s.type());
                    nm.setRoomLocation(s.room());
                    nm.setDefaultTatHours(s.tat());
                    nm.setActive(true);
                    return modalityRepository.save(nm);
                });
            map.put(s.type(), m);
        }
        return map;
    }

    private Map<String, RadiologyStudy> seedStudies(Map<String, RadiologyModality> mods) {
        record StudySeed(
            String code, String name, String modType, String bodyPart,
            boolean contrast, boolean consent, String prep, int tat,
            String op, String ipGen, String ipSpl, String ipIcu
        ) {}
        List<StudySeed> seeds = List.of(
            new StudySeed("RAD-XRAY", "Digital X-Ray Chest", "XRAY", "Chest", false, false, "Remove metallic ornaments", 2, "450.00", "450.00", "550.00", "650.00"),
            new StudySeed("RAD-XRAY-KUB", "X-Ray KUB / Abdomen Erect", "XRAY", "Abdomen", false, false, "Remove metal belt/buttons", 2, "500.00", "500.00", "600.00", "700.00"),
            new StudySeed("RAD-USG-ABD", "USG Whole Abdomen & Pelvis", "USG", "Abdomen", false, false, "6 hrs fasting, full urinary bladder", 3, "1200.00", "1200.00", "1450.00", "1700.00"),
            new StudySeed("RAD-CT-BRAIN", "CT Brain Plain", "CT", "Brain", false, false, "Remove hairpins/earrings", 4, "2500.00", "2500.00", "3000.00", "3500.00"),
            new StudySeed("RAD-CT-CECT-ABD", "CECT Whole Abdomen (Contrast)", "CT", "Abdomen", true, true, "4 hrs fasting, latest serum creatinine required", 4, "5500.00", "5500.00", "6200.00", "6800.00"),
            new StudySeed("RAD-MRI-BRAIN", "MRI Brain Plain", "MRI", "Brain", false, true, "MRI metal/implant safety screening mandatory", 6, "6000.00", "6000.00", "6800.00", "7500.00"),
            new StudySeed("PROC-ECG", "12-Lead ECG", "ECG", "Cardiac", false, false, "Rest 5 min before recording", 1, "250.00", "250.00", "350.00", "450.00"),
            new StudySeed("RAD-ECHO-2D", "2D Echocardiography & Color Doppler", "ECHO", "Cardiac", false, false, "Bring prior ECG if available", 3, "1800.00", "1800.00", "2100.00", "2500.00")
        );
        Map<String, RadiologyStudy> map = new HashMap<>();
        for (StudySeed s : seeds) {
            RadiologyStudy st = studyRepository.findByStudyCodeIgnoreCase(s.code())
                .orElseGet(() -> {
                    RadiologyStudy ns = new RadiologyStudy();
                    ns.setStudyCode(s.code());
                    ns.setStudyName(s.name());
                    ns.setModality(mods.get(s.modType()));
                    ns.setBodyPart(s.bodyPart());
                    ns.setContrastApplicable(s.contrast());
                    ns.setConsentRequired(s.consent());
                    ns.setPrepInstructions(s.prep());
                    ns.setTatHours(s.tat());
                    ns.setOpRate(new BigDecimal(s.op()));
                    ns.setIpGeneralRate(new BigDecimal(s.ipGen()));
                    ns.setIpSpecialRate(new BigDecimal(s.ipSpl()));
                    ns.setIpIcuRate(new BigDecimal(s.ipIcu()));
                    ns.setActive(true);
                    return studyRepository.save(ns);
                });
            map.put(s.code(), st);
        }
        return map;
    }

    private void seedTemplates(Map<String, RadiologyStudy> studies) {
        record TplSeed(String code, String name, String modType, String studyCode, String tech, String findings, String impression) {}
        List<TplSeed> seeds = List.of(
            new TplSeed(
                "TPL-CXR-NORM",
                "Normal Chest X-Ray PA",
                "XRAY",
                "RAD-XRAY",
                "PA erect view of chest acquired with standard kVp/mAs.",
                "Both lung fields are clear. No focal consolidation, effusion, or pneumothorax. Cardiac silhouette and mediastinal contours are within normal limits. Costophrenic angles are sharp. Visualized bony thorax is intact.",
                "Normal chest radiograph."
            ),
            new TplSeed(
                "TPL-USG-ABD-NORM",
                "Normal USG Whole Abdomen",
                "USG",
                "RAD-USG-ABD",
                "Real-time B-mode grayscale ultrasonography of abdomen and pelvis.",
                "Liver is normal in size and echotexture with no focal lesion. Gallbladder is well distended with normal wall thickness and no calculi. CBD and portal vein are normal. Pancreas, spleen, and both kidneys appear normal with preserved corticomedullary differentiation. Urinary bladder is normal.",
                "No significant ultrasonographic abnormality detected in abdomen and pelvis."
            ),
            new TplSeed(
                "TPL-CT-BRAIN-NORM",
                "Normal CT Brain Plain",
                "CT",
                "RAD-CT-BRAIN",
                "Non-contrast axial helical CT of brain from skull base to vertex.",
                "Cerebral parenchyma shows normal gray-white matter differentiation. No acute intracranial hemorrhage, infarct, or space-occupying lesion. Ventricular system and basal cisterns are normal. No midline shift. Visualized paranasal sinuses and calvarium are normal.",
                "Normal non-contrast CT study of brain."
            ),
            new TplSeed(
                "TPL-MRI-BRAIN-NORM",
                "Normal MRI Brain Plain",
                "MRI",
                "RAD-MRI-BRAIN",
                "Multiplanar T1W, T2W, FLAIR, DWI/ADC sequences of brain at 1.5T.",
                "Normal parenchymal signal intensity. No restricted diffusion on DWI to suggest acute ischemia. Ventricles, sulci, brainstem, and cerebellum are normal. No extra-axial collection or mass effect.",
                "Normal MRI study of brain."
            ),
            new TplSeed(
                "TPL-ECG-NORM",
                "Normal Sinus Rhythm ECG",
                "ECG",
                "PROC-ECG",
                "Standard 12-lead surface ECG recorded at 25 mm/s and 10 mm/mV.",
                "Normal sinus rhythm at 72 bpm. Normal axis. PR, QRS, and QTc intervals are within normal limits. No acute ST-T changes.",
                "Normal 12-lead electrocardiogram."
            )
        );
        for (TplSeed t : seeds) {
            if (templateRepository.existsByTemplateCodeIgnoreCase(t.code())) continue;
            RadiologyReportTemplate tpl = new RadiologyReportTemplate();
            tpl.setTemplateCode(t.code());
            tpl.setTemplateName(t.name());
            tpl.setModalityType(t.modType());
            tpl.setStudy(studies.get(t.studyCode()));
            tpl.setDefaultTechnique(t.tech());
            tpl.setDefaultFindings(t.findings());
            tpl.setDefaultImpression(t.impression());
            tpl.setActive(true);
            templateRepository.save(tpl);
        }
    }
}
