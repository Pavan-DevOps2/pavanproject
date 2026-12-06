package com.hospital.management.service;

import com.hospital.management.dto.BedRequest;
import com.hospital.management.dto.DepartmentRequest;
import com.hospital.management.dto.IpManagementOverviewResponse;
import com.hospital.management.dto.WardRequest;
import com.hospital.management.entity.IpDepartment;
import com.hospital.management.entity.IpWard;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.entity.WardBed;
import com.hospital.management.repository.IpDepartmentRepository;
import com.hospital.management.repository.IpWardRepository;
import com.hospital.management.repository.OpDepartmentRepository;
import com.hospital.management.repository.WardBedRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
public class IpManagementService {
    private static final List<String[]> DEFAULT_DEPARTMENTS = List.of(
        new String[]{"General Medicine", "GENMED"},
        new String[]{"Cardiology", "CARD"},
        new String[]{"Orthopedics", "ORTHO"},
        new String[]{"Pediatrics", "PED"},
        new String[]{"General Surgery", "GENSURG"},
        new String[]{"Obst & Gynaec", "OBG"},
        new String[]{"ENT", "ENT"},
        new String[]{"Ophthalmology", "OPHTH"},
        new String[]{"Casualty", "CAS"},
        new String[]{"Chest & TB", "CHEST"},
        new String[]{"Dental", "DENT"},
        new String[]{"NRP", "NRP"}
    );

    private final IpDepartmentRepository departmentRepository;
    private final IpWardRepository wardRepository;
    private final WardBedRepository wardBedRepository;
    private OpDepartmentRepository opDepartmentRepository;

    public IpManagementService(
        IpDepartmentRepository departmentRepository,
        IpWardRepository wardRepository,
        WardBedRepository wardBedRepository
    ) {
        this.departmentRepository = departmentRepository;
        this.wardRepository = wardRepository;
        this.wardBedRepository = wardBedRepository;
    }

    @Autowired(required = false)
    public void setOpDepartmentRepository(OpDepartmentRepository opDepartmentRepository) {
        this.opDepartmentRepository = opDepartmentRepository;
    }

    @EventListener(ApplicationReadyEvent.class)
    @Order(20)
    @Transactional
    public void seedDefaultsIfEmpty() {
        if (departmentRepository.count() == 0) {
            List<IpDepartment> depts = DEFAULT_DEPARTMENTS.stream()
                .map(pair -> {
                    IpDepartment d = new IpDepartment();
                    d.setName(pair[0]);
                    d.setCode(pair[1]);
                    d.setActive(true);
                    return d;
                })
                .toList();
            departmentRepository.saveAll(depts);
        }
    }

    @Transactional(readOnly = true)
    public IpManagementOverviewResponse getOverview() {
        return new IpManagementOverviewResponse(
            departmentRepository.findAllByOrderByNameAsc(),
            wardRepository.findAllByOrderByWardNameAsc(),
            wardBedRepository.findAllByOrderByWardNameAscBedNumberAsc()
        );
    }

    @Transactional(readOnly = true)
    public List<IpDepartment> listDepartments() {
        return departmentRepository.findAllByOrderByNameAsc();
    }

