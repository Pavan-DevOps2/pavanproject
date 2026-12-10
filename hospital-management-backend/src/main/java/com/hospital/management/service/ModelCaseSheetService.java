package com.hospital.management.service;

import com.hospital.management.dto.ModelCaseDtos.*;
import static com.hospital.management.dto.ModelCaseDtos.toResultValuesJson;
import com.hospital.management.entity.ClinicalModelCaseSheet;
import com.hospital.management.entity.IpDepartment;
import com.hospital.management.entity.LabReferenceRange;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.LabTestParameter;
import com.hospital.management.entity.MedicineMaster;
import com.hospital.management.entity.ModelCaseDayNote;
import com.hospital.management.entity.ModelCaseInvestigation;
import com.hospital.management.entity.ModelCaseTreatment;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.entity.RadiologyStudy;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.ClinicalModelCaseSheetRepository;
import com.hospital.management.repository.IpDepartmentRepository;
import com.hospital.management.repository.LabReferenceRangeRepository;
import com.hospital.management.repository.LabTestParameterRepository;
import com.hospital.management.repository.LabTestRepository;
import com.hospital.management.repository.MedicineMasterRepository;
import com.hospital.management.repository.OpDepartmentRepository;
import com.hospital.management.repository.RadiologyStudyRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

@Service
public class ModelCaseSheetService {

    private final ClinicalModelCaseSheetRepository caseSheetRepository;
    private final OpDepartmentRepository opDepartmentRepository;
    private final IpDepartmentRepository ipDepartmentRepository;
    private final LabTestRepository labTestRepository;
    private final RadiologyStudyRepository radiologyStudyRepository;
    private final ServiceMasterRepository serviceMasterRepository;
    private final MedicineMasterRepository medicineMasterRepository;
    private LabTestParameterRepository labTestParameterRepository;
    private LabReferenceRangeRepository labReferenceRangeRepository;

    public ModelCaseSheetService(
        ClinicalModelCaseSheetRepository caseSheetRepository,
        OpDepartmentRepository opDepartmentRepository,
        IpDepartmentRepository ipDepartmentRepository,
        LabTestRepository labTestRepository,
        RadiologyStudyRepository radiologyStudyRepository,
        ServiceMasterRepository serviceMasterRepository,
        MedicineMasterRepository medicineMasterRepository
    ) {
        this.caseSheetRepository = caseSheetRepository;
        this.opDepartmentRepository = opDepartmentRepository;
        this.ipDepartmentRepository = ipDepartmentRepository;
        this.labTestRepository = labTestRepository;
        this.radiologyStudyRepository = radiologyStudyRepository;
        this.serviceMasterRepository = serviceMasterRepository;
        this.medicineMasterRepository = medicineMasterRepository;
    }

    @Autowired(required = false)
    public void setLabTestParameterRepository(LabTestParameterRepository labTestParameterRepository) {
        this.labTestParameterRepository = labTestParameterRepository;
    }

    @Autowired(required = false)
    public void setLabReferenceRangeRepository(LabReferenceRangeRepository labReferenceRangeRepository) {
        this.labReferenceRangeRepository = labReferenceRangeRepository;
    }

