package com.hospital.management.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(
    name = "lab_result_value",
    indexes = {
        @Index(name = "idx_lab_rv_ot_order", columnList = "lab_order_test_id, displayOrder")
    }
)
public class LabResultValue extends LabAuditEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "lab_order_test_id", nullable = false, foreignKey = @ForeignKey(name = "fk_lab_rv_ot"))
    private LabOrderTest labOrderTest;

    private Long parameterId;

    @Column(length = 40)
    private String parameterCodeSnapshot;

    @Column(nullable = false, length = 140)
    private String parameterNameSnapshot;

    @Column(length = 100)
    private String groupHeaderSnapshot;

    @Column(length = 48)
    private String unitSnapshot;

    @Column(nullable = false, length = 24)
    private String dataTypeSnapshot = "NUMERIC";

    @Column(length = 500)
    private String allowedOptionsSnapshot;

    @Column(length = 500)
    private String resultValue;

    @Column(length = 160)
    private String referenceRangeSnapshot;

    @Column(precision = 12, scale = 4)
    private BigDecimal normalLowSnapshot;

    @Column(precision = 12, scale = 4)
    private BigDecimal normalHighSnapshot;

    @Column(precision = 12, scale = 4)
    private BigDecimal criticalLowSnapshot;

    @Column(precision = 12, scale = 4)
    private BigDecimal criticalHighSnapshot;

    @Column(length = 24)
    private String abnormalFlag = "NORMAL";

    @Column(length = 300)
    private String remarks;

    @Column(nullable = false)
    private Integer displayOrder = 1;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LabOrderTest getLabOrderTest() { return labOrderTest; }
    public void setLabOrderTest(LabOrderTest labOrderTest) { this.labOrderTest = labOrderTest; }

    public Long getParameterId() { return parameterId; }
    public void setParameterId(Long parameterId) { this.parameterId = parameterId; }

    public String getParameterCodeSnapshot() { return parameterCodeSnapshot; }
    public void setParameterCodeSnapshot(String parameterCodeSnapshot) { this.parameterCodeSnapshot = parameterCodeSnapshot; }

    public String getParameterNameSnapshot() { return parameterNameSnapshot; }
    public void setParameterNameSnapshot(String parameterNameSnapshot) { this.parameterNameSnapshot = parameterNameSnapshot; }

    public String getGroupHeaderSnapshot() { return groupHeaderSnapshot; }
    public void setGroupHeaderSnapshot(String groupHeaderSnapshot) { this.groupHeaderSnapshot = groupHeaderSnapshot; }

    public String getUnitSnapshot() { return unitSnapshot; }
    public void setUnitSnapshot(String unitSnapshot) { this.unitSnapshot = unitSnapshot; }

    public String getDataTypeSnapshot() { return dataTypeSnapshot; }
    public void setDataTypeSnapshot(String dataTypeSnapshot) { this.dataTypeSnapshot = dataTypeSnapshot; }

    public String getAllowedOptionsSnapshot() { return allowedOptionsSnapshot; }
    public void setAllowedOptionsSnapshot(String allowedOptionsSnapshot) { this.allowedOptionsSnapshot = allowedOptionsSnapshot; }

    public String getResultValue() { return resultValue; }
    public void setResultValue(String resultValue) { this.resultValue = resultValue; }

    public String getReferenceRangeSnapshot() { return referenceRangeSnapshot; }
    public void setReferenceRangeSnapshot(String referenceRangeSnapshot) { this.referenceRangeSnapshot = referenceRangeSnapshot; }

    public BigDecimal getNormalLowSnapshot() { return normalLowSnapshot; }
    public void setNormalLowSnapshot(BigDecimal normalLowSnapshot) { this.normalLowSnapshot = normalLowSnapshot; }

    public BigDecimal getNormalHighSnapshot() { return normalHighSnapshot; }
    public void setNormalHighSnapshot(BigDecimal normalHighSnapshot) { this.normalHighSnapshot = normalHighSnapshot; }

    public BigDecimal getCriticalLowSnapshot() { return criticalLowSnapshot; }
    public void setCriticalLowSnapshot(BigDecimal criticalLowSnapshot) { this.criticalLowSnapshot = criticalLowSnapshot; }

    public BigDecimal getCriticalHighSnapshot() { return criticalHighSnapshot; }
    public void setCriticalHighSnapshot(BigDecimal criticalHighSnapshot) { this.criticalHighSnapshot = criticalHighSnapshot; }

    public String getAbnormalFlag() { return abnormalFlag; }
    public void setAbnormalFlag(String abnormalFlag) { this.abnormalFlag = abnormalFlag; }

    public String getRemarks() { return remarks; }
    public void setRemarks(String remarks) { this.remarks = remarks; }

    public Integer getDisplayOrder() { return displayOrder; }
    public void setDisplayOrder(Integer displayOrder) { this.displayOrder = displayOrder; }
}
