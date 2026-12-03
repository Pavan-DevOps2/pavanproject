package com.hospital.management.service;

import com.hospital.management.dto.RegistrationReportResponse;
import com.hospital.management.entity.OpConsultation;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.OpConsultationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReportServiceTest {

    @Mock
    private OpConsultationRepository consultationRepository;

    private ReportService reportService;

    @BeforeEach
    void setUp() {
        reportService = new ReportService(consultationRepository);
    }

    private OpConsultation buildVisit(
        long id,
        long patientId,
        String pmrn,
        String opid,
        String regType,
        String dataSource,
        String spec,
        String doctor
    ) {
        Patient p = new Patient();
        p.setId(patientId);
        p.setPmrn(pmrn);
        p.setOpid("OP-202612010001");
        p.setTitle("Mr");
        p.setFirstName("Patient" + patientId);
        p.setLastName("Test");
        p.setAge(30);
        p.setGender("Male");
        p.setAddress("Hyderabad");
        p.setDataSource(dataSource);

        OpConsultation c = new OpConsultation();
        c.setId(id);
        c.setPatient(p);
        c.setOpid(opid);
        c.setRegistrationType(regType);
        c.setDataSource(dataSource);
        c.setRegistrationDate(LocalDate.of(2026, 12, 1));
        c.setPatientType("General");
        c.setSpecialization(spec);
        c.setDoctor(doctor);
        c.setUnitName("Unit 1");
        c.setFeeType("Cash");
        c.setCaseType("NEW".equals(regType) ? "New" : "Follow-up");
        c.setCreatedAt(LocalDateTime.now());
        return c;
    }

    @Test
    void returnsAllRegistrationsWithActualAndSystemCounts() {
        OpConsultation femaleNew = buildVisit(2L, 2L, "PMRN-2", "OP-2", "NEW", "SYSTEM", "Cardiology", "Dr. Suresh Reddy");
        femaleNew.getPatient().setGender("Female");
        OpConsultation femaleOld = buildVisit(3L, 2L, "PMRN-2", "OP-3", "OLD", "SYSTEM", "Cardiology", "Dr. Suresh Reddy");
        femaleOld.getPatient().setGender("Female");
        List<OpConsultation> visits = List.of(
            buildVisit(1L, 1L, "PMRN-1", "OP-1", "NEW", "ACTUAL", "General Medicine", "Dr. Ramesh Kumar"),
            femaleNew,
            femaleOld
        );

        when(consultationRepository.findForReport(
            isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull(), isNull()
        )).thenReturn(visits);

        RegistrationReportResponse res = reportService.getRegistrationReport(
            "ALL", "ALL", null, null, null, null, null, null, null, null, null, "specialization"
        );

        assertEquals("ALL", res.reportType());
        assertEquals("ALL", res.dataSource());
        assertEquals(3, res.totalCount());
        assertEquals(2, res.newCount());
        assertEquals(1, res.oldCount());
        assertEquals(1, res.newMaleCount());
        assertEquals(1, res.newFemaleCount());
        assertEquals(0, res.oldMaleCount());
        assertEquals(1, res.oldFemaleCount());
        assertEquals(1, res.actualCount());
        assertEquals(2, res.systemCount());
        assertEquals(2, res.uniquePatientCount());
        assertEquals(2, res.consultationBreakdown().size());
    }

    @Test
    void filtersByDataSourceAndAddress() {
        when(consultationRepository.findForReport(
            isNull(), eq("SYSTEM"), any(), any(), any(), any(), any(), any(), any(), any(), eq("madhapur")
        )).thenReturn(List.of(
            buildVisit(2L, 2L, "PMRN-2", "OP-2", "NEW", "SYSTEM", "Cardiology", "Dr. Suresh Reddy")
        ));

        RegistrationReportResponse res = reportService.getRegistrationReport(
            "ALL", "SYSTEM", null, null, null, null, null, null, null, null, "  madhapur  ", "doctor"
        );

        assertEquals("SYSTEM", res.dataSource());
        assertEquals(1, res.totalCount());
        assertEquals(0, res.actualCount());
        assertEquals(1, res.systemCount());
    }

    @Test
    void filtersByCommaSeparatedSavedAddressTokens() {
        OpConsultation match = buildVisit(10L, 10L, "PMRN-10", "OP-10", "NEW", "ACTUAL", "General Medicine", "Dr. Rao");
        match.getPatient().setArea("Madhapur");
        match.getPatient().setCity("Hyderabad");
        match.getPatient().setState("Telangana");

        OpConsultation nonMatch = buildVisit(11L, 11L, "PMRN-11", "OP-11", "NEW", "ACTUAL", "General Medicine", "Dr. Rao");
        nonMatch.getPatient().setAddress("Kazipet");
        nonMatch.getPatient().setArea("Madhapur");
        nonMatch.getPatient().setCity("Warangal");

        when(consultationRepository.findForReport(
            isNull(), isNull(), any(), any(), any(), any(), any(), any(), any(), any(), eq("Madhapur")
        )).thenReturn(List.of(match, nonMatch));

        RegistrationReportResponse res = reportService.getRegistrationReport(
            "ALL", "ALL", null, null, null, null, null, null, null, null, "Madhapur, Hyderabad", "specialization"
        );

        assertEquals(1, res.totalCount());
        assertEquals("OP-10", res.records().get(0).opid());
    }
}
