package com.hospital.management.service;

import com.hospital.management.dto.OpDoctorScheduleRequest;
import com.hospital.management.dto.OpDoctorScheduleResponse;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.entity.OpDoctorSchedule;
import com.hospital.management.repository.OpDepartmentRepository;
import com.hospital.management.repository.OpDoctorScheduleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class OpDoctorScheduleServiceTest {

    @Mock
    private OpDoctorScheduleRepository scheduleRepository;

    @Mock
    private OpDepartmentRepository departmentRepository;

    private OpDoctorScheduleService service;

    @BeforeEach
    void setUp() {
        service = new OpDoctorScheduleService(scheduleRepository, departmentRepository);
    }

    @Test
    void createsDoctorUnitDayScheduleAndSyncsDepartmentDoctors() {
        OpDepartment dept = new OpDepartment();
        dept.setId(1L);
        dept.setName("General Medicine");
        dept.setCode("GENMED");
        dept.setDoctors("Dr. Ramesh Kumar");
        dept.setActive(true);

        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
        when(scheduleRepository.existsByDepartment_IdAndDoctorNameIgnoreCaseAndUnitNameIgnoreCaseAndDayOfWeekIgnoreCase(
            1L, "Dr. Sangeetha", "Unit-1", "MONDAY"
        )).thenReturn(false);
        when(scheduleRepository.saveAll(any())).thenAnswer(inv -> {
            List<OpDoctorSchedule> list = inv.getArgument(0);
            list.get(0).setId(10L);
            return list;
        });

        List<OpDoctorScheduleResponse> created = service.create(new OpDoctorScheduleRequest(
            1L, "Dr. Sangeetha", "Unit-1", "monday", null, new BigDecimal("350.00"), true
        ));

        assertEquals(1, created.size());
        assertEquals("General Medicine", created.get(0).specialization());
        assertEquals("Dr. Sangeetha", created.get(0).doctorName());
        assertEquals("Unit-1", created.get(0).unitName());
        assertEquals("MONDAY", created.get(0).dayOfWeek());
        assertEquals(new BigDecimal("350.00"), created.get(0).consultationFee());
        assertTrue(dept.getDoctors().contains("Dr. Sangeetha"));
        verify(departmentRepository).save(dept);
    }

    @Test
    void filtersSchedulesBySpecializationAndDayIncludingAllDays() {
        OpDepartment dept = new OpDepartment();
        dept.setId(1L);
        dept.setName("General Medicine");

        OpDoctorSchedule monday = new OpDoctorSchedule();
        monday.setId(1L);
        monday.setDepartment(dept);
        monday.setDoctorName("Dr. Sangeetha");
        monday.setUnitName("Unit-1");
        monday.setDayOfWeek("MONDAY");
        monday.setActive(true);

        OpDoctorSchedule tuesday = new OpDoctorSchedule();
        tuesday.setId(2L);
        tuesday.setDepartment(dept);
        tuesday.setDoctorName("Dr. Anitha");
        tuesday.setUnitName("Unit-2");
        tuesday.setDayOfWeek("TUESDAY");
        tuesday.setActive(true);

        when(scheduleRepository.findByActiveTrueOrderByDepartment_NameAscDayOfWeekAscUnitNameAscDoctorNameAsc())
            .thenReturn(List.of(monday, tuesday));

        List<OpDoctorScheduleResponse> result = service.list(null, "General Medicine", "monday", false);
        assertEquals(1, result.size());
        assertEquals("Dr. Sangeetha", result.get(0).doctorName());
        assertEquals("Unit-1", result.get(0).unitName());
    }

    @Test
    void rejectsDuplicateScheduleAndInvalidDay() {
        OpDepartment dept = new OpDepartment();
        dept.setId(1L);
        dept.setName("General Medicine");
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));

        ResponseStatusException badDay = assertThrows(ResponseStatusException.class, () ->
            service.create(new OpDoctorScheduleRequest(1L, "Dr. Sangeetha", "Unit-1", "FUNDAY", null, null, true))
        );
        assertEquals(HttpStatus.BAD_REQUEST, badDay.getStatusCode());

        when(scheduleRepository.existsByDepartment_IdAndDoctorNameIgnoreCaseAndUnitNameIgnoreCaseAndDayOfWeekIgnoreCase(
            1L, "Dr. Sangeetha", "Unit-1", "MONDAY"
        )).thenReturn(true);

        ResponseStatusException dup = assertThrows(ResponseStatusException.class, () ->
            service.create(new OpDoctorScheduleRequest(1L, "Dr. Sangeetha", "Unit-1", "MONDAY", null, null, true))
        );
        assertEquals(HttpStatus.CONFLICT, dup.getStatusCode());
    }
}
