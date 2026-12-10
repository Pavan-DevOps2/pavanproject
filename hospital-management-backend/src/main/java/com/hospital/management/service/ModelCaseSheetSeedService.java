package com.hospital.management.service;

import com.hospital.management.dto.ModelCaseDtos;
import com.hospital.management.dto.ModelCaseDtos.LabResultParamDto;
import com.hospital.management.entity.ClinicalModelCaseSheet;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.LabTestParameter;
import com.hospital.management.entity.ModelCaseDayNote;
import com.hospital.management.entity.ModelCaseInvestigation;
import com.hospital.management.entity.ModelCaseTreatment;
import com.hospital.management.entity.RadiologyStudy;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.ClinicalModelCaseSheetRepository;
import com.hospital.management.repository.LabTestParameterRepository;
import com.hospital.management.repository.LabTestRepository;
import com.hospital.management.repository.RadiologyStudyRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Seeds 25 diagnosis-wise Model Case Sheets (5 each for General Medicine,
 * General Surgery, ENT, Obst & Gynaec, and Pediatrics) for SYSTEM IP testing.
 * Each day includes Morning, Afternoon (EVENING), and Night doctor and nursing notes.
 */
@Service
public class ModelCaseSheetSeedService {

    private final ClinicalModelCaseSheetRepository caseSheetRepository;
    private final LabTestRepository labTestRepository;
    private final LabTestParameterRepository labTestParameterRepository;
    private final RadiologyStudyRepository radiologyStudyRepository;
    private final ServiceMasterRepository serviceMasterRepository;

