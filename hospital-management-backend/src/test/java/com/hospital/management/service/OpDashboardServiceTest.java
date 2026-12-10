package com.hospital.management.service;

import com.hospital.management.dto.OpDashboardResponse;
import com.hospital.management.dto.OpDashboardRow;
import com.hospital.management.entity.OpDepartment;
import com.hospital.management.entity.OpDoctorSchedule;
import com.hospital.management.repository.OpConsultationRepository;
import com.hospital.management.repository.OpDoctorScheduleRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OpDashboardServiceTest {

    @Mock
    private OpConsultationRepository consultationRepository;

    @Mock
    private OpDoctorScheduleRepository doctorScheduleRepository;

    private OpDashboardService service;

    @BeforeEach
    void setUp() {
        service = new OpDashboardService(consultationRepository, doctorScheduleRepository);
    }

    @Test
    void aggregatesCountsGenderCollectionDemographicsCountersAndRoster() {
        LocalDate today = LocalDate.now();
        OpDashboardRow r1 = new OpDashboardRow(
            1L, 101L, "OP-1", "OP-1", "NEW", "ACTUAL", today,
            "Male", 8, "Y", "ABHA-1", "123456789012", true,
            "General", "General Medicine", "Dr. Ramesh", "Unit 1",
            "Cash", new BigDecimal("200.00"), new BigDecimal("50.00"), new BigDecimal("150.00"),
            "New", "opdesk", "Hyderabad", "Hyderabad", "Ameerpet", "Ameerpet"
        );
        OpDashboardRow r2 = new OpDashboardRow(
            2L, 102L, "OP-2", "OP-2", "NEW", "SYSTEM", today,
            "Female", 65, "Y", null, null, false,
            "Aarogyasri", "Cardiology", "Dr. Suresh", "Unit 2",
            "Free", new BigDecimal("0.00"), new BigDecimal("0.00"), new BigDecimal("0.00"),
            "New", "SYSTEM", "Warangal", "Warangal", "Hanamkonda", "Kazipet"
        );
        OpDashboardRow r3 = new OpDashboardRow(
            3L, 101L, "OP-3", "OP-1", "OLD", "ACTUAL", today,
            "Male", 32, "Y", "ABHA-1", "123456789012", false,
            "Private", "General Medicine", "Dr. Ramesh", "Unit 1",
            "Insurance", new BigDecimal("100.00"), new BigDecimal("0.00"), new BigDecimal("100.00"),
            "Review", "opdesk", "Hyderabad", "Hyderabad", "Ameerpet", "Ameerpet"
        );

        when(consultationRepository.findForDashboard(
            isNull(), isNull(), eq(today), eq(today),
            isNull(), isNull(), isNull(), isNull(), isNull(), isNull()
        )).thenReturn(List.of(r1, r2, r3));

        LocalDate yesterday = today.minusDays(1);
        when(consultationRepository.findForDashboard(
            isNull(), isNull(), eq(yesterday), eq(yesterday),
            isNull(), isNull(), isNull(), isNull(), isNull(), isNull()
        )).thenReturn(List.of(r1));

        OpDepartment dept = new OpDepartment();
        dept.setName("General Medicine");
        dept.setActive(true);
        OpDoctorSchedule sched = new OpDoctorSchedule();
        sched.setDepartment(dept);
        sched.setDoctorName("Dr. Ramesh");
        sched.setUnitName("Unit 1");
        sched.setDayOfWeek(today.getDayOfWeek().name());
        sched.setConsultationFee(new BigDecimal("200.00"));
        sched.setActive(true);
        when(doctorScheduleRepository.findByActiveTrueOrderByDepartment_NameAscDayOfWeekAscUnitNameAscDoctorNameAsc())
            .thenReturn(List.of(sched));

        OpDashboardResponse res = service.getDashboard(
            "ALL", "ALL", today, today, null, null, null, null, null, null
        );

        assertEquals(3, res.totalCount());
        assertEquals(2, res.uniquePatientCount());
        assertEquals(2, res.newCount());
        assertEquals(1, res.oldCount());
        assertEquals(1, res.newMaleCount());
        assertEquals(1, res.newFemaleCount());
        assertEquals(1, res.oldMaleCount());
        assertEquals(0, res.oldFemaleCount());
        assertEquals(2, res.totalMaleCount());
        assertEquals(1, res.totalFemaleCount());
        assertEquals(2, res.actualCount());
        assertEquals(1, res.systemCount());

        assertEquals(new BigDecimal("300.00"), res.grossFee());
        assertEquals(new BigDecimal("50.00"), res.totalCharity());
        assertEquals(new BigDecimal("250.00"), res.netCollection());
        assertEquals(new BigDecimal("150.00"), res.newNetCollection());
        assertEquals(new BigDecimal("100.00"), res.oldNetCollection());
        assertEquals(2, res.paidVisitCount());
        assertEquals(1, res.freeOrZeroFeeCount());
        assertEquals(1, res.discountedVisitCount());

        assertEquals(1L, res.previousTotalCount());
        assertEquals(new BigDecimal("150.00"), res.previousNetCollection());

        assertEquals(1, res.pediatricCount());
        assertEquals(1, res.adultCount());
        assertEquals(1, res.seniorCount());
        assertEquals(1, res.mlcCount());
        assertEquals(2, res.abhaLinkedCount());
        assertEquals(2, res.aadharLinkedCount());

        assertEquals(1, res.todayRosterLoad().size());
        assertEquals(2, res.todayRosterLoad().get(0).todayTotalCount());
        assertEquals(new BigDecimal("250.00"), res.todayRosterLoad().get(0).todayNetCollection());

        assertEquals("opdesk", res.counterBreakdown().get(0).username());
        assertEquals(new BigDecimal("150.00"), res.counterBreakdown().get(0).cashCollection());
        assertEquals(new BigDecimal("100.00"), res.counterBreakdown().get(0).nonCashCollection());
    }
}
