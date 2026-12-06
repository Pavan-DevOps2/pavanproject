package com.hospital.management.service;

import com.hospital.management.dto.IpBillingLedgerResponse;
import com.hospital.management.dto.IpChargeRequest;
import com.hospital.management.dto.IpDietOrderRequest;
import com.hospital.management.dto.IpRoundRequest;
import com.hospital.management.dto.IpServiceOrderRequest;
import com.hospital.management.entity.IpAdmission;
import com.hospital.management.entity.IpDailyRoundNote;
import com.hospital.management.entity.IpDietMealLog;
import com.hospital.management.entity.IpDietOrder;
import com.hospital.management.entity.IpServiceOrder;
import com.hospital.management.entity.Patient;
import com.hospital.management.entity.ServiceCategory;
import com.hospital.management.entity.ServiceMaster;
import com.hospital.management.repository.IpAdmissionRepository;
import com.hospital.management.repository.IpDailyRoundNoteRepository;
import com.hospital.management.repository.IpDietMealLogRepository;
import com.hospital.management.repository.IpDietOrderRepository;
import com.hospital.management.repository.IpServiceOrderRepository;
import com.hospital.management.repository.ServiceMasterRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class IpClinicalServiceTest {

    @Mock private IpAdmissionRepository admissionRepository;
    @Mock private IpDailyRoundNoteRepository roundRepository;
    @Mock private IpDietOrderRepository dietRepository;
    @Mock private IpDietMealLogRepository mealRepository;
    @Mock private IpServiceOrderRepository serviceOrderRepository;
    @Mock private ServiceMasterRepository serviceMasterRepository;
    @Mock private ObjectProvider<IpBillingService> billingServiceProvider;
    @Mock private IpBillingService ipBillingService;

    private IpClinicalService service;

    @BeforeEach
    void setUp() {
        service = new IpClinicalService(
            admissionRepository,
            roundRepository,
            dietRepository,
            mealRepository,
            serviceOrderRepository,
            serviceMasterRepository,
            billingServiceProvider
        );
    }

    private IpAdmission admittedPatient() {
        Patient p = new Patient();
        p.setId(1L);
        p.setFirstName("Rohan");
        p.setLastName("Verma");
        p.setPmrn("PMRN-202612050001");

        IpAdmission a = new IpAdmission();
        a.setId(10L);
        a.setIpid("IP-202612050001");
        a.setPmrn("PMRN-202612050001");
        a.setPatient(p);
        a.setStatus("ADMITTED");
        a.setBedType("ICU");
        a.setWardName("MEDICAL ICU");
        a.setBedNumber("MICU-01");
        a.setDoctor("Dr. Arjun");
        a.setAdmitDateTime(LocalDateTime.now().minusDays(1));
        return a;
    }

    @Test
    void roundCreationNpoMealProtectionAndServiceBillingWorkCorrectly() {
        IpAdmission adm = admittedPatient();
        when(admissionRepository.findByIpidWithPatient("IP-202612050001")).thenReturn(Optional.of(adm));
        when(roundRepository.findMaxRoundCodeByPrefix(any())).thenReturn(Optional.empty());
        when(roundRepository.existsByRoundCode(any())).thenReturn(false);
        when(roundRepository.save(any(IpDailyRoundNote.class))).thenAnswer(inv -> {
            IpDailyRoundNote n = inv.getArgument(0);
            n.setId(1L);
            return n;
        });

        var round = service.createRound(new IpRoundRequest(
            "IP-202612050001", null, "NIGHT", null, "WATCH",
            "Mild dyspnea", "SpO2 94%", "Resp infection", "Keep NPO and monitor",
            "Inj. Ceftriaxone 1g IV BD"
        ));
        assertTrue(round.roundCode().startsWith("RND-"));
        assertEquals("NIGHT", round.roundType());
        assertEquals("WATCH", round.severityFlag());
        assertEquals("Inj. Ceftriaxone 1g IV BD", round.medications());

        IpDietOrder npoOrder = new IpDietOrder();
        npoOrder.setId(5L);
        npoOrder.setDietCode("DT-202612050001");
        npoOrder.setIpAdmission(adm);
        npoOrder.setIpid("IP-202612050001");
        npoOrder.setDietType("NPO");
        npoOrder.setNpo(true);
        npoOrder.setStatus("ACTIVE");

        IpDietMealLog npoMeal = new IpDietMealLog();
        npoMeal.setId(9L);
        npoMeal.setDietOrder(npoOrder);
        npoMeal.setIpid("IP-202612050001");
        npoMeal.setMealDate(LocalDate.now());
        npoMeal.setMealSlot("LUNCH");
        npoMeal.setDeliveryStatus("HELD");
        when(mealRepository.findById(9L)).thenReturn(Optional.of(npoMeal));
        assertThrows(ResponseStatusException.class, () -> service.updateMealStatus(9L, "SERVED", null));

        ServiceCategory cat = new ServiceCategory();
        cat.setName("Procedures");
        ServiceMaster master = new ServiceMaster();
        master.setId(7L);
        master.setCode("NEB-01");
        master.setName("Nebulization");
        master.setCategory(cat);
        master.setIpGeneralRate(new BigDecimal("150.00"));
        master.setIpIcuRate(new BigDecimal("250.00"));

        when(serviceMasterRepository.findDetailedById(7L)).thenReturn(Optional.of(master));
        when(serviceOrderRepository.findMaxOrderCodeByPrefix(any())).thenReturn(Optional.empty());
        when(serviceOrderRepository.existsByOrderCode(any())).thenReturn(false);
        when(serviceOrderRepository.save(any(IpServiceOrder.class))).thenAnswer(inv -> {
            IpServiceOrder o = inv.getArgument(0);
            if (o.getId() == null) o.setId(15L);
            return o;
        });

        var createdSrv = service.createServiceOrder(new IpServiceOrderRequest(
            "IP-202612050001", 7L, null, null, 2, null, "STAT", null, null, true, "STAT nebulization"
        ));
        assertEquals(new BigDecimal("250.00"), createdSrv.estimatedRate());

        IpServiceOrder persisted = new IpServiceOrder();
        persisted.setId(15L);
        persisted.setOrderCode("SRV-202612050001");
        persisted.setIpAdmission(adm);
        persisted.setIpid("IP-202612050001");
        persisted.setPmrn("PMRN-202612050001");
        persisted.setService(master);
        persisted.setServiceCode("NEB-01");
        persisted.setServiceName("Nebulization");
        persisted.setCategoryName("Procedures");
        persisted.setQuantity(2);
        persisted.setEstimatedRate(new BigDecimal("250.00"));
        persisted.setPostToBilling(true);

        when(serviceOrderRepository.findById(15L)).thenReturn(Optional.of(persisted));
        when(billingServiceProvider.getIfAvailable()).thenReturn(ipBillingService);
        IpBillingLedgerResponse mockLedger = new IpBillingLedgerResponse(
            10L, "IP-202612050001", "PMRN-202612050001", "OP-202612050001", "Rohan Verma",
            35, "Years", "Male", "9876543210", "ADMITTED", "MEDICAL ICU", "MICU-01", "ICU",
            "General Medicine", "Dr. Arjun", LocalDateTime.now(),
            new BigDecimal("500.00"), BigDecimal.ZERO, new BigDecimal("500.00"),
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, new BigDecimal("500.00"), BigDecimal.ZERO,
            List.of(new IpBillingLedgerResponse.IpChargeDto(
                99L, LocalDateTime.now(), 7L, "NEB-01", "Nebulization", "Procedures",
                "MEDICAL ICU", "MICU-01", 2, new BigDecimal("250.00"), BigDecimal.ZERO,
                new BigDecimal("500.00"), "WARD_SERVICE", null, null, false
            )),
            List.of(),
            List.of()
        );
        when(ipBillingService.postCharge(any(IpChargeRequest.class))).thenReturn(mockLedger);

        var completed = service.updateServiceOrderStatus(15L, "COMPLETED");
        assertEquals("COMPLETED", completed.status());
        assertEquals(99L, completed.billedChargeId());
    }
}
