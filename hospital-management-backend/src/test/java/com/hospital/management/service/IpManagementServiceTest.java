package com.hospital.management.service;

import com.hospital.management.dto.BedRequest;
import com.hospital.management.dto.DepartmentRequest;
import com.hospital.management.dto.WardRequest;
import com.hospital.management.entity.IpDepartment;
import com.hospital.management.entity.IpWard;
import com.hospital.management.entity.WardBed;
import com.hospital.management.repository.IpDepartmentRepository;
import com.hospital.management.repository.IpWardRepository;
import com.hospital.management.repository.WardBedRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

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
        when(wardRepository.existsByWardNameIgnoreCase("NEURO-WARD-1")).thenReturn(false);
        when(departmentRepository.existsByNameIgnoreCase("Neurology")).thenReturn(true);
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
}
