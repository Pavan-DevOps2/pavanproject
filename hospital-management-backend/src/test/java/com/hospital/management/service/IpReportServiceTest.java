package com.hospital.management.service;

import com.hospital.management.dto.IpReportResponse;
import com.hospital.management.entity.Address;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.Patient;
import com.hospital.management.repository.IpAdmissionRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IpReportServiceTest {

    @Mock
    private IpAdmissionRepository admissionRepository;

    private IpReportService ipReportService;

    @BeforeEach
    void setUp() {
        ipReportService = new IpReportService(admissionRepository);
    }

    private IpAdmission buildAdmission(
        long id,
        String ipid,
        String city,
        String area,
        String village,
        String mandal,
        String pin
    ) {
        Address addr = new Address();
        addr.setVillage(village);
        addr.setMandal(mandal);
        addr.setDistrict(city);
        addr.setPin(pin);

        Patient p = new Patient();
        p.setId(id);
        p.setPmrn("PMRN-" + id);
        p.setTitle("Mr");
        p.setFirstName("Patient" + id);
        p.setLastName("One");
        p.setAge(34);
        p.setGender("Male");
        p.setAddressRecord(addr);

        IpAdmission admission = new IpAdmission();
        admission.setId(id);
        admission.setIpid(ipid);
        admission.setPmrn(p.getPmrn());
        admission.setPatient(p);
        admission.setStatus("ADMITTED");
        admission.setSpecialization("GENERAL MEDICINE");
        admission.setDoctor("Dr. Rao");
        admission.setCity(city);
        admission.setArea(area);
        admission.setState("Telangana");
        admission.setCountry("India");
        admission.setAdmitDateTime(LocalDateTime.of(2026, 12, 2, 10, 0));
        return admission;
    }

    @Test
    void filtersIpReportByAdmissionAndLinkedAddressFields() {
        IpAdmission a1 = buildAdmission(1L, "IP-1", "Hyderabad", "Madhapur", "Kothaguda", "Serilingampally", "500084");
        IpAdmission a2 = buildAdmission(2L, "IP-2", "Warangal", "Kazipet", "Hanamkonda", "KazipetMandal", "506003");
        when(admissionRepository.findForReport(any(), any())).thenReturn(List.of(a1, a2));

        IpReportResponse byDistrict = ipReportService.generateReport(null, null, "DEPT_WISE", "DETAIL", null, "hydera");
        assertEquals(1, byDistrict.totalCount());
        assertEquals("IP-1", byDistrict.detailRows().get(0).ipid());

        IpReportResponse byMandal = ipReportService.generateReport(null, null, "DEPT_WISE", "DETAIL", null, "kazipetmandal");
        assertEquals(1, byMandal.totalCount());
        assertEquals("IP-2", byMandal.detailRows().get(0).ipid());

        IpReportResponse byPin = ipReportService.generateReport(null, null, "DEPT_WISE", "DETAIL", null, "500084");
        assertEquals(1, byPin.totalCount());
        assertEquals("IP-1", byPin.detailRows().get(0).ipid());

        IpReportResponse bySavedLabel = ipReportService.generateReport(
            null, null, "DEPT_WISE", "DETAIL", null, "Madhapur, Kothaguda, Hyderabad, 500084"
        );
        assertEquals(1, bySavedLabel.totalCount());
        assertEquals("IP-1", bySavedLabel.detailRows().get(0).ipid());
    }

    @Test
    void filtersIpReportBySourceWardStatusAndGroupByDoctor() {
        IpAdmission actualAdm = buildAdmission(1L, "IP-1", "Hyderabad", "Madhapur", "Kothaguda", "Serilingampally", "500084");
        actualAdm.setDataSource("ACTUAL");
        actualAdm.setWardName("ICU-1");
        actualAdm.setDoctor("Dr. Rao");
        actualAdm.setStatus("ADMITTED");
        actualAdm.setAdmissionType("EMERGENCY");
        actualAdm.setFeeType("CASH");

        IpAdmission systemDis = buildAdmission(2L, "IP-2", "Warangal", "Kazipet", "Hanamkonda", "KazipetMandal", "506003");
        systemDis.setDataSource("SYSTEM");
        systemDis.setWardName("GEN-1");
        systemDis.setDoctor("Dr. Meera");
        systemDis.setStatus("DISCHARGED");
        systemDis.setAdmissionType("NORMAL");
        systemDis.setFeeType("FREE");

        when(admissionRepository.findForReport(any(), any())).thenReturn(List.of(actualAdm, systemDis));

        IpReportResponse all = ipReportService.generateReport(
            null, null, "DOCTOR_WISE", "BOTH", "ALL", null,
            null, null, null, null, null, null, null
        );
        assertEquals(2, all.totalCount());
        assertEquals(1, all.actualCount());
        assertEquals(1, all.systemCount());
        assertEquals(1, all.admittedMaleCount());
        assertEquals(1, all.dischargedMaleCount());
        assertEquals(2, all.summaryRows().size());

        IpReportResponse onlySystemWard = ipReportService.generateReport(
            null, null, "WARD_WISE", "BOTH", "SYSTEM", null,
            null, null, "GEN-1", "DISCHARGED", "NORMAL", "FREE", null
        );
        assertEquals(1, onlySystemWard.totalCount());
        assertEquals("IP-2", onlySystemWard.detailRows().get(0).ipid());
    }
}

