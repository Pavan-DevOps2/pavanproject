package com.hospital.management.service;

import com.hospital.management.dto.LabDepartmentRequest;
import com.hospital.management.dto.LabDepartmentResponse;
import com.hospital.management.dto.LabParameterReorderRequest;
import com.hospital.management.dto.LabReferenceRangeRequest;
import com.hospital.management.dto.LabReferenceRangeResponse;
import com.hospital.management.dto.LabReportParameterMappingItem;
import com.hospital.management.dto.LabReportTemplateRequest;
import com.hospital.management.dto.LabSampleTypeRequest;
import com.hospital.management.dto.LabTestParameterRequest;
import com.hospital.management.dto.LabTestParameterResponse;
import com.hospital.management.dto.LabTestReportMappingRequest;
import com.hospital.management.dto.LabTestReportMappingResponse;
import com.hospital.management.dto.LabTestRequest;
import com.hospital.management.dto.LabTestSampleMappingRequest;
import com.hospital.management.entity.LabDepartment;
import com.hospital.management.entity.LabReportTemplate;
import com.hospital.management.entity.LabSampleType;
import com.hospital.management.entity.LabTest;
import com.hospital.management.entity.LabTestParameter;
import com.hospital.management.entity.LabTestReportMapping;
import com.hospital.management.entity.LabTestSampleMapping;
import com.hospital.management.repository.LabDepartmentRepository;
import com.hospital.management.repository.LabReferenceRangeRepository;
import com.hospital.management.repository.LabReportParameterMappingRepository;
import com.hospital.management.repository.LabReportTemplateRepository;
import com.hospital.management.repository.LabSampleTypeRepository;
import com.hospital.management.repository.LabTestParameterRepository;
import com.hospital.management.repository.LabTestReportMappingRepository;
import com.hospital.management.repository.LabTestRepository;
import com.hospital.management.repository.LabTestSampleMappingRepository;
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
class LabMasterServicesTest {

    @Mock private LabDepartmentRepository departmentRepository;
    @Mock private LabSampleTypeRepository sampleTypeRepository;
    @Mock private LabTestRepository testRepository;
    @Mock private LabTestSampleMappingRepository sampleMappingRepository;
    @Mock private LabTestParameterRepository parameterRepository;
    @Mock private LabReferenceRangeRepository rangeRepository;
    @Mock private LabReportTemplateRepository templateRepository;
    @Mock private LabTestReportMappingRepository reportMappingRepository;
    @Mock private LabReportParameterMappingRepository reportParamMappingRepository;

    private LabDepartmentService departmentService;
    private LabSampleTypeService sampleTypeService;
    private LabTestService testService;
    private LabParameterService parameterService;
    private LabReportTemplateService reportTemplateService;

    @BeforeEach
    void setUp() {
        departmentService = new LabDepartmentService(departmentRepository, testRepository);
        sampleTypeService = new LabSampleTypeService(sampleTypeRepository, testRepository, sampleMappingRepository);
        testService = new LabTestService(testRepository, departmentRepository, sampleTypeRepository, sampleMappingRepository);
        parameterService = new LabParameterService(parameterRepository, rangeRepository, testRepository);
        reportTemplateService = new LabReportTemplateService(
            templateRepository, reportMappingRepository, reportParamMappingRepository, testRepository, parameterRepository
        );
    }

