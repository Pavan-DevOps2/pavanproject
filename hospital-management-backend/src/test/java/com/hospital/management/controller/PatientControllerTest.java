package com.hospital.management.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.management.dto.ConsultationRequest;
import com.hospital.management.dto.ConsultationResponse;
import com.hospital.management.dto.OldRegistrationResponse;
import com.hospital.management.dto.PatientRequest;
import com.hospital.management.dto.PatientResponse;
import com.hospital.management.dto.PatientUpdateRequest;
import com.hospital.management.security.SecurityConfig;
import com.hospital.management.service.PatientService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.security.servlet.SecurityAutoConfiguration;
import org.springframework.boot.autoconfigure.security.servlet.SecurityFilterAutoConfiguration;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(
    controllers = PatientController.class,
    excludeFilters = @ComponentScan.Filter(type = FilterType.ASSIGNABLE_TYPE, classes = SecurityConfig.class),
    excludeAutoConfiguration = {SecurityAutoConfiguration.class, SecurityFilterAutoConfiguration.class}
)
class PatientControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private PatientService service;

    @Test
    void addConsultationValidatesRequiredFields() throws Exception {
        ConsultationRequest invalid = new ConsultationRequest("", "", "", "", "Cash", null, null, "Review");
        mockMvc.perform(post("/api/patients/1/consultations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalid)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.patientType").exists())
            .andExpect(jsonPath("$.errors.specialization").exists())
            .andExpect(jsonPath("$.errors.doctor").exists())
            .andExpect(jsonPath("$.errors.unitName").exists());
    }

    @Test
    void addConsultationReturnsCreatedResponse() throws Exception {
        ConsultationResponse visit = new ConsultationResponse(
            2L, "OP-202612010002", "PMRN-202612010001", 1L, "OLD", "ACTUAL",
            LocalDate.of(2026, 12, 1), "Private", "Cardiology",
            "Dr. Suresh Reddy", "Unit 2", "Card", BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
            "Follow-up", LocalDateTime.now()
        );
        PatientResponse patient = new PatientResponse(
            1L, "PMRN-202612010001", "OP-202612010001", LocalDate.of(2026, 12, 1),
            "Mr", "Pavan", null, "K", 30, "Y", "Male", null,
            "General", "General Medicine", "Dr. Ramesh Kumar", "Unit 1", "Cash",
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, "New",
            null, null, "9999999999", null, "Hyderabad", null, null, null, null, null,
            null, "Telangana", "India", null, null, null, null, null, false, null,
            "ACTUAL", LocalDateTime.now(), List.of(visit)
        );
        when(service.addConsultation(eq(1L), any(ConsultationRequest.class)))
            .thenReturn(new OldRegistrationResponse(visit, patient));

        ConsultationRequest valid = new ConsultationRequest(
            "Private", "Cardiology", "Dr. Suresh Reddy", "Unit 2", "Card", null, null, "Follow-up"
        );

        mockMvc.perform(post("/api/patients/1/consultations")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(valid)))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.consultation.opid").value("OP-202612010002"))
            .andExpect(jsonPath("$.consultation.pmrn").value("PMRN-202612010001"))
            .andExpect(jsonPath("$.patient.pmrn").value("PMRN-202612010001"));
    }

    @Test
    void getPatientByIdReturnsPatient() throws Exception {
        PatientResponse patient = new PatientResponse(
            1L, "PMRN-202612010001", "OP-202612010001", LocalDate.of(2026, 12, 1),
            "Mr", "Pavan", null, "K", 30, "Y", "Male", null,
            "General", "General Medicine", "Dr. Ramesh Kumar", "Unit 1", "Cash",
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, "New",
            null, null, null, null, "Hyderabad", null, null, null, null, null,
            null, "Telangana", "India", null, null, null, null, null, false, null,
            "ACTUAL", LocalDateTime.now(), List.of()
        );
        when(service.getById(1L)).thenReturn(patient);

        mockMvc.perform(get("/api/patients/1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.pmrn").value("PMRN-202612010001"));
    }

    @Test
    void updatePatientReturnsUpdatedPatient() throws Exception {
        PatientResponse updated = new PatientResponse(
            1L, "202612010001", "202612010001", LocalDate.of(2026, 12, 1),
            "Mr", "Pavan", null, "K", 31, "Y", "Male", null,
            "General", "General Medicine", "Dr. Ramesh Kumar", "Unit 1", "Cash",
            BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, "New",
            null, null, "9888877777", null, "Hyderabad", null, null, null, null, null,
            null, "Telangana", "India", null, null, null, null, "Married", false, null,
            "ACTUAL", LocalDateTime.now(), List.of()
        );
        when(service.updatePatient(eq(1L), any(PatientUpdateRequest.class))).thenReturn(updated);

        PatientUpdateRequest req = new PatientUpdateRequest(
            "Mr", "Pavan", null, "K", 31, "Y", "Male", null,
            "General", null, null, "9888877777", null, "Hyderabad", null, null, null, null, null,
            null, "Telangana", "India", null, null, null, null, "Married", false, null
        );
        mockMvc.perform(put("/api/patients/1")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(req)))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.pmrn").value("202612010001"))
            .andExpect(jsonPath("$.mobileNumber").value("9888877777"));
    }

    @Test
    void registerRejectsMobileNotStartingFromSixOrNotTenDigits() throws Exception {
        PatientRequest invalidPrefix = new PatientRequest(
            "Mr", "Pavan", null, "K", 30, "Y", "Male", null,
            "General", "General Medicine", "Dr. Ramesh Kumar", "Unit 1", "Cash",
            BigDecimal.ZERO, BigDecimal.ZERO, null, "Suresh", null, "5876543210",
            null, "Hyderabad", null, null, null, null, null, null, "Telangana", "India",
            null, null, null, null, null, false, null
        );
        mockMvc.perform(post("/api/patients")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidPrefix)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.mobileNumber").exists());

        PatientRequest invalidLength = new PatientRequest(
            "Mr", "Pavan", null, "K", 30, "Y", "Male", null,
            "General", "General Medicine", "Dr. Ramesh Kumar", "Unit 1", "Cash",
            BigDecimal.ZERO, BigDecimal.ZERO, null, "Suresh", null, "987654321",
            null, "Hyderabad", null, null, null, null, null, null, "Telangana", "India",
            null, null, null, null, null, false, null
        );
        mockMvc.perform(post("/api/patients")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(invalidLength)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.mobileNumber").exists());
    }

    @Test
    void registerRejectsBlankGenderFatherNameAndFeeType() throws Exception {
        PatientRequest missingMandatory = new PatientRequest(
            "Mr", "Pavan", null, "K", 30, "Y", "  ", null,
            "General", "General Medicine", "Dr. Ramesh Kumar", "Unit 1", "",
            BigDecimal.ZERO, BigDecimal.ZERO, null, "   ", null, "9876543210",
            null, "Hyderabad", null, null, null, null, null, null, "Telangana", "India",
            null, null, null, null, null, false, null
        );
        mockMvc.perform(post("/api/patients")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(missingMandatory)))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.errors.gender").exists())
            .andExpect(jsonPath("$.errors.fatherName").exists())
            .andExpect(jsonPath("$.errors.feeType").exists());
    }
}
