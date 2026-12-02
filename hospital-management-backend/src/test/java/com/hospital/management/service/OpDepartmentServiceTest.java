package com.hospital.management.service;

import com.hospital.management.dto.OpDepartmentRequest;
import com.hospital.management.dto.OpDepartmentResponse;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.repository.OpDepartmentRepository;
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
class OpDepartmentServiceTest {

    @Mock
    private OpDepartmentRepository repository;

    private OpDepartmentService service;

    @BeforeEach
    void setUp() {
        service = new OpDepartmentService(repository);
    }

    @Test
    void seedsDefaultOpDepartmentsWhenTableIsEmpty() {
        when(repository.count()).thenReturn(0L);
        service.seedDefaultsIfEmpty();

        verify(repository).saveAll(argThat(iterable -> {
            int count = 0;
            boolean hasPediatricsWithLimit = false;
            for (OpDepartment d : iterable) {
                count++;
                if ("Pediatrics".equals(d.getName()) && Integer.valueOf(14).equals(d.getMaxAge())) {
                    hasPediatricsWithLimit = true;
                }
            }
            return count == 4 && hasPediatricsWithLimit;
        }));
    }

    @Test
    void createsOpDepartmentWithParsedDoctorsAndUppercaseCode() {
        when(repository.existsByNameIgnoreCase("Dermatology")).thenReturn(false);
        when(repository.save(any(OpDepartment.class))).thenAnswer(inv -> {
            OpDepartment d = inv.getArgument(0);
            d.setId(5L);
            return d;
        });

        OpDepartmentResponse res = service.create(new OpDepartmentRequest(
            "Dermatology", "derm", "Dr. Kavitha Rao, Dr. Arjun Mehta", 5, null, null
        ));

        assertEquals(5L, res.id());
        assertEquals("Dermatology", res.name());
        assertEquals("DERM", res.code());
        assertEquals(5, res.minAge());
        assertEquals(List.of("Dr. Kavitha Rao", "Dr. Arjun Mehta"), res.doctors());
        assertTrue(res.active());
    }

    @Test
    void createsOpDepartmentWithoutDoctorOrAgeLimits() {
        when(repository.existsByNameIgnoreCase("Geriatrics")).thenReturn(false);
        when(repository.save(any(OpDepartment.class))).thenAnswer(inv -> {
            OpDepartment d = inv.getArgument(0);
            d.setId(6L);
            return d;
        });

        OpDepartmentResponse res = service.create(new OpDepartmentRequest(
            "Geriatrics", "GER", null, 60, null, null
        ));

        assertEquals("Geriatrics", res.name());
        assertEquals(List.of(), res.doctors());
        assertEquals(60, res.minAge());
        assertNull(res.maxAge());
    }

    @Test
    void rejectsMinAgeGreaterThanMaxAge() {
        when(repository.existsByNameIgnoreCase("CustomDept")).thenReturn(false);
        assertThrows(
            ResponseStatusException.class,
            () -> service.create(new OpDepartmentRequest("CustomDept", "CD", null, 30, 10, null))
        );
        verify(repository, never()).save(any());
    }

    @Test
    void rejectsDuplicateOpDepartment() {
        when(repository.existsByNameIgnoreCase("Cardiology")).thenReturn(true);
        assertThrows(
            ResponseStatusException.class,
            () -> service.create(new OpDepartmentRequest("Cardiology", "CARD", null, null, null, null))
        );
        verify(repository, never()).save(any());
    }

    @Test
    void togglesOpDepartmentStatus() {
        OpDepartment existing = new OpDepartment();
        existing.setId(2L);
        existing.setName("Cardiology");
        existing.setActive(true);

        when(repository.findById(2L)).thenReturn(Optional.of(existing));
        when(repository.save(any(OpDepartment.class))).thenAnswer(inv -> inv.getArgument(0));

        OpDepartmentResponse toggled = service.toggleStatus(2L);
        assertFalse(toggled.active());
    }
}