    @Test
    void departmentRejectsDuplicateCodeAndBlocksDeleteWhenUsed() {
        when(departmentRepository.existsByCodeIgnoreCase("HEM")).thenReturn(true);
        ResponseStatusException dupEx = assertThrows(ResponseStatusException.class, () ->
            departmentService.create(new LabDepartmentRequest("hem", "Hematology", null, 1, true))
        );
        assertEquals(HttpStatus.CONFLICT, dupEx.getStatusCode());

        LabDepartment dept = new LabDepartment();
        dept.setId(1L);
        dept.setCode("HEM");
        dept.setName("Hematology");
        when(departmentRepository.findById(1L)).thenReturn(Optional.of(dept));
        when(testRepository.existsByDepartmentId(1L)).thenReturn(true);
        ResponseStatusException delEx = assertThrows(ResponseStatusException.class, () ->
            departmentService.delete(1L)
        );
        assertEquals(HttpStatus.CONFLICT, delEx.getStatusCode());

        LabDepartmentResponse toggled = null;
        when(departmentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        toggled = departmentService.toggleStatus(1L);
        assertFalse(toggled.active());
    }

    @Test
    void sampleTypeRejectsDuplicateCodeAndBlocksDeleteWhenMapped() {
        when(sampleTypeRepository.existsBySampleCodeIgnoreCase("WB-EDTA")).thenReturn(true);
        ResponseStatusException dupEx = assertThrows(ResponseStatusException.class, () ->
            sampleTypeService.create(new LabSampleTypeRequest("wb-edta", "Whole Blood", "Lavender", null, true))
        );
        assertEquals(HttpStatus.CONFLICT, dupEx.getStatusCode());

        LabSampleType sample = new LabSampleType();
        sample.setId(2L);
        sample.setSampleCode("SERUM");
        sample.setSampleName("Serum");
        when(sampleTypeRepository.findById(2L)).thenReturn(Optional.of(sample));
        when(sampleMappingRepository.existsBySampleTypeId(2L)).thenReturn(true);

        ResponseStatusException delEx = assertThrows(ResponseStatusException.class, () ->
            sampleTypeService.delete(2L)
        );
        assertEquals(HttpStatus.CONFLICT, delEx.getStatusCode());
    }

    @Test
    void testSampleMappingClearsPreviousDefaultWhenAddingNewDefault() {
        LabDepartment dept = new LabDepartment();
        dept.setId(1L);
        dept.setCode("HEM");
        dept.setName("Hematology");

        LabTest test = new LabTest();
        test.setId(10L);
        test.setTestCode("HEM001");
        test.setTestName("CBC");
        test.setDepartment(dept);
        test.setTestType("MULTI_PARAMETER");

        LabSampleType oldSample = new LabSampleType();
        oldSample.setId(1L);
        oldSample.setSampleCode("WB-EDTA");
        oldSample.setSampleName("Whole Blood - EDTA");

        LabSampleType newSample = new LabSampleType();
        newSample.setId(2L);
        newSample.setSampleCode("PLASMA");
        newSample.setSampleName("Plasma");

        LabTestSampleMapping oldMapping = new LabTestSampleMapping();
        oldMapping.setId(100L);
        oldMapping.setTest(test);
        oldMapping.setSampleType(oldSample);
        oldMapping.setDefaultSample(true);
        oldMapping.setActive(true);

        when(testRepository.findDetailedById(10L)).thenReturn(Optional.of(test));
        when(sampleTypeRepository.findById(2L)).thenReturn(Optional.of(newSample));
        when(sampleMappingRepository.existsByTestIdAndSampleTypeId(10L, 2L)).thenReturn(false);
        when(sampleMappingRepository.findByTestIdDetailed(10L)).thenReturn(List.of(oldMapping));
        when(sampleMappingRepository.save(any())).thenAnswer(inv -> {
            LabTestSampleMapping saved = inv.getArgument(0);
            if (saved.getId() == null) saved.setId(101L);
            return saved;
        });

        var res = testService.addSampleMapping(new LabTestSampleMappingRequest(10L, 2L, true, true));
        assertTrue(res.defaultSample());
        assertFalse(oldMapping.isDefaultSample());
        assertEquals(newSample, test.getDefaultSampleType());
    }

    @Test
    void parameterReorderAndReferenceRangeValidationWork() {
        LabTest test = new LabTest();
        test.setId(10L);
        LabTestParameter p1 = new LabTestParameter();
        p1.setId(1L);
        p1.setTest(test);
        p1.setParameterCode("P1");
        p1.setParameterName("Hemoglobin");
        p1.setDisplayOrder(1);

        LabTestParameter p2 = new LabTestParameter();
        p2.setId(2L);
        p2.setTest(test);
        p2.setParameterCode("P2");
        p2.setParameterName("WBC");
        p2.setDisplayOrder(2);

        when(parameterRepository.findByTestIdOrdered(10L, true)).thenReturn(List.of(p1, p2));
        List<LabTestParameterResponse> reordered = parameterService.reorder(
            10L, new LabParameterReorderRequest(List.of(2L, 1L))
        );
        assertEquals(2, p1.getDisplayOrder());
        assertEquals(1, p2.getDisplayOrder());
        assertEquals(2, reordered.size());

        when(parameterRepository.findById(1L)).thenReturn(Optional.of(p1));
        ResponseStatusException badRange = assertThrows(ResponseStatusException.class, () ->
            parameterService.createRange(1L, new LabReferenceRangeRequest(
                "MALE", 100, 10, BigDecimal.ONE, BigDecimal.TEN, null, null, null, null, null, null, null, true, "Dr", true
            ))
        );
        assertEquals(HttpStatus.BAD_REQUEST, badRange.getStatusCode());

        when(rangeRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        LabReferenceRangeResponse savedRange = parameterService.createRange(1L, new LabReferenceRangeRequest(
            "MALE", 0, 45000, new BigDecimal("13.0"), new BigDecimal("17.0"),
            null, null, "13.0 - 17.0 g/dL", "Analyzer", null, null, null, true, "Lab Director", true
        ));
        assertTrue(savedRange.approved());
        assertEquals("MALE", savedRange.gender());
    }

    @Test
    void reportMappingRejectsIncompatibleTemplateTypeAndSavesParameterMappings() {
        LabTest cultureTest = new LabTest();
        cultureTest.setId(20L);
        cultureTest.setTestCode("MIC001");
        cultureTest.setTestName("Urine Culture");
        cultureTest.setTestType("CULTURE");

        LabReportTemplate paramTpl = new LabReportTemplate();
        paramTpl.setId(30L);
        paramTpl.setTemplateCode("RPT-CBC");
        paramTpl.setTemplateName("CBC Report");
        paramTpl.setTemplateType("PARAMETER");

        LabReportTemplate cultureTpl = new LabReportTemplate();
        cultureTpl.setId(31L);
        cultureTpl.setTemplateCode("RPT-CULTURE");
        cultureTpl.setTemplateName("Culture Report");
        cultureTpl.setTemplateType("CULTURE");

        when(testRepository.findById(20L)).thenReturn(Optional.of(cultureTest));
        when(templateRepository.findById(30L)).thenReturn(Optional.of(paramTpl));
        ResponseStatusException incompat = assertThrows(ResponseStatusException.class, () ->
            reportTemplateService.createMapping(new LabTestReportMappingRequest(20L, 30L, true, true, null))
        );
        assertEquals(HttpStatus.BAD_REQUEST, incompat.getStatusCode());

        when(templateRepository.findById(31L)).thenReturn(Optional.of(cultureTpl));
        when(reportMappingRepository.existsByTestIdAndTemplateId(20L, 31L)).thenReturn(false);
        when(reportMappingRepository.findByTestIdDetailed(20L)).thenReturn(List.of());

        LabTestParameter orgParam = new LabTestParameter();
        orgParam.setId(50L);
        orgParam.setTest(cultureTest);
        orgParam.setParameterCode("ORG");
        orgParam.setParameterName("Organism Isolated");
        orgParam.setDataType("TEXT");
        orgParam.setDisplayOrder(1);

        when(parameterRepository.findByTestIdOrdered(20L, true)).thenReturn(List.of(orgParam));
        when(reportMappingRepository.save(any())).thenAnswer(inv -> {
            LabTestReportMapping m = inv.getArgument(0);
            m.setId(200L);
            return m;
        });
        when(reportMappingRepository.findDetailedById(200L)).thenAnswer(inv -> {
            LabTestReportMapping m = new LabTestReportMapping();
            m.setId(200L);
            m.setTest(cultureTest);
            m.setTemplate(cultureTpl);
            m.setDefaultMapping(true);
            m.setActive(true);
            return Optional.of(m);
        });
        when(reportParamMappingRepository.findByTestReportMappingIdOrdered(200L)).thenReturn(List.of());

        LabTestReportMappingResponse res = reportTemplateService.createMapping(
            new LabTestReportMappingRequest(
                20L,
                31L,
                true,
                true,
                List.of(new LabReportParameterMappingItem(50L, null, null, null, null, 1, true, "Isolated Organism"))
            )
        );
        assertEquals("RPT-CULTURE", res.templateCode());
        verify(reportParamMappingRepository).saveAll(any());
    }

    @Test
    void createTemplatePersistsSignaturesAndRejectsInvalidImageDataUrl() {
        when(templateRepository.existsByTemplateCodeIgnoreCase("RPT-SIG")).thenReturn(false);
        when(templateRepository.save(any())).thenAnswer(inv -> {
            LabReportTemplate t = inv.getArgument(0);
            t.setId(55L);
            return t;
        });

        String techSig = "data:image/png;base64,iVBORw0KGgo=";
        String adminSig = "data:image/png;base64,AAAA";
        String pathSig = "data:image/png;base64,BBBB";

        var saved = reportTemplateService.createTemplate(new LabReportTemplateRequest(
            "RPT-SIG",
            "Signed Report",
            "PARAMETER",
            1,
            "Header",
            "Footer",
            "Consultant Pathologist",
            techSig,
            adminSig,
            pathSig,
            true
        ));

        assertEquals(techSig, saved.technicianSignature());
        assertEquals(adminSig, saved.administratorSignature());
        assertEquals(pathSig, saved.pathologistSignature());

        assertThrows(ResponseStatusException.class, () ->
            reportTemplateService.createTemplate(new LabReportTemplateRequest(
                "RPT-BAD",
                "Bad Signature",
                "PARAMETER",
                1,
                null,
                null,
                null,
                "not-an-image",
                null,
                null,
                true
            ))
        );
    }
}
