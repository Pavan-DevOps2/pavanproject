package com.hospital.management.service;

import com.hospital.management.entity.LabDepartment;
import com.hospital.management.entity.LabReferenceRange;
import com.hospital.management.entity.LabReportParameterMapping;
import com.hospital.management.entity.LabReportTemplate;
import com.hospital.management.entity.LabSampleType;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.LabTestParameter;
import com.hospital.management.entity.LabTestReportMapping;
import com.hospital.management.entity.LabTestSampleMapping;
import com.hospital.management.repository.LabDepartmentRepository;
import com.hospital.management.repository.LabReferenceRangeRepository;
import com.hospital.management.repository.LabReportParameterMappingRepository;
import com.hospital.management.repository.LabReportTemplateRepository;
import com.hospital.management.repository.LabSampleTypeRepository;
import com.hospital.management.repository.LabTestParameterRepository;
import com.hospital.management.repository.LabTestReportMappingRepository;
import com.hospital.management.repository.LabTestRepository;
import com.hospital.management.repository.LabTestSampleMappingRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class LabMasterSeedService {

    private final LabDepartmentRepository departmentRepository;
    private final LabSampleTypeRepository sampleTypeRepository;
    private final LabTestRepository testRepository;
    private final LabTestSampleMappingRepository sampleMappingRepository;
    private final LabTestParameterRepository parameterRepository;
    private final LabReferenceRangeRepository rangeRepository;
    private final LabReportTemplateRepository templateRepository;
    private final LabTestReportMappingRepository reportMappingRepository;
    private final LabReportParameterMappingRepository reportParamMappingRepository;

    public LabMasterSeedService(
        LabDepartmentRepository departmentRepository,
        LabSampleTypeRepository sampleTypeRepository,
        LabTestRepository testRepository,
        LabTestSampleMappingRepository sampleMappingRepository,
        LabTestParameterRepository parameterRepository,
        LabReferenceRangeRepository rangeRepository,
        LabReportTemplateRepository templateRepository,
        LabTestReportMappingRepository reportMappingRepository,
        LabReportParameterMappingRepository reportParamMappingRepository
    ) {
        this.departmentRepository = departmentRepository;
        this.sampleTypeRepository = sampleTypeRepository;
        this.testRepository = testRepository;
        this.sampleMappingRepository = sampleMappingRepository;
        this.parameterRepository = parameterRepository;
        this.rangeRepository = rangeRepository;
        this.templateRepository = templateRepository;
        this.reportMappingRepository = reportMappingRepository;
        this.reportParamMappingRepository = reportParamMappingRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(30)
    @Transactional
    public void seedDefaultsIfMissing() {
        Map<String, LabDepartment> depts = seedDepartments();
        Map<String, LabSampleType> samples = seedSampleTypes();
        Map<String, LabTest> tests = seedTests(depts, samples);
        seedCbcAndStarterParameters(tests);
        Map<String, LabReportTemplate> templates = seedReportTemplates();
        seedDefaultReportMappings(tests, templates);
    }

    private Map<String, LabDepartment> seedDepartments() {
        record DeptSeed(String code, String name, String desc, int order, boolean active) {}
        List<DeptSeed> seeds = List.of(
            new DeptSeed("HEM", "Hematology", "Complete blood counts, indices, and coagulation studies", 1, true),
            new DeptSeed("BIO", "Clinical Biochemistry", "Organ function panels, glucose, and lipids", 2, true),
            new DeptSeed("CPH", "Clinical Pathology", "Urine, stool, and body fluid microscopy", 3, true),
            new DeptSeed("MIC", "Microbiology", "Culture isolation and antibiotic sensitivity", 4, true),
            new DeptSeed("SER", "Serology / Immunology", "Infectious disease serology and immune markers", 5, true),
            new DeptSeed("HIS", "Histopathology", "Surgical biopsy tissue processing and reporting", 6, true),
            new DeptSeed("CYP", "Cytopathology", "FNAC and cellular smear cytopathology", 7, true),
            new DeptSeed("BBK", "Blood Bank / Transfusion Medicine", "Blood grouping and cross matching compatibility", 8, true),
            new DeptSeed("MOL", "Molecular Diagnostics", "PCR and nucleic acid diagnostic assays", 9, false)
        );
        Map<String, LabDepartment> map = new HashMap<>();
        for (DeptSeed seed : seeds) {
            LabDepartment dept = departmentRepository.findByCodeIgnoreCase(seed.code())
                .orElseGet(() -> {
                    LabDepartment d = new LabDepartment();
                    d.setCode(seed.code());
                    d.setName(seed.name());
                    d.setDescription(seed.desc());
                    d.setDisplayOrder(seed.order());
                    d.setActive(seed.active());
                    return departmentRepository.save(d);
                });
            map.put(seed.code(), dept);
        }
        return map;
    }

    private Map<String, LabSampleType> seedSampleTypes() {
        record SampleSeed(String code, String name, String container) {}
        List<SampleSeed> seeds = List.of(
            new SampleSeed("WB-EDTA", "Whole Blood - EDTA", "Lavender Cap Tube"),
            new SampleSeed("WB-NAF", "Whole Blood - Fluoride", "Grey Cap Tube"),
            new SampleSeed("SERUM", "Serum", "Red / Yellow Cap Tube"),
            new SampleSeed("PLASMA", "Plasma", "Appropriate Anticoagulant Tube"),
            new SampleSeed("URINE", "Urine", "Urine Container"),
            new SampleSeed("STOOL", "Stool", "Stool Container"),
            new SampleSeed("SPUTUM", "Sputum", "Sterile Container"),
            new SampleSeed("SWAB", "Swab", "Transport Medium"),
            new SampleSeed("CSF", "Cerebrospinal Fluid", "Sterile Container"),
            new SampleSeed("TISSUE", "Tissue / Biopsy", "Appropriate Specimen Container"),
            new SampleSeed("FNAC", "FNAC Material", "Slides / Specimen Container"),
            new SampleSeed("SEMEN", "Semen", "Sterile Container"),
            new SampleSeed("BLOOD-DONOR", "Donor Blood", "Blood Collection Bag")
        );
        Map<String, LabSampleType> map = new HashMap<>();
        for (SampleSeed seed : seeds) {
            LabSampleType sample = sampleTypeRepository.findBySampleCodeIgnoreCase(seed.code())
                .orElseGet(() -> {
                    LabSampleType s = new LabSampleType();
                    s.setSampleCode(seed.code());
                    s.setSampleName(seed.name());
                    s.setContainerName(seed.container());
                    s.setActive(true);
                    return sampleTypeRepository.save(s);
                });
            map.put(seed.code(), sample);
        }
        return map;
    }

    private Map<String, LabTest> seedTests(
        Map<String, LabDepartment> depts,
        Map<String, LabSampleType> samples
    ) {
        record TestSeed(
            String code, String name, String deptCode, String category, String type,
            String sampleCode, int tatHours, String price, boolean active
        ) {}
        List<TestSeed> seeds = List.of(
            new TestSeed("HEM001", "Complete Blood Count (CBC)", "HEM", "Routine", "MULTI_PARAMETER", "WB-EDTA", 2, "350.00", true),
            new TestSeed("HEM002", "Hemoglobin", "HEM", "Routine", "SINGLE", "WB-EDTA", 1, "120.00", true),
            new TestSeed("HEM003", "ESR", "HEM", "Routine", "SINGLE", "WB-EDTA", 2, "100.00", true),
            new TestSeed("BIO001", "Liver Function Test (LFT)", "BIO", "Panel", "MULTI_PARAMETER", "SERUM", 4, "600.00", true),
            new TestSeed("BIO002", "Kidney Function Test (KFT)", "BIO", "Panel", "MULTI_PARAMETER", "SERUM", 4, "550.00", true),
            new TestSeed("BIO003", "Lipid Profile", "BIO", "Panel", "MULTI_PARAMETER", "SERUM", 4, "500.00", true),
            new TestSeed("BIO004", "Blood Glucose", "BIO", "Routine", "SINGLE", "WB-NAF", 1, "80.00", true),
            new TestSeed("CPH001", "Urine Routine Examination", "CPH", "Routine", "MULTI_PARAMETER", "URINE", 2, "150.00", true),
            new TestSeed("CPH002", "Stool Routine Examination", "CPH", "Routine", "MULTI_PARAMETER", "STOOL", 2, "150.00", true),
            new TestSeed("MIC001", "Urine Culture & Sensitivity", "MIC", "Culture", "CULTURE", "URINE", 48, "750.00", true),
            new TestSeed("MIC002", "Sputum Culture", "MIC", "Culture", "CULTURE", "SPUTUM", 48, "800.00", true),
            new TestSeed("SER001", "Dengue Profile", "SER", "Serology", "MULTI_PARAMETER", "SERUM", 3, "900.00", true),
            new TestSeed("SER002", "Widal Test", "SER", "Serology", "MULTI_PARAMETER", "SERUM", 2, "250.00", true),
            new TestSeed("SER003", "HBsAg", "SER", "Screening", "SINGLE", "SERUM", 2, "300.00", true),
            new TestSeed("HIS001", "Histopathology - Biopsy", "HIS", "Pathology", "DESCRIPTIVE", "TISSUE", 72, "1500.00", true),
            new TestSeed("CYP001", "FNAC Examination", "CYP", "Pathology", "DESCRIPTIVE", "FNAC", 24, "950.00", true),
            new TestSeed("BBK001", "Blood Grouping", "BBK", "Immunohematology", "SINGLE", "WB-EDTA", 1, "150.00", true),
            new TestSeed("BBK002", "Cross Matching", "BBK", "Immunohematology", "SINGLE", "BLOOD-DONOR", 2, "450.00", true),
            new TestSeed("MOL001", "PCR Test", "MOL", "Molecular", "SINGLE", "SWAB", 12, "1800.00", false)
        );
        Map<String, LabTest> map = new HashMap<>();
        for (TestSeed seed : seeds) {
            LabTest test = testRepository.findByTestCodeIgnoreCase(seed.code())
                .orElseGet(() -> {
                    LabTest t = new LabTest();
                    t.setTestCode(seed.code());
                    t.setTestName(seed.name());
                    t.setDepartment(depts.get(seed.deptCode()));
                    t.setTestCategory(seed.category());
                    t.setTestType(seed.type());
                    t.setDefaultSampleType(samples.get(seed.sampleCode()));
                    t.setTatHours(seed.tatHours());
                    t.setTestPrice(new BigDecimal(seed.price()));
                    t.setOutsourced(false);
                    t.setActive(seed.active());
                    LabTest saved = testRepository.save(t);
                    if (saved.getDefaultSampleType() != null) {
                        LabTestSampleMapping m = new LabTestSampleMapping();
                        m.setTest(saved);
                        m.setSampleType(saved.getDefaultSampleType());
                        m.setDefaultSample(true);
                        m.setActive(true);
                        sampleMappingRepository.save(m);
                    }
                    return saved;
                });
            map.put(seed.code(), test);
        }
        return map;
    }

    private void seedCbcAndStarterParameters(Map<String, LabTest> tests) {
        LabTest cbc = tests.get("HEM001");
        if (cbc != null && parameterRepository.findByTestIdOrdered(cbc.getId(), true).isEmpty()) {
            record ParamSeed(
                String code, String name, String group, String unit, int order,
                String maleLow, String maleHigh, String femaleLow, String femaleHigh
            ) {}
            List<ParamSeed> cbcParams = List.of(
                new ParamSeed("CBC-HB", "Hemoglobin", "Blood Counts", "g/dL", 1, "13.0", "17.0", "12.0", "15.5"),
                new ParamSeed("CBC-WBC", "Total WBC Count", "Blood Counts", "cells/µL", 2, "4000", "11000", "4000", "11000"),
                new ParamSeed("CBC-RBC", "RBC Count", "Blood Counts", "million/µL", 3, "4.5", "5.9", "4.1", "5.1"),
                new ParamSeed("CBC-PLT", "Platelet Count", "Blood Counts", "cells/µL", 4, "150000", "450000", "150000", "450000"),
                new ParamSeed("CBC-HCT", "Hematocrit", "RBC Indices", "%", 5, "40.0", "52.0", "36.0", "46.0"),
                new ParamSeed("CBC-MCV", "MCV", "RBC Indices", "fL", 6, "80.0", "100.0", "80.0", "100.0"),
                new ParamSeed("CBC-MCH", "MCH", "RBC Indices", "pg", 7, "27.0", "32.0", "27.0", "32.0"),
                new ParamSeed("CBC-MCHC", "MCHC", "RBC Indices", "g/dL", 8, "32.0", "36.0", "32.0", "36.0")
            );
            for (ParamSeed ps : cbcParams) {
                LabTestParameter p = new LabTestParameter();
                p.setTest(cbc);
                p.setParameterCode(ps.code());
                p.setParameterName(ps.name());
                p.setGroupHeader(ps.group());
                p.setUnit(ps.unit());
                p.setDataType("NUMERIC");
                p.setDecimalPlaces(ps.unit().contains("cells") ? 0 : 1);
                p.setDisplayOrder(ps.order());
                p.setRequired(true);
                p.setActive(true);
                LabTestParameter savedParam = parameterRepository.save(p);

                if (ps.maleLow().equals(ps.femaleLow()) && ps.maleHigh().equals(ps.femaleHigh())) {
                    saveRange(savedParam, "ALL", ps.maleLow(), ps.maleHigh(), "Automated Hematology Analyzer");
                } else {
                    saveRange(savedParam, "MALE", ps.maleLow(), ps.maleHigh(), "Automated Hematology Analyzer");
                    saveRange(savedParam, "FEMALE", ps.femaleLow(), ps.femaleHigh(), "Automated Hematology Analyzer");
                }
            }
        }

        LabTest lft = tests.get("BIO001");
        if (lft != null && parameterRepository.findByTestIdOrdered(lft.getId(), true).isEmpty()) {
            LabTestParameter bili = saveSimpleNumericParam(lft, "LFT-TBIL", "Total Bilirubin", "mg/dL", 1);
            saveRange(bili, "ALL", "0.2", "1.2", "Diazo Method");
            LabTestParameter sgot = saveSimpleNumericParam(lft, "LFT-SGOT", "SGOT (AST)", "U/L", 2);
            saveRange(sgot, "ALL", "5", "40", "IFCC Kinetic");
            LabTestParameter sgpt = saveSimpleNumericParam(lft, "LFT-SGPT", "SGPT (ALT)", "U/L", 3);
            saveRange(sgpt, "ALL", "5", "40", "IFCC Kinetic");
        }

        LabTest urine = tests.get("CPH001");
        if (urine != null && parameterRepository.findByTestIdOrdered(urine.getId(), true).isEmpty()) {
            saveDropdownParam(urine, "URN-COL", "Color", "Physical Examination", "Pale Yellow,Yellow,Amber,Reddish", 1);
            saveDropdownParam(urine, "URN-PRO", "Urine Protein", "Chemical Examination", "Nil,Trace,1+,2+,3+", 2);
            saveDropdownParam(urine, "URN-SUG", "Urine Sugar", "Chemical Examination", "Nil,Trace,1+,2+,3+", 3);
        }
    }

    private LabTestParameter saveSimpleNumericParam(LabTest test, String code, String name, String unit, int order) {
        LabTestParameter p = new LabTestParameter();
        p.setTest(test);
        p.setParameterCode(code);
        p.setParameterName(name);
        p.setUnit(unit);
        p.setDataType("NUMERIC");
        p.setDecimalPlaces(1);
        p.setDisplayOrder(order);
        p.setRequired(true);
        p.setActive(true);
        return parameterRepository.save(p);
    }

    private void saveDropdownParam(LabTest test, String code, String name, String group, String options, int order) {
        LabTestParameter p = new LabTestParameter();
        p.setTest(test);
        p.setParameterCode(code);
        p.setParameterName(name);
        p.setGroupHeader(group);
        p.setDataType("DROPDOWN");
        p.setAllowedOptions(options);
        p.setDisplayOrder(order);
        p.setRequired(true);
        p.setActive(true);
        parameterRepository.save(p);
    }

    private void saveRange(
        LabTestParameter param,
        String gender,
        String low,
        String high,
        String method
    ) {
        LabReferenceRange r = new LabReferenceRange();
        r.setParameter(param);
        r.setGender(gender);
        r.setMinAgeDays(0);
        r.setMaxAgeDays(45000);
        r.setNormalLow(new BigDecimal(low));
        r.setNormalHigh(new BigDecimal(high));
        r.setDisplayRange(low + " - " + high + (param.getUnit() != null ? " " + param.getUnit() : ""));
        r.setMethodName(method);
        r.setEffectiveFrom(LocalDate.of(2026, 1, 1));
        r.setApproved(true);
        r.setApprovedBy("Lab Director");
        r.setActive(true);
        rangeRepository.save(r);
    }

    private Map<String, LabReportTemplate> seedReportTemplates() {
        record TplSeed(String code, String name, String type) {}
        List<TplSeed> seeds = List.of(
            new TplSeed("RPT-CBC", "CBC Report", "PARAMETER"),
            new TplSeed("RPT-BIO", "Biochemistry Report", "PARAMETER"),
            new TplSeed("RPT-URINE", "Urine Routine Report", "PARAMETER"),
            new TplSeed("RPT-CULTURE", "Culture Report", "CULTURE"),
            new TplSeed("RPT-SERO", "Serology Report", "PARAMETER"),
            new TplSeed("RPT-HISTO", "Histopathology Report", "DESCRIPTIVE"),
            new TplSeed("RPT-CYTO", "Cytology Report", "DESCRIPTIVE"),
            new TplSeed("RPT-BB", "Blood Bank Report", "PARAMETER"),
            new TplSeed("RPT-GENERIC", "Generic Lab Report", "GENERIC")
        );
        Map<String, LabReportTemplate> map = new HashMap<>();
        for (TplSeed seed : seeds) {
            LabReportTemplate tpl = templateRepository.findByTemplateCodeIgnoreCase(seed.code())
                .orElseGet(() -> {
                    LabReportTemplate t = new LabReportTemplate();
                    t.setTemplateCode(seed.code());
                    t.setTemplateName(seed.name());
                    t.setTemplateType(seed.type());
                    t.setTemplateVersion(1);
                    t.setHeaderNote("Central Diagnostic Laboratory — Accredited Clinical Reporting");
                    t.setFooterDisclaimer("Results correlate clinically. Partial reproduction is not valid.");
                    t.setSignatoryTitle("Consultant Pathologist");
                    t.setActive(true);
                    return templateRepository.save(t);
                });
            map.put(seed.code(), tpl);
        }
        return map;
    }

    private void seedDefaultReportMappings(
        Map<String, LabTest> tests,
        Map<String, LabReportTemplate> templates
    ) {
        Map<String, String> defaultPairs = Map.of(
            "HEM001", "RPT-CBC",
            "BIO001", "RPT-BIO",
            "BIO002", "RPT-BIO",
            "CPH001", "RPT-URINE",
            "MIC001", "RPT-CULTURE",
            "HIS001", "RPT-HISTO",
            "CYP001", "RPT-CYTO",
            "BBK001", "RPT-BB"
        );
        for (Map.Entry<String, String> entry : defaultPairs.entrySet()) {
            LabTest test = tests.get(entry.getKey());
            LabReportTemplate tpl = templates.get(entry.getValue());
            if (test == null || tpl == null) continue;
            if (reportMappingRepository.existsByTestIdAndTemplateId(test.getId(), tpl.getId())) continue;

            LabTestReportMapping mapping = new LabTestReportMapping();
            mapping.setTest(test);
            mapping.setTemplate(tpl);
            mapping.setDefaultMapping(true);
            mapping.setActive(true);
            LabTestReportMapping saved = reportMappingRepository.save(mapping);

            List<LabTestParameter> params = parameterRepository.findByTestIdOrdered(test.getId(), false);
            for (LabTestParameter param : params) {
                LabReportParameterMapping rpm = new LabReportParameterMapping();
                rpm.setTestReportMapping(saved);
                rpm.setParameter(param);
                rpm.setDisplayOrder(param.getDisplayOrder());
                rpm.setVisible(true);
                reportParamMappingRepository.save(rpm);
            }
        }
    }
}