    @Transactional
    public synchronized IpDepartment createDepartment(DepartmentRequest request) {
        String name = request.name().trim();
        if (departmentRepository.existsByNameIgnoreCase(name)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Department '" + name + "' already exists"
            );
        }
        IpDepartment dept = new IpDepartment();
        dept.setName(name);
        dept.setCode(trimToNull(request.code()) != null ? request.code().trim().toUpperCase() : null);
        dept.setActive(true);
        return departmentRepository.save(dept);
    }

    @Transactional
    public synchronized IpDepartment updateDepartment(Long departmentId, DepartmentRequest request) {
        IpDepartment dept = departmentRepository.findById(departmentId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
        String name = request.name().trim();
        departmentRepository.findByNameIgnoreCase(name)
            .filter(existing -> !existing.getId().equals(departmentId))
            .ifPresent(existing -> {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Department '" + name + "' already exists"
                );
            });

        String oldName = dept.getName();
        dept.setName(name);
        dept.setCode(trimToNull(request.code()) != null ? request.code().trim().toUpperCase() : null);
        IpDepartment saved = departmentRepository.save(dept);

        if (!oldName.equals(name)) {
            List<IpWard> linkedWards = wardRepository.findByDepartmentNameIgnoreCase(oldName);
            for (IpWard ward : linkedWards) {
                ward.setDepartmentName(name);
            }
            if (!linkedWards.isEmpty()) {
                wardRepository.saveAll(linkedWards);
            }
        }
        return saved;
    }

    @Transactional
    public synchronized IpDepartment toggleDepartmentStatus(Long departmentId) {
        IpDepartment dept = departmentRepository.findById(departmentId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Department not found"));
        dept.setActive(!dept.isActive());
        return departmentRepository.save(dept);
    }

    @Transactional(readOnly = true)
    public List<IpWard> listWards() {
        return wardRepository.findAllByOrderByWardNameAsc();
    }

    @Transactional
    public synchronized IpWard createWard(WardRequest request) {
        String wardName = request.wardName().trim().toUpperCase();
        String deptName = request.departmentName().trim();
        if (wardRepository.existsByWardNameIgnoreCase(wardName)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Ward '" + wardName + "' already exists"
            );
        }
        String resolvedSpecialization = resolveActiveSpecializationName(deptName);
        IpWard ward = new IpWard();
        ward.setWardName(wardName);
        ward.setDepartmentName(resolvedSpecialization);
        ward.setFloor(trimToNull(request.floor()));
        ward.setActive(true);
        return wardRepository.save(ward);
    }

    @Transactional
    public synchronized IpWard updateWard(Long wardId, WardRequest request) {
        IpWard ward = wardRepository.findById(wardId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ward not found"));
        String wardName = request.wardName().trim().toUpperCase();
        String deptName = request.departmentName().trim();

        wardRepository.findByWardNameIgnoreCase(wardName)
            .filter(existing -> !existing.getId().equals(wardId))
            .ifPresent(existing -> {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Ward '" + wardName + "' already exists"
                );
            });
        String resolvedSpecialization = resolveActiveSpecializationName(deptName);

        String oldWardName = ward.getWardName();
        if (!oldWardName.equalsIgnoreCase(wardName)) {
            List<WardBed> linkedBeds = wardBedRepository.findByWardNameIgnoreCase(oldWardName);
            boolean hasOccupied = linkedBeds.stream().anyMatch(b -> "OCCUPIED".equalsIgnoreCase(b.getStatus()));
            if (hasOccupied) {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Cannot rename ward '" + oldWardName + "' while it has occupied beds"
                );
            }
            for (WardBed bed : linkedBeds) {
                bed.setWardName(wardName);
            }
            if (!linkedBeds.isEmpty()) {
                wardBedRepository.saveAll(linkedBeds);
            }
        }

        ward.setWardName(wardName);
        ward.setDepartmentName(resolvedSpecialization);
        ward.setFloor(trimToNull(request.floor()));
        return wardRepository.save(ward);
    }

    private String resolveActiveSpecializationName(String specializationName) {
        if (opDepartmentRepository != null) {
            var opOpt = opDepartmentRepository.findByNameIgnoreCase(specializationName);
            if (opOpt.isPresent()) {
                OpDepartment opDept = opOpt.get();
                if (!opDept.isActive()) {
                    throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST, "Specialization '" + opDept.getName() + "' is disabled"
                    );
                }
                return opDept.getName();
            }
        }
        IpDepartment ipDept = departmentRepository.findByNameIgnoreCase(specializationName)
            .orElseThrow(() -> new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Specialization '" + specializationName + "' does not exist"
            ));
        if (!ipDept.isActive()) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Specialization '" + ipDept.getName() + "' is disabled"
            );
        }
        return ipDept.getName();
    }

    @Transactional
    public synchronized IpWard toggleWardStatus(Long wardId) {
        IpWard ward = wardRepository.findById(wardId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ward not found"));
        ward.setActive(!ward.isActive());
        return wardRepository.save(ward);
    }

    @Transactional
    public synchronized WardBed createBed(BedRequest request) {
        String wardName = request.wardName().trim().toUpperCase();
        String bedNumber = request.bedNumber().trim().toUpperCase();
        String bedType = request.bedType().trim().toUpperCase();

        if (!wardRepository.existsByWardNameIgnoreCase(wardName)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Ward '" + wardName + "' does not exist. Create the ward first."
            );
        }
        if (wardBedRepository.existsByBedNumberIgnoreCase(bedNumber)) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Bed number '" + bedNumber + "' already exists"
            );
        }

        WardBed bed = new WardBed();
        bed.setWardName(wardName);
        bed.setBedNumber(bedNumber);
        bed.setBedType(bedType);
        bed.setStatus("AVAILABLE");
        return wardBedRepository.save(bed);
    }

    @Transactional
    public synchronized WardBed updateBed(Long bedId, BedRequest request) {
        WardBed bed = wardBedRepository.findById(bedId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bed not found"));
        if ("OCCUPIED".equalsIgnoreCase(bed.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Cannot edit occupied bed '" + bed.getBedNumber() + "'"
            );
        }
        String wardName = request.wardName().trim().toUpperCase();
        String bedNumber = request.bedNumber().trim().toUpperCase();
        String bedType = request.bedType().trim().toUpperCase();

        if (!wardRepository.existsByWardNameIgnoreCase(wardName)) {
            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST, "Ward '" + wardName + "' does not exist"
            );
        }
        wardBedRepository.findByBedNumberIgnoreCase(bedNumber)
            .filter(existing -> !existing.getId().equals(bedId))
            .ifPresent(existing -> {
                throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Bed number '" + bedNumber + "' already exists"
                );
            });

        bed.setWardName(wardName);
        bed.setBedNumber(bedNumber);
        bed.setBedType(bedType);
        return wardBedRepository.save(bed);
    }

    @Transactional
    public synchronized WardBed toggleBedStatus(Long bedId) {
        WardBed bed = wardBedRepository.findById(bedId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bed not found"));
        if ("OCCUPIED".equalsIgnoreCase(bed.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT, "Cannot disable occupied bed '" + bed.getBedNumber() + "'"
            );
        }
        bed.setStatus("DISABLED".equalsIgnoreCase(bed.getStatus()) ? "AVAILABLE" : "DISABLED");
        bed.setCurrentIpid(null);
        return wardBedRepository.save(bed);
    }

    @Transactional
    public synchronized void deleteWard(Long wardId) {
        IpWard ward = wardRepository.findById(wardId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ward not found"));
        List<WardBed> beds = wardBedRepository.findByWardNameIgnoreCase(ward.getWardName());
        boolean hasOccupied = beds.stream().anyMatch(b -> "OCCUPIED".equalsIgnoreCase(b.getStatus()));
        if (hasOccupied) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cannot delete ward '" + ward.getWardName() + "' because it has occupied beds"
            );
        }
        wardBedRepository.deleteAll(beds);
        wardRepository.delete(ward);
    }

    @Transactional
    public synchronized void deleteBed(Long bedId) {
        WardBed bed = wardBedRepository.findById(bedId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Bed not found"));
        if ("OCCUPIED".equalsIgnoreCase(bed.getStatus())) {
            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Cannot delete occupied bed '" + bed.getBedNumber() + "'"
            );
        }
        wardBedRepository.delete(bed);
    }

    private String trimToNull(String val) {
        if (val == null) return null;
        String trimmed = val.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
