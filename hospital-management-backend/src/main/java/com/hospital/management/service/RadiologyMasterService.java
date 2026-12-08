package com.hospital.management.service;

import com.hospital.management.dto.RadiologyDtos.*;
import com.hospital.management.entity.RadiologyModality;
import com.hospital.management.entity.RadiologyReportTemplate;
import com.hospital.management.entity.RadiologyStudy;
import com.hospital.management.entity.ServiceCategory;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.RadiologyModalityRepository;
import com.hospital.management.repository.RadiologyReportTemplateRepository;
import com.hospital.management.repository.RadiologyStudyRepository;
import com.hospital.management.repository.ServiceCategoryRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;

@Service
public class RadiologyMasterService {

    private final RadiologyModalityRepository modalityRepository;
    private final RadiologyStudyRepository studyRepository;
    private final RadiologyReportTemplateRepository templateRepository;
    private final ServiceCategoryRepository serviceCategoryRepository;
    private final ServiceMasterRepository serviceMasterRepository;

    public RadiologyMasterService(
        RadiologyModalityRepository modalityRepository,
        RadiologyStudyRepository studyRepository,
        RadiologyReportTemplateRepository templateRepository,
        ServiceCategoryRepository serviceCategoryRepository,
        ServiceMasterRepository serviceMasterRepository
    ) {
        this.modalityRepository = modalityRepository;
        this.studyRepository = studyRepository;
        this.templateRepository = templateRepository;
        this.serviceCategoryRepository = serviceCategoryRepository;
        this.serviceMasterRepository = serviceMasterRepository;
    }

    // ---- Modalities ----

    @Transactional(readOnly = true)
    public List<ModalityResponse> listModalities(String q, boolean activeOnly) {
        return modalityRepository.search(trimToNull(q), activeOnly).stream()
            .map(ModalityResponse::from)
            .toList();
    }

    @Transactional
    public ModalityResponse createModality(ModalityRequest req) {
        String code = req.modalityCode().trim().toUpperCase(Locale.ROOT);
        String name = req.modalityName().trim();
        if (modalityRepository.existsByModalityCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Modality code already exists: " + code);
        }
        if (modalityRepository.existsByModalityNameIgnoreCase(name)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Modality name already exists: " + name);
        }
        RadiologyModality m = new RadiologyModality();
        m.setModalityCode(code);
        m.setModalityName(name);
        m.setModalityType(req.modalityType().trim().toUpperCase(Locale.ROOT));
        m.setRoomLocation(trimToNull(req.roomLocation()));
        m.setDefaultTatHours(req.defaultTatHours() != null ? req.defaultTatHours() : 4);
        m.setActive(req.active() == null || req.active());
        return ModalityResponse.from(modalityRepository.save(m));
    }

    @Transactional
    public ModalityResponse updateModality(Long id, ModalityRequest req) {
        RadiologyModality m = modalityRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Modality not found: " + id));
        String code = req.modalityCode().trim().toUpperCase(Locale.ROOT);
        modalityRepository.findByModalityCodeIgnoreCase(code)
            .filter(other -> !other.getId().equals(id))
            .ifPresent(other -> {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Modality code already exists: " + code);
            });
        m.setModalityCode(code);
        m.setModalityName(req.modalityName().trim());
        m.setModalityType(req.modalityType().trim().toUpperCase(Locale.ROOT));
        m.setRoomLocation(trimToNull(req.roomLocation()));
        if (req.defaultTatHours() != null) m.setDefaultTatHours(req.defaultTatHours());
        if (req.active() != null) m.setActive(req.active());
        return ModalityResponse.from(modalityRepository.save(m));
    }

    @Transactional
    public ModalityResponse toggleModalityStatus(Long id) {
        RadiologyModality m = modalityRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Modality not found: " + id));
        m.setActive(!m.isActive());
        return ModalityResponse.from(modalityRepository.save(m));
    }

    // ---- Studies ----