    @Transactional(readOnly = true)
    public List<CaseSheetResponse> listAll(String specialization, Boolean activeOnly) {
        String spec = trimToNull(specialization);
        return caseSheetRepository.findAllByOrderBySpecializationAscDiagnosisNameAsc().stream()
            .filter(s -> spec == null || spec.equalsIgnoreCase(s.getSpecialization()))
            .filter(s -> !Boolean.TRUE.equals(activeOnly) || s.isActive())
            .map(CaseSheetResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public CaseSheetResponse getById(Long id) {
        ClinicalModelCaseSheet sheet = caseSheetRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Model case sheet not found"));
        return CaseSheetResponse.from(sheet);
    }

    @Transactional
    public CaseSheetResponse create(CaseSheetRequest req) {
        ClinicalModelCaseSheet sheet = new ClinicalModelCaseSheet();
        applyRequest(sheet, req, null);
        return CaseSheetResponse.from(caseSheetRepository.save(sheet));
    }

    @Transactional
    public CaseSheetResponse update(Long id, CaseSheetRequest req) {
        ClinicalModelCaseSheet sheet = caseSheetRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Model case sheet not found"));
        applyRequest(sheet, req, id);
        return CaseSheetResponse.from(caseSheetRepository.save(sheet));
    }

    @Transactional
    public CaseSheetResponse toggleStatus(Long id) {
        ClinicalModelCaseSheet sheet = caseSheetRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Model case sheet not found"));
        sheet.setActive(!sheet.isActive());
        return CaseSheetResponse.from(caseSheetRepository.save(sheet));
    }

    @Transactional
    public void delete(Long id) {
        if (!caseSheetRepository.existsById(id)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Model case sheet not found");
        }
        caseSheetRepository.deleteById(id);
    }

    @Transactional(readOnly = true)
    public CaseSheetOptionsResponse getOptions() {
        Set<String> depts = new LinkedHashSet<>();
        opDepartmentRepository.findByActiveTrueOrderByNameAsc().stream()
            .map(OpDepartment::getName)
            .forEach(depts::add);
        ipDepartmentRepository.findAllByOrderByNameAsc().stream()
            .filter(IpDepartment::isActive)
            .map(IpDepartment::getName)
            .forEach(depts::add);

        List<OptionItem> labTests = labTestRepository.findAllWithDepartment().stream()
            .filter(LabTest::isActive)
            .sorted(Comparator.comparing(LabTest::getTestName))
            .map(t -> new OptionItem(
                t.getId(),
                t.getTestCode(),
                t.getTestName(),
                t.getDepartment() != null ? t.getDepartment().getName() : "Laboratory"
            ))
            .toList();

        List<OptionItem> radStudies = radiologyStudyRepository.search(null, null, true).stream()
            .map(s -> new OptionItem(
                s.getId(),
                s.getStudyCode(),
                s.getStudyName(),
                s.getModality() != null ? s.getModality().getModalityName() : "Radiology"
            ))
            .toList();

        List<OptionItem> wardServices = serviceMasterRepository.search(null, null, null, true, Pageable.unpaged())
            .getContent().stream()
            .filter(s -> s.getLabTest() == null && s.getRadiologyStudy() == null)
            .sorted(Comparator.comparing(ServiceMaster::getName))
            .map(s -> new OptionItem(
                s.getId(),
                s.getCode(),
                s.getName(),
                s.getCategory() != null ? s.getCategory().getName() : "Procedures"
            ))
            .toList();

        List<OptionItem> medicines = medicineMasterRepository.search(null, null, true).stream()
            .map(m -> new OptionItem(
                m.getId(),
                m.getItemCode(),
                m.getName(),
                m.getCategory() != null ? m.getCategory() : "Medicine"
            ))
            .toList();

        List<OptionItem> bloodComponents = List.of(
            new OptionItem(1L, "WHOLE_BLOOD", "Whole Blood", "Blood Centre"),
            new OptionItem(2L, "PRBC", "PRBC (Packed Red Blood Cells)", "Blood Centre"),
            new OptionItem(3L, "WASHED_RBC", "Washed RBC", "Blood Centre"),
            new OptionItem(4L, "FFP", "FFP (Fresh Frozen Plasma)", "Blood Centre"),
            new OptionItem(5L, "PRP", "PRP (Platelet Rich Plasma)", "Blood Centre"),
            new OptionItem(6L, "PLATELET_RDP", "Platelet Concentrate (RDP)", "Blood Centre"),
            new OptionItem(7L, "PLATELET_SDP", "Single Donor Platelet (SDP)", "Blood Centre"),
            new OptionItem(8L, "SINGLE_DONOR_PLASMA", "Single Donor Plasma", "Blood Centre"),
            new OptionItem(9L, "CRYOPRECIPITATE", "Cryoprecipitate", "Blood Centre"),
            new OptionItem(10L, "CRYO_POOR_PLASMA", "Cryo Poor Plasma", "Blood Centre"),
            new OptionItem(11L, "OTHERS", "Others", "Blood Centre")
        );

        return new CaseSheetOptionsResponse(new ArrayList<>(depts), labTests, radStudies, bloodComponents, wardServices, medicines);
    }

    @Transactional(readOnly = true)
    public MatchPreviewResponse matchPreview(String specialization, String gender, Integer age) {
        String spec = trimToNull(specialization);
        List<CaseSheetResponse> matches = caseSheetRepository.findByActiveTrueOrderBySpecializationAscDiagnosisNameAsc().stream()
            .filter(s -> spec == null || spec.equalsIgnoreCase(s.getSpecialization()))
            .filter(s -> isEligibleFor(s, gender, age))
            .map(CaseSheetResponse::from)
            .toList();
        return new MatchPreviewResponse(spec, gender, age, matches.size(), matches);
    }

    @Transactional(readOnly = true)
    public LabTestTemplateResponse getLabTestTemplate(Long testId) {
        LabTest test = labTestRepository.findDetailedById(testId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found: " + testId));
        List<LabTestParamTemplateItem> params = List.of();
        if (labTestParameterRepository != null) {
            params = labTestParameterRepository.findByTestIdOrdered(test.getId(), false).stream()
                .map(p -> {
                    String refRange = "";
                    BigDecimal normalLow = null;
                    BigDecimal normalHigh = null;
                    BigDecimal criticalLow = null;
                    BigDecimal criticalHigh = null;
                    if (labReferenceRangeRepository != null) {
                        LabReferenceRange first = labReferenceRangeRepository.findByParameterIdOrdered(p.getId(), false)
                            .stream().findFirst().orElse(null);
                        if (first != null) {
                            normalLow = first.getNormalLow();
                            normalHigh = first.getNormalHigh();
                            criticalLow = first.getCriticalLow();
                            criticalHigh = first.getCriticalHigh();
                            if (first.getDisplayRange() != null && !first.getDisplayRange().isBlank()) {
                                refRange = first.getDisplayRange();
                            } else if (normalLow != null && normalHigh != null) {
                                refRange = normalLow.stripTrailingZeros().toPlainString()
                                    + " - "
                                    + normalHigh.stripTrailingZeros().toPlainString()
                                    + (p.getUnit() != null ? " " + p.getUnit() : "");
                            }
                        }
                    }
                    return new LabTestParamTemplateItem(
                        p.getId(),
                        p.getParameterCode(),
                        p.getParameterName(),
                        p.getGroupHeader(),
                        p.getUnit(),
                        p.getDataType(),
                        p.getAllowedOptions(),
                        refRange,
                        normalLow,
                        normalHigh,
                        criticalLow,
                        criticalHigh
                    );
                })
                .toList();
        }
        return new LabTestTemplateResponse(
            test.getId(),
            test.getTestCode(),
            test.getTestName(),
            test.getTestType(),
            params
        );
    }

    public boolean isEligibleFor(ClinicalModelCaseSheet s, String gender, Integer age) {
        if (s == null || !s.isActive()) return false;
        String g = gender == null ? "" : gender.trim().toUpperCase(Locale.ROOT);
        int resolvedAge = age != null ? age : 30;
        if (g.startsWith("M")) {
            return s.isMaleAllowed() && resolvedAge >= s.getMaleMinAge() && resolvedAge <= s.getMaleMaxAge();
        }
        if (g.startsWith("F")) {
            return s.isFemaleAllowed() && resolvedAge >= s.getFemaleMinAge() && resolvedAge <= s.getFemaleMaxAge();
        }
        return false;
    }

    private void applyRequest(ClinicalModelCaseSheet s, CaseSheetRequest r, Long existingId) {
        if (!Boolean.TRUE.equals(r.maleAllowed()) && !Boolean.TRUE.equals(r.femaleAllowed())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "At least one gender (Male or Female) must be allowed");
        }
        if (r.maleMinAge() > r.maleMaxAge()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Male minimum age cannot exceed maximum age");
        }
        if (r.femaleMinAge() > r.femaleMaxAge()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Female minimum age cannot exceed maximum age");
        }
        if (r.minStayDays() > r.maxStayDays()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Minimum stay days cannot exceed maximum stay days");
        }

        String code = trimToNull(r.caseSheetCode());
        if (code == null) {
            code = generateCode(r.specialization());
        } else {
            code = code.toUpperCase(Locale.ROOT);
        }
        boolean codeClash = existingId == null
            ? caseSheetRepository.existsByCaseSheetCodeIgnoreCase(code)
            : caseSheetRepository.existsByCaseSheetCodeIgnoreCaseAndIdNot(code, existingId);
        if (codeClash) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Case sheet code already exists: " + code);
        }

        s.setCaseSheetCode(code);
        s.setDiagnosisName(r.diagnosisName().trim());
        s.setIcdCode(trimToNull(r.icdCode()));
        s.setSpecialization(r.specialization().trim());
        s.setAdmissionType(trimOrDefault(r.admissionType(), "NORMAL").toUpperCase(Locale.ROOT));
        s.setActive(r.active() == null || r.active());

        s.setMaleAllowed(Boolean.TRUE.equals(r.maleAllowed()));
        s.setMaleMinAge(r.maleMinAge());
        s.setMaleMaxAge(r.maleMaxAge());
        s.setFemaleAllowed(Boolean.TRUE.equals(r.femaleAllowed()));
        s.setFemaleMinAge(r.femaleMinAge());
        s.setFemaleMaxAge(r.femaleMaxAge());

        s.setMinStayDays(r.minStayDays());
        s.setMaxStayDays(r.maxStayDays());

        s.setNursingDiagnosis(trimToNull(r.nursingDiagnosis()));
        s.setNursingExpectedGoal(trimToNull(r.nursingExpectedGoal()));
        s.setNursingInterventions(trimToNull(r.nursingInterventions()));
        s.setDefaultDietType(trimOrDefault(r.defaultDietType(), "NORMAL").toUpperCase(Locale.ROOT));

        s.setTempMinF(r.tempMinF() != null ? r.tempMinF() : new BigDecimal("97.6"));
        s.setTempMaxF(r.tempMaxF() != null ? r.tempMaxF() : new BigDecimal("99.4"));
        s.setPulseMin(r.pulseMin() != null ? r.pulseMin() : 70);
        s.setPulseMax(r.pulseMax() != null ? r.pulseMax() : 96);
        s.setBpSysMin(r.bpSysMin() != null ? r.bpSysMin() : 110);
        s.setBpSysMax(r.bpSysMax() != null ? r.bpSysMax() : 132);
        s.setBpDiaMin(r.bpDiaMin() != null ? r.bpDiaMin() : 70);
        s.setBpDiaMax(r.bpDiaMax() != null ? r.bpDiaMax() : 86);
        s.setSpo2Min(r.spo2Min() != null ? r.spo2Min() : 96);
        s.setSpo2Max(r.spo2Max() != null ? r.spo2Max() : 99);
        s.setRespRateMin(r.respRateMin() != null ? r.respRateMin() : 16);
        s.setRespRateMax(r.respRateMax() != null ? r.respRateMax() : 20);

        s.setFinalDiagnosis(trimToNull(r.finalDiagnosis()));
        s.setHospitalCourseTemplate(trimToNull(r.hospitalCourseTemplate()));
        s.setProceduresPerformedSummary(trimToNull(r.proceduresPerformedSummary()));
        s.setConditionOnDischarge(trimOrDefault(r.conditionOnDischarge(), "IMPROVED").toUpperCase(Locale.ROOT));
        s.setDischargeMedicationsText(trimToNull(r.dischargeMedicationsText()));
        s.setDietAndActivityAdvice(trimToNull(r.dietAndActivityAdvice()));
        s.setFollowUpInstructions(trimToNull(r.followUpInstructions()));
        s.setFollowUpDays(r.followUpDays() != null ? r.followUpDays() : 7);

        s.getDayNotes().clear();
        if (r.dayNotes() != null) {
            for (DayNoteDto dn : r.dayNotes()) {
                ModelCaseDayNote entity = new ModelCaseDayNote();
                entity.setCaseSheet(s);
                entity.setDayNumber(dn.dayNumber());
                entity.setRoundType(trimOrDefault(dn.roundType(), "MORNING").toUpperCase(Locale.ROOT));
                entity.setSeverityFlag(trimOrDefault(dn.severityFlag(), "STABLE").toUpperCase(Locale.ROOT));
                entity.setDoctorSubjective(trimToNull(dn.doctorSubjective()));
                entity.setDoctorObjective(trimToNull(dn.doctorObjective()));
                entity.setDoctorAssessment(trimToNull(dn.doctorAssessment()));
                entity.setDoctorPlanAndAdvice(trimToNull(dn.doctorPlanAndAdvice()));
                entity.setDoctorMedicationsSummary(trimToNull(dn.doctorMedicationsSummary()));
                entity.setNursingShift(trimOrDefault(dn.nursingShift(), "MORNING").toUpperCase(Locale.ROOT));
                entity.setNursingShiftNote(trimToNull(dn.nursingShiftNote()));
                entity.setNursingTaskTitle(trimToNull(dn.nursingTaskTitle()));
                entity.setNursingTaskCategory(trimOrDefault(dn.nursingTaskCategory(), "CARE").toUpperCase(Locale.ROOT));
                entity.setNursingTaskInstructions(trimToNull(dn.nursingTaskInstructions()));
                s.getDayNotes().add(entity);
            }
        }

        s.getInvestigations().clear();
        if (r.investigations() != null) {
            for (InvestigationDto inv : r.investigations()) {
                String cat = trimOrDefault(inv.category(), "LAB").toUpperCase(Locale.ROOT);
                ModelCaseInvestigation entity = new ModelCaseInvestigation();
                entity.setCaseSheet(s);
                entity.setCategory(cat);
                if ("LAB".equals(cat)) {
                    if (inv.labTestId() == null) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Lab investigation must select a lab test");
                    }
                    LabTest test = labTestRepository.findById(inv.labTestId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Lab test not found: " + inv.labTestId()));
                    entity.setLabTestId(test.getId());
                    entity.setItemCodeSnapshot(test.getTestCode());
                    entity.setItemNameSnapshot(test.getTestName());
                } else if ("RADIOLOGY".equals(cat)) {
                    if (inv.radiologyStudyId() == null) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Radiology investigation must select a study");
                    }
                    RadiologyStudy study = radiologyStudyRepository.findById(inv.radiologyStudyId())
                        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radiology study not found: " + inv.radiologyStudyId()));
                    entity.setRadiologyStudyId(study.getId());
                    entity.setItemCodeSnapshot(study.getStudyCode());
                    entity.setItemNameSnapshot(study.getStudyName());
                } else if ("BLOOD_CENTER".equals(cat)) {
                    String comp = trimToNull(inv.bloodComponentType());
                    if (comp == null) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Blood Center item must select a blood component");
                    }
                    int units = inv.bloodUnits() != null && inv.bloodUnits() > 0 ? Math.min(inv.bloodUnits(), 10) : 1;
                    String bg = trimOrDefault(inv.bloodGroup(), "AUTO").toUpperCase(Locale.ROOT);
                    entity.setBloodComponentType(comp.toUpperCase(Locale.ROOT));
                    entity.setBloodGroup(bg);
                    entity.setBloodUnits(units);
                    entity.setItemCodeSnapshot(comp.toUpperCase(Locale.ROOT));
                    entity.setItemNameSnapshot(comp.toUpperCase(Locale.ROOT) + " (" + units + " unit" + (units > 1 ? "s" : "") + ")");
                } else {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Investigation category must be LAB, RADIOLOGY, or BLOOD_CENTER");
                }
                entity.setDayNumber(inv.dayNumber());
                entity.setPriority(trimOrDefault(inv.priority(), "ROUTINE").toUpperCase(Locale.ROOT));
                entity.setClinicalIndication(trimToNull(inv.clinicalIndication()));
                entity.setMandatory(inv.mandatory() == null || inv.mandatory());
                entity.setResultValuesJson(toResultValuesJson(inv.resultValues()));
                entity.setDescriptiveFindings(trimToNull(inv.descriptiveFindings()));
                entity.setDescriptiveImpression(trimToNull(inv.descriptiveImpression()));
                entity.setCultureOrganism(trimToNull(inv.cultureOrganism()));
                entity.setCultureColonyCount(trimToNull(inv.cultureColonyCount()));
                entity.setPathologistNote(trimToNull(inv.pathologistNote()));
                s.getInvestigations().add(entity);
            }
        }

