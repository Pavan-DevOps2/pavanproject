package com.hospital.management.service;

import com.hospital.management.dto.MrdDtos.*;
import com.hospital.management.entity.MrdDeficiencyTemplate;
import com.hospital.management.entity.MrdIcdCode;
import com.hospital.management.entity.MrdRackLocation;
import com.hospital.management.repository.MrdDeficiencyTemplateRepository;
import com.hospital.management.repository.MrdFileRecordRepository;
import com.hospital.management.repository.MrdIcdCodeRepository;
import com.hospital.management.repository.MrdRackLocationRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class MrdMasterService {

    private final MrdRackLocationRepository rackRepository;
    private final MrdDeficiencyTemplateRepository templateRepository;
    private final MrdIcdCodeRepository icdCodeRepository;
    private final MrdFileRecordRepository fileRepository;

    public MrdMasterService(
        MrdRackLocationRepository rackRepository,
        MrdDeficiencyTemplateRepository templateRepository,
        MrdIcdCodeRepository icdCodeRepository,
        MrdFileRecordRepository fileRepository
    ) {
        this.rackRepository = rackRepository;
        this.templateRepository = templateRepository;
        this.icdCodeRepository = icdCodeRepository;
        this.fileRepository = fileRepository;
    }

    // ---- Racks ----

    @Transactional(readOnly = true)
    public List<RackResponse> listRacks(String q, boolean activeOnly) {
        String needle = q == null ? "" : q.trim();
        return rackRepository.search(needle, activeOnly).stream()
            .map(r -> RackResponse.from(r, fileRepository.countByRackLocationId(r.getId())))
            .toList();
    }

    @Transactional
    public RackResponse createRack(RackRequest req) {
        String code = req.rackCode().trim().toUpperCase();
        if (rackRepository.existsByRackCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Rack code already exists: " + code);
        }
        MrdRackLocation r = new MrdRackLocation();
        applyRack(r, code, req);
        MrdRackLocation saved = rackRepository.save(r);
        return RackResponse.from(saved, 0);
    }

    @Transactional
    public RackResponse updateRack(Long id, RackRequest req) {
        MrdRackLocation r = rackRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rack not found."));
        String code = req.rackCode().trim().toUpperCase();
        rackRepository.findByRackCodeIgnoreCase(code)
            .filter(other -> !other.getId().equals(id))
            .ifPresent(other -> {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Rack code already exists: " + code);
            });
        applyRack(r, code, req);
        MrdRackLocation saved = rackRepository.save(r);
        return RackResponse.from(saved, fileRepository.countByRackLocationId(saved.getId()));
    }

    @Transactional
    public RackResponse toggleRackStatus(Long id) {
        MrdRackLocation r = rackRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Rack not found."));
        r.setActive(!r.isActive());
        MrdRackLocation saved = rackRepository.save(r);
        return RackResponse.from(saved, fileRepository.countByRackLocationId(saved.getId()));
    }

    private void applyRack(MrdRackLocation r, String code, RackRequest req) {
        r.setRackCode(code);
        r.setRoomName(req.roomName().trim());
        r.setRackLabel(req.rackLabel().trim());
        r.setShelfRange(trimToNull(req.shelfRange()));
        r.setCapacity(req.capacity() != null ? req.capacity() : 250);
        r.setNotes(trimToNull(req.notes()));
        if (req.active() != null) r.setActive(req.active());
    }

    // ---- Deficiency Checklist Templates ----

    @Transactional(readOnly = true)
    public List<DeficiencyTemplateResponse> listTemplates(String q, boolean activeOnly) {
        String needle = q == null ? "" : q.trim();
        return templateRepository.search(needle, activeOnly).stream()
            .map(DeficiencyTemplateResponse::from)
            .toList();
    }

    @Transactional
    public DeficiencyTemplateResponse createTemplate(DeficiencyTemplateRequest req) {
        String code = req.itemCode().trim().toUpperCase();
        if (templateRepository.existsByItemCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Checklist code already exists: " + code);
        }
        MrdDeficiencyTemplate t = new MrdDeficiencyTemplate();
        applyTemplate(t, code, req);
        return DeficiencyTemplateResponse.from(templateRepository.save(t));
    }

    @Transactional
    public DeficiencyTemplateResponse updateTemplate(Long id, DeficiencyTemplateRequest req) {
        MrdDeficiencyTemplate t = templateRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deficiency template not found."));
        String code = req.itemCode().trim().toUpperCase();
        templateRepository.findByItemCodeIgnoreCase(code)
            .filter(other -> !other.getId().equals(id))
            .ifPresent(other -> {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "Checklist code already exists: " + code);
            });
        applyTemplate(t, code, req);
        return DeficiencyTemplateResponse.from(templateRepository.save(t));
    }

    @Transactional
    public DeficiencyTemplateResponse toggleTemplateStatus(Long id) {
        MrdDeficiencyTemplate t = templateRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Deficiency template not found."));
        t.setActive(!t.isActive());
        return DeficiencyTemplateResponse.from(templateRepository.save(t));
    }

    private void applyTemplate(MrdDeficiencyTemplate t, String code, DeficiencyTemplateRequest req) {
        t.setItemCode(code);
        t.setItemName(req.itemName().trim());
        t.setCategory(req.category().trim().toUpperCase());
        if (req.mandatory() != null) t.setMandatory(req.mandatory());
        t.setDefaultDueDays(req.defaultDueDays() != null ? req.defaultDueDays() : 3);
        t.setDisplayOrder(req.displayOrder() != null ? req.displayOrder() : 10);
        if (req.active() != null) t.setActive(req.active());
    }

    // ---- ICD-10 Master ----

    @Transactional(readOnly = true)
    public List<IcdCodeResponse> searchIcdCodes(String q, String category, boolean activeOnly, int limit) {
        String needle = q == null ? "" : q.trim();
        int safeLimit = Math.min(Math.max(limit, 1), 200);
        return icdCodeRepository.search(needle, trimToNull(category), activeOnly, PageRequest.of(0, safeLimit))
            .stream()
            .map(IcdCodeResponse::from)
            .toList();
    }

    @Transactional
    public IcdCodeResponse createIcdCode(IcdCodeRequest req) {
        String code = req.icdCode().trim().toUpperCase();
        if (icdCodeRepository.existsByIcdCodeIgnoreCase(code)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "ICD code already exists: " + code);
        }
        MrdIcdCode c = new MrdIcdCode();
        applyIcdCode(c, code, req);
        return IcdCodeResponse.from(icdCodeRepository.save(c));
    }

    @Transactional
    public IcdCodeResponse updateIcdCode(Long id, IcdCodeRequest req) {
        MrdIcdCode c = icdCodeRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ICD code not found."));
        String code = req.icdCode().trim().toUpperCase();
        icdCodeRepository.findByIcdCodeIgnoreCase(code)
            .filter(other -> !other.getId().equals(id))
            .ifPresent(other -> {
                throw new ResponseStatusException(HttpStatus.CONFLICT, "ICD code already exists: " + code);
            });
        applyIcdCode(c, code, req);
        return IcdCodeResponse.from(icdCodeRepository.save(c));
    }

    @Transactional
    public IcdCodeResponse toggleIcdCodeStatus(Long id) {
        MrdIcdCode c = icdCodeRepository.findById(id)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "ICD code not found."));
        c.setActive(!c.isActive());
        return IcdCodeResponse.from(icdCodeRepository.save(c));
    }

    private void applyIcdCode(MrdIcdCode c, String code, IcdCodeRequest req) {
        c.setIcdCode(code);
        c.setTitle(req.title().trim());
        c.setChapter(trimToNull(req.chapter()));
        c.setCategory(req.category().trim().toUpperCase());
        if (req.active() != null) c.setActive(req.active());
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String t = val.trim();
        return t.isEmpty() ? null : t;
    }
}
