package com.hospital.management.service;

import com.hospital.management.dto.BedRequest;
import com.hospital.management.dto.DepartmentRequest;
import com.hospital.management.dto.WardRequest;
import com.hospital.management.entity.IpDepartment;
import com.hospital.management.entity.IpWard;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.entity.WardBed;
import com.hospital.management.repository.IpDepartmentRepository;
import com.hospital.management.repository.IpWardRepository;
import com.hospital.management.repository.OpDepartmentRepository;
import com.hospital.management.repository.WardBedRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IpManagementServiceTest {

    @Mock private IpDepartmentRepository departmentRepository;
    @Mock private IpWardRepository wardRepository;
    @Mock private WardBedRepository wardBedRepository;

    private IpManagementService service;

    @BeforeEach
    void setUp() {
        service = new IpManagementService(departmentRepository, wardRepository, wardBedRepository);
    }

    @Test
    void createsDepartmentWhenUnique() {
        when(departmentRepository.existsByNameIgnoreCase("Neurology")).thenReturn(false);
        when(departmentRepository.save(any(IpDepartment.class))).thenAnswer(inv -> {
            IpDepartment d = inv.getArgument(0);
            d.setId(1L);
            return d;
        });

        IpDepartment created = service.createDepartment(new DepartmentRequest("Neurology", "neuro"));

        assertEquals("Neurology", created.getName());
        assertEquals("NEURO", created.getCode());
    }

    @Test
    void rejectsDuplicateWard() {
        when(wardRepository.existsByWardNameIgnoreCase("NEURO-WARD-1")).thenReturn(true);
        assertThrows(
            ResponseStatusException.class,
            () -> service.createWard(new WardRequest("Neuro-Ward-1", "Neurology", "2nd Floor"))
        );
    }

    @Test
    void createsWardAndBedNumber() {
        IpDepartment neuro = new IpDepartment();
        neuro.setId(1L);
        neuro.setName("Neurology");
        neuro.setActive(true);

        when(wardRepository.existsByWardNameIgnoreCase("NEURO-WARD-1")).thenReturn(false);
        when(departmentRepository.findByNameIgnoreCase("Neurology")).thenReturn(Optional.of(neuro));
        when(wardRepository.save(any(IpWard.class))).thenAnswer(inv -> {
            IpWard w = inv.getArgument(0);
            w.setId(5L);
            return w;
        });

        IpWard ward = service.createWard(new WardRequest("Neuro-Ward-1", "Neurology", "2nd Floor"));
        assertEquals("NEURO-WARD-1", ward.getWardName());

        when(wardRepository.existsByWardNameIgnoreCase("NEURO-WARD-1")).thenReturn(true);
        when(wardBedRepository.existsByBedNumberIgnoreCase("NW1-01")).thenReturn(false);
        when(wardBedRepository.save(any(WardBed.class))).thenAnswer(inv -> {
            WardBed b = inv.getArgument(0);
            b.setId(99L);
            return b;
        });

        WardBed bed = service.createBed(new BedRequest("Neuro-Ward-1", "nw1-01", "general bed"));
        assertEquals("NEURO-WARD-1", bed.getWardName());
        assertEquals("NW1-01", bed.getBedNumber());
        assertEquals("GENERAL BED", bed.getBedType());
        assertEquals("AVAILABLE", bed.getStatus());
    }

    @Test
    void updatesAndTogglesDepartmentStatus() {
        IpDepartment dept = new IpDepartment();
        dept.setId(1L);
        dept.setName("Neurology");
        dept.setCode("NEURO");
        dept.setActive(true);

        IpWard linkedWard = new IpWard();
        linkedWard.setId(5L);
        linkedWard.setWardName("NEURO-WARD-1");
        linkedWard.setDepartmentName("Neurology");

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
        when(departmentRepository.findByNameIgnoreCase("Neuro Science")).thenReturn(Optional.empty());
        when(departmentRepository.save(any(IpDepartment.class))).thenAnswer(inv -> inv.getArgument(0));
        when(wardRepository.findByDepartmentNameIgnoreCase("Neurology")).thenReturn(List.of(linkedWard));

        IpDepartment updated = service.updateDepartment(1L, new DepartmentRequest("Neuro Science", "ns"));
        assertEquals("Neuro Science", updated.getName());
        assertEquals("NS", updated.getCode());
        assertEquals("Neuro Science", linkedWard.getDepartmentName());

        IpDepartment toggled = service.toggleDepartmentStatus(1L);
        assertFalse(toggled.isActive());
    }

    @Test
    void updatesAndTogglesWardAndBedStatus() {
        IpDepartment dept = new IpDepartment();
        dept.setId(1L);
        dept.setName("Neurology");
        dept.setActive(true);

        IpWard ward = new IpWard();
        ward.setId(5L);
        ward.setWardName("NEURO-1");
        ward.setDepartmentName("Neurology");
        ward.setActive(true);

        WardBed bed = new WardBed();
        bed.setId(10L);
        bed.setWardName("NEURO-1");
        bed.setBedNumber("N1-01");
        bed.setBedType("GENERAL BED");
        bed.setStatus("AVAILABLE");

        when(wardRepository.findById(5L)).thenReturn(Optional.of(ward));
        when(wardRepository.findByWardNameIgnoreCase("NEURO-2")).thenReturn(Optional.empty());
        when(departmentRepository.findByNameIgnoreCase("Neurology")).thenReturn(Optional.of(dept));
        when(wardBedRepository.findByWardNameIgnoreCase("NEURO-1")).thenReturn(List.of(bed));
        when(wardRepository.save(any(IpWard.class))).thenAnswer(inv -> inv.getArgument(0));

        IpWard updatedWard = service.updateWard(5L, new WardRequest("Neuro-2", "Neurology", "3rd Floor"));
        assertEquals("NEURO-2", updatedWard.getWardName());
        assertEquals("NEURO-2", bed.getWardName());

        IpWard toggledWard = service.toggleWardStatus(5L);
        assertFalse(toggledWard.isActive());

        when(wardBedRepository.findById(10L)).thenReturn(Optional.of(bed));
        when(wardRepository.existsByWardNameIgnoreCase("NEURO-2")).thenReturn(true);
        when(wardBedRepository.findByBedNumberIgnoreCase("N2-01")).thenReturn(Optional.empty());
        when(wardBedRepository.save(any(WardBed.class))).thenAnswer(inv -> inv.getArgument(0));

        WardBed updatedBed = service.updateBed(10L, new BedRequest("NEURO-2", "n2-01", "icu"));
        assertEquals("N2-01", updatedBed.getBedNumber());
        assertEquals("ICU", updatedBed.getBedType());

        WardBed disabledBed = service.toggleBedStatus(10L);
        assertEquals("DISABLED", disabledBed.getStatus());
        WardBed enabledBed = service.toggleBedStatus(10L);
        assertEquals("AVAILABLE", enabledBed.getStatus());
    }

    @Test
    void createsWardMappedDirectlyToOpDepartmentSpecialization() {
        OpDepartmentRepository opDeptRepo = mock(OpDepartmentRepository.class);
        service.setOpDepartmentRepository(opDeptRepo);

        OpDepartment opSpec = new OpDepartment();
        opSpec.setId(7L);
        opSpec.setName("Cardiology");
        opSpec.setActive(true);

        when(wardRepository.existsByWardNameIgnoreCase("CARDIO-WARD-1")).thenReturn(false);
        when(opDeptRepo.findByNameIgnoreCase("cardiology")).thenReturn(Optional.of(opSpec));
        when(wardRepository.save(any(IpWard.class))).thenAnswer(inv -> inv.getArgument(0));

        IpWard created = service.createWard(new WardRequest("Cardio-Ward-1", "cardiology", "1st Floor"));
        assertEquals("CARDIO-WARD-1", created.getWardName());
        assertEquals("Cardiology", created.getDepartmentName());
    }
}