        s.getTreatments().clear();
        if (r.treatments() != null) {
            for (TreatmentDto tr : r.treatments()) {
                String type = trimOrDefault(tr.treatmentType(), "MEDICATION").toUpperCase(Locale.ROOT);
                ModelCaseTreatment entity = new ModelCaseTreatment();
                entity.setCaseSheet(s);
                entity.setTreatmentType(type);
                if ("MEDICATION".equals(type)) {
                    if (trimToNull(tr.drugName()) == null) {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Drug name is required for medication treatment");
                    }
                    entity.setDrugName(tr.drugName().trim());
                    entity.setDose(trimOrDefault(tr.dose(), "1 Tab"));
                    entity.setRoute(trimOrDefault(tr.route(), "ORAL").toUpperCase(Locale.ROOT));
                    entity.setFrequency(trimOrDefault(tr.frequency(), "BD").toUpperCase(Locale.ROOT));
                    entity.setScheduleTimes(trimToNull(tr.scheduleTimes()));
                    entity.setDurationDays(Math.max(1, tr.durationDays()));
                } else if ("SERVICE_PROCEDURE".equals(type)) {
                    if (tr.serviceId() != null) {
                        ServiceMaster svc = serviceMasterRepository.findById(tr.serviceId())
                            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found: " + tr.serviceId()));
                        entity.setServiceId(svc.getId());
                        entity.setServiceNameSnapshot(svc.getName());
                    } else if (trimToNull(tr.serviceNameSnapshot()) != null) {
                        entity.setServiceNameSnapshot(tr.serviceNameSnapshot().trim());
                    } else {
                        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Procedure treatment requires a service selection or name");
                    }
                    entity.setDurationDays(Math.max(1, tr.durationDays()));
                } else {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Treatment type must be MEDICATION or SERVICE_PROCEDURE");
                }
                entity.setStartDay(Math.max(1, tr.startDay()));
                entity.setDailyRepeat(Boolean.TRUE.equals(tr.dailyRepeat()));
                entity.setQuantity(Math.max(1, tr.quantity()));
                entity.setInstructions(trimToNull(tr.instructions()));
                s.getTreatments().add(entity);
            }
        }
    }

    private String generateCode(String specialization) {
        String prefix = "CS-" + (specialization == null ? "GEN" : specialization.replaceAll("[^A-Za-z]", "").toUpperCase(Locale.ROOT));
        if (prefix.length() > 7) prefix = prefix.substring(0, 7);
        int seq = 1;
        String candidate = prefix + "-" + String.format("%03d", seq);
        while (caseSheetRepository.existsByCaseSheetCodeIgnoreCase(candidate)) {
            seq++;
            candidate = prefix + "-" + String.format("%03d", seq);
        }
        return candidate;
    }

    private String trimToNull(String value) {
        if (value == null) return null;
        String t = value.trim();
        return t.isEmpty() ? null : t;
    }

    private String trimOrDefault(String value, String fallback) {
        String t = trimToNull(value);
        return t != null ? t : fallback;
    }
}