    public ModelCaseSheetSeedService(
        ClinicalModelCaseSheetRepository caseSheetRepository,
        LabTestRepository labTestRepository,
        LabTestParameterRepository labTestParameterRepository,
        RadiologyStudyRepository radiologyStudyRepository,
        ServiceMasterRepository serviceMasterRepository
    ) {
        this.caseSheetRepository = caseSheetRepository;
        this.labTestRepository = labTestRepository;
        this.labTestParameterRepository = labTestParameterRepository;
        this.radiologyStudyRepository = radiologyStudyRepository;
        this.serviceMasterRepository = serviceMasterRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(50)
    @Transactional
    public void seedModelCaseSheetsIfMissing() {
        List<ClinicalModelCaseSheet> candidates = new ArrayList<>();
        candidates.addAll(buildGeneralMedicineSheets());
        candidates.addAll(buildGeneralSurgerySheets());
        candidates.addAll(buildEntSheets());
        candidates.addAll(buildGynaecologySheets());
        candidates.addAll(buildPaediatricsSheets());

        for (ClinicalModelCaseSheet sheet : candidates) {
            if (!caseSheetRepository.existsByCaseSheetCodeIgnoreCase(sheet.getCaseSheetCode())) {
                caseSheetRepository.save(sheet);
            }
        }
    }

    // =========================================================================
    // 1. GENERAL MEDICINE (5 Case Sheets)
    // =========================================================================

    private List<ClinicalModelCaseSheet> buildGeneralMedicineSheets() {
        List<ClinicalModelCaseSheet> list = new ArrayList<>();

        // 1.1 Dengue Fever with Thrombocytopenia (4-5 days)
        ClinicalModelCaseSheet gm1 = baseSheet(
            "CS-GMED-001", "Dengue Fever with Thrombocytopenia", "A90", "General Medicine", "NORMAL",
            true, 15, 70, true, 15, 70, 4, 5, "SOFT",
            "Hyperthermia and Fluid Volume Deficit related to acute viral dengue infection",
            "Maintain afebrile state, adequate hydration, and platelet recovery > 1,00,000/uL without bleeding",
            "Monitor temperature and BP q4h, strict intake-output charting, watch for petechiae/mucosal bleed, encourage oral fluids.",
            "98.2", "101.6", 76, 106, 102, 126, 66, 82, 96, 99, 16, 22,
            "Dengue Fever with Thrombocytopenia (Recovered)",
            "Admitted with high-grade fever, myalgia, and thrombocytopenia. Managed with IV crystalloids, antipyretics, and serial CBC monitoring. Platelets showed steady upward trend by Day 4 and patient remained afebrile for 24 hours prior to discharge.",
            "Serial hematocrit & platelet monitoring, IV fluid resuscitation.",
            "IMPROVED",
            "Tab. Paracetamol 650mg SOS (if temp > 100 F), Oral Rehydration Solution 2L/day, Tab. Pantoprazole 40mg OD x 5 days",
            "Soft nutritious diet, plenty of oral fluids (2.5-3 L/day), avoid NSAIDs/aspirin, adequate rest for 1 week.",
            "Repeat CBC after 3 days and review in General Medicine OPD; report immediately if bleeding, severe abdominal pain, or persistent vomiting.",
            5
        );
        addThreeShiftDays(gm1, 5, new String[][]{
            {"Day 1: High-grade fever since 3 days, retro-orbital pain, generalized body ache, mild nausea.",
             "Febrile (101.2 F), mild facial flushing, tourniquet test mildly positive, soft non-tender abdomen.",
             "Probable Dengue fever without warning signs; baseline thrombocytopenia suspected.",
             "Admit for hydration, send CBC, Dengue Profile, LFT, USG Abdomen; avoid NSAIDs.",
             "Tab Dolo 650 TDS, IV NS 500ml BD, Tab Pan 40 OD, Inj Emeset 4mg BD"},
            {"Day 2: Fever spikes persisting, mild anorexia, passing adequate urine.",
             "Temp 100.4 F, pulse 94/min, BP 110/74 mmHg, no petechiae or gum bleed.",
             "Dengue fever Day 2; platelet count 68,000/uL, hemodynamically stable.",
             "Continue IV fluids & antipyretics; strict I/O monitoring and bleeding watch.",
             "Continue IV NS, Dolo 650 TDS, oral fluids > 2L/day"},
            {"Day 3: Fever intensity reducing, appetite slightly better, no bleeding manifestations.",
             "Temp 99.0 F, pulse 84/min, BP 114/76 mmHg, abdomen soft, no ascites.",
             "Defervescence phase; monitor closely for plasma leakage.",
             "Repeat CBC today, encourage oral fluids, taper IV fluids if tolerating orally.",
             "Tab Dolo 650 BD, oral ORS, Tab Pan 40 OD"},
            {"Day 4: Afebrile since morning, feels stronger, tolerating soft diet well.",
             "Afebrile (98.4 F), vitals stable, platelet count improved to 1,15,000/uL.",
             "Dengue recovery phase with rising platelet trend.",
             "Stop IV fluids, continue oral hydration, plan discharge tomorrow if afebrile.",
             "Tab Dolo 650 SOS, Tab Pan 40 OD"},
            {"Day 5: Completely afebrile for >24 hours, good appetite, normal urine output.",
             "Vitals normal, no rash/bleeding, systemic examination unremarkable.",
             "Recovered Dengue Fever with Thrombocytopenia.",
             "Discharge with oral hydration advice and 5-day OPD follow-up.",
             "Discharge medications as advised."}
        }, "ASSESSMENT", "Dengue Fever Supportive Care & Bleeding Watch");
        addLabInv(gm1, "HEM001", 1, "STAT", "Baseline CBC & platelet count for dengue",
            "Thrombocytopenia (68,000/uL) with mild leukopenia consistent with acute dengue.",
            Arrays.asList(paramOverride("HEM001", "CBC-PLT", "68000", "LOW", "Thrombocytopenia"),
                    paramOverride("HEM001", "CBC-WBC", "3400", "LOW", "Viral leukopenia")));
        addLabInv(gm1, "SER001", 1, "STAT", "Confirm Dengue NS1/IgM serology", "NS1 Antigen Reactive - Acute Dengue Infection.", List.of());
        addLabInv(gm1, "BIO001", 1, "ROUTINE", "Assess hepatic transaminases", "Mild viral transaminitis.",
            Arrays.asList(paramOverride("BIO001", "LFT-SGOT", "78", "HIGH", "Mild elevation"),
                    paramOverride("BIO001", "LFT-SGPT", "64", "HIGH", "Mild elevation")));
        addRadInv(gm1, "RAD-USG-ABD", 2, "ROUTINE", "Screen for gall bladder wall edema / free fluid");
        addLabInv(gm1, "HEM001", 4, "ROUTINE", "Track platelet recovery prior to discharge",
            "Platelet count recovering well (1,15,000/uL).",
            Arrays.asList(paramOverride("HEM001", "CBC-PLT", "115000", "LOW", "Improving trend")));
        addMed(gm1, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "TDS", "08:00,14:00,20:00", 1, 5, "Give for fever > 99.5 F; avoid NSAIDs");
        addMed(gm1, "Normal Saline 0.9% 500ml", "500ml", "IV", "BD", "08:00,20:00", 1, 3, "Infuse over 4 hours; maintain hydration");
        addMed(gm1, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 5, "Before breakfast");
        addMed(gm1, "Emeset 4mg Inj", "4mg", "IV", "BD", "08:00,20:00", 1, 2, "Slow IV for nausea/vomiting");
        addServiceProc(gm1, "MISC-IV", "IV Cannulation & Fluids", 1, true, 1, "Maintain patent IV cannula and strict I/O chart");
        list.add(gm1);

        // 1.2 Community-Acquired Pneumonia (4-6 days)
        ClinicalModelCaseSheet gm2 = baseSheet(
            "CS-GMED-002", "Community-Acquired Pneumonia", "J18.9", "General Medicine", "NORMAL",
            true, 18, 80, true, 18, 80, 4, 6, "HIGH_PROTEIN",
            "Ineffective Airway Clearance and Impaired Gas Exchange related to lower respiratory consolidation",
            "Restore SpO2 >= 96% on room air, clear lung fields, and afebrile recovery within 5 days",
            "Monitor SpO2 q4h, administer nebulization and chest physiotherapy, prop up head-end 30 deg, collect sputum sample.",
            "98.0", "101.8", 78, 108, 106, 134, 68, 86, 92, 98, 18, 26,
            "Right Lower Zone Community-Acquired Pneumonia (Resolved)",
            "Admitted with productive cough, fever, and pleuritic chest pain. Chest X-Ray showed right lower zone consolidation. Treated with IV Ceftriaxone, oral Azithromycin, bronchodilator nebulization, and chest physiotherapy with complete clinical recovery.",
            "Nebulization therapy, chest physiotherapy, oxygen support as needed.",
            "IMPROVED",
            "Tab. Augmentin 625 Duo BD x 5 days, Syp. Ascoril LS 10ml TDS x 5 days, Tab. Pan 40 OD x 5 days",
            "High-protein soft diet, warm fluids, deep breathing exercises (incentive spirometry), avoid cold beverages & smoke.",
            "Repeat Chest X-Ray in 2 weeks and follow up in General Medicine OPD.",
            7
        );
        addThreeShiftDays(gm2, 6, new String[][]{
            {"Day 1: Productive cough with yellowish sputum for 4 days, fever with chills, mild breathlessness on exertion.",
             "Temp 101.4 F, RR 24/min, SpO2 93% RA, crepitations over right infrascapular region.",
             "Community-Acquired Pneumonia (Right Lower Zone).",
             "Start IV Monocef + Azithral, nebulization TDS, O2 if SpO2 < 94%, send CBC, CXR, Sputum C/S, KFT.",
             "Inj Monocef 1g IV BD, Tab Azithral 500 OD, Syp Ascoril LS 10ml TDS, Nebulization"},
            {"Day 2: Cough persists, sputum expectoration easier after nebulization, fever slightly less.",
             "Temp 100.1 F, SpO2 95% RA, RR 20/min, scattered crepts right base.",
             "CAP responding to dual antibiotic regimen.",
             "Continue IV antibiotics, chest physiotherapy, monitor SpO2 & fever chart.",
             "Continue Inj Monocef, Azithral, Ascoril LS, Nebulization"},
            {"Day 3: Fever subsided overnight, cough frequency decreased, sleeping comfortably.",
             "Temp 98.6 F, SpO2 97% RA, RR 18/min, air entry improved bilaterally.",
             "Clinical improvement; afebrile for 24 hours.",
             "Continue regimen, review sputum culture report, encourage ambulation.",
             "Continue antibiotics & mucolytic syrup"},
            {"Day 4: Minimal dry cough, no chest pain or dyspnea, good appetite.",
             "Afebrile, SpO2 98% RA, occasional basal crackles clearing on cough.",
             "Resolving pneumonia; ready for step-down planning.",
             "Repeat CXR PA view, continue oral meds and breathing exercises.",
             "Inj Monocef 1g BD, Tab Azithral 500 OD, Ascoril LS TDS"},
            {"Day 5: Feels well, no fever or dyspnea, normal activity in ward.",
             "Vitals normal, lungs clear on auscultation, SpO2 99% RA.",
             "Resolved CAP; complete Day 5 antibiotic course.",
             "Switch to oral step-down antibiotics at discharge.",
             "Complete final IV dose; prepare discharge summary"},
            {"Day 6: Asymptomatic, afebrile, tolerating normal diet.",
             "Vitals stable, chest clear bilaterally.",
             "Fit for discharge.",
             "Discharge with oral antibiotics and spirometry advice.",
             "Discharge medications as advised."}
        }, "CARE", "Respiratory Monitoring & Nebulization Care");
        addLabInv(gm2, "HEM001", 1, "STAT", "Check leukocytosis in acute pneumonia",
            "Neutrophilic leukocytosis (WBC 15,400/uL).",
            Arrays.asList(paramOverride("HEM001", "CBC-WBC", "15400", "HIGH", "Bacterial leukocytosis")));
        addRadInv(gm2, "RAD-XRAY", 1, "STAT", "Confirm pulmonary consolidation");
        addCultureInv(gm2, "MIC002", 1, "ROUTINE", "Identify causative respiratory pathogen",
            "Streptococcus pneumoniae", "> 100,000 CFU/mL",
            "Sensitive to Ceftriaxone and Azithromycin.");
        addLabInv(gm2, "BIO002", 1, "ROUTINE", "Baseline renal function prior to IV therapy", "Normal renal parameters.", List.of());
        addRadInv(gm2, "RAD-XRAY", 4, "ROUTINE", "Assess radiological resolution");
        addMed(gm2, "Monocef 1g Injection", "1g", "IV", "BD", "08:00,20:00", 1, 5, "IV slow push over 5 min after test dose");
        addMed(gm2, "Azithral 500", "500mg", "ORAL", "OD", "09:00", 1, 5, "1 hour after breakfast");
        addMed(gm2, "Ascoril LS Syrup 100ml", "10ml", "ORAL", "TDS", "08:00,14:00,20:00", 1, 6, "Expectorant syrup");
        addMed(gm2, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "BD", "08:00,20:00", 1, 3, "For fever/pleuritic pain");
        addServiceProc(gm2, "PROC-NEB", "Nebulization Session", 1, true, 2, "Duolin + Budecort nebulization BD/TDS");
        list.add(gm2);

        // 1.3 Enteric (Typhoid) Fever (4-5 days)
        ClinicalModelCaseSheet gm3 = baseSheet(
            "CS-GMED-003", "Enteric (Typhoid) Fever", "A01.0", "General Medicine", "NORMAL",
            true, 15, 65, true, 15, 65, 4, 5, "SOFT",
            "Hyperthermia and Imbalanced Nutrition related to prolonged enteric fever and anorexia",
            "Achieve sustained defervescence, improved appetite, and negative complication screen",
            "Monitor temperature curve q6h, tepid sponging for spikes > 101 F, maintain soft bland diet and hydration.",
            "98.4", "102.2", 74, 102, 104, 126, 66, 82, 97, 99, 16, 20,
            "Enteric Fever (Salmonella typhi) - Recovered",
            "Admitted with step-ladder fever, coated tongue, and mild abdominal discomfort. Widal test was strongly positive. Treated with IV Ceftriaxone and supportive hydration; became afebrile by Day 4 and discharged on oral step-down therapy.",
            "IV antibiotic therapy and supportive fluid management.",
            "IMPROVED",
            "Tab. Cefixime 200mg BD x 5 days, Tab. Pan 40 OD x 5 days, Tab. Dolo 650 SOS",
            "Soft bland low-fiber diet, boiled drinking water, avoid spicy/outside food for 3 weeks.",
            "Review in General Medicine OPD after 7 days.",
            7
        );
        addThreeShiftDays(gm3, 5, new String[][]{
            {"Day 1: Step-ladder fever for 6 days, headache, loss of appetite, mild abdominal discomfort.",
             "Temp 102.0 F, coated tongue, relative bradycardia (pulse 84/min), mild hepatomegaly.",
             "Clinically suspected Enteric Fever.",
             "Send CBC, Widal, LFT, Urine Routine, USG Abdomen; start IV Monocef 1g BD.",
             "Inj Monocef 1g IV BD, Tab Dolo 650 TDS, IV NS 500ml OD, Tab Pan 40 OD"},
            {"Day 2: Evening fever spikes continue, abdominal discomfort mild, no vomiting.",
             "Temp 100.8 F, BP 112/74 mmHg, abdomen soft, bowel sounds present.",
             "Enteric fever confirmed by Widal; continue IV Ceftriaxone.",
             "Continue antibiotics, tepid sponging for spikes, encourage oral fluids & soft diet.",
             "Continue Inj Monocef, Dolo 650, Pan 40"},
            {"Day 3: Fever peak lower than yesterday, headache improved.",
             "Temp 99.6 F, pulse 80/min, tolerating soft khichdi and fluids.",
             "Responding to IV Ceftriaxone.",
             "Monitor temp chart, taper antipyretics, maintain hydration.",
             "Inj Monocef 1g IV BD, Tab Dolo 650 BD, Tab Pan 40 OD"},
            {"Day 4: Afebrile since morning, appetite returning, passing normal stools.",
             "Temp 98.4 F, vitals stable, abdominal exam normal.",
             "Defervescence achieved.",
             "Complete Day 4 IV antibiotics, plan discharge on Day 5.",
             "Inj Monocef 1g IV BD, Tab Pan 40 OD"},
            {"Day 5: Afebrile > 24 hours, feels energetic, eating soft diet well.",
             "Vitals normal, systemic exam normal.",
             "Enteric Fever clinically recovered.",
             "Discharge with oral Cefixime step-down & food hygiene counseling.",
             "Discharge medications as advised."}
        }, "CARE", "Fever Charting & Hydration Support");
        addLabInv(gm3, "HEM001", 1, "ROUTINE", "Baseline CBC in prolonged fever", "Mild leukopenia / normal counts.", List.of());
        addLabInv(gm3, "SER002", 1, "STAT", "Widal serology for Salmonella typhi", "Widal TO 1:320, TH 1:320 Positive.", List.of());
        addLabInv(gm3, "BIO001", 1, "ROUTINE", "Rule out typhoid hepatitis", "Mildly elevated transaminases.",
            Arrays.asList(paramOverride("BIO001", "LFT-SGOT", "56", "HIGH", "Mild reactive transaminitis")));
        addLabInv(gm3, "CPH001", 1, "ROUTINE", "Exclude concurrent urinary infection", "Normal urine examination.", List.of());
        addRadInv(gm3, "RAD-USG-ABD", 2, "ROUTINE", "Check hepatosplenomegaly / mesenteric nodes");
        addMed(gm3, "Monocef 1g Injection", "1g", "IV", "BD", "08:00,20:00", 1, 5, "IV Ceftriaxone therapy");
        addMed(gm3, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "TDS", "08:00,14:00,20:00", 1, 4, "For fever > 99.5 F");
        addMed(gm3, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 5, "Before breakfast");
        addMed(gm3, "Normal Saline 0.9% 500ml", "500ml", "IV", "OD", "10:00", 1, 2, "Hydration support");
        addServiceProc(gm3, "MISC-IV", "IV Cannulation & Fluids", 1, false, 1, "Secure IV access for antibiotics");
        list.add(gm3);

        // 1.4 Uncontrolled T2DM with Acute Gastroenteritis (3-4 days)
        ClinicalModelCaseSheet gm4 = baseSheet(
            "CS-GMED-004", "Type 2 Diabetes Mellitus with Acute Gastroenteritis", "E11.69", "General Medicine", "NORMAL",
            true, 25, 80, true, 25, 80, 3, 4, "DIABETIC",
            "Risk for Unstable Blood Glucose and Fluid Deficit related to acute gastroenteritis",
            "Normalize blood glucose (110-160 mg/dL) and resolve diarrhea/dehydration within 3-4 days",
            "Monitor GRBS QID before meals, strict I/O charting, stool frequency log, diabetic diet compliance.",
            "97.8", "99.4", 76, 102, 100, 138, 66, 86, 96, 99, 16, 20,
            "Uncontrolled T2DM with Acute Gastroenteritis (Controlled)",
            "Admitted with loose stools, vomiting, and hyperglycemia (RBS 310 mg/dL). Rehydrated with IV Normal Saline, antiemetics, and sliding-scale Regular Insulin; transitioned to oral hypoglycemic agents once tolerating diabetic diet.",
            "IV fluid resuscitation and glycemic stabilization.",
            "IMPROVED",
            "Tab. Metformin 500mg BD after meals, Tab. Glimepiride 1mg OD before breakfast, Tab. Pan 40 OD x 5 days",
            "Strict diabetic diet, low glycemic index foods, adequate hydration, avoid simple sugars.",
            "Monitor fasting/PP blood sugar after 5 days and review in General Medicine OPD.",
            7
        );
        addThreeShiftDays(gm4, 4, new String[][]{
            {"Day 1: 6-7 episodes of watery loose stools, 3 episodes vomiting, generalized weakness.",
             "Dry oral mucosa, pulse 98/min, BP 104/68 mmHg, GRBS 310 mg/dL, abdomen mild diffuse tenderness.",
             "Acute Gastroenteritis with mild dehydration & uncontrolled T2DM.",
             "IV Normal Saline, Inj Emeset, Regular Insulin sliding scale, check Blood Glucose, KFT, CBC, Stool Routine, ECG.",
             "IV NS 500ml BD, Inj Emeset 4mg IV BD, Inj Regular Insulin SC TDS, Tab Pan 40 OD"},
            {"Day 2: Vomiting stopped, stool frequency reduced to 2 episodes, tolerating oral liquids.",
             "Moist tongue, BP 118/76 mmHg, GRBS 184 mg/dL.",
             "Hydration restored; glycemic control improving.",
             "Repeat Blood Glucose, start Tab Metformin 500mg BD with diabetic soft diet.",
             "Tab Metformin 500mg BD, Regular Insulin SC TDS, Tab Pan 40 OD"},
            {"Day 3: Formed stools, no abdominal cramps, eating diabetic diet comfortably.",
             "Vitals normal, FBS 128 mg/dL, PPBS 162 mg/dL.",
             "Gastroenteritis resolved; blood sugars stabilizing.",
             "Taper insulin doses, continue oral antidiabetic therapy.",
             "Tab Metformin 500mg BD, Tab Pan 40 OD"},
            {"Day 4: Asymptomatic, normal bowel habits, good energy.",
             "Vitals stable, FBS 116 mg/dL, systemic exam normal.",
             "Stable T2DM; fit for discharge.",
             "Discharge with diabetic diet counseling and 7-day OPD review.",
             "Discharge medications as advised."}
        }, "VITALS", "GRBS QID Monitoring & Hydration Chart");
        addLabInv(gm4, "BIO004", 1, "STAT", "Baseline blood glucose for uncontrolled T2DM", "Hyperglycemia at admission.", List.of());
        addLabInv(gm4, "BIO002", 1, "STAT", "Evaluate renal function / dehydration prerenal azotemia", "Mild prerenal urea elevation.", List.of());
        addLabInv(gm4, "HEM001", 1, "ROUTINE", "Baseline CBC", "Normal counts.", List.of());
        addLabInv(gm4, "CPH002", 1, "ROUTINE", "Evaluate infective diarrhea", "Loose stool, pus cells occasional.", List.of());
        addRadInv(gm4, "PROC-ECG", 1, "ROUTINE", "Screen diabetic cardiac baseline");
        addLabInv(gm4, "BIO004", 3, "ROUTINE", "Verify glycemic control prior to discharge", "Blood glucose stabilized.", List.of());
        addMed(gm4, "Normal Saline 0.9% 500ml", "500ml", "IV", "BD", "08:00,20:00", 1, 2, "Rehydration infusion");
        addMed(gm4, "Emeset 4mg Inj", "4mg", "IV", "BD", "08:00,20:00", 1, 2, "Antiemetic support");
        addMed(gm4, "Regular Insulin (Human Actrapid)", "6 Units", "SC", "TDS", "07:30,13:00,19:30", 1, 3, "Pre-meal sliding scale as per GRBS");
        addMed(gm4, "Metformin 500mg", "500mg", "ORAL", "BD", "08:30,20:30", 2, 3, "After meals once vomiting subsided");
        addMed(gm4, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 4, "Before breakfast");
        list.add(gm4);

        // 1.5 Acute Pyelonephritis / Complicated UTI (3-5 days)
        ClinicalModelCaseSheet gm5 = baseSheet(
            "CS-GMED-005", "Acute Pyelonephritis (Complicated UTI)", "N10", "General Medicine", "NORMAL",
            true, 18, 75, true, 18, 75, 3, 5, "NORMAL",
            "Acute Pain and Hyperthermia related to upper urinary tract bacterial infection",
            "Resolution of fever, flank pain, and dysuria with negative systemic toxicity",
            "Monitor temp q4h, encourage oral hydration > 2.5L/day, track urine output & clarity, collect midstream urine culture.",
            "98.0", "101.6", 76, 104, 104, 132, 68, 84, 96, 99, 16, 20,
            "Acute Pyelonephritis (E. coli) - Improved",
            "Admitted with fever with rigors, dysuria, and flank tenderness. Urine culture grew E. coli sensitive to Ceftriaxone. Responded well to IV Ceftriaxone and hydration; afebrile by Day 3 and discharged on oral antibiotics.",
            "IV antibiotic therapy and hydration monitoring.",
            "IMPROVED",
            "Tab. Cefixime 200mg BD x 7 days, Syp. Citralka 10ml TDS x 5 days, Tab. Pan 40 OD x 5 days",
            "Maintain urine output > 2 L/day, void frequently, maintain personal hygiene.",
            "Repeat Urine Routine after 1 week and review in General Medicine OPD.",
            7
        );
        addThreeShiftDays(gm5, 5, new String[][]{
            {"Day 1: High fever with chills for 2 days, burning micturition, right loin pain.",
             "Temp 101.4 F, right renal angle tenderness positive, pulse 98/min.",
             "Acute Pyelonephritis.",
             "Send CBC, Urine Routine, Urine C/S, KFT, USG KUB/Abdomen; start IV Monocef.",
             "Inj Monocef 1g IV BD, Tab Dolo 650 TDS, IV NS 500ml BD, Tab Pan 40 OD"},
            {"Day 2: Fever spikes reduced, dysuria persists mildly, tolerating oral fluids.",
             "Temp 99.8 F, BP 116/74 mmHg, flank tenderness milder.",
             "Responding to empirical IV cephalosporin.",
             "Continue IV Monocef & hydration, await urine culture sensitivity.",
             "Continue Inj Monocef, Dolo 650, IV NS"},
            {"Day 3: Afebrile today, flank pain much better, good urine output.",
             "Temp 98.4 F, urine culture shows E. coli sensitive to Ceftriaxone.",
             "Culture-concordant improvement.",
             "Continue IV Monocef, stop IV fluids as oral intake adequate.",
             "Inj Monocef 1g IV BD, Tab Pan 40 OD"},
            {"Day 4: No fever or dysuria, comfortable, normal diet.",
             "Vitals normal, renal angle non-tender.",
             "Acute pyelonephritis resolving.",
             "Complete IV course, plan discharge tomorrow.",
             "Inj Monocef 1g IV BD, Tab Pan 40 OD"},
            {"Day 5: Asymptomatic, normal voiding, afebrile > 48 hours.",
             "Vitals normal, abdomen soft.",
             "Recovered; fit for discharge on oral step-down antibiotic.",
             "Discharge with 7-day oral antibiotic course.",
             "Discharge medications as advised."}
        }, "CARE", "Urinary Output & Fever Monitoring");
        addLabInv(gm5, "HEM001", 1, "STAT", "Check leukocytosis in acute pyelonephritis",
            "Neutrophilic leukocytosis (14,200/uL).",
            Arrays.asList(paramOverride("HEM001", "CBC-WBC", "14200", "HIGH", "Acute bacterial infection")));
        addLabInv(gm5, "CPH001", 1, "STAT", "Detect pyuria/proteinuria",
            "Turbid urine with 1+ proteinuria.",
            Arrays.asList(paramOverride("CPH001", "URN-PRO", "1+", "ABNORMAL", "Febrile/infective proteinuria")));
        addCultureInv(gm5, "MIC001", 1, "STAT", "Isolate uropathogen and sensitivity",
            "Escherichia coli", "> 100,000 CFU/mL",
            "Significant bacteriuria sensitive to Ceftriaxone and Cefixime.");
        addLabInv(gm5, "BIO002", 1, "ROUTINE", "Assess renal function", "Normal serum creatinine.", List.of());
        addRadInv(gm5, "RAD-USG-ABD", 1, "ROUTINE", "Rule out obstructive uropathy or renal abscess");
        addMed(gm5, "Monocef 1g Injection", "1g", "IV", "BD", "08:00,20:00", 1, 5, "Targeted IV antibiotic");
        addMed(gm5, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "TDS", "08:00,14:00,20:00", 1, 3, "Antipyretic & analgesic");
        addMed(gm5, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 5, "Before breakfast");
        addMed(gm5, "Normal Saline 0.9% 500ml", "500ml", "IV", "BD", "08:00,20:00", 1, 2, "Maintain renal perfusion");
        addServiceProc(gm5, "MISC-IV", "IV Cannulation & Fluids", 1, false, 1, "IV line for antibiotics and fluids");
        list.add(gm5);

        return list;
    }

    // =========================================================================
    // 2. GENERAL SURGERY (5 Case Sheets)
    // =========================================================================

    private List<ClinicalModelCaseSheet> buildGeneralSurgerySheets() {
        List<ClinicalModelCaseSheet> list = new ArrayList<>();

        // 2.1 Acute Appendicitis -> Laparoscopic Appendectomy (3-4 days)
        ClinicalModelCaseSheet gs1 = baseSheet(
            "CS-GSUR-001", "Acute Appendicitis (Laparoscopic Appendectomy)", "K35.80", "General Surgery", "EMERGENCY",
            true, 15, 60, true, 15, 60, 3, 4, "SOFT",
            "Acute Surgical Pain and Risk for Infection related to appendiceal inflammation and laparoscopy",
            "Safe post-operative recovery, pain score <= 2/10, clean port-site wounds, and return of bowel function",
            "Pre-op NPO & consent verification; post-op vitals q4h, monitor port-site dressings, early ambulation, check bowel sounds.",
            "97.8", "100.4", 74, 102, 106, 130, 68, 84, 97, 99, 16, 20,
            "Acute Suppurative Appendicitis - S/P Laparoscopic Appendectomy",
            "Admitted via emergency with RIF pain, vomiting, and leukocytosis. USG confirmed acute appendicitis. Underwent emergency Laparoscopic Appendectomy under GA. Post-operative recovery was uneventful; oral sips started on POD-1 and soft diet on POD-2.",
            "Laparoscopic Appendectomy under General Anesthesia",
            "RECOVERED",
            "Tab. Augmentin 625 Duo BD x 5 days, Tab. Dolo 650 TDS x 3 days, Tab. Pan 40 OD x 5 days",
            "Soft diet for 3 days then normal diet; avoid heavy weight lifting (>5 kg) for 4 weeks; keep port sites dry.",
            "Review in General Surgery OPD on Day 7 for suture/staple removal and histopathology report review.",
            7
        );
        addThreeShiftDays(gs1, 4, new String[][]{
            {"Day 1: Sudden-onset periumbilical pain migrating to right iliac fossa, anorexia, 2 episodes vomiting. Pre-op & immediate post-op.",
             "RIF tenderness & rebound tenderness positive; post-op vitals stable, port dressings dry and intact.",
             "Acute Appendicitis; S/P Laparoscopic Appendectomy (Day 0/1).",
             "NPO for 6 hrs post-op, IV antibiotics, analgesics, send CBC, USG Abd, Blood Group, KFT, specimen for Histopathology.",
             "Inj Monocef 1g IV BD, Inj Metronidazole 500mg IV TDS, Inj Pan 40 IV OD, IV NS"},
            {"Day 2: Mild port-site soreness, passing flatus, tolerating oral sips well.",
             "Afebrile, abdomen soft, bowel sounds present, wound dressings clean and dry.",
             "POD-1 satisfactory recovery.",
             "Start soft diet, mobilize out of bed, switch analgesics to oral, daily wound inspection.",
             "Inj Monocef 1g BD, Inj Metronidazole 500mg TDS, Tab Dolo 650 TDS"},
            {"Day 3: Pain minimal, eating soft diet, passed stools comfortably.",
             "Vitals normal, port sites dry with no erythema or discharge.",
             "POD-2 uneventful; antibiotics stepped down.",
             "Stop IV fluids, dress port wounds, prepare for discharge.",
             "Inj Monocef 1g BD, Tab Dolo 650 TDS, Tab Pan 40 OD"},
            {"Day 4: Ambulant, pain-free, normal appetite.",
             "Vitals stable, clean healing port incisions.",
             "POD-3 fit for discharge.",
             "Discharge with oral antibiotics and Day 7 suture-removal appointment.",
             "Discharge medications as advised."}
        }, "PROCEDURE", "Pre/Post-Op Surgical Monitoring & Dressing");
        addLabInv(gs1, "HEM001", 1, "STAT", "Pre-op CBC for acute appendicitis",
            "Marked leukocytosis (WBC 16,200/uL).",
            Arrays.asList(paramOverride("HEM001", "CBC-WBC", "16200", "HIGH", "Acute appendicitis")));
        addRadInv(gs1, "RAD-USG-ABD", 1, "STAT", "Confirm inflamed appendix & rule out perforation");
        addLabInv(gs1, "BBK001", 1, "STAT", "Pre-operative blood grouping", "Pre-op compatibility ready.", List.of());
        addLabInv(gs1, "BIO002", 1, "STAT", "Pre-anesthetic renal profile", "Normal renal parameters.", List.of());
        addDescriptiveInv(gs1, "HIS001", 2, "ROUTINE", "Appendectomy specimen histopathology",
            "Sections show appendiceal wall with mucosal ulceration, transmural neutrophilic infiltrate, and periappendiceal fibrinous exudate.",
            "Acute Suppurative Appendicitis; no evidence of malignancy.",
            "Consistent with clinical diagnosis.");
        addMed(gs1, "Monocef 1g Injection", "1g", "IV", "BD", "08:00,20:00", 1, 3, "Peri-operative IV prophylaxis");
        addMed(gs1, "Metronidazole 500mg Inj", "500mg", "IV", "TDS", "08:00,14:00,20:00", 1, 3, "Anaerobic coverage");
        addMed(gs1, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 4, "Gastroprotection");
        addMed(gs1, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "TDS", "08:00,14:00,20:00", 2, 3, "Post-op analgesia once oral allowed");
        addCustomProc(gs1, "Laparoscopic Appendectomy", 1, false, 1, "Emergency laparoscopic appendectomy under GA");
        addServiceProc(gs1, "PROC-DRESS", "Wound Dressing & Nursing Care", 2, true, 1, "Port-site sterile dressing inspection");
        list.add(gs1);

        // 2.2 Acute Calculous Cholecystitis -> Laparoscopic Cholecystectomy (3-5 days)
        ClinicalModelCaseSheet gs2 = baseSheet(
            "CS-GSUR-002", "Acute Calculous Cholecystitis (Laparoscopic Cholecystectomy)", "K80.00", "General Surgery", "NORMAL",
            true, 20, 70, true, 20, 70, 3, 5, "SOFT",
            "Acute Right Upper Quadrant Pain related to gallbladder inflammation and laparoscopic surgery",
            "Safe cholecystectomy, resolution of biliary colic, and tolerating low-fat diet",
            "Monitor vital signs, NPO prior to OT, post-op drain/port site monitoring, early ambulation.",
            "97.8", "99.8", 72, 98, 108, 134, 68, 84, 96, 99, 16, 20,
            "Acute Calculous Cholecystitis - S/P Laparoscopic Cholecystectomy",
            "Admitted with RHC colicky pain and positive Murphy's sign. USG revealed gallstones with edematous gallbladder wall. Underwent Laparoscopic Cholecystectomy on Day 2; post-op recovery was smooth and patient tolerated low-fat soft diet.",
            "Laparoscopic Cholecystectomy under General Anesthesia",
            "RECOVERED",
            "Tab. Augmentin 625 Duo BD x 5 days, Tab. Dolo 650 TDS x 4 days, Tab. Pan 40 OD x 7 days",
            "Low-fat soft diet for 2 weeks, avoid fried/fatty foods, normal light activity after 5 days.",
            "Review in General Surgery OPD after 7 days for suture removal and biopsy review.",
            7
        );
        addThreeShiftDays(gs2, 5, new String[][]{
            {"Day 1: Right upper quadrant pain radiating to right shoulder after fatty meal, nausea.",
             "Murphy's sign positive, mild RHC guarding, vitals stable.",
             "Acute Calculous Cholecystitis; planned for Laparoscopic Cholecystectomy.",
             "Conservative stabilization today, send CBC, LFT, USG Abd, HBsAg; PAC fitness.",
             "Inj Monocef 1g IV BD, Inj Emeset 4mg IV BD, Tab Pan 40 OD"},
            {"Day 2: Taken up for Laparoscopic Cholecystectomy under GA; post-op awake and stable.",
             "Vitals stable, port-site dressings clean, minimal serosanguinous ooze.",
             "POD-0 S/P Laparoscopic Cholecystectomy.",
             "NPO 6 hrs post-op, IV analgesia & antibiotics, send gallbladder for histopathology.",
             "Inj Monocef 1g IV BD, Inj Emeset 4mg IV BD, IV NS"},
            {"Day 3: Mild shoulder-tip / port discomfort, bowel sounds returned, tolerating clear liquids.",
             "Afebrile, abdomen soft, dressings dry.",
             "POD-1 smooth recovery.",
             "Start low-fat soft diet, encourage ambulation, shift to oral pain meds.",
             "Inj Monocef 1g IV BD, Tab Dolo 650 TDS, Tab Pan 40 OD"},
            {"Day 4: Comfortable, passing flatus and stools, eating low-fat soft diet well.",
             "Vitals normal, clean wound sites.",
             "POD-2 uncomplicated recovery.",
             "Perform wound check dressing, stop IV antibiotics.",
             "Tab Dolo 650 TDS, Tab Pan 40 OD"},
            {"Day 5: Pain-free, ambulant, tolerating diet well.",
             "Vitals stable, wounds clean and dry.",
             "POD-3 ready for discharge.",
             "Discharge with low-fat diet advice and Day 7 OPD follow-up.",
             "Discharge medications as advised."}
        }, "PROCEDURE", "Pre-op Preparation & Post-op Biliary Care");
        addLabInv(gs2, "HEM001", 1, "ROUTINE", "Pre-op CBC", "Mild leukocytosis.",
            Arrays.asList(paramOverride("HEM001", "CBC-WBC", "12400", "HIGH", "Acute cholecystitis")));
        addLabInv(gs2, "BIO001", 1, "STAT", "Evaluate biliary stasis / LFT", "Mildly elevated bilirubin.",
            Arrays.asList(paramOverride("BIO001", "LFT-TBIL", "1.9", "HIGH", "Biliary irritation")));
        addRadInv(gs2, "RAD-USG-ABD", 1, "STAT", "Confirm cholelithiasis & CBD caliber");
        addLabInv(gs2, "SER003", 1, "ROUTINE", "Pre-operative viral screening", "Non-reactive.", List.of());
        addDescriptiveInv(gs2, "HIS001", 2, "ROUTINE", "Gallbladder histopathology",
            "Sections show gallbladder mucosa with Rokitansky-Aschoff sinuses, wall fibrosis, and chronic inflammatory infiltrate.",
            "Chronic Calculous Cholecystitis; negative for dysplasia.",
            "Benign inflammatory pathology.");
        addMed(gs2, "Monocef 1g Injection", "1g", "IV", "BD", "08:00,20:00", 1, 3, "Peri-operative antibiotic");
        addMed(gs2, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 5, "Before breakfast");
        addMed(gs2, "Emeset 4mg Inj", "4mg", "IV", "BD", "08:00,20:00", 1, 2, "Prevent post-op nausea");
        addMed(gs2, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "TDS", "08:00,14:00,20:00", 2, 4, "Post-op pain control");
        addCustomProc(gs2, "Laparoscopic Cholecystectomy", 2, false, 1, "4-port laparoscopic cholecystectomy under GA");
        addServiceProc(gs2, "PROC-DRESS", "Wound Dressing & Nursing Care", 3, true, 1, "Sterile port-site wound dressing");
        list.add(gs2);

        // 2.3 Inguinal Hernia -> Mesh Hernioplasty (2-3 days, Male)
        ClinicalModelCaseSheet gs3 = baseSheet(
            "CS-GSUR-003", "Right Inguinal Hernia (Lichtenstein Mesh Hernioplasty)", "K40.90", "General Surgery", "NORMAL",
            true, 18, 75, false, 0, 0, 2, 3, "NORMAL",
            "Acute Post-operative Pain and Risk for Urinary Retention following hernioplasty",
            "Pain-free ambulation, spontaneous voiding post-op, and clean groin incision",
            "Monitor voiding post spinal anesthesia, inspect groin dressing for hematoma, scrotal support as needed.",
            "97.6", "99.0", 70, 92, 110, 134, 70, 84, 97, 99, 16, 20,
            "Right Indirect Inguinal Hernia - S/P Lichtenstein Mesh Hernioplasty",
            "Admitted for reducible right inguinal swelling. Pre-op evaluation was normal. Underwent Lichtenstein tension-free Mesh Hernioplasty under spinal anesthesia on Day 1. Voided spontaneously and mobilized smoothly.",
            "Right Lichtenstein Tension-Free Mesh Hernioplasty",
            "RECOVERED",
            "Tab. Augmentin 625 Duo BD x 5 days, Tab. Dolo 650 TDS x 4 days, Tab. Pan 40 OD x 5 days",
            "Normal high-fiber diet to prevent straining; avoid lifting heavy weights or straining for 6 weeks.",
            "Review in General Surgery OPD after 7 days for wound check and suture removal.",
            7
        );
        addThreeShiftDays(gs3, 3, new String[][]{
            {"Day 1: Reducible right groin swelling on coughing/standing; underwent Lichtenstein Mesh Hernioplasty under spinal anesthesia.",
             "Vitals stable, groin dressing dry, no scrotal swelling, voided 400ml urine post-op.",
             "POD-0 S/P Right Inguinal Mesh Hernioplasty.",
             "Head-flat 6 hrs post spinal, IV antibiotics, analgesia, monitor voiding & dressing.",
             "Inj Monocef 1g IV BD, Tab Dolo 650 TDS, Tab Pan 40 OD"},
            {"Day 2: Mild incisional ache on walking, passed urine and flatus normally, tolerating normal diet.",
             "Afebrile, dressing clean, no hematoma or seroma.",
             "POD-1 satisfactory wound healing.",
             "Step down to oral Augmentin, inspect wound, encourage gentle ambulation.",
             "Tab Augmentin 625 Duo BD, Tab Dolo 650 TDS, Tab Pan 40 OD"},
            {"Day 3: Comfortable, mobilizing independently, no pain at rest.",
             "Vitals normal, incision dry and well-approximated.",
             "POD-2 fit for discharge.",
             "Discharge with straining-avoidance advice and Day 7 OPD follow-up.",
             "Discharge medications as advised."}
        }, "PROCEDURE", "Post-Spinal Monitoring & Groin Wound Care");
        addLabInv(gs3, "HEM001", 1, "STAT", "Pre-op CBC", "Normal blood counts.", List.of());
        addLabInv(gs3, "BIO004", 1, "ROUTINE", "Pre-op glycemic screen", "Normal blood glucose.", List.of());
        addLabInv(gs3, "BIO002", 1, "ROUTINE", "Pre-op renal function", "Normal KFT.", List.of());
        addRadInv(gs3, "PROC-ECG", 1, "ROUTINE", "Pre-anesthetic cardiac clearance");
        addRadInv(gs3, "RAD-XRAY", 1, "ROUTINE", "Pre-anesthetic chest radiograph");
        addMed(gs3, "Monocef 1g Injection", "1g", "IV", "BD", "08:00,20:00", 1, 2, "Peri-op antibiotic coverage");
        addMed(gs3, "Augmentin 625 Duo", "625mg", "ORAL", "BD", "08:00,20:00", 2, 2, "Oral step-down antibiotic");
        addMed(gs3, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "TDS", "08:00,14:00,20:00", 1, 3, "Post-op analgesia");
        addMed(gs3, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 3, "Before breakfast");
        addCustomProc(gs3, "Inguinal Mesh Hernioplasty", 1, false, 1, "Lichtenstein polypropylene mesh repair");
        addServiceProc(gs3, "PROC-DRESS", "Wound Dressing & Nursing Care", 2, true, 1, "Groin incision dressing check");
        list.add(gs3);

        // 2.4 Diabetic Foot Ulcer with Cellulitis (5-7 days)
        ClinicalModelCaseSheet gs4 = baseSheet(
            "CS-GSUR-004", "Diabetic Foot Ulcer with Cellulitis (Debridement)", "E11.621", "General Surgery", "NORMAL",
            true, 35, 80, true, 35, 80, 5, 7, "DIABETIC",
            "Impaired Tissue Integrity and Risk for Sepsis related to diabetic foot infection",
            "Control cellulitis, healthy granulation tissue formation, and blood sugar < 160 mg/dL",
            "Daily sterile surgical wound dressing, limb elevation, off-loading pressure, GRBS QID monitoring.",
            "98.0", "100.8", 76, 104, 110, 144, 70, 88, 96, 99, 16, 22,
            "Right Diabetic Foot Ulcer with Cellulitis - Post Debridement (Granulating)",
            "Admitted with infected plantar ulcer and surrounding cellulitis with uncontrolled blood sugars. Underwent surgical wound debridement, IV/oral antibiotics, glycemic control with Regular Insulin, and daily sterile dressings. Cellulitis subsided with healthy granulation tissue.",
            "Surgical Wound Debridement and Daily Sterile Dressings",
            "IMPROVED",
            "Tab. Augmentin 625 Duo BD x 7 days, Tab. Metformin 500mg BD, Tab. Pan 40 OD, Daily Betadine/Saline dressing",
            "Strict diabetic diet, strict off-loading (diabetic footwear), keep foot elevated when seated.",
            "Review in General Surgery Wound Clinic every 48 hours for dressing.",
            3
        );
        addThreeShiftDays(gs4, 7, new String[][]{
            {"Day 1: Non-healing ulcer over right plantar forefoot with spreading redness, swelling, and purulent discharge.",
             "Temp 100.4 F, erythema up to mid-foot, slough present, dorsalis pedis palpable, GRBS 276 mg/dL.",
             "Diabetic Foot Ulcer with Cellulitis.",
             "Surgical debridement today, send CBC, Blood Glucose, KFT, X-Ray foot/chest, start antibiotics & insulin.",
             "Tab Augmentin 625 BD, Tab Metronidazole 400 TDS, Inj Regular Insulin SC TDS, Tab Pan 40 OD"},
            {"Day 2: Post-debridement wound pain controlled, swelling slightly reduced.",
             "Temp 99.2 F, wound floor clean post-debridement, minimal serosanguinous soakage.",
             "POD-1 post debridement; cellulitis regressing.",
             "Daily saline + povidone iodine dressing, limb elevation, GRBS monitoring.",
             "Continue antibiotics, insulin, daily dressing"},
            {"Day 3: Foot pain significantly less, erythema receding, sugars better controlled.",
             "Afebrile, GRBS 168 mg/dL, reduced periwound edema.",
             "Good response to debridement and glycemic control.",
             "Repeat Blood Glucose, continue dressings & antibiotics.",
             "Continue Augmentin, Metronidazole, Insulin"},
            {"Day 4: Comfortable, walking minimally with off-loading support.",
             "Healthy pink granulation tissue appearing at ulcer base, no purulent discharge.",
             "Granulating wound; infection controlled.",
             "Continue daily sterile dressings and strict diabetic diet.",
             "Continue therapy"},
            {"Day 5: No fever, minimal wound discomfort, good appetite.",
             "Vitals normal, GRBS 142 mg/dL, ulcer margins clean.",
             "Steady wound healing.",
             "Continue dressings, finish metronidazole course.",
             "Continue Augmentin, Insulin, Pan 40"},
            {"Day 6: Wound clean, edema resolved.",
             "Healthy granulation across 80% of wound bed, GRBS 136 mg/dL.",
             "Ready for outpatient dressing transition.",
             "Plan discharge on Day 7 with wound-care education.",
             "Tab Augmentin 625 BD, Insulin/Metformin, Pan 40"},
            {"Day 7: Pain-free, sugars controlled, understands foot care.",
             "Vitals stable, clean granulating ulcer.",
             "Fit for discharge with Surgery OPD wound clinic follow-up.",
             "Discharge with off-loading footwear & 48-hour dressing schedule.",
             "Discharge medications as advised."}
        }, "PROCEDURE", "Diabetic Foot Dressing & GRBS Chart");
        addLabInv(gs4, "HEM001", 1, "STAT", "Check infection & anemia in diabetic foot",
            "WBC 14,800/uL, Hb 10.8 g/dL.",
            Arrays.asList(paramOverride("HEM001", "CBC-WBC", "14800", "HIGH", "Soft tissue infection"),
                    paramOverride("HEM001", "CBC-HB", "10.8", "LOW", "Mild anemia")));
        addLabInv(gs4, "BIO004", 1, "STAT", "Baseline blood glucose", "Hyperglycemia.", List.of());
        addLabInv(gs4, "BIO002", 1, "ROUTINE", "Evaluate diabetic nephropathy", "Normal creatinine.", List.of());
        addRadInv(gs4, "RAD-XRAY", 1, "ROUTINE", "Pre-op / baseline chest radiograph");
        addLabInv(gs4, "BIO004", 3, "ROUTINE", "Monitor glycemic improvement", "Improving glucose profile.", List.of());
        addMed(gs4, "Augmentin 625 Duo", "625mg", "ORAL", "BD", "08:00,20:00", 1, 7, "Broad-spectrum antibiotic");
        addMed(gs4, "Metronidazole 400mg", "400mg", "ORAL", "TDS", "08:00,14:00,20:00", 1, 5, "Anaerobic coverage");
        addMed(gs4, "Regular Insulin (Human Actrapid)", "8 Units", "SC", "TDS", "07:30,13:00,19:30", 1, 7, "Pre-meal glycemic control");
        addMed(gs4, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 7, "Before breakfast");
        addCustomProc(gs4, "Surgical Wound Debridement", 1, false, 1, "Bedside/OT debridement of necrotic slough");
        addServiceProc(gs4, "PROC-DRESS", "Wound Dressing & Nursing Care", 1, true, 1, "Daily sterile diabetic foot dressing");
        list.add(gs4);

        // 2.5 Subacute Intestinal Obstruction - Conservative Management (3-5 days)
        ClinicalModelCaseSheet gs5 = baseSheet(
            "CS-GSUR-005", "Subacute Intestinal Obstruction (Conservative Management)", "K56.60", "General Surgery", "EMERGENCY",
            true, 18, 75, true, 18, 75, 3, 5, "NPO",
            "Fluid Volume Deficit and Acute Abdominal Distension related to subacute bowel obstruction",
            "Decompression of bowel, return of flatus/stools, and smooth transition to oral diet",
            "Maintain NPO & Ryles tube aspiration q2h, strict I/O charting, abdominal girth measurement BD.",
            "97.6", "99.8", 78, 108, 100, 130, 64, 82, 96, 99, 16, 22,
            "Subacute Intestinal Obstruction (Resolved Conservatively)",
            "Admitted with colicky abdominal pain, bilious vomiting, and obstipation. X-Ray abdomen showed few air-fluid levels; CECT ruled out strangulation. Managed conservatively with NPO, Ryles tube decompression, IV fluids, and IV antibiotics with complete resolution.",
            "Nasogastric (Ryles Tube) Decompression and IV Resuscitation",
            "IMPROVED",
            "Tab. Pan 40 OD x 7 days, Syp. Cremaffin 15ml HS SOS, Tab. Dolo 650 SOS",
            "Gradual progression from soft low-residue diet to normal balanced diet; chew food well, hydrate adequately.",
            "Review in General Surgery OPD after 7 days; report immediately if recurrent vomiting or obstipation.",
            7
        );
        addThreeShiftDays(gs5, 5, new String[][]{
            {"Day 1: Colicky abdominal pain, 4 episodes bilious vomiting, not passed flatus/stools since 24 hrs.",
             "Abdomen mildly distended, resonant, exaggerated bowel sounds, no guarding/rigidity.",
             "Subacute Intestinal Obstruction without strangulation.",
             "Keep NPO, insert Ryles tube, IV NS TDS, send X-Ray Abdomen Erect, CECT Abdomen, CBC, KFT, LFT.",
             "IV NS 500ml TDS, Inj Monocef 1g IV BD, Inj Emeset 4mg IV BD, Inj Pan 40 IV OD"},
            {"Day 2: Abdominal pain reduced, Ryles tube aspirate minimal, passed flatus once.",
             "Abdominal girth decreased by 2 cm, soft, bowel sounds present.",
             "Responding to conservative decompression.",
             "Continue NPO and IV fluids; clamp RT for trial if aspirate < 100ml.",
             "Continue IV fluids & antibiotics"},
            {"Day 3: Passed stools comfortably, no nausea or pain, Ryles tube removed.",
             "Abdomen soft, non-tender, normal bowel sounds.",
             "Obstruction resolved; ready for oral liquid trial.",
             "Start oral clear liquids; stop Emeset.",
             "Inj Monocef 1g IV BD, IV NS 500ml OD, Tab Pan 40 OD"},
            {"Day 4: Tolerating soft low-residue diet, passing stools normally.",
             "Vitals normal, abdomen flat and soft.",
             "Sustained clinical recovery.",
             "Stop IV fluids, continue oral diet and mobilization.",
             "Inj Monocef 1g IV BD, Tab Pan 40 OD"},
            {"Day 5: Completely comfortable, normal bowel function, eating well.",
             "Vitals stable, abdominal exam normal.",
             "Resolved SAIO; fit for discharge.",
             "Discharge with low-residue dietary guidance.",
             "Discharge medications as advised."}
        }, "CARE", "Ryles Tube Aspiration & Abdominal Girth Log");
        addRadInv(gs5, "RAD-XRAY-KUB", 1, "STAT", "Check dilated bowel loops & air-fluid levels");
        addRadInv(gs5, "RAD-CT-CECT-ABD", 1, "STAT", "Exclude closed-loop obstruction or strangulation");
        addLabInv(gs5, "HEM001", 1, "STAT", "Baseline CBC", "Normal counts.", List.of());
        addLabInv(gs5, "BIO002", 1, "STAT", "Check electrolytes/renal status", "Mild prerenal dehydration.", List.of());
        addLabInv(gs5, "BIO001", 1, "ROUTINE", "Baseline liver profile", "Normal LFT.", List.of());
        addMed(gs5, "Normal Saline 0.9% 500ml", "500ml", "IV", "TDS", "08:00,14:00,20:00", 1, 3, "IV fluid resuscitation while NPO");
        addMed(gs5, "Monocef 1g Injection", "1g", "IV", "BD", "08:00,20:00", 1, 4, "Prophylaxis against bacterial translocation");
        addMed(gs5, "Emeset 4mg Inj", "4mg", "IV", "BD", "08:00,20:00", 1, 3, "Antiemetic therapy");
        addMed(gs5, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 5, "IV Day 1-2 then oral");
        addServiceProc(gs5, "MISC-IV", "IV Cannulation & Fluids", 1, true, 1, "Ryles tube aspiration & IV fluid charting");
        list.add(gs5);

        return list;
    }

    // =========================================================================
    // 3. ENT (5 Case Sheets)
    // =========================================================================

    private List<ClinicalModelCaseSheet> buildEntSheets() {
        List<ClinicalModelCaseSheet> list = new ArrayList<>();

        // 3.1 Chronic Tonsillitis -> Tonsillectomy (2-3 days)
        ClinicalModelCaseSheet ent1 = baseSheet(
            "CS-ENT-001", "Chronic Tonsillitis (Tonsillectomy)", "J35.01", "ENT", "NORMAL",
            true, 6, 45, true, 6, 45, 2, 3, "LIQUID",
            "Acute Throat Pain and Risk for Post-Tonsillectomy Bleeding",
            "Hemostasis of tonsillar fossae, pain control, and tolerance of cold liquid/soft diet",
            "Monitor swallowing/frequent spitting (sign of bleed), give cold fluids/ice cream, avoid hot/spicy foods.",
            "97.6", "99.2", 76, 100, 100, 126, 66, 82, 97, 99, 16, 20,
            "Chronic Recurrent Tonsillitis - S/P Bilateral Tonsillectomy",
            "Admitted for recurrent tonsillitis (>5 episodes/year). Pre-op workup was normal. Underwent Bilateral Dissection Tonsillectomy under GA. Post-op hemostasis was satisfactory; tolerated cold liquid diet and discharged on Day 3.",
            "Bilateral Tonsillectomy under General Anesthesia",
            "RECOVERED",
            "Tab. Augmentin 625 Duo BD x 5 days, Tab. Dolo 650 TDS x 4 days, Betadine Gargles TDS, Tab. Pan 40 OD",
            "Cold soft diet for 7 days (ice cream, cold milk, curd rice); avoid hot, hard, or spicy foods for 2 weeks.",
            "Review in ENT OPD after 7 days; report immediately if any fresh blood-stained saliva or bleeding.",
            7
        );
        addThreeShiftDays(ent1, 3, new String[][]{
            {"Day 1: Recurrent sore throat & dysphagia; underwent Bilateral Tonsillectomy under GA.",
             "Awake, vitals stable, no fresh bleeding from oral cavity, tonsillar fossae with white slough.",
             "POD-0 S/P Tonsillectomy.",
             "NPO 4 hrs post-op then cold clear fluids, watch for frequent swallowing/bleed, analgesics.",
             "Tab Augmentin 625 BD, Tab Dolo 650 TDS, Tab Pan 40 OD"},
            {"Day 2: Moderate odynophagia on swallowing, tolerating cold milk and ice cream, no bleeding.",
             "Afebrile, fossae clean with healthy fibrinous membrane, no active ooze.",
             "POD-1 uncomplicated recovery.",
             "Start cold soft diet & warm/betadine gargles gently, continue analgesics.",
             "Tab Augmentin 625 BD, Tab Dolo 650 TDS, Tab Pan 40 OD"},
            {"Day 3: Throat pain reducing, eating cold soft diet comfortably.",
             "Vitals normal, tonsillar beds clean, voice clear.",
             "POD-2 fit for discharge.",
             "Discharge with dietary precautions and Day 7 ENT follow-up.",
             "Discharge medications as advised."}
        }, "CARE", "Post-Tonsillectomy Bleed Watch & Cold Diet");
        addLabInv(ent1, "HEM001", 1, "STAT", "Pre-op CBC & Hemoglobin", "Normal counts.", List.of());
        addLabInv(ent1, "BBK001", 1, "STAT", "Pre-op blood group", "Blood group documented.", List.of());
        addLabInv(ent1, "HEM003", 1, "ROUTINE", "Inflammatory marker screen", "Mildly raised ESR.", List.of());
        addLabInv(ent1, "SER003", 1, "ROUTINE", "Pre-op viral screen", "Non-reactive.", List.of());
        addMed(ent1, "Augmentin 625 Duo", "625mg", "ORAL", "BD", "08:00,20:00", 1, 3, "Post-op antibiotic prophylaxis");
        addMed(ent1, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "TDS", "08:00,14:00,20:00", 1, 3, "Swallow crushed/liquid if sore throat");
        addMed(ent1, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 3, "Before breakfast");
        addCustomProc(ent1, "Tonsillectomy under GA", 1, false, 1, "Bilateral dissection tonsillectomy");
        addCustomProc(ent1, "Cold Saline Gargle & Throat Care", 1, true, 2, "Post-op oral hygiene and cold compress");
        list.add(ent1);

        // 3.2 CSOM -> Tympanoplasty (3-4 days)
        ClinicalModelCaseSheet ent2 = baseSheet(
            "CS-ENT-002", "Chronic Suppurative Otitis Media (Tympanoplasty)", "H66.3", "ENT", "NORMAL",
            true, 12, 60, true, 12, 60, 3, 4, "SOFT",
            "Risk for Surgical Site Infection and Vertigo post ear surgery",
            "Intact mastoid dressing, absence of vertigo/facial asymmetry, and infection-free healing",
            "Keep head elevated 30 deg, avoid nose blowing/straining, check facial nerve symmetry, keep mastoid bandage dry.",
            "97.6", "99.0", 70, 94, 108, 130, 68, 84, 97, 99, 16, 20,
            "CSOM Tubotympanic Type - S/P Tympanoplasty",
            "Admitted with chronic ear discharge and conductive hearing loss. Underwent Type-I Tympanoplasty under GA on Day 1. Mastoid dressing remained clean; no vertigo or facial weakness post-operatively.",
            "Type-I Tympanoplasty (Temporalis Fascia Graft)",
            "RECOVERED",
            "Tab. Augmentin 625 Duo BD x 5 days, Tab. Dolo 650 BD x 4 days, Tab. Pan 40 OD x 5 days",
            "Soft diet, avoid sneezing/blowing nose with closed mouth, keep ear completely dry while bathing.",
            "Review in ENT OPD on Day 7 for mastoid bandage/suture removal.",
            7
        );
        addThreeShiftDays(ent2, 4, new String[][]{
            {"Day 1: Long-standing painless ear discharge & reduced hearing; underwent Type-I Tympanoplasty.",
             "Mastoid bandage intact and dry, no nystagmus, facial nerve intact bilaterally.",
             "POD-0 S/P Tympanoplasty.",
             "IV antibiotics, head-end elevation, avoid coughing/straining.",
             "Inj Monocef 1g IV BD, Tab Dolo 650 BD, Tab Pan 40 OD"},
            {"Day 2: Mild post-auricular ache, no giddiness or vomiting, tolerating soft diet.",
             "Afebrile, dressing dry without soakage, facial symmetry normal.",
             "POD-1 satisfactory recovery.",
             "Switch to oral Augmentin, continue head elevation & ear precautions.",
             "Tab Augmentin 625 BD, Tab Dolo 650 BD, Tab Pan 40 OD"},
            {"Day 3: Comfortable, mobilizing in ward, no ear pain or discharge.",
             "Vitals normal, mastoid dressing clean.",
             "POD-2 steady recovery.",
             "Inspect outer dressing, reinforce water-entry precautions.",
             "Tab Augmentin 625 BD, Tab Dolo 650 BD, Tab Pan 40 OD"},
            {"Day 4: Asymptomatic, eating normal diet.",
             "Vitals stable, dressing intact.",
             "POD-3 fit for discharge.",
             "Discharge with Day 7 ENT OPD follow-up for pack/suture removal.",
             "Discharge medications as advised."}
        }, "PROCEDURE", "Mastoid Dressing & Facial Nerve Check");
        addLabInv(ent2, "HEM001", 1, "STAT", "Pre-op CBC", "Normal counts.", List.of());
        addLabInv(ent2, "BIO004", 1, "ROUTINE", "Pre-op blood glucose", "Normal.", List.of());
        addRadInv(ent2, "RAD-XRAY", 1, "ROUTINE", "Pre-anesthetic Chest X-Ray");
        addRadInv(ent2, "PROC-ECG", 1, "ROUTINE", "Pre-anesthetic ECG");
        addMed(ent2, "Monocef 1g Injection", "1g", "IV", "BD", "08:00,20:00", 1, 2, "Peri-op IV antibiotic");
        addMed(ent2, "Augmentin 625 Duo", "625mg", "ORAL", "BD", "08:00,20:00", 2, 3, "Oral step-down antibiotic");
        addMed(ent2, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "BD", "08:00,20:00", 1, 4, "Post-auricular analgesia");
        addMed(ent2, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 4, "Before breakfast");
        addCustomProc(ent2, "Tympanoplasty", 1, false, 1, "Microscopic Type-I Tympanoplasty");
        addServiceProc(ent2, "PROC-DRESS", "Wound Dressing & Nursing Care", 2, true, 1, "Mastoid dressing inspection & change");
        list.add(ent2);

        // 3.3 Deviated Nasal Septum -> Septoplasty (2-3 days)
        ClinicalModelCaseSheet ent3 = baseSheet(
            "CS-ENT-003", "Deviated Nasal Septum (Septoplasty)", "J34.2", "ENT", "NORMAL",
            true, 18, 55, true, 18, 55, 2, 3, "SOFT",
            "Ineffective Breathing Pattern (mouth breathing due to nasal packs) and Acute Pain",
            "Clear nasal airway post pack removal without septal hematoma or epistaxis",
            "Monitor nasal bolster pad for soakage, encourage oral hydration for dry mouth from mouth-breathing, head elevation.",
            "97.6", "99.0", 72, 94, 108, 130, 68, 84, 97, 99, 16, 20,
            "Symptomatic Deviated Nasal Septum - S/P Septoplasty",
            "Admitted with chronic bilateral nasal obstruction. Underwent Septoplasty with bilateral anterior nasal packing under GA on Day 1. Packs were removed smoothly on Day 2 with good hemostasis and improved nasal patency.",
            "Septoplasty with Bilateral Nasal Packing",
            "RECOVERED",
            "Tab. Augmentin 625 Duo BD x 5 days, Tab. Dolo 650 TDS x 3 days, Normal Saline Nasal Drops TDS, Tab. Pan 40 OD",
            "Soft diet, avoid nose blowing or strenuous exercise for 2 weeks, use saline nasal sprays regularly.",
            "Review in ENT OPD after 5 days for crust cleaning and septal check.",
            5
        );
        addThreeShiftDays(ent3, 3, new String[][]{
            {"Day 1: Chronic nasal blockage & mouth breathing; underwent Septoplasty with nasal packs.",
             "Bilateral nasal packs in situ, bolster pad mildly blood-stained, no post-nasal trickle.",
             "POD-0 S/P Septoplasty.",
             "Prop up head-end 30 deg, ice pack over nasal bridge, humidified mouth care, oral antibiotics.",
             "Tab Augmentin 625 BD, Tab Dolo 650 TDS, Tab Pan 40 OD"},
            {"Day 2: Nasal packs removed in morning; minimal blood-tinged ooze settled in 15 mins; breathing well.",
             "Afebrile, nasal septum central, no septal hematoma, good bilateral airway.",
             "POD-1 post pack removal; airway patent.",
             "Start saline nasal drops, continue oral antibiotics and analgesics.",
             "Tab Augmentin 625 BD, Tab Dolo 650 TDS, Tab Pan 40 OD"},
            {"Day 3: Comfortable nasal breathing, minimal nasal crusting, normal appetite.",
             "Vitals normal, no epistaxis.",
             "POD-2 fit for discharge.",
             "Discharge with saline spray advice and Day 5 ENT OPD review.",
             "Discharge medications as advised."}
        }, "PROCEDURE", "Nasal Bolster Check & Pack Removal Care");
        addLabInv(ent3, "HEM001", 1, "STAT", "Pre-op CBC", "Normal counts.", List.of());
        addLabInv(ent3, "BBK001", 1, "STAT", "Pre-op blood group", "Documented.", List.of());
        addLabInv(ent3, "BIO004", 1, "ROUTINE", "Pre-op blood glucose", "Normal.", List.of());
        addRadInv(ent3, "PROC-ECG", 1, "ROUTINE", "Pre-anesthetic cardiac screen");
        addMed(ent3, "Augmentin 625 Duo", "625mg", "ORAL", "BD", "08:00,20:00", 1, 3, "Prevent toxic shock / sinusitis with packs");
        addMed(ent3, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "TDS", "08:00,14:00,20:00", 1, 3, "Nasal bridge analgesia");
        addMed(ent3, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 3, "Before breakfast");
        addCustomProc(ent3, "Septoplasty with Nasal Packing", 1, false, 1, "Submucosal resection/septoplasty under GA");
        addServiceProc(ent3, "PROC-DRESS", "Wound Dressing & Nursing Care", 2, false, 1, "Anterior nasal pack removal & hemostasis check");
        list.add(ent3);

        // 3.4 Acute Bacterial Sinusitis with Periorbital Cellulitis (3-5 days)
        ClinicalModelCaseSheet ent4 = baseSheet(
            "CS-ENT-004", "Acute Bacterial Sinusitis with Periorbital Cellulitis", "J01.90", "ENT", "NORMAL",
            true, 12, 65, true, 12, 65, 3, 5, "NORMAL",
            "Acute Facial Pain and Risk for Orbital Spread related to acute pansinusitis",
            "Resolution of periorbital edema, intact visual acuity/EOMs, and afebrile recovery",
            "Check visual acuity & extraocular movements q8h, administer steam inhalation, monitor fever & periorbital swelling.",
            "98.0", "101.4", 76, 102, 108, 132, 68, 84, 97, 99, 16, 20,
            "Acute Bacterial Pansinusitis with Preseptal Cellulitis (Resolved)",
            "Admitted with severe facial headache, purulent rhinorrhea, and right periorbital swelling. CT excluded orbital abscess. Treated with IV Ceftriaxone, oral Azithromycin, and steam inhalation; swelling and fever resolved completely.",
            "IV Antibiotic Therapy and Steam Inhalation Decongestion",
            "IMPROVED",
            "Tab. Augmentin 625 Duo BD x 5 days, Saline Nasal Spray TDS, Tab. Pan 40 OD",
            "Steam inhalation BD, adequate hydration, avoid dusty/cold exposure.",
            "Review in ENT OPD after 5 days.",
            5
        );
        addThreeShiftDays(ent4, 5, new String[][]{
            {"Day 1: Severe frontal headache, nasal congestion, fever, and right eyelid swelling since 2 days.",
             "Temp 101.0 F, periorbital edema/erythema right eye, EOMs full, vision intact, maxillary sinus tenderness.",
             "Acute Bacterial Sinusitis with Preseptal Cellulitis.",
             "Send CBC, ESR, CT Brain/PNS, Blood Glucose; start IV Monocef + Azithral & steam inhalation.",
             "Inj Monocef 1g IV BD, Tab Azithral 500 OD, Tab Dolo 650 BD, Tab Pan 40 OD"},
            {"Day 2: Headache less intense, eyelid swelling slightly softer, vision normal.",
             "Temp 99.6 F, EOMs painless and full, nasal discharge draining.",
             "Good initial response; no orbital involvement on CT.",
             "Continue IV antibiotics and BD steam inhalation.",
             "Continue Inj Monocef, Azithral, Dolo 650"},
            {"Day 3: Afebrile today, periorbital redness faded significantly.",
             "Temp 98.4 F, eye opening normal, sinus tenderness minimal.",
             "Cellulitis resolving well.",
             "Continue IV antibiotics, encourage warm fluids.",
             "Inj Monocef 1g IV BD, Tab Azithral 500 OD, Tab Pan 40 OD"},
            {"Day 4: Facial pain resolved, breathing freely through nose.",
             "Vitals normal, periorbital edema resolved.",
             "Near-complete clinical resolution.",
             "Plan discharge on Day 5.",
             "Inj Monocef 1g IV BD, Tab Azithral 500 OD, Tab Pan 40 OD"},
            {"Day 5: Asymptomatic, normal vision, no headache.",
             "Vitals stable, ENT exam normal.",
             "Recovered; fit for discharge.",
             "Discharge with oral Augmentin and nasal care.",
             "Discharge medications as advised."}
        }, "CARE", "Visual/EOM Check & Steam Inhalation");
        addLabInv(ent4, "HEM001", 1, "STAT", "Assess leukocytosis",
            "WBC 13,800/uL.",
            Arrays.asList(paramOverride("HEM001", "CBC-WBC", "13800", "HIGH", "Acute bacterial sinusitis")));
        addLabInv(ent4, "HEM003", 1, "ROUTINE", "Inflammatory marker", "Elevated ESR.", List.of());
        addRadInv(ent4, "RAD-CT-BRAIN", 1, "STAT", "Rule out intracranial or orbital abscess");
        addLabInv(ent4, "BIO004", 1, "ROUTINE", "Exclude underlying diabetes", "Normal glucose.", List.of());
        addMed(ent4, "Monocef 1g Injection", "1g", "IV", "BD", "08:00,20:00", 1, 4, "IV cephalosporin coverage");
        addMed(ent4, "Azithral 500", "500mg", "ORAL", "OD", "09:00", 1, 5, "After breakfast");
        addMed(ent4, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "BD", "08:00,20:00", 1, 4, "For sinus headache & fever");
        addMed(ent4, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 5, "Before breakfast");
        addServiceProc(ent4, "PROC-NEB", "Nebulization Session", 1, true, 2, "Medicated steam / nasal nebulization");
        list.add(ent4);

        // 3.5 Severe Epistaxis with Hypertension -> Nasal Packing (2-4 days)
        ClinicalModelCaseSheet ent5 = baseSheet(
            "CS-ENT-005", "Severe Epistaxis with Hypertension (Nasal Packing)", "R04.0", "ENT", "EMERGENCY",
            true, 35, 80, true, 35, 80, 2, 4, "LOW_SALT",
            "Risk for Hypovolemia and Recurrent Bleeding related to epistaxis and elevated blood pressure",
            "Complete hemostasis after nasal pack removal and BP maintained < 140/90 mmHg",
            "Monitor BP q4h, observe throat for post-nasal drip of blood, maintain sitting/semi-Fowler position, low-salt diet.",
            "97.6", "98.8", 74, 102, 130, 164, 82, 98, 96, 99, 16, 20,
            "Anterior Epistaxis Secondary to Hypertension (Controlled)",
            "Admitted via emergency with active bilateral nasal bleed and BP 164/96 mmHg. Anterior nasal packing done with Tranexamic acid and antihypertensive therapy. BP stabilized and nasal packs removed on Day 2 without re-bleed.",
            "Bilateral Anterior Nasal Packing and Pack Removal",
            "STABLE",
            "Tab. Amlodipine 5mg OD, Tab. Augmentin 625 Duo BD x 4 days, Tab. Pan 40 OD, Nasal Saline Drops",
            "Low-salt diet, avoid straining, heavy lifting, or nose picking; regular BP monitoring.",
            "Follow up in ENT & General Medicine OPD after 5 days with BP chart.",
            5
        );
        addThreeShiftDays(ent5, 4, new String[][]{
            {"Day 1: Sudden profuse epistaxis from Little's area; anterior nasal packing performed in ER.",
             "BP 162/94 mmHg on admission, pack in situ, no active posterior trickle.",
             "Severe Epistaxis with Accelerated Hypertension.",
             "Give IV/oral Tranexamic acid, start Tab Amlodipine 5mg OD, send CBC, Blood Group, Cross-match, KFT, ECG.",
             "Inj/Tab Tranexamic Acid 500mg TDS, Tab Augmentin 625 BD, Tab Amlodipine 5mg OD, Tab Pan 40 OD"},
            {"Day 2: No fresh bleeding overnight, BP improved to 136/84 mmHg.",
             "Vitals stable, anterior nasal packs dry.",
             "Hemostasis achieved; BP controlled.",
             "Continue antihypertensive & antibiotic; plan pack removal tomorrow.",
             "Continue Tranexamic Acid, Augmentin, Amlodipine, Pan 40"},
            {"Day 3: Nasal packs removed gently; no re-bleeding observed over 6 hours.",
             "BP 132/80 mmHg, nasal mucosa intact with mild crusting.",
             "Successful pack removal; stable hemodynamics.",
             "Stop Tranexamic acid, continue Amlodipine & oral hygiene.",
             "Tab Augmentin 625 BD, Tab Amlodipine 5mg OD, Tab Pan 40 OD"},
            {"Day 4: No epistaxis, comfortable, BP well controlled.",
             "BP 128/80 mmHg, vitals normal.",
             "Fit for discharge.",
             "Discharge with low-salt diet advice and BP monitoring.",
             "Discharge medications as advised."}
        }, "VITALS", "BP Monitoring & Post-Nasal Bleed Watch");
        addLabInv(ent5, "HEM001", 1, "STAT", "Assess blood loss / Hemoglobin",
            "Mild post-bleed anemia (Hb 9.8 g/dL).",
            Arrays.asList(paramOverride("HEM001", "CBC-HB", "9.8", "LOW", "Acute blood loss")));
        addLabInv(ent5, "BBK001", 1, "STAT", "Blood group typing", "Grouped.", List.of());
        addLabInv(ent5, "BBK002", 1, "STAT", "Cross match standby", "Cross-match compatible.", List.of());
        addLabInv(ent5, "BIO002", 1, "ROUTINE", "Rule out hypertensive nephropathy", "Normal renal function.", List.of());
        addRadInv(ent5, "PROC-ECG", 1, "ROUTINE", "Screen hypertensive LVH/ischemia");
        addMed(ent5, "Tranexamic Acid 500mg", "500mg", "ORAL", "TDS", "08:00,14:00,20:00", 1, 3, "Antifibrinolytic hemostasis");
        addMed(ent5, "Augmentin 625 Duo", "625mg", "ORAL", "BD", "08:00,20:00", 1, 4, "Prevent sinusitis while packed");
        addMed(ent5, "Amlodipine 5mg", "5mg", "ORAL", "OD", "08:00", 1, 4, "Antihypertensive control");
        addMed(ent5, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 4, "Before breakfast");
        addServiceProc(ent5, "PROC-DRESS", "Wound Dressing & Nursing Care", 1, false, 1, "Anterior nasal packing & Day 3 pack removal");
        list.add(ent5);

        return list;
    }

    // =========================================================================
    // 4. GYNAECOLOGY / OBST & GYNAEC (5 Case Sheets)
    // =========================================================================

    private List<ClinicalModelCaseSheet> buildGynaecologySheets() {
        List<ClinicalModelCaseSheet> list = new ArrayList<>();

        // 4.1 AUB / Fibroid Uterus -> Total Abdominal Hysterectomy (4-5 days, Female)
        ClinicalModelCaseSheet obg1 = baseSheet(
            "CS-OBG-001", "Abnormal Uterine Bleeding / Fibroid Uterus (TAH)", "N93.9", "Obst & Gynaec", "NORMAL",
            false, 0, 0, true, 35, 58, 4, 5, "HIGH_PROTEIN",
            "Acute Post-operative Pain and Risk for Anemia/Infection post Abdominal Hysterectomy",
            "Hemodynamic stability, Hb restoration, clean Pfannenstiel incision, and normal voiding post Foley removal",
            "Monitor Foley urine output q4h, inspect abdominal dressing & pad soakage, early ambulation, transfusion monitoring if PRBC given.",
            "97.6", "99.4", 72, 98, 104, 130, 66, 84, 96, 99, 16, 20,
            "Fibroid Uterus with AUB - S/P Total Abdominal Hysterectomy",
            "Admitted with menorrhagia and anemia (Hb 8.6 g/dL) secondary to uterine leiomyoma. Cross-matched 1 unit PRBC and underwent Total Abdominal Hysterectomy under spinal/GA. Foley removed on POD-2; recovery was uneventful.",
            "Total Abdominal Hysterectomy (TAH)",
            "RECOVERED",
            "Tab. Augmentin 625 Duo BD x 5 days, Tab. Dolo 650 TDS x 4 days, Cap. Autrin (Iron+Folic) OD x 30 days, Tab. Pan 40 OD",
            "High-protein diet, avoid lifting heavy weights or strenuous activity for 6 weeks.",
            "Review in Gynaecology OPD on Day 7 for suture removal and histopathology report.",
            7
        );
        addThreeShiftDays(obg1, 5, new String[][]{
            {"Day 1: Heavy menstrual bleeding & pelvic pressure; underwent Total Abdominal Hysterectomy.",
             "Vitals stable, Foley draining clear urine, abdominal dressing dry, minimal vaginal spotting.",
             "POD-0 S/P Total Abdominal Hysterectomy.",
             "NPO 6 hrs post-op, IV antibiotics, monitor urine output & PRBC transfusion, send specimen for biopsy.",
             "Inj Monocef 1g IV BD, Inj Metronidazole 500mg IV TDS, Tab Pan 40 OD"},
            {"Day 2: Mild lower abdominal pain, tolerating oral liquids, passing flatus.",
             "Afebrile, dressing clean, Foley catheter patent with good urine output.",
             "POD-1 satisfactory post-op course.",
             "Start soft high-protein diet, encourage leg exercises & ambulation.",
             "Inj Monocef 1g IV BD, Inj Metronidazole 500mg TDS, Tab Dolo 650 TDS"},
            {"Day 3: Foley catheter removed in morning; voided spontaneously without difficulty.",
             "Vitals normal, abdomen soft, surgical wound dry.",
             "POD-2 uncomplicated recovery.",
             "Dress surgical incision, stop IV metronidazole, continue oral diet.",
             "Inj Monocef 1g IV BD, Tab Dolo 650 TDS, Tab Pan 40 OD"},
            {"Day 4: Walking comfortably in ward, good appetite, normal bowel movement.",
             "Afebrile, clean healing incision, no vaginal discharge.",
             "POD-3 stable recovery.",
             "Plan discharge tomorrow; review iron supplementation.",
             "Tab Dolo 650 TDS, Tab Pan 40 OD"},
            {"Day 5: Asymptomatic, ambulant, pain-free.",
             "Vitals normal, wound healthy and dry.",
             "POD-4 fit for discharge.",
             "Discharge with oral hematinics and Day 7 suture removal.",
             "Discharge medications as advised."}
        }, "PROCEDURE", "Post-Hysterectomy Foley, Dressing & Pad Watch");
        addLabInv(obg1, "HEM001", 1, "STAT", "Assess anemia in AUB",
            "Microcytic anemia (Hb 8.6 g/dL).",
            Arrays.asList(paramOverride("HEM001", "CBC-HB", "8.6", "LOW", "Chronic menorrhagia")));
        addRadInv(obg1, "RAD-USG-ABD", 1, "STAT", "Confirm uterine leiomyoma size & adnexa");
        addLabInv(obg1, "BBK001", 1, "STAT", "Blood grouping", "Documented.", List.of());
        addLabInv(obg1, "BBK002", 1, "STAT", "Pre-op cross-match", "Compatible.", List.of());
        addBloodInv(obg1, "PRBC", "AUTO", 1, 1, "ROUTINE", "Pre/peri-operative correction of Hb 8.6 g/dL");
        addDescriptiveInv(obg1, "HIS001", 2, "ROUTINE", "Uterus & fibroid histopathology",
            "Sections from myometrial nodule show interlacing bundles of benign smooth muscle cells; endometrium in proliferative phase.",
            "Benign Uterine Leiomyoma with Proliferative Endometrium.",
            "No atypia or malignancy seen.");
        addMed(obg1, "Monocef 1g Injection", "1g", "IV", "BD", "08:00,20:00", 1, 3, "Post-op antibiotic coverage");
        addMed(obg1, "Metronidazole 500mg Inj", "500mg", "IV", "TDS", "08:00,14:00,20:00", 1, 3, "Pelvic anaerobic coverage");
        addMed(obg1, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "TDS", "08:00,14:00,20:00", 2, 4, "Post-op pain relief");
        addMed(obg1, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 5, "Before breakfast");
        addCustomProc(obg1, "Total Abdominal Hysterectomy", 1, false, 1, "TAH under anesthesia");
        addServiceProc(obg1, "PROC-DRESS", "Wound Dressing & Nursing Care", 2, true, 1, "Abdominal incision dressing & Foley care");
        list.add(obg1);

        // 4.2 Normal Vaginal Delivery (2-3 days, Female)
        ClinicalModelCaseSheet obg2 = baseSheet(
            "CS-OBG-002", "Normal Vaginal Delivery (Term Primigravida)", "O80", "Obst & Gynaec", "NORMAL",
            false, 0, 0, true, 18, 42, 2, 3, "HIGH_PROTEIN",
            "Postpartum Recovery, Perineal Discomfort, and Lactation Initiation",
            "Well-contracted uterus, normal lochia, clean episiotomy, and successful breastfeeding establishment",
            "Monitor fundal height & lochia q4h, sitz bath & episiotomy care, assist mother with breastfeeding positioning.",
            "97.6", "99.0", 70, 94, 106, 128, 66, 82, 97, 99, 16, 20,
            "Term Primigravida - Delivered Live Baby by Normal Vaginal Delivery",
            "Admitted in active labor at 39 weeks gestation. Delivered a healthy term baby via Normal Vaginal Delivery with right mediolateral episiotomy. Postpartum uterus well contracted, lochia normal, and exclusive breastfeeding established.",
            "Normal Vaginal Delivery with Episiotomy & Repair",
            "RECOVERED",
            "Tab. Augmentin 625 Duo BD x 5 days, Tab. Dolo 650 BD x 3 days, Tab. Iron + Folic Acid OD x 90 days, Tab. Calcium + Vit D3 OD",
            "High-protein lactating mother diet, plenty of fluids, sitz bath BD for episiotomy comfort, exclusive breastfeeding.",
            "Review in OBG Postnatal Clinic after 7 days (with baby for immunization check).",
            7
        );
        addThreeShiftDays(obg2, 3, new String[][]{
            {"Day 1: Delivered term live baby vaginally with episiotomy; mild perineal soreness, bonding well with baby.",
             "Uterus well contracted below umbilicus, lochia rubra normal, episiotomy intact without hematoma.",
             "Postnatal Day 0/1 following Normal Vaginal Delivery.",
             "Monitor uterine tone & lochia, start oral antibiotics/analgesics, initiate early breastfeeding.",
             "Tab Augmentin 625 BD, Tab Dolo 650 BD, Tab Iron+Folic Acid OD, Tab Calcium+Vit D3 OD"},
            {"Day 2: Episiotomy pain mild, voiding and passing stools comfortably, lactating well.",
             "Afebrile, breasts soft/milk let-down started, episiotomy clean and healing.",
             "Postnatal Day 2 healthy mother & baby.",
             "Continue postnatal supplements, sitz bath care, reinforce newborn feeding cues.",
             "Continue Augmentin, Dolo 650, Iron, Calcium"},
            {"Day 3: Ambulant, feeding baby exclusively on demand, good appetite.",
             "Vitals normal, uterus involuting well, episiotomy dry.",
             "Fit for postnatal discharge.",
             "Discharge with 7-day postnatal & pediatric follow-up.",
             "Discharge medications as advised."}
        }, "CARE", "Postnatal Fundal Check, Lochia & Lactation Care");
        addLabInv(obg2, "HEM001", 1, "STAT", "Admission/Postpartum CBC", "Hb 11.4 g/dL, normal platelets.",
            Arrays.asList(paramOverride("HEM001", "CBC-HB", "11.4", "LOW", "Postpartum physiological")));
        addLabInv(obg2, "BBK001", 1, "STAT", "Maternal blood grouping", "Documented.", List.of());
        addLabInv(obg2, "SER003", 1, "ROUTINE", "Maternal HBsAg check", "Non-reactive.", List.of());
        addLabInv(obg2, "CPH001", 1, "ROUTINE", "Screen urinary infection", "Normal urine.", List.of());
        addMed(obg2, "Augmentin 625 Duo", "625mg", "ORAL", "BD", "08:00,20:00", 1, 3, "Episiotomy infection prophylaxis");
        addMed(obg2, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "BD", "08:00,20:00", 1, 3, "Safe during lactation");
        addMed(obg2, "Iron + Folic Acid Tab", "1 Tab", "ORAL", "OD", "14:00", 1, 3, "Postpartum hematinic");
        addMed(obg2, "Calcium + Vitamin D3 Tab", "500mg", "ORAL", "OD", "10:00", 1, 3, "Lactation bone support");
        addServiceProc(obg2, "PROC-DRESS", "Wound Dressing & Nursing Care", 1, true, 1, "Perineal hygiene & episiotomy care");
        list.add(obg2);

        // 4.3 Lower Segment Caesarean Section (LSCS) (4-5 days, Female)
        ClinicalModelCaseSheet obg3 = baseSheet(
            "CS-OBG-003", "Lower Segment Caesarean Section (LSCS)", "O82", "Obst & Gynaec", "EMERGENCY",
            false, 0, 0, true, 18, 42, 4, 5, "HIGH_PROTEIN",
            "Acute Post-Caesarean Pain and Lactation Support",
            "Well-contracted uterus, clean Pfannenstiel scar, normal voiding, and established breastfeeding",
            "Monitor fundal tone & lochia q4h, Foley output charting, inspect abdominal dressing, assist with breastfeeding.",
            "97.6", "99.4", 72, 98, 106, 132, 66, 84, 96, 99, 16, 20,
            "Term Pregnancy with CPD - S/P Emergency LSCS",
            "Admitted with cephalo-pelvic disproportion and underwent emergency LSCS under spinal anesthesia. Delivered healthy term baby. Post-operative course was smooth; Foley removed on POD-1/2 and patient mobilized early with established lactation.",
            "Lower Segment Caesarean Section (LSCS)",
            "RECOVERED",
            "Tab. Augmentin 625 Duo BD x 5 days, Tab. Dolo 650 TDS x 4 days, Tab. Iron + Folic Acid OD, Tab. Calcium OD",
            "High-protein lactating diet, avoid heavy lifting for 6 weeks, keep LSCS incision dry.",
            "Review in OBG OPD on Day 7 for suture/staple removal.",
            7
        );
        addThreeShiftDays(obg3, 5, new String[][]{
            {"Day 1: Underwent emergency LSCS under spinal anesthesia; baby cried immediately, mother awake and stable.",
             "Uterus contracted, lochia normal, dressing dry, Foley draining clear urine.",
             "POD-0 S/P LSCS.",
             "Flat 6 hrs post spinal, IV antibiotics, analgesia, monitor lochia & urine output.",
             "Inj Monocef 1g IV BD, Inj Metronidazole 500mg IV TDS, Tab Pan 40 OD"},
            {"Day 2: Foley removed, passed urine normally, started oral liquids & soft diet, breastfeeding initiated.",
             "Afebrile, abdomen soft, dressing clean, bowel sounds present.",
             "POD-1 smooth post-LSCS recovery.",
             "Encourage ambulation, switch to oral pain relief, assist lactation.",
             "Inj Monocef 1g IV BD, Inj Metronidazole 500mg TDS, Tab Dolo 650 TDS"},
            {"Day 3: Pain mild, walking comfortably, good milk flow, passing stools.",
             "Vitals normal, wound dressing dry.",
             "POD-2 healthy progression.",
             "Inspect LSCS incision, step down IV meds.",
             "Inj Monocef 1g IV BD, Tab Dolo 650 TDS, Tab Pan 40 OD"},
            {"Day 4: Feeling energetic, exclusively breastfeeding baby.",
             "Vitals normal, incision clean and dry.",
             "POD-3 ready for discharge planning.",
             "Reinforce wound hygiene and postnatal nutrition.",
             "Tab Dolo 650 TDS, Tab Pan 40 OD"},
            {"Day 5: Comfortable, pain-free, baby feeding well.",
             "Vitals stable, clean healing scar.",
             "POD-4 fit for discharge.",
             "Discharge with Day 7 suture-removal appointment.",
             "Discharge medications as advised."}
        }, "PROCEDURE", "Post-LSCS Uterine Tone, Foley & Dressing Care");
        addLabInv(obg3, "HEM001", 1, "STAT", "Pre/Post-LSCS CBC", "Hb 11.0 g/dL, platelets normal.",
            Arrays.asList(paramOverride("HEM001", "CBC-HB", "11.0", "LOW", "Peripartum")));
        addLabInv(obg3, "BBK001", 1, "STAT", "Blood grouping", "Documented.", List.of());
        addLabInv(obg3, "BBK002", 1, "STAT", "Cross match standby", "Ready.", List.of());
        addLabInv(obg3, "CPH001", 1, "ROUTINE", "Routine urinalysis", "Normal.", List.of());
        addRadInv(obg3, "RAD-USG-ABD", 1, "STAT", "Obstetric Doppler/pelvis evaluation");
        addMed(obg3, "Monocef 1g Injection", "1g", "IV", "BD", "08:00,20:00", 1, 3, "Post-LSCS antibiotic");
        addMed(obg3, "Metronidazole 500mg Inj", "500mg", "IV", "TDS", "08:00,14:00,20:00", 1, 2, "Anaerobic prophylaxis");
        addMed(obg3, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "TDS", "08:00,14:00,20:00", 2, 4, "Safe post-LSCS analgesia");
        addMed(obg3, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 5, "Before breakfast");
        addCustomProc(obg3, "LSCS Surgery", 1, false, 1, "Lower segment caesarean section under spinal anesthesia");
        addServiceProc(obg3, "PROC-DRESS", "Wound Dressing & Nursing Care", 2, true, 1, "Pfannenstiel incision sterile dressing");
        list.add(obg3);

        // 4.4 Pelvic Inflammatory Disease (PID) (3-4 days, Female)
        ClinicalModelCaseSheet obg4 = baseSheet(
            "CS-OBG-004", "Pelvic Inflammatory Disease (PID)", "N73.9", "Obst & Gynaec", "NORMAL",
            false, 0, 0, true, 18, 50, 3, 4, "NORMAL",
            "Acute Pelvic Pain and Hyperthermia related to upper genital tract infection",
            "Resolution of lower abdominal pain, fever, and cervical motion tenderness",
            "Monitor temperature q6h, maintain hydration, track pelvic pain score and vaginal discharge.",
            "98.0", "101.2", 76, 100, 104, 128, 66, 82, 97, 99, 16, 20,
            "Acute Pelvic Inflammatory Disease (Improved)",
            "Admitted with lower abdominal pain, fever, and mucopurulent discharge. USG ruled out tubo-ovarian abscess. Treated with IV Ceftriaxone, oral Azithromycin, and Metronidazole with rapid symptom relief.",
            "IV Antibiotic & Supportive Hydration Therapy",
            "IMPROVED",
            "Tab. Doxycycline 100mg BD x 10 days, Tab. Metronidazole 400mg BD x 7 days, Tab. Pan 40 OD",
            "Balanced nutritious diet, maintain pelvic hygiene, partner treatment/counseling advised.",
            "Review in Gynaecology OPD after 7 days.",
            7
        );
        addThreeShiftDays(obg4, 4, new String[][]{
            {"Day 1: Lower abdominal pain for 3 days, low-grade fever, abnormal vaginal discharge.",
             "Temp 100.8 F, bilateral lower quadrant tenderness, cervical motion tenderness positive.",
             "Acute Pelvic Inflammatory Disease.",
             "Send CBC, ESR, Urine Routine, Urine Culture, USG Pelvis; start triple antibiotic therapy.",
             "Inj Monocef 1g IV BD, Tab Azithral 500 OD, Tab Metronidazole 400 BD, Tab Dolo 650 BD, Tab Pan 40 OD"},
            {"Day 2: Pelvic pain reduced, fever subsided, tolerating oral diet well.",
             "Temp 98.8 F, abdominal tenderness milder.",
             "Responding well to antibiotic regimen.",
             "Continue antibiotics, encourage oral fluids.",
             "Continue Monocef, Azithral, Metronidazole, Pan 40"},
            {"Day 3: Minimal discomfort, afebrile, discharge decreased.",
             "Vitals normal, USG shows no abscess.",
             "Clinical improvement sustained.",
             "Plan discharge tomorrow on oral completion therapy.",
             "Inj Monocef 1g IV BD, Tab Azithral 500 OD, Tab Metronidazole 400 BD"},
            {"Day 4: Pain-free, afebrile > 48 hrs.",
             "Vitals stable, abdomen soft and non-tender.",
             "Recovered; fit for discharge.",
             "Discharge with full oral antibiotic course.",
             "Discharge medications as advised."}
        }, "CARE", "Pelvic Pain Chart & Antibiotic Administration");
        addLabInv(obg4, "HEM001", 1, "STAT", "Check leukocytosis",
            "WBC 13,600/uL.",
            Arrays.asList(paramOverride("HEM001", "CBC-WBC", "13600", "HIGH", "Pelvic infection")));
        addLabInv(obg4, "HEM003", 1, "ROUTINE", "Inflammatory marker", "Elevated ESR.", List.of());
        addLabInv(obg4, "CPH001", 1, "ROUTINE", "Rule out concurrent UTI", "Normal.", List.of());
        addCultureInv(obg4, "MIC001", 1, "ROUTINE", "Urine culture screen",
            "No pathogenic organism isolated", "< 1,000 CFU/mL",
            "Sterile urine culture.");
        addRadInv(obg4, "RAD-USG-ABD", 1, "STAT", "Rule out tubo-ovarian abscess / ectopic");
        addMed(obg4, "Monocef 1g Injection", "1g", "IV", "BD", "08:00,20:00", 1, 3, "Broad-spectrum PID coverage");
        addMed(obg4, "Azithral 500", "500mg", "ORAL", "OD", "09:00", 1, 3, "Atypical coverage");
        addMed(obg4, "Metronidazole 400mg", "400mg", "ORAL", "BD", "08:00,20:00", 1, 4, "Anaerobic coverage");
        addMed(obg4, "Dolo 650 (Paracetamol)", "650mg", "ORAL", "BD", "08:00,20:00", 1, 3, "Analgesia");
        addMed(obg4, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 4, "Before breakfast");
        addServiceProc(obg4, "MISC-IV", "IV Cannulation & Fluids", 1, false, 1, "IV line for antibiotic therapy");
        list.add(obg4);

        // 4.5 Hyperemesis Gravidarum (2-4 days, Female)
        ClinicalModelCaseSheet obg5 = baseSheet(
            "CS-OBG-005", "Hyperemesis Gravidarum (First Trimester)", "O21.0", "Obst & Gynaec", "NORMAL",
            false, 0, 0, true, 18, 40, 2, 4, "SOFT",
            "Fluid Volume Deficit and Imbalanced Nutrition related to intractable pregnancy vomiting",
            "Cessation of vomiting, negative urine ketones, and tolerance of small frequent oral meals",
            "Strict I/O charting, monitor urine ketones daily, offer small dry bland snacks once nausea settles.",
            "97.4", "98.8", 76, 102, 98, 122, 62, 78, 97, 99, 16, 20,
            "Hyperemesis Gravidarum (8-10 Weeks Gestation) - Stabilized",
            "Admitted with persistent vomiting and ketonuria in first trimester. USG confirmed viable single intrauterine pregnancy. Rehydrated with IV Normal Saline, IV Ondansetron, and oral Doxylamine-Pyridoxine; vomiting resolved and oral intake restored.",
            "IV Rehydration and Antiemetic Stabilization",
            "IMPROVED",
            "Tab. Doxylamine + Pyridoxine BD, Tab. Folic Acid 5mg OD, Tab. Pan 40 OD",
            "Small frequent dry meals (crackers, toast, bland food), avoid strong odors/greasy foods, sip fluids between meals.",
            "Review in Antenatal OPD after 1 week.",
            7
        );
        addThreeShiftDays(obg5, 4, new String[][]{
            {"Day 1: Persistent vomiting (8-10 times/day) for 3 days, unable to retain fluids, mild dizziness.",
             "Mild dehydration, BP 102/66 mmHg, pulse 98/min, urine ketones positive.",
             "Hyperemesis Gravidarum with dehydration.",
             "IV NS 500ml BD, IV Emeset 4mg TDS, send Urine Routine, CBC, KFT, LFT, USG Pelvis.",
             "IV NS 500ml BD, Inj Emeset 4mg IV TDS, Tab Pan 40 OD"},
            {"Day 2: Nausea much improved, only 1 episode vomiting overnight, tolerating oral sips.",
             "Hydration better, BP 110/72 mmHg, urine output adequate.",
             "Responding to IV antiemetics and rehydration.",
             "Start small bland feeds and oral Doxylamine + Pyridoxine BD.",
             "Inj Emeset 4mg IV BD, Tab Doxylamine+Pyridoxine BD, IV NS, Tab Pan 40 OD"},
            {"Day 3: No vomiting for 24 hours, tolerating soft small meals well.",
             "Vitals normal, hydrated, comfortable.",
             "Hydration & nutrition restored.",
             "Stop IV fluids, observe on oral antiemetics.",
             "Tab Doxylamine+Pyridoxine BD, Tab Pan 40 OD"},
            {"Day 4: Tolerating oral diet comfortably, no nausea.",
             "Vitals stable, USG confirmed healthy live IUP.",
             "Fit for discharge.",
             "Discharge with antenatal dietary counseling and 7-day OPD review.",
             "Discharge medications as advised."}
        }, "CARE", "Hydration, I/O & Emesis Monitoring");
        addLabInv(obg5, "CPH001", 1, "STAT", "Check urine ketones & dehydration",
            "Concentrated amber urine.",
            Arrays.asList(paramOverride("CPH001", "URN-COL", "Amber", "ABNORMAL", "Dehydration")));
        addLabInv(obg5, "HEM001", 1, "ROUTINE", "Baseline antenatal CBC", "Normal counts.", List.of());
        addLabInv(obg5, "BIO002", 1, "ROUTINE", "Check renal parameters", "Normal KFT.", List.of());
        addLabInv(obg5, "BIO001", 1, "ROUTINE", "Exclude hyperemesis hepatic dysfunction", "Normal LFT.", List.of());
        addRadInv(obg5, "RAD-USG-ABD", 1, "ROUTINE", "Confirm viable IUP & exclude molar/multiple gestation");
        addMed(obg5, "Emeset 4mg Inj", "4mg", "IV", "TDS", "08:00,14:00,20:00", 1, 3, "IV antiemetic therapy");
        addMed(obg5, "Normal Saline 0.9% 500ml", "500ml", "IV", "BD", "08:00,20:00", 1, 2, "Correct dehydration");
        addMed(obg5, "Doxylamine + Pyridoxine", "10mg+10mg", "ORAL", "BD", "08:00,20:00", 2, 3, "Maintenance pregnancy antiemetic");
        addMed(obg5, "Pan 40", "40mg", "ORAL", "OD", "07:30", 1, 4, "Before breakfast");
        addServiceProc(obg5, "MISC-IV", "IV Cannulation & Fluids", 1, true, 1, "IV hydration and strict I/O monitoring");
        list.add(obg5);

        return list;
    }

    // =========================================================================
    // 5. PAEDIATRICS (5 Case Sheets)
    // =========================================================================

    private List<ClinicalModelCaseSheet> buildPaediatricsSheets() {
        List<ClinicalModelCaseSheet> list = new ArrayList<>();

        // 5.1 Acute Bronchiolitis / Childhood Pneumonia (3-5 days)
        ClinicalModelCaseSheet ped1 = baseSheet(
            "CS-PED-001", "Acute Bronchiolitis / Childhood Pneumonia", "J21.9", "Pediatrics", "NORMAL",
            true, 0, 12, true, 0, 12, 3, 5, "SOFT",
            "Ineffective Airway Clearance and Impaired Gas Exchange in pediatric lower respiratory infection",
            "Maintain SpO2 >= 96% on room air, reduced tachypnea, and good oral feeding",
            "Monitor SpO2 & RR q4h, gentle nasal suctioning before feeds, nebulization TDS, keep head slightly elevated.",
            "98.0", "101.4", 98, 134, 88, 108, 56, 70, 93, 99, 24, 38,
            "Acute Bronchiolitis / Lower Respiratory Tract Infection (Resolved)",
            "Child admitted with cough, wheeze, fever, and mild tachypnea. Managed with bronchodilator/saline nebulization, weight-based IV antibiotics, antipyretics, and supportive humidification. SpO2 normalized on room air and feeding improved.",
            "Nebulization Therapy and Supportive Oxygenation",
            "IMPROVED",
            "Syp. Augmentin Duo 5ml BD x 5 days, Syp. Ascoril LS 5ml TDS x 5 days, Syp. Paracetamol 5ml SOS",
            "Warm soft feeds in small portions, keep child away from smoke/dust, maintain hydration.",
            "Review in Pediatrics OPD after 5 days; return immediately if fast breathing or poor feeding recurs.",
            5
        );
        addThreeShiftDays(ped1, 5, new String[][]{
            {"Day 1: Cough, fast breathing, mild fever, and reduced oral intake since 2 days.",
             "Temp 100.8 F, RR 36/min, SpO2 94% RA, bilateral wheeze & fine crepitations.",
             "Acute Bronchiolitis / Childhood LRTI.",
             "Send CBC, Chest X-Ray, Blood Glucose; start nebulization, weight-based Monocef & antipyretic.",
             "Inj Monocef (weight-based) IV BD, Syp Ascoril LS 5ml TDS, Syp Paracetamol 5ml TDS, Nebulization"},
            {"Day 2: Wheezing slightly less after nebulization, taking small feeds.",
             "Temp 99.6 F, RR 30/min, SpO2 96% RA, chest retractions minimal.",
             "Improving respiratory status.",
             "Continue nebulization & antibiotics, monitor SpO2 & hydration.",
             "Continue regimen"},
            {"Day 3: Afebrile, playful in bed, coughing less, feeding well.",
             "Temp 98.4 F, RR 26/min, SpO2 98% RA, air entry good.",
             "Clinical recovery progressing.",
             "Continue oral mucolytic & nebulization BD.",
             "Continue Monocef, Ascoril LS, Nebulization"},
            {"Day 4: Active, sleeping well at night, clear nasal breathing.",
             "Vitals normal for age, lungs clear except occasional transmitted sounds.",
             "LRTI nearly resolved.",
             "Plan discharge tomorrow on oral step-down.",
             "Inj Monocef IV BD, Syp Ascoril LS 5ml TDS"},
            {"Day 5: Playful, afebrile > 48 hours, feeding normally.",
             "SpO2 99% RA, chest clear.",
             "Fit for discharge.",
             "Discharge with warning signs counseling and Day 5 OPD review.",
             "Discharge medications as advised."}
        }, "CARE", "Pediatric SpO2, RR & Nebulization Care");
        addLabInv(ped1, "HEM001", 1, "STAT", "Check WBC count",
            "Mild leukocytosis (WBC 13,200/uL).",
            Arrays.asList(paramOverride("HEM001", "CBC-WBC", "13200", "HIGH", "Pediatric LRTI")));
        addRadInv(ped1, "RAD-XRAY", 1, "STAT", "Assess hyperinflation / patchy infiltrates");
        addLabInv(ped1, "BIO004", 1, "ROUTINE", "Rule out hypoglycemia with poor intake", "Normal blood sugar.", List.of());
        addMed(ped1, "Monocef 1g Injection", "50mg/kg", "IV", "BD", "08:00,20:00", 1, 4, "Weight-based pediatric IV dose");
        addMed(ped1, "Ascoril LS Syrup 100ml", "5ml", "ORAL", "TDS", "08:00,14:00,20:00", 1, 5, "Pediatric bronchodilator syrup");
        addMed(ped1, "Paracetamol Syrup 250mg/5ml", "5ml", "ORAL", "TDS", "08:00,14:00,20:00", 1, 3, "Weight-based antipyretic");
        addServiceProc(ped1, "PROC-NEB", "Nebulization Session", 1, true, 3, "3% Hypertonic saline / Salbutamol nebulization");
        list.add(ped1);

        // 5.2 Acute Gastroenteritis with Moderate Dehydration (2-3 days)
        ClinicalModelCaseSheet ped2 = baseSheet(
            "CS-PED-002", "Acute Gastroenteritis with Moderate Dehydration", "A09", "Pediatrics", "EMERGENCY",
            true, 1, 14, true, 1, 14, 2, 3, "LIQUID",
            "Fluid Volume Deficit and Electrolyte Imbalance related to pediatric diarrhea and vomiting",
            "Restore hydration, achieve formed stools, and maintain oral ORS/zinc intake",
            "Monitor weight, urine output/diaper count, sunken eyes/skin turgor, strict ORS & IV fluid charting.",
            "97.6", "99.8", 96, 128, 86, 106, 54, 70, 96, 99, 20, 28,
            "Acute Gastroenteritis with Moderate Dehydration (Rehydrated)",
            "Child admitted with watery diarrhea and vomiting with signs of moderate dehydration. Rehydrated with IV Normal Saline, antiemetic, oral Zinc, and ORS-probiotic therapy. Hydration restored and tolerating soft diet on discharge.",
            "IV Rehydration and Oral Rehydration Therapy (ORT)",
            "RECOVERED",
            "ORS Sachets (after each loose stool), Syp. Zinc Sulphate 20mg OD x 14 days, Probiotic Sachet BD x 5 days",
            "Continue age-appropriate soft diet (banana, curd rice, khichdi) and ORS; avoid sugary juices.",
            "Review in Pediatrics OPD after 3 days.",
            3
        );
        addThreeShiftDays(ped2, 3, new String[][]{
            {"Day 1: 7-8 watery loose stools and 4 vomiting episodes; irritable and thirsty.",
             "Dry lips, mildly sunken eyes, capillary refill < 2 sec, mild tachycardia.",
             "Acute Gastroenteritis with Moderate Dehydration.",
             "Start weight-based IV NS, Inj Emeset, oral Zinc + ORS; send CBC, Stool Routine, KFT, Blood Glucose.",
             "IV NS (weight-based) BD, Inj Emeset IV BD, Syp Zinc OD, ORS & Probiotic TDS"},
            {"Day 2: Vomiting stopped, stool frequency down to 2, child active and drinking ORS well.",
             "Moist mucosa, good urine output, afebrile.",
             "Rehydration achieved.",
             "Stop IV fluids, continue ORS, Zinc & soft diet.",
             "Syp Zinc 20mg OD, ORS & Probiotic TDS"},
            {"Day 3: Semi-formed stools, playful, normal appetite.",
             "Vitals normal, well hydrated.",
             "Recovered; fit for discharge.",
             "Discharge with 14-day Zinc course & mother education on ORS preparation.",
             "Discharge medications as advised."}
        }, "CARE", "Pediatric Hydration, Urine Output & ORS Chart");
        addLabInv(ped2, "HEM001", 1, "STAT", "Baseline CBC", "Mild hemoconcentration.", List.of());
        addLabInv(ped2, "CPH002", 1, "ROUTINE", "Stool microscopy", "Watery stool, occasional pus cells.", List.of());
        addLabInv(ped2, "BIO002", 1, "STAT", "Check urea/electrolytes", "Normal renal function.", List.of());
        addLabInv(ped2, "BIO004", 1, "STAT", "Rule out hypoglycemia", "Normal blood sugar.", List.of());
        addMed(ped2, "Normal Saline 0.9% 500ml", "250ml", "IV", "BD", "08:00,20:00", 1, 2, "Pediatric weight-based rehydration");
        addMed(ped2, "Emeset 4mg Inj", "2mg", "IV", "BD", "08:00,20:00", 1, 2, "0.15 mg/kg IV for vomiting");
        addMed(ped2, "Zinc Sulphate Syrup", "5ml", "ORAL", "OD", "10:00", 1, 3, "20mg elemental zinc daily");
        addMed(ped2, "ORS & Probiotic Sachet", "1 Sachet", "ORAL", "TDS", "08:00,14:00,20:00", 1, 3, "Dissolve in clean water");
        addServiceProc(ped2, "MISC-IV", "IV Cannulation & Fluids", 1, false, 1, "Pediatric IV access & I/O chart");
        list.add(ped2);

        // 5.3 Pediatric Febrile Seizures (Simple) (2-3 days)
        ClinicalModelCaseSheet ped3 = baseSheet(
            "CS-PED-003", "Pediatric Febrile Seizures (Simple)", "R56.00", "Pediatrics", "EMERGENCY",
            true, 0, 6, true, 0, 6, 2, 3, "SOFT",
            "Hyperthermia and Risk for Recurrent Seizures in early childhood",
            "Maintain afebrile state, zero seizure recurrence, and parent education on home fever management",
            "Monitor temp q4h, tepid sponging for temp > 100 F, keep bed rails padded, monitor neuro status/GCS.",
            "98.0", "101.8", 96, 132, 86, 104, 54, 68, 97, 99, 20, 28,
            "Simple Febrile Seizure Secondary to Upper Respiratory Viral Fever",
            "Child admitted following a brief (<5 min) generalized tonic-clonic seizure during a high fever spike. Neurologic exam was normal post-ictally. Managed with antipyretics, tepid sponging, and short-course oral Clobazam prophylaxis with no recurrence.",
            "Neurological Observation and Fever Control Protocol",
            "RECOVERED",
            "Syp. Paracetamol 5ml QID SOS for fever, Tab. Clobazam 5mg BD during febrile episodes (total 3 days)",
            "Soft diet, adequate hydration, dress lightly during fever, educate parents on recovery position.",
            "Review in Pediatrics OPD after 5 days.",
            5
        );
        addThreeShiftDays(ped3, 3, new String[][]{
            {"Day 1: One brief generalized seizure lasting 2 minutes at home with high fever (102 F); alert on arrival.",
             "Temp 101.2 F, mild pharyngeal congestion, conscious, playful, no focal neurological deficit or neck stiffness.",
             "Simple Febrile Seizure (viral URTI trigger).",
             "Control fever promptly, start Clobazam prophylaxis, send CBC, Blood Glucose, Urine Routine, KFT.",
             "Syp Paracetamol 5ml QID, Tab Clobazam 5mg BD, IV NS 250ml OD"},
            {"Day 2: No seizure recurrence, fever peaks much lower, active and eating well.",
             "Temp 98.8 F, neurologically intact, normal milestones.",
             "Stable post-febrile seizure observation.",
             "Continue antipyretic & Clobazam, counsel parents on fever action plan.",
             "Syp Paracetamol 5ml TDS, Tab Clobazam 5mg BD"},
            {"Day 3: Afebrile for 24 hrs, zero seizure episodes, cheerful.",
             "Vitals normal, neuro exam normal.",
             "Fit for discharge.",
             "Discharge with fever-prophylaxis counseling and Day 5 OPD follow-up.",
             "Discharge medications as advised."}
        }, "ASSESSMENT", "Neuro Observation & Tepid Sponging Protocol");
        addLabInv(ped3, "HEM001", 1, "STAT", "Exclude bacterial leukocytosis", "Mild viral lymphocytosis.", List.of());
        addLabInv(ped3, "BIO004", 1, "STAT", "Rule out hypoglycemia", "Normal blood sugar.", List.of());
        addLabInv(ped3, "CPH001", 1, "ROUTINE", "Screen silent pediatric UTI", "Normal urinalysis.", List.of());
        addLabInv(ped3, "BIO002", 1, "ROUTINE", "Check serum electrolytes/renal", "Normal.", List.of());
        addMed(ped3, "Paracetamol Syrup 250mg/5ml", "5ml", "ORAL", "QID", "06:00,12:00,18:00,22:00", 1, 3, "Strict fever control");
        addMed(ped3, "Clobazam 5mg", "2.5mg", "ORAL", "BD", "08:00,20:00", 1, 3, "Short febrile seizure prophylaxis");
        addMed(ped3, "Normal Saline 0.9% 500ml", "250ml", "IV", "OD", "10:00", 1, 1, "Initial hydration support");
        addServiceProc(ped3, "PROC-DRESS", "Wound Dressing & Nursing Care", 1, true, 1, "Tepid sponging & seizure-precaution nursing");
        list.add(ped3);

        // 5.4 Neonatal Hyperbilirubinemia / Jaundice (3-4 days)
        ClinicalModelCaseSheet ped4 = baseSheet(
            "CS-PED-004", "Neonatal Hyperbilirubinemia (Phototherapy)", "P59.9", "Pediatrics", "NORMAL",
            true, 0, 1, true, 0, 1, 3, 4, "NORMAL",
            "Neonatal Hyperbilirubinemia and Risk for Acute Bilirubin Encephalopathy",
            "Decrease serum total bilirubin below phototherapy threshold with normal feeding and weight gain",
            "Keep eye shield & diaper cover secure under phototherapy, turn baby q3h, monitor temp & wet diapers, promote 2-hourly breastfeeding.",
            "97.6", "99.0", 118, 148, 65, 85, 40, 55, 96, 99, 34, 48,
            "Neonatal Physiological / Breastfeeding Jaundice (Resolved)",
            "Neonate admitted on Day 4 of life with icterus up to thighs and Total Bilirubin 16.4 mg/dL. Managed with Double-Surface LED Phototherapy and frequent breastfeeding support. Repeat bilirubin dropped to 7.8 mg/dL prior to discharge.",
            "Double-Surface LED Phototherapy",
            "RECOVERED",
            "Vitamin D3 Drops 400 IU (0.5ml) OD daily",
            "Exclusive breastfeeding every 2-3 hours; expose baby to gentle morning sunlight; watch for adequate wet diapers (>6/day).",
            "Review in Neonatology / Pediatrics OPD after 48 hours for rebound bilirubin check & weight check.",
            2
        );
        addThreeShiftDays(ped4, 4, new String[][]{
            {"Day 1: Yellowish discoloration of face and trunk noticed by parents; sucking well.",
             "Active neonate, icterus Kramer Zone 3-4, normal tone & Moro reflex, temp 98.2 F.",
             "Neonatal Hyperbilirubinemia requiring phototherapy.",
             "Start Double-Surface LED Phototherapy with eye shields; send LFT (Bilirubin), Blood Group, CBC.",
             "Double-Surface Phototherapy continuous, Vit D3 drops 0.5ml OD"},
            {"Day 2: Feeding every 2 hrs, passing 7 wet diapers/day, icterus visibly lighter.",
             "Temp 98.4 F, good cry & tone, phototherapy uninterrupted except feeds.",
             "Good response to phototherapy.",
             "Continue phototherapy and breastfeeding encouragement.",
             "Continue Phototherapy & Vit D3 drops"},
            {"Day 3: Skin icterus significantly reduced, repeat Bilirubin 7.8 mg/dL (below threshold).",
             "Active, gaining weight, normal tone.",
             "Hyperbilirubinemia resolved; stop phototherapy.",
             "Observe off phototherapy for 12-24 hours for rebound check.",
             "Vit D3 drops 0.5ml OD"},
            {"Day 4: No rebound jaundice clinically, latching and feeding well.",
             "Vitals normal for neonate, healthy cry.",
             "Fit for discharge.",
             "Discharge with 48-hour follow-up for weight & bilirubin check.",
             "Discharge medications as advised."}
        }, "CARE", "Phototherapy Eye-Shield & Feeding Log");
        addLabInv(ped4, "BIO001", 1, "STAT", "Serum Total/Indirect Bilirubin",
            "Elevated Total Bilirubin (16.4 mg/dL) requiring phototherapy.",
            Arrays.asList(paramOverride("BIO001", "LFT-TBIL", "16.4", "CRITICAL_HIGH", "Neonatal hyperbilirubinemia")));
        addLabInv(ped4, "BBK001", 1, "STAT", "Rule out ABO/Rh incompatibility", "Blood group documented.", List.of());
        addLabInv(ped4, "HEM001", 1, "ROUTINE", "Check Hemoglobin / Hematocrit", "Normal neonatal counts.", List.of());
        addLabInv(ped4, "BIO001", 3, "STAT", "Confirm bilirubin decline below threshold",
            "Total Bilirubin decreased to 7.8 mg/dL.",
            Arrays.asList(paramOverride("BIO001", "LFT-TBIL", "7.8", "HIGH", "Safe post-phototherapy level")));
        addMed(ped4, "Vitamin D3 Drops", "0.5ml", "ORAL", "OD", "09:00", 1, 4, "400 IU daily neonatal supplement");
        addCustomProc(ped4, "Double Surface Phototherapy", 1, true, 1, "Continuous LED phototherapy with eye protection");
        list.add(ped4);

        // 5.5 Pediatric Dengue Fever (3-5 days)
        ClinicalModelCaseSheet ped5 = baseSheet(
            "CS-PED-005", "Pediatric Dengue Fever", "A90", "Pediatrics", "NORMAL",
            true, 2, 14, true, 2, 14, 3, 5, "SOFT",
            "Hyperthermia and Fluid Volume Deficit in pediatric dengue",
            "Afebrile recovery, stable hematocrit, and platelet recovery > 1,00,000/uL",
            "Monitor vitals & capillary refill q4h, strict I/O charting, watch for abdominal pain/persistent vomiting/bleeding.",
            "98.0", "101.6", 92, 126, 90, 114, 58, 74, 96, 99, 18, 26,
            "Pediatric Dengue Fever without Warning Signs (Recovered)",
            "Child admitted with high fever, rash, and thrombocytopenia (Platelet 82,000/uL). NS1 antigen reactive. Managed with weight-based IV fluids, Paracetamol syrup, and oral hydration. Platelets recovered to 1,24,000/uL and child remained afebrile.",
            "IV Fluid Therapy and Serial Platelet Monitoring",
            "IMPROVED",
            "Syp. Paracetamol 5ml SOS for fever, ORS packets for oral hydration",
            "Soft nutritious diet, plenty of fluids/ORS/coconut water, avoid aspirin/ibuprofen, rest for 5 days.",
            "Repeat CBC after 3 days and review in Pediatrics OPD.",
            4
        );
        addThreeShiftDays(ped5, 5, new String[][]{
            {"Day 1: High fever for 3 days, mild abdominal discomfort, erythematous skin flush.",
             "Temp 101.2 F, CRT < 2 sec, pulse 118/min, no petechiae.",
             "Suspected Pediatric Dengue Fever.",
             "Send CBC, Dengue Profile, LFT; start Paracetamol syrup & weight-based IV fluids.",
             "Syp Paracetamol 5ml TDS, IV NS 250ml BD, Inj Emeset IV BD"},
            {"Day 2: Fever slightly lower, drinking ORS, passing adequate urine.",
             "Temp 99.8 F, platelets 82,000/uL, hemodynamically stable.",
             "Pediatric Dengue Day 2; no warning signs.",
             "Continue fluid monitoring and fever control.",
             "Continue Paracetamol, IV NS, ORS"},
            {"Day 3: Afebrile since afternoon, cheerful, playing in bed.",
             "Temp 98.4 F, repeat platelets 1,24,000/uL, no rash progression.",
             "Defervescence & platelet recovery.",
             "Stop IV fluids, encourage oral hydration & soft diet.",
             "Syp Paracetamol SOS"},
            {"Day 4: Afebrile, good appetite, normal urine output.",
             "Vitals normal for age, abdomen soft.",
             "Clinical recovery confirmed.",
             "Observe 24 hrs afebrile; plan discharge tomorrow.",
             "Oral hydration & supportive care"},
            {"Day 5: Playful, afebrile > 48 hours.",
             "Vitals stable, systemic exam normal.",
             "Recovered; fit for discharge.",
             "Discharge with CBC follow-up in 3 days.",
             "Discharge medications as advised."}
        }, "ASSESSMENT", "Pediatric Dengue Vitals & Hydration Watch");
        addLabInv(ped5, "HEM001", 1, "STAT", "Baseline pediatric CBC & platelet count",
            "Thrombocytopenia (82,000/uL).",
            Arrays.asList(paramOverride("HEM001", "CBC-PLT", "82000", "LOW", "Dengue thrombocytopenia")));
        addLabInv(ped5, "SER001", 1, "STAT", "Confirm Dengue NS1/IgM", "Dengue NS1 Reactive.", List.of());
        addLabInv(ped5, "BIO001", 1, "ROUTINE", "Baseline liver enzymes", "Mild reactive transaminitis.", List.of());
        addLabInv(ped5, "HEM001", 3, "ROUTINE", "Confirm platelet recovery",
            "Platelet count improved to 1,24,000/uL.",
            Arrays.asList(paramOverride("HEM001", "CBC-PLT", "124000", "LOW", "Recovering")));
        addMed(ped5, "Paracetamol Syrup 250mg/5ml", "5ml", "ORAL", "TDS", "08:00,14:00,20:00", 1, 5, "Fever control; avoid NSAIDs");
        addMed(ped5, "Normal Saline 0.9% 500ml", "250ml", "IV", "BD", "08:00,20:00", 1, 3, "Weight-based maintenance fluid");
        addMed(ped5, "Emeset 4mg Inj", "2mg", "IV", "BD", "08:00,20:00", 1, 2, "For nausea/vomiting");
        addServiceProc(ped5, "MISC-IV", "IV Cannulation & Fluids", 1, true, 1, "Pediatric I/O & CRT monitoring");
        list.add(ped5);

        return list;
    }

    // =========================================================================
    // Builder Helpers
    // =========================================================================

    private ClinicalModelCaseSheet baseSheet(
        String code, String diagnosis, String icd, String spec, String admissionType,
        boolean maleAllowed, int maleMin, int maleMax,
        boolean femaleAllowed, int femaleMin, int femaleMax,
        int minStay, int maxStay, String dietType,
        String nursingDx, String nursingGoal, String nursingInterventions,
        String tMin, String tMax, int pMin, int pMax, int sMin, int sMax, int dMin, int dMax, int spoMin, int spoMax, int rrMin, int rrMax,
        String finalDx, String courseTemplate, String proceduresSummary, String dischargeCondition,
        String dischargeMeds, String dietActivity, String followUpInstr, int followUpDays
    ) {
        ClinicalModelCaseSheet s = new ClinicalModelCaseSheet();
        s.setCaseSheetCode(code);
        s.setDiagnosisName(diagnosis);
        s.setIcdCode(icd);
        s.setSpecialization(spec);
        s.setAdmissionType(admissionType);
        s.setActive(true);
        s.setMaleAllowed(maleAllowed);
        s.setMaleMinAge(maleMin);
        s.setMaleMaxAge(maleMax);
        s.setFemaleAllowed(femaleAllowed);
        s.setFemaleMinAge(femaleMin);
        s.setFemaleMaxAge(femaleMax);
        s.setMinStayDays(minStay);
        s.setMaxStayDays(maxStay);
        s.setDefaultDietType(dietType);
        s.setNursingDiagnosis(nursingDx);
        s.setNursingExpectedGoal(nursingGoal);
        s.setNursingInterventions(nursingInterventions);
        s.setTempMinF(new BigDecimal(tMin));
        s.setTempMaxF(new BigDecimal(tMax));
        s.setPulseMin(pMin);
        s.setPulseMax(pMax);
        s.setBpSysMin(sMin);
        s.setBpSysMax(sMax);
        s.setBpDiaMin(dMin);
        s.setBpDiaMax(dMax);
        s.setSpo2Min(spoMin);
        s.setSpo2Max(spoMax);
        s.setRespRateMin(rrMin);
        s.setRespRateMax(rrMax);
        s.setFinalDiagnosis(finalDx);
        s.setHospitalCourseTemplate(courseTemplate);
        s.setProceduresPerformedSummary(proceduresSummary);
        s.setConditionOnDischarge(dischargeCondition);
        s.setDischargeMedicationsText(dischargeMeds);
        s.setDietAndActivityAdvice(dietActivity);
        s.setFollowUpInstructions(followUpInstr);
        s.setFollowUpDays(followUpDays);
        return s;
    }

    /**
     * Populates Morning, Afternoon (EVENING), and Night doctor SOAP notes & nursing shift notes
     * for each hospital day from 1 to totalDays.
     */
    private void addThreeShiftDays(
        ClinicalModelCaseSheet sheet,
        int totalDays,
        String[][] daySummaries,
        String nursingTaskCategory,
        String nursingBaseTitle
    ) {
        for (int day = 1; day <= totalDays; day++) {
            String[] info = daySummaries[Math.min(day - 1, daySummaries.length - 1)];
            String subj = info[0];
            String obj = info[1];
            String assess = info[2];
            String plan = info[3];
            String meds = info[4];
            String severity = day == 1 && "EMERGENCY".equalsIgnoreCase(sheet.getAdmissionType()) ? "WATCH" : "STABLE";

            // Morning Round & Shift
            sheet.getDayNotes().add(buildDayNote(
                sheet, day, "MORNING", severity,
                "Morning Round: " + subj,
                "Morning Exam: " + obj,
                assess,
                plan,
                meds,
                "MORNING",
                "Morning shift: vitals recorded, morning medications administered, nursing assessment & hygiene care completed for Day " + day + ".",
                "Day " + day + " Morning - " + nursingBaseTitle,
                nursingTaskCategory,
                "Record morning vitals, administer 08:00 MAR medications, assist ADLs and document observations."
            ));

            // Afternoon (EVENING) Round & Shift
            sheet.getDayNotes().add(buildDayNote(
                sheet, day, "EVENING", "STABLE",
                "Afternoon Review: Patient reassessed in afternoon; tolerating prescribed diet and therapy.",
                "Afternoon Exam: Hemodynamically stable, " + (day == totalDays ? "ready for discharge." : "responding satisfactorily to Day " + day + " plan."),
                assess + " (Afternoon review)",
                "Continue scheduled afternoon therapy, review investigation updates, and monitor intake/output.",
                meds,
                "EVENING",
                "Afternoon shift: vitals rechecked, afternoon MAR doses given, hydration & comfort ensured for Day " + day + ".",
                "Day " + day + " Afternoon - " + nursingBaseTitle,
                nursingTaskCategory,
                "Record afternoon vitals, administer 14:00 MAR doses, review lab/radiology results and I/O balance."
            ));

            // Night Round & Shift
            sheet.getDayNotes().add(buildDayNote(
                sheet, day, "NIGHT", "STABLE",
                "Night Round: Patient resting comfortably, no acute distress or overnight complaints.",
                "Night Exam: Vitals within target range, airway/circulation stable.",
                assess + " (Night check)",
                "Continue night medications, ensure undisturbed rest, and escalate if fever spike or pain.",
                meds,
                "NIGHT",
                "Night shift: bedtime vitals & night MAR doses administered, safety rails checked, sleeping comfortably on Day " + day + ".",
                "Day " + day + " Night - " + nursingBaseTitle,
                nursingTaskCategory,
                "Record night vitals, administer 20:00/22:00 MAR doses, monitor overnight comfort and safety."
            ));
        }
    }

    private ModelCaseDayNote buildDayNote(
        ClinicalModelCaseSheet sheet,
        int dayNumber,
        String roundType,
        String severityFlag,
        String subj,
        String obj,
        String assess,
        String plan,
        String meds,
        String nursingShift,
        String nursingNote,
        String taskTitle,
        String taskCategory,
        String taskInstructions
    ) {
        ModelCaseDayNote n = new ModelCaseDayNote();
        n.setCaseSheet(sheet);
        n.setDayNumber(dayNumber);
        n.setRoundType(roundType);
        n.setSeverityFlag(severityFlag);
        n.setDoctorSubjective(subj);
        n.setDoctorObjective(obj);
        n.setDoctorAssessment(assess);
        n.setDoctorPlanAndAdvice(plan);
        n.setDoctorMedicationsSummary(meds);
        n.setNursingShift(nursingShift);
        n.setNursingShiftNote(nursingNote);
        n.setNursingTaskTitle(taskTitle);
        n.setNursingTaskCategory(taskCategory);
        n.setNursingTaskInstructions(taskInstructions);
        return n;
    }

    private void addLabInv(
        ClinicalModelCaseSheet sheet,
        String testCode,
        int dayNumber,
        String priority,
        String indication,
        String pathologistNote,
        List<LabResultParamDto> overrides
    ) {
        LabTest test = labTestRepository.findByTestCodeIgnoreCase(testCode).orElse(null);
        if (test == null) return;

        ModelCaseInvestigation inv = new ModelCaseInvestigation();
        inv.setCaseSheet(sheet);
        inv.setCategory("LAB");
        inv.setLabTestId(test.getId());
        inv.setItemCodeSnapshot(test.getTestCode());
        inv.setItemNameSnapshot(test.getTestName());
        inv.setDayNumber(dayNumber);
        inv.setPriority(priority);
        inv.setClinicalIndication(indication);
        inv.setMandatory(true);
        inv.setPathologistNote(pathologistNote);
        if (overrides != null && !overrides.isEmpty()) {
            List<LabResultParamDto> resolved = overrides.stream().filter(o -> o != null).toList();
            inv.setResultValuesJson(ModelCaseDtos.toResultValuesJson(resolved));
        }
        sheet.getInvestigations().add(inv);
    }

    private void addCultureInv(
        ClinicalModelCaseSheet sheet, String testCode, int dayNumber, String priority,
        String indication, String organism, String colonyCount, String pathologistNote
    ) {
        LabTest test = labTestRepository.findByTestCodeIgnoreCase(testCode).orElse(null);
        if (test == null) return;
        ModelCaseInvestigation inv = new ModelCaseInvestigation();
        inv.setCaseSheet(sheet);
        inv.setCategory("LAB");
        inv.setLabTestId(test.getId());
        inv.setItemCodeSnapshot(test.getTestCode());
        inv.setItemNameSnapshot(test.getTestName());
        inv.setDayNumber(dayNumber);
        inv.setPriority(priority);
        inv.setClinicalIndication(indication);
        inv.setMandatory(true);
        inv.setCultureOrganism(organism);
        inv.setCultureColonyCount(colonyCount);
        inv.setPathologistNote(pathologistNote);
        sheet.getInvestigations().add(inv);
    }

    private void addDescriptiveInv(
        ClinicalModelCaseSheet sheet, String testCode, int dayNumber, String priority,
        String indication, String findings, String impression, String pathologistNote
    ) {
        LabTest test = labTestRepository.findByTestCodeIgnoreCase(testCode).orElse(null);
        if (test == null) return;
        ModelCaseInvestigation inv = new ModelCaseInvestigation();
        inv.setCaseSheet(sheet);
        inv.setCategory("LAB");
        inv.setLabTestId(test.getId());
        inv.setItemCodeSnapshot(test.getTestCode());
        inv.setItemNameSnapshot(test.getTestName());
        inv.setDayNumber(dayNumber);
        inv.setPriority(priority);
        inv.setClinicalIndication(indication);
        inv.setMandatory(true);
        inv.setDescriptiveFindings(findings);
        inv.setDescriptiveImpression(impression);
        inv.setPathologistNote(pathologistNote);
        sheet.getInvestigations().add(inv);
    }

    private LabResultParamDto paramOverride(String testCode, String paramCode, String value, String flag, String remarks) {
        LabTest test = labTestRepository.findByTestCodeIgnoreCase(testCode).orElse(null);
        if (test == null) return null;
        Map<String, LabTestParameter> byCode = new HashMap<>();
        for (LabTestParameter p : labTestParameterRepository.findByTestIdOrdered(test.getId(), false)) {
            if (p.getParameterCode() != null) {
                byCode.put(p.getParameterCode().toUpperCase(), p);
            }
        }
        LabTestParameter param = byCode.get(paramCode.toUpperCase());
        if (param == null) return null;
        return new LabResultParamDto(
            param.getId(),
            param.getParameterCode(),
            param.getParameterName(),
            param.getUnit(),
            "",
            value,
            flag,
            remarks
        );
    }

    private void addRadInv(ClinicalModelCaseSheet sheet, String studyCode, int dayNumber, String priority, String indication) {
        RadiologyStudy study = radiologyStudyRepository.findByStudyCodeIgnoreCase(studyCode).orElse(null);
        if (study == null) return;

        ModelCaseInvestigation inv = new ModelCaseInvestigation();
        inv.setCaseSheet(sheet);
        inv.setCategory("RADIOLOGY");
        inv.setRadiologyStudyId(study.getId());
        inv.setItemCodeSnapshot(study.getStudyCode());
        inv.setItemNameSnapshot(study.getStudyName());
        inv.setDayNumber(dayNumber);
        inv.setPriority(priority);
        inv.setClinicalIndication(indication);
        inv.setMandatory(true);
        sheet.getInvestigations().add(inv);
    }

    private void addBloodInv(
        ClinicalModelCaseSheet sheet, String component, String bloodGroup, int units,
        int dayNumber, String priority, String indication
    ) {
        ModelCaseInvestigation inv = new ModelCaseInvestigation();
        inv.setCaseSheet(sheet);
        inv.setCategory("BLOOD_CENTER");
        inv.setBloodComponentType(component);
        inv.setBloodGroup(bloodGroup);
        inv.setBloodUnits(units);
        inv.setItemCodeSnapshot(component);
        inv.setItemNameSnapshot(component + " (" + units + " unit" + (units > 1 ? "s" : "") + ")");
        inv.setDayNumber(dayNumber);
        inv.setPriority(priority);
        inv.setClinicalIndication(indication);
        inv.setMandatory(true);
        sheet.getInvestigations().add(inv);
    }

    private void addMed(
        ClinicalModelCaseSheet sheet, String drugName, String dose, String route, String freq,
        String scheduleTimes, int startDay, int durationDays, String instructions
    ) {
        ModelCaseTreatment tr = new ModelCaseTreatment();
        tr.setCaseSheet(sheet);
        tr.setTreatmentType("MEDICATION");
        tr.setDrugName(drugName);
        tr.setDose(dose);
        tr.setRoute(route);
        tr.setFrequency(freq);
        tr.setScheduleTimes(scheduleTimes);
        tr.setStartDay(startDay);
        tr.setDurationDays(durationDays);
        tr.setQuantity(1);
        tr.setInstructions(instructions);
        sheet.getTreatments().add(tr);
    }

    private void addServiceProc(
        ClinicalModelCaseSheet sheet, String serviceCode, String fallbackName,
        int startDay, boolean dailyRepeat, int qty, String instructions
    ) {
        ServiceMaster svc = serviceMasterRepository.findByCodeIgnoreCase(serviceCode).orElse(null);
        ModelCaseTreatment tr = new ModelCaseTreatment();
        tr.setCaseSheet(sheet);
        tr.setTreatmentType("SERVICE_PROCEDURE");
        if (svc != null) {
            tr.setServiceId(svc.getId());
            tr.setServiceNameSnapshot(svc.getName());
        } else {
            tr.setServiceNameSnapshot(fallbackName);
        }
        tr.setStartDay(startDay);
        tr.setDailyRepeat(dailyRepeat);
        tr.setDurationDays(1);
        tr.setQuantity(qty);
        tr.setInstructions(instructions);
        sheet.getTreatments().add(tr);
    }

    private void addCustomProc(
        ClinicalModelCaseSheet sheet, String procName,
        int startDay, boolean dailyRepeat, int qty, String instructions
    ) {
        ModelCaseTreatment tr = new ModelCaseTreatment();
        tr.setCaseSheet(sheet);
        tr.setTreatmentType("SERVICE_PROCEDURE");
        tr.setServiceNameSnapshot(procName);
        tr.setStartDay(startDay);
        tr.setDailyRepeat(dailyRepeat);
        tr.setDurationDays(1);
        tr.setQuantity(qty);
        tr.setInstructions(instructions);
        sheet.getTreatments().add(tr);
    }
}