    @Transactional(readOnly = true)
    public List<StudyResponse> listStudies(String q, String modalityType, boolean activeOnly) {
        return studyRepository.search(trimToNull(q), trimToNull(modalityType), activeOnly).stream()
            .map(StudyResponse::from)
            .toList();
    }

    @Transactional
    public StudyResponse createStudy(StudyRequest req) {
        String code = req.studyCode().trim().toUpperCase(Locale.ROOT);
        if (studyRepository.existsByStudyCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Study code already exists: " + code);
        }
        RadiologyModality modality = modalityRepository.findById(req.modalityId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Modality not found"));

        RadiologyStudy s = new RadiologyStudy();
        applyStudyRequest(s, req, code, modality);
        s.setActive(req.active() == null || req.active());
        RadiologyStudy saved = studyRepository.save(s);
        upsertLinkedService(saved);
        return StudyResponse.from(studyRepository.findDetailedById(saved.getId()).orElse(saved));
    }

    @Transactional
    public StudyResponse updateStudy(Long id, StudyRequest req) {
        RadiologyStudy s = studyRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radiology study not found: " + id));
        String code = req.studyCode().trim().toUpperCase(Locale.ROOT);
        studyRepository.findByStudyCodeIgnoreCase(code)
            .filter(other -> !other.getId().equals(id))
            .ifPresent(other -> {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Study code already exists: " + code);
            });
        RadiologyModality modality = modalityRepository.findById(req.modalityId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Modality not found"));

        applyStudyRequest(s, req, code, modality);
        if (req.active() != null) s.setActive(req.active());
        RadiologyStudy saved = studyRepository.save(s);
        upsertLinkedService(saved);
        return StudyResponse.from(studyRepository.findDetailedById(saved.getId()).orElse(saved));
    }

    @Transactional
    public StudyResponse toggleStudyStatus(Long id) {
        RadiologyStudy s = studyRepository.findDetailedById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radiology study not found: " + id));
        s.setActive(!s.isActive());
        RadiologyStudy saved = studyRepository.save(s);
        serviceMasterRepository.findByRadiologyStudyId(saved.getId()).ifPresent(svc -> {
            svc.setActive(saved.isActive());
            serviceMasterRepository.save(svc);
        });
        return StudyResponse.from(saved);
    }

    @Transactional
    public int syncStudiesToServices() {
        ServiceCategory radCat = serviceCategoryRepository.findByCodeIgnoreCase("RAD").orElse(null);
        if (radCat == null) return 0;
        int synced = 0;
        for (RadiologyStudy study : studyRepository.findAll()) {
            if (serviceMasterRepository.findByRadiologyStudyId(study.getId()).isPresent()) continue;
            ServiceMaster existingByCode = serviceMasterRepository.findByCodeIgnoreCase(study.getStudyCode()).orElse(null);
            if (existingByCode != null) {
                if (existingByCode.getRadiologyStudy() == null) {
                    existingByCode.setRadiologyStudy(study);
                    serviceMasterRepository.save(existingByCode);
                    synced++;
                }
                continue;
            }
            ServiceMaster svc = new ServiceMaster();
            svc.setCode(study.getStudyCode());
            svc.setName(study.getStudyName());
            svc.setCategory(radCat);
            svc.setRadiologyStudy(study);
            svc.setOpRate(study.getOpRate());
            svc.setIpGeneralRate(study.getIpGeneralRate());
            svc.setIpSpecialRate(study.getIpSpecialRate());
            svc.setIpIcuRate(study.getIpIcuRate());
            svc.setTaxPercent(BigDecimal.ZERO);
            svc.setFeeType("Cash");
            svc.setActive(study.isActive());
            serviceMasterRepository.save(svc);
            synced++;
        }
        return synced;
    }

    // ---- Templates ----

    @Transactional(readOnly = true)
    public List<TemplateResponse> listTemplates(String q, String modalityType, boolean activeOnly) {
        return templateRepository.search(trimToNull(q), trimToNull(modalityType), activeOnly).stream()
            .map(TemplateResponse::from)
            .toList();
    }

    @Transactional
    public TemplateResponse createTemplate(TemplateRequest req) {
        String code = req.templateCode().trim().toUpperCase(Locale.ROOT);
        if (templateRepository.existsByTemplateCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Template code already exists: " + code);
        }
        RadiologyReportTemplate tpl = new RadiologyReportTemplate();
        applyTemplateRequest(tpl, req, code);
        tpl.setActive(req.active() == null || req.active());
        return TemplateResponse.from(templateRepository.save(tpl));
    }

    @Transactional
    public TemplateResponse updateTemplate(Long id, TemplateRequest req) {
        RadiologyReportTemplate tpl = templateRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Template not found: " + id));
        String code = req.templateCode().trim().toUpperCase(Locale.ROOT);
        templateRepository.findByTemplateCodeIgnoreCase(code)
            .filter(other -> !other.getId().equals(id))
            .ifPresent(other -> {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Template code already exists: " + code);
            });
        applyTemplateRequest(tpl, req, code);
        if (req.active() != null) tpl.setActive(req.active());
        return TemplateResponse.from(templateRepository.save(tpl));
    }

    @Transactional
    public TemplateResponse toggleTemplateStatus(Long id) {
        RadiologyReportTemplate tpl = templateRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Template not found: " + id));
        tpl.setActive(!tpl.isActive());
        return TemplateResponse.from(templateRepository.save(tpl));
    }

    private void applyStudyRequest(RadiologyStudy s, StudyRequest req, String code, RadiologyModality modality) {
        s.setStudyCode(code);
        s.setStudyName(req.studyName().trim());
        s.setModality(modality);
        s.setBodyPart(trimToNull(req.bodyPart()));
        s.setContrastApplicable(Boolean.TRUE.equals(req.contrastApplicable()));
        s.setConsentRequired(Boolean.TRUE.equals(req.consentRequired()));
        s.setPrepInstructions(trimToNull(req.prepInstructions()));
        s.setTatHours(req.tatHours() != null ? req.tatHours() : modality.getDefaultTatHours());
        s.setOpRate(req.opRate());
        s.setIpGeneralRate(req.ipGeneralRate());
        s.setIpSpecialRate(req.ipSpecialRate());
        s.setIpIcuRate(req.ipIcuRate());
    }

    private void applyTemplateRequest(RadiologyReportTemplate tpl, TemplateRequest req, String code) {
        RadiologyStudy study = null;
        if (req.studyId() != null) {
            study = studyRepository.findById(req.studyId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Radiology study not found"));
        }
        tpl.setTemplateCode(code);
        tpl.setTemplateName(req.templateName().trim());
        tpl.setModalityType(req.modalityType().trim().toUpperCase(Locale.ROOT));
        tpl.setStudy(study);
        tpl.setDefaultTechnique(trimToNull(req.defaultTechnique()));
        tpl.setDefaultFindings(req.defaultFindings().trim());
        tpl.setDefaultImpression(req.defaultImpression().trim());
    }

    private void upsertLinkedService(RadiologyStudy study) {
        ServiceCategory radCat = serviceCategoryRepository.findByCodeIgnoreCase("RAD").orElse(null);
        if (radCat == null) return;
        ServiceMaster svc = serviceMasterRepository.findByRadiologyStudyId(study.getId())
            .orElseGet(() -> serviceMasterRepository.findByCodeIgnoreCase(study.getStudyCode()).orElseGet(ServiceMaster::new));
        if (svc.getId() == null) {
            svc.setCode(study.getStudyCode());
            svc.setCategory(radCat);
            svc.setTaxPercent(BigDecimal.ZERO);
            svc.setFeeType("Cash");
        }
        svc.setName(study.getStudyName());
        svc.setRadiologyStudy(study);
        svc.setOpRate(study.getOpRate());
        svc.setIpGeneralRate(study.getIpGeneralRate());
        svc.setIpSpecialRate(study.getIpSpecialRate());
        svc.setIpIcuRate(study.getIpIcuRate());
        svc.setActive(study.isActive());
        serviceMasterRepository.save(svc);
    }

    static String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }
}
