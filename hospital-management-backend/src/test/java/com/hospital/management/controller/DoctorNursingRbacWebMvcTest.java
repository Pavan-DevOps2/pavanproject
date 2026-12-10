package com.hospital.management.controller;

import com.hospital.management.dto.DoctorDashboardResponse;
import com.hospital.management.dto.IpAdmissionResponse;
import com.hospital.management.dto.IpCaseSheetDossierResponse;
import com.hospital.management.dto.IpCaseSheetDossierResponse.BloodBankDossier;
import com.hospital.management.dto.LabOrderResponse;
import com.hospital.management.dto.LabPageResponse;
import com.hospital.management.dto.MedicationOrderResponse;
import com.hospital.management.dto.RoundAcknowledgeResponse;
import com.hospital.management.entity.AppPermission;
import com.hospital.management.entity.AppRole;
import com.hospital.management.entity.AppUser;
import com.hospital.management.repository.AppUserRepository;
import com.hospital.management.security.JwtService;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.DoctorOpService;
import com.hospital.management.service.DoctorWorkbenchService;
import com.hospital.management.service.IpCaseSheetDossierService;
import com.hospital.management.service.LabOrderService;
import com.hospital.management.service.NursingStationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest({
    DoctorWorkbenchController.class,
    DoctorOpController.class,
    NursingStationController.class,
    LabOrderController.class,
    IpCaseSheetDossierController.class
})
@Import({SecurityConfig.class, JwtService.class})
@TestPropertySource(properties = {
    "app.jwt.secret=TestJwtSigningSecretKeyForCarePointHmsWebMvcSecurityTests64Bytes!",
    "app.jwt.expiration-ms=3600000"
})
class DoctorNursingRbacWebMvcTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private JwtService jwtService;

    @MockitoBean private AppUserRepository userRepository;
    @MockitoBean private DoctorWorkbenchService doctorWorkbenchService;
    @MockitoBean private DoctorOpService doctorOpService;
    @MockitoBean private NursingStationService nursingStationService;
    @MockitoBean private LabOrderService labOrderService;
    @MockitoBean private IpCaseSheetDossierService dossierService;

    private String tokenFor(long id, String username, String roleCode, String... permCodes) {
        AppRole role = new AppRole();
        role.setId(id);
        role.setCode(roleCode);
        role.setName(roleCode);
        role.setActive(true);
        Set<AppPermission> perms = new HashSet<>();
        for (String pc : permCodes) {
            AppPermission p = new AppPermission();
            p.setCode(pc);
            p.setModule("MOD");
            p.setName(pc);
            p.setActive(true);
            perms.add(p);
        }
        role.setPermissions(perms);

        AppUser user = new AppUser();
        user.setId(id);
        user.setUsername(username);
        user.setFullName(username);
        user.setRole(role);
        user.setActive(true);
        user.setLocked(false);

        when(userRepository.findById(id)).thenReturn(Optional.of(user));
        return jwtService.generateToken(user);
    }

    @Test
    void doctorCanPrescribeMarOrderAndLabOrderAndAccessDashboard() throws Exception {
        String docToken = tokenFor(10L, "doctor", "DOCTOR", "DOCTOR_WORKBENCH", "DOCTOR_ORDERS", "OP_CONSULTATION", "IP_ROUNDS");

        when(doctorWorkbenchService.getDoctorDashboard(any(), any(), any()))
            .thenReturn(new DoctorDashboardResponse(0, 0, 0, 0, List.of(), List.of(), List.of(), List.of()));
        mockMvc.perform(get("/api/doctor/dashboard").header("Authorization", "Bearer " + docToken))
            .andExpect(status().isOk());

        when(nursingStationService.createMedicationOrder(any())).thenReturn(
            new MedicationOrderResponse(1L, "MED-1", "IP-1", "P-1", "Patient", "Ward", "B1",
                "Paracetamol", "500mg", "ORAL", "BD", "08:00,20:00", "Dr. Arjun",
                LocalDate.now(), null, "ACTIVE", null)
        );
        mockMvc.perform(post("/api/nursing/medications/orders")
                .header("Authorization", "Bearer " + docToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"ipid":"IP-1","drugName":"Paracetamol","dose":"500mg","route":"ORAL","frequency":"BD"}
                    """))
            .andExpect(status().isCreated());

        when(labOrderService.createOrder(any())).thenReturn(
            new LabOrderResponse(1L, "LAB-1", "IP", 1L, "PMRN-1", "Patient", 30, "Y", "Male",
                "9999999999", "OP-1", 1L, "IP-1", "Ward", "B1", "Dr. Arjun",
                LocalDateTime.now(), "ROUTINE", "UNBILLED", null, "ORDERED", null, List.of())
        );
        mockMvc.perform(post("/api/lab/orders")
                .header("Authorization", "Bearer " + docToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"encounterType":"IP","patientId":1,"ipid":"IP-1","testIds":[1]}
                    """))
            .andExpect(status().isCreated());
    }

    @Test
    void nurseCanReadIpLabOrdersAndDossierAndAcknowledgeRoundButCannotPrescribeMar() throws Exception {
        String nurseToken = tokenFor(20L, "nurse", "NURSE", "NURSING_VIEW", "NURSING_CARE");

        when(labOrderService.listByEncounter(eq("IP"), any(), any(), any(), any(), eq(0), eq(25)))
            .thenReturn(new LabPageResponse<>(List.of(), 0, 25, 0, 0));

        // Even if nurse passes encounterType=OP, controller forces IP
        mockMvc.perform(get("/api/lab/orders?encounterType=OP").header("Authorization", "Bearer " + nurseToken))
            .andExpect(status().isOk());
        verify(labOrderService).listByEncounter(eq("IP"), any(), any(), any(), any(), eq(0), eq(25));

        when(dossierService.getDossier("IP-1")).thenReturn(new IpCaseSheetDossierResponse(
            new IpAdmissionResponse(1L, "IP-1", 1L, "OP-1", "PMRN-1", LocalDateTime.now(), null,
                "ADMITTED", "U1", "Med", null, "Dr. A", "General", "NORMAL", "CASH", "GENERAL", "W1", "B1",
                "Mr", "A", null, "B", "Mr A B", 30, "Male", null, null, null, null, null, null, null,
                null, null, false, null, "9999999999", null, null, null, null, null, null, null, "SYS", LocalDateTime.now()),
            "Fever", 3, null, List.of(), List.of(), List.of(), List.of(), List.of(), List.of(),
            List.of(), List.of(), List.of(), List.of(), new BloodBankDossier(List.of(), List.of(), List.of(), List.of()), null
        ));
        mockMvc.perform(get("/api/ip/admissions/IP-1/case-sheet-dossier").header("Authorization", "Bearer " + nurseToken))
            .andExpect(status().isOk());

        when(nursingStationService.acknowledgeRound(eq(5L), any()))
            .thenReturn(new RoundAcknowledgeResponse(null, null));
        mockMvc.perform(post("/api/nursing/rounds/5/acknowledge")
                .header("Authorization", "Bearer " + nurseToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
            .andExpect(status().isOk());

        // Nurse without NURSING_MAR or DOCTOR_ORDERS is forbidden from prescribing MAR orders
        mockMvc.perform(post("/api/nursing/medications/orders")
                .header("Authorization", "Bearer " + nurseToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"ipid":"IP-1","drugName":"Paracetamol","dose":"500mg","route":"ORAL","frequency":"BD"}
                    """))
            .andExpect(status().isForbidden());
    }
}
