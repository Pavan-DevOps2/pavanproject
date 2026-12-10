import React, { useEffect, useMemo, useState } from 'react';
import {
  BarChart3,
  BedDouble,
  CalendarDays,
  Database,
  Download,
  FileText,
  Filter,
  Printer,
  Receipt,
  RotateCcw,
  Sparkles,
  UserCheck,
  Users
} from 'lucide-react';
import {
  fetchIpBillingReport,
  fetchOpBillingReport,
  getAddresses,
  getBillingCategories,
  getBillingServices,
  getIpManagementOverview,
  getLabDepartments,
  getLabTests,
  getOpDepartments,
  getOpDoctorSchedules
} from './api';
import { useAuth } from './AuthContext';
import AddressFilterInput from './AddressFilterInput';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
import SuggestionSelectInput from './SuggestionSelectInput';
import { exportTablePdf } from './pdfReportUtils';
import {
  buildDoctorsMap,
  collectUnitOptions,
  extractErrorMessage,
  feeTypes,
  formatIsoToDdMmYyyy,
  formatMoney,
  getTodayIso,
  patientTypes
} from './opUtils';

const SOURCE_OPTIONS = [
  {
    id: 'ALL',
    title: 'All Patients',
    subtitle: 'Actual + System generated',
    icon: Users
  },
  {
    id: 'ACTUAL',
    title: 'Actual Patient List',
    subtitle: 'Manually registered patients',
    icon: UserCheck
  },
  {
    id: 'SYSTEM',
    title: 'System Generated List',
    subtitle: 'Bulk generated from DB pool',
    icon: Sparkles
  }
];

const OP_GROUP_OPTIONS = [
  { value: 'category', label: 'Service Category Wise' },
  { value: 'labDepartment', label: 'Lab Department Wise' },
  { value: 'investigation', label: 'Investigation / Service Wise' },
  { value: 'specialization', label: 'Specialization Wise' },
  { value: 'doctor', label: 'Doctor Wise' },
  { value: 'paymentMode', label: 'Payment Mode Wise' },
  { value: 'patientType', label: 'Patient Type Wise' },
  { value: 'unitName', label: 'Unit Wise' },
  { value: 'feeType', label: 'Fee Type Wise' },
  { value: 'billDate', label: 'Bill Date Wise' },
  { value: 'patient', label: 'Patient Wise' }
];

const IP_REPORT_TYPES = [
  { value: 'CHARGES', label: 'IP Charges & Investigations' },
  { value: 'ADVANCES', label: 'IP Advances & Refunds' },
  { value: 'FINAL_BILLS', label: 'IP Final Discharge Bills' }
];

const IP_GROUP_OPTIONS = {
  CHARGES: [
    { value: 'category', label: 'Service Category Wise' },
    { value: 'labDepartment', label: 'Lab Department Wise' },
    { value: 'investigation', label: 'Investigation / Service Wise' },
    { value: 'specialization', label: 'Specialization Wise' },
    { value: 'subDepartment', label: 'Sub-Department Wise' },
    { value: 'doctor', label: 'Doctor Wise' },
    { value: 'wardName', label: 'Ward Wise' },
    { value: 'bedType', label: 'Bed Type Wise' },
    { value: 'sourceType', label: 'Charge Source Wise (Lab / Bed / Manual)' },
    { value: 'chargeState', label: 'Billing State Wise (Unbilled / Finalized / Cancelled)' },
    { value: 'admissionStatus', label: 'Admission Status Wise' },
    { value: 'patientType', label: 'Patient Type Wise' },
    { value: 'unitName', label: 'Unit Wise' },
    { value: 'feeType', label: 'Fee Type Wise' },
    { value: 'date', label: 'Charge Date Wise' },
    { value: 'patient', label: 'Patient / IPID Wise' }
  ],
  ADVANCES: [
    { value: 'paymentMode', label: 'Payment Mode Wise' },
    { value: 'entryType', label: 'Entry Type Wise (Advance / Refund)' },
    { value: 'specialization', label: 'Specialization Wise' },
    { value: 'doctor', label: 'Doctor Wise' },
    { value: 'wardName', label: 'Ward Wise' },
    { value: 'date', label: 'Receipt Date Wise' },
    { value: 'patient', label: 'Patient / IPID Wise' }
  ],
  FINAL_BILLS: [
    { value: 'specialization', label: 'Specialization Wise' },
    { value: 'doctor', label: 'Doctor Wise' },
    { value: 'wardName', label: 'Ward Wise' },
    { value: 'bedType', label: 'Bed Type Wise' },
    { value: 'status', label: 'Final Bill Status Wise' },
    { value: 'patientType', label: 'Patient Type Wise' },
    { value: 'date', label: 'Bill Date Wise' },
    { value: 'patient', label: 'Patient / IPID Wise' }
  ]
};

const PAYMENT_MODES = ['CASH', 'CARD', 'UPI', 'BANK_TRANSFER', 'CHEQUE', 'INSURANCE'];
const BED_TYPES = ['GENERAL', 'SEMI_PRIVATE', 'PRIVATE', 'ICU'];
const GENDERS = ['Male', 'Female', 'Other'];

const createInitialOpFilters = () => {
  const today = getTodayIso();
  return {
    fromDate: today,
    toDate: today,
    specialization: '',
    doctor: '',
    patientType: '',
    unitName: '',
    feeType: '',
    address: '',
    search: '',
    serviceCategory: '',
    labDepartment: '',
    serviceId: '',
    labTestId: '',
    investigation: '',
    paymentMode: '',
    onlyLab: false,
    dueOnly: false,
    groupBy: 'category'
  };
};

const createInitialIpFilters = () => {
  const today = getTodayIso();
  return {
    reportType: 'CHARGES',
    fromDate: today,
    toDate: today,
    specialization: '',
    subDepartment: '',
    doctor: '',
    wardName: '',
    bedType: '',
    admissionStatus: '',
    admissionType: '',
    patientType: '',
    unitName: '',
    feeType: '',
    gender: '',
    address: '',
    search: '',
    serviceCategory: '',
    labDepartment: '',
    serviceId: '',
    labTestId: '',
    investigation: '',
    sourceType: '',
    chargeState: '',
    paymentMode: '',
    entryType: '',
    finalBillStatus: '',
    onlyLab: false,
    dueOnly: false,
    groupBy: 'category'
  };
};

function offsetIsoDays(days) {
  const d = new Date();
  d.setDate(d.getDate() + days);
  return d.toISOString().slice(0, 10);
}

function monthStartIso() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-01`;
}

function extractList(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.items)) return data.items;
  return [];
}

function formatDateTimeCell(val) {
  if (!val) return '-';
  return String(val).replace('T', ' ').slice(0, 16);
}

function downloadCsv(headers, rows, filename) {
  const escapeCsv = val => `"${String(val ?? '').replace(/"/g, '""')}"`;
  const csv = [headers.map(escapeCsv).join(','), ...rows.map(r => r.map(escapeCsv).join(','))].join('\n');
  const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
  const url = URL.createObjectURL(blob);
  const a = document.createElement('a');
  a.href = url;
  a.download = filename;
  a.click();
  URL.revokeObjectURL(url);
}

export default function BillingReportsScreen({ scope = 'OP' }) {
  const { hasPermission } = useAuth();
  const canSelectSource = hasPermission('REPORT_PATIENT_SOURCE');
  const [sourceFilter, setSourceFilter] = useState('ALL');
  const [viewMode, setViewMode] = useState('BOTH'); // BOTH | SUMMARY | DETAIL
  const [opDetailMode, setOpDetailMode] = useState('ITEMS'); // ITEMS | BILLS

  const [filters, setFilters] = useState(() =>
    scope === 'IP' ? createInitialIpFilters() : createInitialOpFilters()
  );

  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState('');

  const [sumPage, setSumPage] = useState(1);
  const [sumPageSize, setSumPageSize] = useState(10);
  const [detailPage, setDetailPage] = useState(1);
  const [detailPageSize, setDetailPageSize] = useState(25);

  const [opDepts, setOpDepts] = useState([]);
  const [ipMgmt, setIpMgmt] = useState({ departments: [], wards: [] });
  const [categories, setCategories] = useState([]);
  const [services, setServices] = useState([]);
  const [labDepts, setLabDepts] = useState([]);
  const [labTests, setLabTests] = useState([]);
  const [savedAddresses, setSavedAddresses] = useState([]);
  const [doctorSchedules, setDoctorSchedules] = useState([]);

  useEffect(() => {
    Promise.allSettled([
      getOpDepartments(true),
      getIpManagementOverview(),
      getBillingCategories(),
      getBillingServices({ activeOnly: false, size: 500 }),
      getLabDepartments({ size: 200 }),
      getLabTests({ size: 500 }),
      getAddresses(true, true),
      getOpDoctorSchedules({ includeInactive: true })
    ]).then(([opRes, ipRes, catRes, svcRes, labDeptRes, labTestRes, addrRes, schedRes]) => {
      if (opRes.status === 'fulfilled') setOpDepts(extractList(opRes.value.data));
      if (ipRes.status === 'fulfilled') setIpMgmt(ipRes.value.data || { departments: [], wards: [] });
      if (catRes.status === 'fulfilled') setCategories(extractList(catRes.value.data));
      if (svcRes.status === 'fulfilled') setServices(extractList(svcRes.value.data));
      if (labDeptRes.status === 'fulfilled') setLabDepts(extractList(labDeptRes.value.data));
      if (labTestRes.status === 'fulfilled') setLabTests(extractList(labTestRes.value.data));
      if (addrRes.status === 'fulfilled') setSavedAddresses(extractList(addrRes.value.data));
      if (schedRes.status === 'fulfilled') setDoctorSchedules(extractList(schedRes.value.data));
    });
  }, []);

  const availableUnits = useMemo(
    () => collectUnitOptions(doctorSchedules, filters.specialization),
    [doctorSchedules, filters.specialization]
  );

  const doctorsMap = useMemo(() => buildDoctorsMap(opDepts), [opDepts]);
  const allClinicalSpecializations = useMemo(() => {
    const names = new Set();
    opDepts.forEach(d => {
      if (d.name) names.add(d.name);
    });
    if (scope === 'IP') {
      (ipMgmt.departments || []).forEach(d => {
        if (d.departmentName || d.name) names.add(d.departmentName || d.name);
      });
    }
    return Array.from(names).sort();
  }, [scope, opDepts, ipMgmt.departments]);

  const ipSubDepartments = useMemo(() => {
    const set = new Set();
    (ipMgmt.departments || []).forEach(d => {
      if (d.subDepartment) set.add(d.subDepartment);
      if (d.name) set.add(d.name);
    });
    return Array.from(set).sort();
  }, [ipMgmt.departments]);

  const ipWardNames = useMemo(() => {
    const set = new Set();
    (ipMgmt.wards || []).forEach(w => {
      if (w.wardName || w.name) set.add(w.wardName || w.name);
    });
    return Array.from(set).sort();
  }, [ipMgmt.wards]);

  const availableDoctors = useMemo(() => {
    const spec = filters.specialization;
    if (spec && doctorsMap[spec]) return doctorsMap[spec];
    return Array.from(new Set(Object.values(doctorsMap).flat())).sort();
  }, [filters.specialization, doctorsMap]);

  const investigationOptions = useMemo(() => {
    const labById = new Map();
    labTests.forEach(t => labById.set(t.id, t));
    const map = new Map();
    services.forEach(s => {
      const linkedTest = s.labTestId ? labById.get(s.labTestId) : null;
      map.set(`SVC-${s.id}`, {
        key: `SVC-${s.id}`,
        name: s.name,
        code: s.code,
        categoryName: s.categoryName || 'General',
        labDepartmentName: s.labDepartmentName || linkedTest?.departmentName || '',
        serviceId: s.id,
        labTestId: s.labTestId || null
      });
    });
    labTests.forEach(t => {
      const existing = Array.from(map.values()).find(x => x.labTestId === t.id);
      if (!existing) {
        map.set(`LAB-${t.id}`, {
          key: `LAB-${t.id}`,
          name: t.testName,
          code: t.testCode,
          categoryName: 'Laboratory',
          labDepartmentName: t.departmentName || '',
          serviceId: null,
          labTestId: t.id
        });
      }
    });
    return Array.from(map.values());
  }, [services, labTests]);

  const runReport = async (nextSource = sourceFilter, nextFilters = filters) => {
    setLoading(true);
    setNotice('');
    try {
      const resolvedSource = canSelectSource ? nextSource || 'ALL' : 'ALL';
      const params = { dataSource: resolvedSource };
      Object.entries(nextFilters).forEach(([k, v]) => {
        if (typeof v === 'boolean') {
          if (v) params[k] = true;
        } else if (v !== null && v !== undefined && String(v).trim() !== '') {
          params[k] = String(v).trim();
        }
      });
      if (scope === 'IP' && !params.reportType) {
        params.reportType = 'CHARGES';
      }
      const { data } =
        scope === 'OP'
          ? await fetchOpBillingReport(params)
          : await fetchIpBillingReport(params);
      setReport(data);
      setSumPage(1);
      setDetailPage(1);
    } catch (err) {
      setNotice(extractErrorMessage(err, `Failed to load ${scope} billing report.`));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    runReport(sourceFilter, filters);
  }, [scope]);

  useEffect(() => {
    if (!canSelectSource && sourceFilter !== 'ALL') {
      setSourceFilter('ALL');
      runReport('ALL', filters);
    }
  }, [canSelectSource]);

  const handleSourceSelect = nextSource => {
    if (!canSelectSource) return;
    setSourceFilter(nextSource);
    runReport(nextSource, filters);
  };

  const updateFilter = (name, value) => {
    setFilters(prev => {
      const next = { ...prev, [name]: value };
      if (name === 'specialization') next.doctor = '';
      if (name === 'serviceCategory' || name === 'labDepartment') {
        next.serviceId = '';
        next.labTestId = '';
      }
      if (scope === 'IP' && name === 'reportType') {
        const allowed = IP_GROUP_OPTIONS[value] || IP_GROUP_OPTIONS.CHARGES;
        if (!allowed.some(opt => opt.value === next.groupBy)) {
          next.groupBy = allowed[0].value;
        }
      }
      return next;
    });
  };

  const applyDatePreset = preset => {
    const today = getTodayIso();
    let patch = { fromDate: today, toDate: today };
    if (preset === '7D') patch = { fromDate: offsetIsoDays(-6), toDate: today };
    if (preset === 'MONTH') patch = { fromDate: monthStartIso(), toDate: today };
    if (preset === 'ALL') patch = { fromDate: '', toDate: '' };
    const next = { ...filters, ...patch };
    setFilters(next);
    runReport(sourceFilter, next);
  };

  const handleReset = () => {
    const reset = scope === 'IP' ? createInitialIpFilters() : createInitialOpFilters();
    setFilters(reset);
    runReport(sourceFilter, reset);
  };

  const summaryRows = report?.breakdown || [];

  const detailRows = useMemo(() => {
    if (!report) return [];
    if (scope === 'OP') {
      return opDetailMode === 'BILLS' ? report.bills || [] : report.records || [];
    }
    if (filters.reportType === 'ADVANCES') return report.advanceRecords || [];
    if (filters.reportType === 'FINAL_BILLS') return report.finalBillRecords || [];
    return report.chargeRecords || [];
  }, [report, scope, opDetailMode, filters.reportType]);

  const pagedSummary = useMemo(() => {
    const start = (sumPage - 1) * sumPageSize;
    return summaryRows.slice(start, start + sumPageSize);
  }, [summaryRows, sumPage, sumPageSize]);

  const pagedDetail = useMemo(() => {
    const start = (detailPage - 1) * detailPageSize;
    return detailRows.slice(start, start + detailPageSize);
  }, [detailRows, detailPage, detailPageSize]);

  const buildFilterSummaryText = () => {
    const parts = [];
    if (canSelectSource && sourceFilter && sourceFilter !== 'ALL') parts.push(`Source: ${sourceFilter}`);
    if (filters.fromDate || filters.toDate) {
      parts.push(
        `Date: ${formatIsoToDdMmYyyy(filters.fromDate) || 'Start'} to ${formatIsoToDdMmYyyy(filters.toDate) || 'Today'}`
      );
    }
    if (filters.specialization) parts.push(`Specialization: ${filters.specialization}`);
    if (filters.doctor) parts.push(`Doctor: ${filters.doctor}`);
    if (filters.patientType) parts.push(`Patient Type: ${filters.patientType}`);
    if (filters.unitName) parts.push(`Unit: ${filters.unitName}`);
    if (filters.feeType) parts.push(`Fee Type: ${filters.feeType}`);
    if (filters.serviceCategory) parts.push(`Category: ${filters.serviceCategory}`);
    if (filters.labDepartment) parts.push(`Lab Dept: ${filters.labDepartment}`);
    if (filters.investigation) parts.push(`Investigation/Service: ${filters.investigation}`);
    if (filters.paymentMode) parts.push(`Pay Mode: ${filters.paymentMode}`);
    if (scope === 'IP' && filters.wardName) parts.push(`Ward: ${filters.wardName}`);
    if (scope === 'IP' && filters.bedType) parts.push(`Bed Type: ${filters.bedType}`);
    if (scope === 'IP' && filters.chargeState) parts.push(`Charge State: ${filters.chargeState}`);
    if (filters.onlyLab) parts.push('Only Lab Investigations');
    if (filters.dueOnly) parts.push('Due Pending Only');
    if (filters.address?.trim()) parts.push(`Address: ${filters.address.trim()}`);
    if (filters.search?.trim()) parts.push(`Search: ${filters.search.trim()}`);
    return parts.length > 0 ? parts.join(' | ') : 'All Dates & All Records';
  };

  const handleExportCsv = () => {
    if (!report) return;
    if (viewMode === 'SUMMARY') {
      const headers =
        scope === 'OP'
          ? ['Group', 'Sub-Label', 'Bills', 'Items', 'Qty', 'Gross', 'Discount', 'Charity', 'Net', 'Paid', 'Due']
          : ['Group', 'Sub-Label', 'Admissions', 'Records', 'Qty', 'Gross', 'Discount', 'Net', 'Secondary'];
      const rows = summaryRows.map(r =>
        scope === 'OP'
          ? [r.label, r.subLabel, r.billCount, r.itemCount, r.totalQuantity, formatMoney(r.grossAmount), formatMoney(r.discountAmount), formatMoney(r.charityAmount), formatMoney(r.netAmount), formatMoney(r.paidAmount), formatMoney(r.dueAmount)]
          : [r.label, r.subLabel, r.admissionCount, r.recordCount, r.totalQuantity, formatMoney(r.grossAmount), formatMoney(r.discountAmount), formatMoney(r.netAmount), formatMoney(r.secondaryAmount)]
      );
      downloadCsv(headers, rows, `${scope.toLowerCase()}-billing-summary-${getTodayIso()}.csv`);
      return;
    }

    if (scope === 'OP' && opDetailMode === 'BILLS') {
      const headers = ['Bill No', 'Bill Date', 'UHID', 'OPID', 'Patient Name', 'Mobile', 'Specialization', 'Doctor', 'Patient Type', 'Unit', 'Fee Type', 'Pay Mode', 'Items', 'Gross', 'Discount', 'Charity', 'Net', 'Paid', 'Due', 'Address'];
      const rows = detailRows.map(b => [
        b.billNo, b.billDate, b.pmrn, b.opid, b.patientName, b.mobileNumber, b.specialization, b.doctor,
        b.patientType, b.unitName, b.feeType, b.paymentMode, b.matchedItemCount,
        formatMoney(b.grossAmount), formatMoney(b.discountAmount), formatMoney(b.charityAmount),
        formatMoney(b.netAmount), formatMoney(b.paidAmount), formatMoney(b.dueAmount), b.formattedAddress
      ]);
      downloadCsv(headers, rows, `op-billing-bills-${getTodayIso()}.csv`);
      return;
    }

    if (scope === 'OP') {
      const headers = ['Bill No', 'Bill Date', 'UHID', 'OPID', 'Patient Name', 'Specialization', 'Doctor', 'Patient Type', 'Unit', 'Fee Type', 'Service Category', 'Lab Dept', 'Code', 'Investigation / Service', 'Qty', 'Rate', 'Item Gross', 'Item Disc', 'Item Net', 'Pay Mode', 'Address'];
      const rows = detailRows.map(r => [
        r.billNo, r.billDate, r.pmrn, r.opid, r.patientName, r.specialization, r.doctor,
        r.patientType, r.unitName, r.feeType, r.serviceCategory, r.labDepartment || '-',
        r.itemCode, r.itemName, r.quantity, formatMoney(r.unitPrice),
        formatMoney(r.itemGrossAmount), formatMoney(r.itemDiscountAmount), formatMoney(r.itemNetAmount),
        r.paymentMode, r.formattedAddress
      ]);
      downloadCsv(headers, rows, `op-billing-items-${getTodayIso()}.csv`);
      return;
    }

    if (filters.reportType === 'ADVANCES') {
      const headers = ['Receipt No', 'Date/Time', 'IPID', 'UHID', 'Patient Name', 'Specialization', 'Ward', 'Entry Type', 'Pay Mode', 'Reference No', 'Amount', 'Status', 'Remarks'];
      const rows = detailRows.map(r => [
        r.receiptNo, formatDateTimeCell(r.receivedAt), r.ipid, r.pmrn, r.patientName, r.specialization,
        r.wardName, r.entryType, r.paymentMode, r.referenceNo, formatMoney(r.amount),
        r.cancelled ? 'CANCELLED' : 'ACTIVE', r.remarks
      ]);
      downloadCsv(headers, rows, `ip-advances-report-${getTodayIso()}.csv`);
      return;
    }

    if (filters.reportType === 'FINAL_BILLS') {
      const headers = ['Bill No', 'Bill Date', 'IPID', 'UHID', 'Patient Name', 'Specialization', 'Doctor', 'Ward', 'Bed Type', 'Gross', 'Discount', 'Charity', 'Net', 'Advance Adj', 'Balance Paid', 'Refund', 'Due', 'Status'];
      const rows = detailRows.map(r => [
        r.billNo, r.billDate, r.ipid, r.pmrn, r.patientName, r.specialization, r.doctor, r.wardName,
        r.bedType, formatMoney(r.grossAmount), formatMoney(r.discountAmount), formatMoney(r.charityAmount),
        formatMoney(r.netAmount), formatMoney(r.advanceAdjusted), formatMoney(r.balancePaid),
        formatMoney(r.refundAmount), formatMoney(r.dueAmount), r.status
      ]);
      downloadCsv(headers, rows, `ip-final-bills-report-${getTodayIso()}.csv`);
      return;
    }

    const headers = ['Charge Date', 'IPID', 'UHID', 'Patient Name', 'Specialization', 'Sub Dept', 'Doctor', 'Ward / Bed', 'Bed Type', 'Category', 'Lab Dept', 'Code', 'Investigation / Charge', 'Source', 'State', 'Qty', 'Rate', 'Gross', 'Discount', 'Net'];
    const rows = detailRows.map(r => [
      formatDateTimeCell(r.chargeDate), r.ipid, r.pmrn, r.patientName, r.specialization, r.subDepartment,
      r.doctor, `${r.wardName || '-'} / ${r.bedNumber || '-'}`, r.bedType, r.serviceCategory,
      r.labDepartment || '-', r.itemCode, r.description, r.sourceType, r.billingState,
      r.quantity, formatMoney(r.unitPrice), formatMoney(r.grossAmount), formatMoney(r.discountAmount), formatMoney(r.netAmount)
    ]);
    downloadCsv(headers, rows, `ip-charges-report-${getTodayIso()}.csv`);
  };

  const handleExportPdf = action => {
    if (!report) return;
    const filterSummary = buildFilterSummaryText();
    const isSummaryOnly = viewMode === 'SUMMARY';

    if (scope === 'OP') {
      const summaryLine = `Bills: ${report.activeBills} | Items: ${report.totalLineItems} | Items Net: Rs. ${formatMoney(report.itemsNetAmount)} | Bill Net: Rs. ${formatMoney(report.billNetAmount)} | Paid: Rs. ${formatMoney(report.totalPaidAmount)} | Due: Rs. ${formatMoney(report.totalDueAmount)}`;
      if (isSummaryOnly) {
        exportTablePdf({
          action,
          filename: `op-billing-summary-${getTodayIso()}.pdf`,
          title: `OP BILLING SUMMARY (${report.groupBy})`,
          filterSummary,
          summaryLine,
          head: [['Group', 'Sub-Group', 'Bills', 'Items', 'Qty', 'Gross', 'Discount', 'Net', 'Paid', 'Due']],
          body: summaryRows.map(r => [
            r.label, r.subLabel || '-', r.billCount, r.itemCount, r.totalQuantity,
            formatMoney(r.grossAmount), formatMoney(r.discountAmount), formatMoney(r.netAmount),
            formatMoney(r.paidAmount), formatMoney(r.dueAmount)
          ]),
          onPopupBlocked: msg => setNotice(msg)
        });
        return;
      }

      if (opDetailMode === 'BILLS') {
        exportTablePdf({
          action,
          filename: `op-billing-bills-${getTodayIso()}.pdf`,
          title: 'OP BILLING REPORT (BILL-WISE)',
          filterSummary,
          summaryLine,
          head: [['Bill No', 'Date', 'UHID / OPID', 'Patient', 'Spec / Doctor', 'Unit / Pat.Type', 'Pay Mode', 'Items', 'Net', 'Paid', 'Due']],
          body: detailRows.map(b => [
            b.billNo, b.billDate, `${b.pmrn}\n${b.opid || '-'}`, b.patientName,
            `${b.specialization || '-'}\n${b.doctor || '-'}`, `${b.unitName || '-'}\n${b.patientType || '-'}`,
            b.paymentMode, b.matchedItemCount, formatMoney(b.netAmount), formatMoney(b.paidAmount), formatMoney(b.dueAmount)
          ]),
          fontSize: 7,
          onPopupBlocked: msg => setNotice(msg)
        });
        return;
      }

      exportTablePdf({
        action,
        filename: `op-billing-detail-${getTodayIso()}.pdf`,
        title: 'OP BILLING REPORT (DEPARTMENT & INVESTIGATION DETAIL)',
        filterSummary,
        summaryLine,
        head: [['Bill No', 'Date', 'UHID / OPID', 'Patient', 'Spec / Doctor', 'Category', 'Lab Dept', 'Investigation / Service', 'Qty', 'Gross', 'Disc', 'Net', 'Mode']],
        body: detailRows.map(r => [
          r.billNo, r.billDate, `${r.pmrn}\n${r.opid || '-'}`, r.patientName,
          `${r.specialization || '-'}\n${r.doctor || '-'}`, r.serviceCategory || '-',
          r.labDepartment || '-', `${r.itemName}${r.itemCode ? ` (${r.itemCode})` : ''}`,
          r.quantity, formatMoney(r.itemGrossAmount), formatMoney(r.itemDiscountAmount),
          formatMoney(r.itemNetAmount), r.paymentMode
        ]),
        fontSize: 6.5,
        onPopupBlocked: msg => setNotice(msg)
      });
      return;
    }

    const ipSummaryLine = `Admissions: ${report.uniqueAdmissions} | Active Charges Net: Rs. ${formatMoney(report.activeChargesNet)} (Lab: Rs. ${formatMoney(report.labChargesNet)}, Bed: Rs. ${formatMoney(report.bedChargesNet)}) | Unbilled: Rs. ${formatMoney(report.unbilledChargesNet)} | Advances Net: Rs. ${formatMoney(report.netAdvanceHeld)} | Final Bills Due: Rs. ${formatMoney(report.finalBillDue)}`;
    if (isSummaryOnly) {
      exportTablePdf({
        action,
        filename: `ip-billing-summary-${getTodayIso()}.pdf`,
        title: `IP BILLING SUMMARY - ${filters.reportType} (${report.groupBy})`,
        filterSummary,
        summaryLine: ipSummaryLine,
        head: [['Group', 'Sub-Group', 'Admissions', 'Records', 'Qty', 'Gross', 'Discount', 'Net', 'Secondary']],
        body: summaryRows.map(r => [
          r.label, r.subLabel || '-', r.admissionCount, r.recordCount, r.totalQuantity,
          formatMoney(r.grossAmount), formatMoney(r.discountAmount), formatMoney(r.netAmount), formatMoney(r.secondaryAmount)
        ]),
        onPopupBlocked: msg => setNotice(msg)
      });
      return;
    }

    if (filters.reportType === 'ADVANCES') {
      exportTablePdf({
        action,
        filename: `ip-advances-report-${getTodayIso()}.pdf`,
        title: 'IP ADVANCES & REFUNDS REPORT',
        filterSummary,
        summaryLine: ipSummaryLine,
        head: [['Receipt No', 'Date/Time', 'IPID / UHID', 'Patient', 'Dept / Ward', 'Entry Type', 'Pay Mode', 'Ref No', 'Amount', 'State']],
        body: detailRows.map(r => [
          r.receiptNo, formatDateTimeCell(r.receivedAt), `${r.ipid}\n${r.pmrn}`, r.patientName,
          `${r.specialization || '-'}\n${r.wardName || '-'}`, r.entryType, r.paymentMode,
          r.referenceNo || '-', formatMoney(r.amount), r.cancelled ? 'CANCELLED' : 'ACTIVE'
        ]),
        fontSize: 7,
        onPopupBlocked: msg => setNotice(msg)
      });
      return;
    }

    if (filters.reportType === 'FINAL_BILLS') {
      exportTablePdf({
        action,
        filename: `ip-final-bills-report-${getTodayIso()}.pdf`,
        title: 'IP FINAL DISCHARGE BILLS REPORT',
        filterSummary,
        summaryLine: ipSummaryLine,
        head: [['Bill No', 'Date', 'IPID / UHID', 'Patient', 'Dept / Ward', 'Gross', 'Disc/Char', 'Net', 'Adv Adj', 'Bal Paid', 'Due', 'Status']],
        body: detailRows.map(r => [
          r.billNo, r.billDate, `${r.ipid}\n${r.pmrn}`, r.patientName,
          `${r.specialization || '-'}\n${r.wardName || '-'}`, formatMoney(r.grossAmount),
          formatMoney(Number(r.discountAmount || 0) + Number(r.charityAmount || 0)),
          formatMoney(r.netAmount), formatMoney(r.advanceAdjusted), formatMoney(r.balancePaid),
          formatMoney(r.dueAmount), r.status
        ]),
        fontSize: 6.5,
        onPopupBlocked: msg => setNotice(msg)
      });
      return;
    }

    exportTablePdf({
      action,
      filename: `ip-charges-report-${getTodayIso()}.pdf`,
      title: 'IP BILLING CHARGES & INVESTIGATION REPORT',
      filterSummary,
      summaryLine: ipSummaryLine,
      head: [['Date/Time', 'IPID / UHID', 'Patient', 'Dept / Ward', 'Category', 'Lab Dept', 'Investigation / Charge', 'Source', 'State', 'Qty', 'Gross', 'Disc', 'Net']],
      body: detailRows.map(r => [
        formatDateTimeCell(r.chargeDate), `${r.ipid}\n${r.pmrn}`, r.patientName,
        `${r.specialization || '-'}\n${r.wardName || '-'}`, r.serviceCategory || '-',
        r.labDepartment || '-', `${r.description}${r.itemCode ? ` (${r.itemCode})` : ''}`,
        r.sourceType, r.billingState, r.quantity, formatMoney(r.grossAmount),
        formatMoney(r.discountAmount), formatMoney(r.netAmount)
      ]),
      fontSize: 6.5,
      onPopupBlocked: msg => setNotice(msg)
    });
  };

  const groupOptions = scope === 'OP' ? OP_GROUP_OPTIONS : IP_GROUP_OPTIONS[filters.reportType] || IP_GROUP_OPTIONS.CHARGES;

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        {notice && <div className="notice">{notice}</div>}

        {canSelectSource && (
          <>
            <div className="section-title">
              <div className="section-icon">
                <Database size={18} />
              </div>
              <div>
                <h2>Patient List Source</h2>
                <p>View all billed records together, or separate Actual Patients and System Generated patients.</p>
              </div>
            </div>

            <div className="source-modes">
              {SOURCE_OPTIONS.map(opt => {
                const Icon = opt.icon;
                return (
                  <button
                    key={opt.id}
                    type="button"
                    className={`report-mode-card ${sourceFilter === opt.id ? 'active' : ''}`}
                    onClick={() => handleSourceSelect(opt.id)}
                  >
                    <div className="report-mode-icon">
                      <Icon size={18} />
                    </div>
                    <div>
                      <strong>{opt.title}</strong>
                      <small>{opt.subtitle}</small>
                    </div>
                  </button>
                );
              })}
            </div>
          </>
        )}

        <form
          onSubmit={e => {
            e.preventDefault();
            runReport(sourceFilter, filters);
          }}
        >
          <div className="section-title">
            <div className="section-icon">
              <Filter size={18} />
            </div>
            <div className="section-heading-row">
              <div>
                <h2>{scope === 'OP' ? 'OP Billing Reports' : 'IP Billing Reports'}</h2>
                <p>
                  {scope === 'OP'
                    ? 'Filter OP billing by date, specialization, doctor, department, investigation, fee/patient type, unit, address, or payment mode.'
                    : 'Filter IP charges, investigations, ward bed rent, advances, and discharge final bills.'}
                </p>
              </div>
              <div className="row-actions">
                <button type="button" className="btn outline btn-sm" onClick={() => applyDatePreset('TODAY')}>
                  <CalendarDays size={14} /> Today
                </button>
                <button type="button" className="btn light btn-sm" onClick={() => applyDatePreset('7D')}>
                  Last 7 Days
                </button>
                <button type="button" className="btn light btn-sm" onClick={() => applyDatePreset('MONTH')}>
                  This Month
                </button>
                <button type="button" className="btn light btn-sm" onClick={() => applyDatePreset('ALL')}>
                  All Dates
                </button>
              </div>
            </div>
          </div>

          {scope === 'IP' && (
            <div className="tabs" style={{ marginBottom: 14 }}>
              {IP_REPORT_TYPES.map(rt => (
                <button
                  key={rt.value}
                  type="button"
                  className={filters.reportType === rt.value ? 'selected' : ''}
                  onClick={() => {
                    const allowed = IP_GROUP_OPTIONS[rt.value] || IP_GROUP_OPTIONS.CHARGES;
                    const nextGroup = allowed.some(o => o.value === filters.groupBy) ? filters.groupBy : allowed[0].value;
                    const next = { ...filters, reportType: rt.value, groupBy: nextGroup };
                    setFilters(next);
                    runReport(sourceFilter, next);
                  }}
                >
                  <BarChart3 size={15} /> {rt.label}
                </button>
              ))}
            </div>
          )}

          <div className="form-grid report-filter-grid">
            <div className="field">
              <label>Date From</label>
              <DateInput value={filters.fromDate} onChange={val => updateFilter('fromDate', val)} />
            </div>
            <div className="field">
              <label>Date To</label>
              <DateInput value={filters.toDate} onChange={val => updateFilter('toDate', val)} />
            </div>

            <div className="field">
              <label>Specialization</label>
              <select value={filters.specialization} onChange={e => updateFilter('specialization', e.target.value)}>
                <option value="">All specializations</option>
                {allClinicalSpecializations.map(s => (
                  <option key={s} value={s}>{s}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Doctor</label>
              <select value={filters.doctor} onChange={e => updateFilter('doctor', e.target.value)}>
                <option value="">All doctors</option>
                {availableDoctors.map(doc => (
                  <option key={doc} value={doc}>{doc}</option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>Patient type</label>
              <select value={filters.patientType} onChange={e => updateFilter('patientType', e.target.value)}>
                <option value="">All patient types</option>
                {patientTypes.map(pt => (
                  <option key={pt} value={pt}>{pt}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Unit</label>
              <select value={filters.unitName} onChange={e => updateFilter('unitName', e.target.value)}>
                <option value="">All units</option>
                {availableUnits.map(u => (
                  <option key={u} value={u}>{u}</option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>Fee type</label>
              <select value={filters.feeType} onChange={e => updateFilter('feeType', e.target.value)}>
                <option value="">All fee types</option>
                {feeTypes.map(ft => (
                  <option key={ft} value={ft}>{ft}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Address</label>
              <AddressFilterInput
                value={filters.address}
                savedAddresses={savedAddresses}
                onChange={val => updateFilter('address', val)}
                onSelect={selected => {
                  const next = { ...filters, address: selected };
                  setFilters(next);
                  runReport(sourceFilter, next);
                }}
              />
            </div>

            {(scope === 'OP' || filters.reportType === 'CHARGES') && (
              <>
                <div className="field">
                  <label>Service Category</label>
                  <select value={filters.serviceCategory} onChange={e => updateFilter('serviceCategory', e.target.value)}>
                    <option value="">All categories</option>
                    {categories.map(c => (
                      <option key={c.id} value={c.name}>{c.name}</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Lab Department</label>
                  <select value={filters.labDepartment} onChange={e => updateFilter('labDepartment', e.target.value)}>
                    <option value="">All lab departments</option>
                    {labDepts.map(d => (
                      <option key={d.id} value={d.name}>{d.name} ({d.code})</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Investigation / Service</label>
                  <SuggestionSelectInput
                    options={investigationOptions}
                    value={filters.investigation}
                    clearOnSelect={false}
                    placeholder="Enter min 3 characters to search test or service..."
                    getOptionKey={item => item.key}
                    getSearchText={item => `${item.name} ${item.code} ${item.categoryName} ${item.labDepartmentName}`}
                    renderPrimary={item => `${item.name} (${item.code})`}
                    renderSecondary={item => `${item.categoryName}${item.labDepartmentName ? ` · ${item.labDepartmentName}` : ''}`}
                    onChange={val => {
                      setFilters(prev => ({
                        ...prev,
                        investigation: val,
                        serviceId: '',
                        labTestId: ''
                      }));
                    }}
                    onSelect={item => {
                      setFilters(prev => ({
                        ...prev,
                        investigation: item.name,
                        serviceId: item.serviceId ? String(item.serviceId) : '',
                        labTestId: item.labTestId ? String(item.labTestId) : ''
                      }));
                    }}
                  />
                </div>
              </>
            )}

            {scope === 'OP' && (
              <div className="field">
                <label>Payment mode</label>
                <select value={filters.paymentMode} onChange={e => updateFilter('paymentMode', e.target.value)}>
                  <option value="">All payment modes</option>
                  {PAYMENT_MODES.map(m => <option key={m} value={m}>{m}</option>)}
                </select>
              </div>
            )}

            {scope === 'IP' && (
              <>
                <div className="field">
                  <label>Sub-Department</label>
                  <select value={filters.subDepartment} onChange={e => updateFilter('subDepartment', e.target.value)}>
                    <option value="">All sub-departments</option>
                    {ipSubDepartments.map(sd => <option key={sd} value={sd}>{sd}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>Ward</label>
                  <select value={filters.wardName} onChange={e => updateFilter('wardName', e.target.value)}>
                    <option value="">All wards</option>
                    {ipWardNames.map(w => <option key={w} value={w}>{w}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>Bed Type</label>
                  <select value={filters.bedType} onChange={e => updateFilter('bedType', e.target.value)}>
                    <option value="">All bed types</option>
                    {BED_TYPES.map(bt => <option key={bt} value={bt}>{bt}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>Admission Status</label>
                  <select value={filters.admissionStatus} onChange={e => updateFilter('admissionStatus', e.target.value)}>
                    <option value="">All statuses</option>
                    <option value="ADMITTED">ADMITTED</option>
                    <option value="DISCHARGED">DISCHARGED</option>
                    <option value="CANCELLED">CANCELLED</option>
                  </select>
                </div>
                <div className="field">
                  <label>Admission Type</label>
                  <select value={filters.admissionType} onChange={e => updateFilter('admissionType', e.target.value)}>
                    <option value="">All types</option>
                    <option value="ROUTINE">ROUTINE</option>
                    <option value="EMERGENCY">EMERGENCY</option>
                    <option value="NEWBORN">NEWBORN</option>
                  </select>
                </div>
                <div className="field">
                  <label>Gender</label>
                  <select value={filters.gender} onChange={e => updateFilter('gender', e.target.value)}>
                    <option value="">All genders</option>
                    {GENDERS.map(g => <option key={g} value={g}>{g}</option>)}
                  </select>
                </div>
                {filters.reportType === 'CHARGES' && (
                  <>
                    <div className="field">
                      <label>Charge Source</label>
                      <select value={filters.sourceType} onChange={e => updateFilter('sourceType', e.target.value)}>
                        <option value="">All sources</option>
                        <option value="LAB">LAB</option>
                        <option value="BED_RENT">BED_RENT</option>
                        <option value="MANUAL">MANUAL</option>
                      </select>
                    </div>
                    <div className="field">
                      <label>Charge Billing State</label>
                      <select value={filters.chargeState} onChange={e => updateFilter('chargeState', e.target.value)}>
                        <option value="">All states</option>
                        <option value="UNBILLED">UNBILLED</option>
                        <option value="FINALIZED">FINALIZED</option>
                        <option value="CANCELLED">CANCELLED</option>
                      </select>
                    </div>
                  </>
                )}
                {filters.reportType === 'ADVANCES' && (
                  <>
                    <div className="field">
                      <label>Entry Type</label>
                      <select value={filters.entryType} onChange={e => updateFilter('entryType', e.target.value)}>
                        <option value="">All entries</option>
                        <option value="ADVANCE">ADVANCE</option>
                        <option value="SETTLEMENT">SETTLEMENT</option>
                        <option value="REFUND">REFUND</option>
                      </select>
                    </div>
                    <div className="field">
                      <label>Payment Mode</label>
                      <select value={filters.paymentMode} onChange={e => updateFilter('paymentMode', e.target.value)}>
                        <option value="">All payment modes</option>
                        {PAYMENT_MODES.map(m => <option key={m} value={m}>{m}</option>)}
                      </select>
                    </div>
                  </>
                )}
                {filters.reportType === 'FINAL_BILLS' && (
                  <div className="field">
                    <label>Final Bill Status</label>
                    <select value={filters.finalBillStatus} onChange={e => updateFilter('finalBillStatus', e.target.value)}>
                      <option value="">All final bills</option>
                      <option value="SETTLED">SETTLED</option>
                      <option value="PARTIAL">PARTIAL</option>
                      <option value="DUE">DUE</option>
                      <option value="CANCELLED">CANCELLED</option>
                      <option value="FINALIZED">FINALIZED (Legacy)</option>
                    </select>
                  </div>
                )}
              </>
            )}

            <div className="field">
              <label>Search (Bill/Receipt, UHID, {scope === 'OP' ? 'OPID' : 'IPID'}, Name)</label>
              <input
                type="text"
                placeholder="Bill No, UHID, Patient, Item..."
                value={filters.search}
                onChange={e => updateFilter('search', e.target.value)}
              />
            </div>

            <div className="field">
              <label>Group / Breakdown by</label>
              <select value={filters.groupBy} onChange={e => updateFilter('groupBy', e.target.value)}>
                {groupOptions.map(g => (
                  <option key={g.value} value={g.value}>{g.label}</option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>View mode</label>
              <select value={viewMode} onChange={e => setViewMode(e.target.value)}>
                <option value="BOTH">Summary + Detailed</option>
                <option value="SUMMARY">Summary Only</option>
                <option value="DETAIL">Detailed Only</option>
              </select>
            </div>
          </div>

          <div className="row-actions" style={{ marginTop: 12, gap: 18, flexWrap: 'wrap' }}>
            {(scope === 'OP' || filters.reportType === 'CHARGES') && (
              <label style={{ display: 'inline-flex', alignItems: 'center', gap: 6, cursor: 'pointer', fontSize: 13 }}>
                <input
                  type="checkbox"
                  checked={filters.onlyLab}
                  onChange={e => updateFilter('onlyLab', e.target.checked)}
                />
                Only Lab Investigations
              </label>
            )}
            {(scope === 'OP' || filters.reportType === 'FINAL_BILLS') && (
              <label style={{ display: 'inline-flex', alignItems: 'center', gap: 6, cursor: 'pointer', fontSize: 13 }}>
                <input
                  type="checkbox"
                  checked={filters.dueOnly}
                  onChange={e => updateFilter('dueOnly', e.target.checked)}
                />
                Due / Pending Balance Only
              </label>
            )}
          </div>

          <div className="form-actions report-actions">
            <button type="button" className="btn light" onClick={handleReset} disabled={loading}>
              <RotateCcw size={16} /> Reset filters
            </button>
            <button type="button" className="btn outline" onClick={handleExportCsv} disabled={!report}>
              <Download size={16} /> Export CSV
            </button>
            <button type="button" className="btn outline" onClick={() => handleExportPdf('download')} disabled={!report}>
              <FileText size={16} /> Download PDF
            </button>
            <button type="button" className="btn outline" onClick={() => handleExportPdf('print')} disabled={!report}>
              <Printer size={16} /> Print PDF
            </button>
            <button type="submit" className="btn primary" disabled={loading}>
              <BarChart3 size={16} /> {loading ? 'Fetching...' : 'Fetch report'}
            </button>
          </div>
        </form>
      </div>

      {scope === 'OP' && report && (
        <div className="report-stats">
          <div className="stat">
            <div className="stat-icon blue"><Receipt /></div>
            <div>
              <small>Active bills ({report.cancelledBills} cancelled)</small>
              <strong>{report.activeBills}</strong>
            </div>
          </div>
          <div className="stat">
            <div className="stat-icon purple"><BarChart3 /></div>
            <div>
              <small>Matched items ({report.totalLineItems} items · Qty {report.totalQuantity})</small>
              <strong>₹{formatMoney(report.itemsNetAmount)}</strong>
            </div>
          </div>
          <div className="stat">
            <div className="stat-icon green"><UserCheck /></div>
            <div>
              <small>Bills Net / Collected</small>
              <strong>₹{formatMoney(report.billNetAmount)} / ₹{formatMoney(report.totalPaidAmount)}</strong>
            </div>
          </div>
          <div className="stat">
            <div className="stat-icon teal"><FileText /></div>
            <div>
              <small>Outstanding Due</small>
              <strong style={{ color: Number(report.totalDueAmount) > 0 ? '#b91c1c' : undefined }}>
                ₹{formatMoney(report.totalDueAmount)}
              </strong>
            </div>
          </div>
        </div>
      )}

      {scope === 'IP' && report && (
        <div className="report-stats">
          <div className="stat">
            <div className="stat-icon blue"><BedDouble /></div>
            <div>
              <small>Admissions matched</small>
              <strong>{report.uniqueAdmissions}</strong>
            </div>
          </div>
          <div className="stat">
            <div className="stat-icon purple"><BarChart3 /></div>
            <div>
              <small>Active charges net (Lab: ₹{formatMoney(report.labChargesNet)} | Bed: ₹{formatMoney(report.bedChargesNet)})</small>
              <strong>₹{formatMoney(report.activeChargesNet)}</strong>
            </div>
          </div>
          <div className="stat">
            <div className="stat-icon green"><Receipt /></div>
            <div>
              <small>Unbilled Charges / Net Advances</small>
              <strong>₹{formatMoney(report.unbilledChargesNet)} / ₹{formatMoney(report.netAdvanceHeld)}</strong>
            </div>
          </div>
          <div className="stat">
            <div className="stat-icon teal"><FileText /></div>
            <div>
              <small>Final Billed Net / Due ({report.finalBillCount} bills)</small>
              <strong>₹{formatMoney(report.finalBillNet)} / ₹{formatMoney(report.finalBillDue)}</strong>
            </div>
          </div>
        </div>
      )}

      {report && (viewMode === 'BOTH' || viewMode === 'SUMMARY') && (
        <div className="card search-card">
          <div className="section-title">
            <div className="section-icon">
              <BarChart3 size={18} />
            </div>
            <div>
              <h2>
                Breakdown: {groupOptions.find(g => g.value === report.groupBy)?.label || report.groupBy}
              </h2>
              <p>
                {scope === 'OP' && report?.itemLevelGrouping
                  ? 'Item-level totals grouped by Service Category, Lab Department, or Investigation.'
                  : scope === 'OP'
                    ? 'Bill-level totals deduplicated per OP Bill.'
                    : `IP ${filters.reportType.replace('_', ' ')} summary grouped by ${report.groupBy}.`}
              </p>
            </div>
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                {scope === 'OP' ? (
                  <tr>
                    <th>Group</th>
                    <th>Sub-Group</th>
                    <th>Bills</th>
                    <th>Items</th>
                    <th>Qty</th>
                    <th>Gross</th>
                    <th>Discount</th>
                    <th>Charity</th>
                    <th>Net Amount</th>
                    <th>Paid</th>
                    <th>Due</th>
                  </tr>
                ) : (
                  <tr>
                    <th>Group</th>
                    <th>Sub-Group</th>
                    <th>Admissions</th>
                    <th>Records</th>
                    <th>Qty</th>
                    <th>Gross</th>
                    <th>Discount</th>
                    <th>Net Amount</th>
                    <th>
                      {filters.reportType === 'ADVANCES'
                        ? 'Refunds'
                        : filters.reportType === 'FINAL_BILLS'
                          ? 'Due Amount'
                          : 'Unbilled Net'}
                    </th>
                  </tr>
                )}
              </thead>
              <tbody>
                {pagedSummary.length === 0 ? (
                  <tr>
                    <td colSpan={scope === 'OP' ? 11 : 9} className="empty-state">
                      No summary records found for selected filters.
                    </td>
                  </tr>
                ) : (
                  pagedSummary.map((r, idx) =>
                    scope === 'OP' ? (
                      <tr key={`${r.label}-${idx}`}>
                        <td><b>{r.label}</b></td>
                        <td>{r.subLabel || '-'}</td>
                        <td>{r.billCount}</td>
                        <td>{r.itemCount}</td>
                        <td>{r.totalQuantity}</td>
                        <td>₹{formatMoney(r.grossAmount)}</td>
                        <td>₹{formatMoney(r.discountAmount)}</td>
                        <td>₹{formatMoney(r.charityAmount)}</td>
                        <td><b>₹{formatMoney(r.netAmount)}</b></td>
                        <td>₹{formatMoney(r.paidAmount)}</td>
                        <td>₹{formatMoney(r.dueAmount)}</td>
                      </tr>
                    ) : (
                      <tr key={`${r.label}-${idx}`}>
                        <td><b>{r.label}</b></td>
                        <td>{r.subLabel || '-'}</td>
                        <td>{r.admissionCount}</td>
                        <td>{r.recordCount}</td>
                        <td>{r.totalQuantity}</td>
                        <td>₹{formatMoney(r.grossAmount)}</td>
                        <td>₹{formatMoney(r.discountAmount)}</td>
                        <td><b>₹{formatMoney(r.netAmount)}</b></td>
                        <td>₹{formatMoney(r.secondaryAmount)}</td>
                      </tr>
                    )
                  )
                )}
              </tbody>
            </table>
          </div>
          <PaginationBar
            totalItems={summaryRows.length}
            currentPage={sumPage}
            pageSize={sumPageSize}
            onPageChange={setSumPage}
            onPageSizeChange={size => {
              setSumPageSize(size);
              setSumPage(1);
            }}
          />
        </div>
      )}

      {report && (viewMode === 'BOTH' || viewMode === 'DETAIL') && (
        <div className="card search-card">
          <div className="section-title">
            <div className="section-icon">
              <FileText size={18} />
            </div>
            <div className="section-heading-row">
              <div>
                <h2>
                  {scope === 'OP'
                    ? opDetailMode === 'BILLS'
                      ? `OP Bills Register (${detailRows.length})`
                      : `OP Billing Investigations & Services (${detailRows.length})`
                    : filters.reportType === 'ADVANCES'
                      ? `IP Advances & Refunds (${detailRows.length})`
                      : filters.reportType === 'FINAL_BILLS'
                        ? `IP Final Discharge Bills (${detailRows.length})`
                        : `IP Charges & Investigations (${detailRows.length})`}
                </h2>
                <p>Filtered billing transactions matching your selected criteria.</p>
              </div>
              {scope === 'OP' && (
                <div className="row-actions">
                  <button
                    type="button"
                    className={`btn btn-sm ${opDetailMode === 'ITEMS' ? 'primary' : 'light'}`}
                    onClick={() => {
                      setOpDetailMode('ITEMS');
                      setDetailPage(1);
                    }}
                  >
                    Item / Investigation Wise ({report?.records?.length || 0})
                  </button>
                  <button
                    type="button"
                    className={`btn btn-sm ${opDetailMode === 'BILLS' ? 'primary' : 'light'}`}
                    onClick={() => {
                      setOpDetailMode('BILLS');
                      setDetailPage(1);
                    }}
                  >
                    Bill Wise ({report?.bills?.length || 0})
                  </button>
                </div>
              )}
            </div>
          </div>

          <div className="table-wrap">
            {scope === 'OP' && opDetailMode === 'ITEMS' && (
              <table>
                <thead>
                  <tr>
                    <th>Bill No / Date</th>
                    <th>UHID / OPID</th>
                    <th>Patient</th>
                    <th>Specialization / Doctor</th>
                    <th>Pat. Type / Unit / Fee</th>
                    <th>Category</th>
                    <th>Lab Dept</th>
                    <th>Investigation / Service</th>
                    <th>Qty</th>
                    <th>Rate / Disc</th>
                    <th>Item Net</th>
                    <th>Pay Mode</th>
                  </tr>
                </thead>
                <tbody>
                  {pagedDetail.length === 0 ? (
                    <tr><td colSpan={12} className="empty-state">No OP billing item records found.</td></tr>
                  ) : (
                    pagedDetail.map(r => (
                      <tr key={r.itemId}>
                        <td>
                          <b>{r.billNo}</b>
                          <small>{r.billDate}</small>
                        </td>
                        <td>
                          {r.pmrn}
                          <small>{r.opid || '-'}</small>
                        </td>
                        <td>
                          <b>{r.patientName}</b>
                          <small>{r.mobileNumber || '-'}</small>
                        </td>
                        <td>
                          {r.specialization || '-'}
                          <small>{r.doctor || '-'}</small>
                        </td>
                        <td>
                          {r.patientType || '-'} · {r.unitName || '-'}
                          <small>{r.feeType || '-'}</small>
                        </td>
                        <td>{r.serviceCategory || '-'}</td>
                        <td>{r.labDepartment || '-'}</td>
                        <td>
                          <b>{r.itemName}</b>
                          <small>{r.itemCode || '-'}</small>
                        </td>
                        <td>{r.quantity}</td>
                        <td>
                          ₹{formatMoney(r.unitPrice)}
                          <small>Disc: ₹{formatMoney(r.itemDiscountAmount)}</small>
                        </td>
                        <td><b>₹{formatMoney(r.itemNetAmount)}</b></td>
                        <td>{r.paymentMode}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            )}

            {scope === 'OP' && opDetailMode === 'BILLS' && (
              <table>
                <thead>
                  <tr>
                    <th>Bill No / Date</th>
                    <th>UHID / OPID</th>
                    <th>Patient</th>
                    <th>Specialization / Doctor</th>
                    <th>Pat. Type / Unit / Fee</th>
                    <th>Items</th>
                    <th>Gross</th>
                    <th>Disc / Charity</th>
                    <th>Net</th>
                    <th>Paid / Due</th>
                    <th>Pay Mode</th>
                  </tr>
                </thead>
                <tbody>
                  {pagedDetail.length === 0 ? (
                    <tr><td colSpan={11} className="empty-state">No OP bills found.</td></tr>
                  ) : (
                    pagedDetail.map(b => (
                      <tr key={b.billId}>
                        <td>
                          <b>{b.billNo}</b>
                          <small>{b.billDate}</small>
                        </td>
                        <td>
                          {b.pmrn}
                          <small>{b.opid || '-'}</small>
                        </td>
                        <td>
                          <b>{b.patientName}</b>
                          <small>{b.mobileNumber || '-'}</small>
                        </td>
                        <td>
                          {b.specialization || '-'}
                          <small>{b.doctor || '-'}</small>
                        </td>
                        <td>
                          {b.patientType || '-'} · {b.unitName || '-'}
                          <small>{b.feeType || '-'}</small>
                        </td>
                        <td>{b.matchedItemCount}</td>
                        <td>₹{formatMoney(b.grossAmount)}</td>
                        <td>₹{formatMoney(Number(b.discountAmount || 0) + Number(b.charityAmount || 0))}</td>
                        <td><b>₹{formatMoney(b.netAmount)}</b></td>
                        <td>
                          ₹{formatMoney(b.paidAmount)}
                          <small>Due: ₹{formatMoney(b.dueAmount)}</small>
                        </td>
                        <td>{b.paymentMode}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            )}

            {scope === 'IP' && filters.reportType === 'CHARGES' && (
              <table>
                <thead>
                  <tr>
                    <th>Charge Date</th>
                    <th>IPID / UHID</th>
                    <th>Patient</th>
                    <th>Specialization / Ward</th>
                    <th>Category</th>
                    <th>Lab Dept</th>
                    <th>Investigation / Charge</th>
                    <th>Source / State</th>
                    <th>Qty</th>
                    <th>Rate</th>
                    <th>Disc</th>
                    <th>Net</th>
                  </tr>
                </thead>
                <tbody>
                  {pagedDetail.length === 0 ? (
                    <tr><td colSpan={12} className="empty-state">No IP charge records found.</td></tr>
                  ) : (
                    pagedDetail.map(r => (
                      <tr key={r.chargeId}>
                        <td>{formatDateTimeCell(r.chargeDate)}</td>
                        <td>
                          <b>{r.ipid}</b>
                          <small>{r.pmrn}</small>
                        </td>
                        <td>
                          <b>{r.patientName}</b>
                          <small>{r.mobileNumber || '-'}</small>
                        </td>
                        <td>
                          {r.specialization || '-'}
                          <small>{r.wardName || '-'} / {r.bedNumber || '-'} ({r.bedType || '-'})</small>
                        </td>
                        <td>{r.serviceCategory || '-'}</td>
                        <td>{r.labDepartment || '-'}</td>
                        <td>
                          <b>{r.description}</b>
                          <small>{r.itemCode || '-'}</small>
                        </td>
                        <td>
                          <span className="badge">{r.billingState}</span>
                          <small>{r.sourceType}</small>
                        </td>
                        <td>{r.quantity}</td>
                        <td>₹{formatMoney(r.unitPrice)}</td>
                        <td>₹{formatMoney(r.discountAmount)}</td>
                        <td><b>₹{formatMoney(r.netAmount)}</b></td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            )}

            {scope === 'IP' && filters.reportType === 'ADVANCES' && (
              <table>
                <thead>
                  <tr>
                    <th>Receipt No / Date</th>
                    <th>IPID / UHID</th>
                    <th>Patient</th>
                    <th>Specialization / Ward</th>
                    <th>Entry Type</th>
                    <th>Pay Mode</th>
                    <th>Reference</th>
                    <th>Amount</th>
                    <th>Status</th>
                    <th>Remarks</th>
                  </tr>
                </thead>
                <tbody>
                  {pagedDetail.length === 0 ? (
                    <tr><td colSpan={10} className="empty-state">No IP advance/refund records found.</td></tr>
                  ) : (
                    pagedDetail.map(r => (
                      <tr key={r.advanceId}>
                        <td>
                          <b>{r.receiptNo}</b>
                          <small>{formatDateTimeCell(r.receivedAt)}</small>
                        </td>
                        <td>
                          <b>{r.ipid}</b>
                          <small>{r.pmrn}</small>
                        </td>
                        <td>{r.patientName}</td>
                        <td>
                          {r.specialization || '-'}
                          <small>{r.wardName || '-'}</small>
                        </td>
                        <td><span className="badge">{r.entryType}</span></td>
                        <td>{r.paymentMode}</td>
                        <td>{r.referenceNo || '-'}</td>
                        <td><b>₹{formatMoney(r.amount)}</b></td>
                        <td>{r.cancelled ? 'CANCELLED' : 'ACTIVE'}</td>
                        <td>{r.remarks || '-'}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            )}

            {scope === 'IP' && filters.reportType === 'FINAL_BILLS' && (
              <table>
                <thead>
                  <tr>
                    <th>Bill No / Date</th>
                    <th>IPID / UHID</th>
                    <th>Patient</th>
                    <th>Specialization / Doctor</th>
                    <th>Ward / Bed</th>
                    <th>Gross</th>
                    <th>Disc / Charity</th>
                    <th>Net</th>
                    <th>Adv Adj</th>
                    <th>Bal Paid</th>
                    <th>Refund</th>
                    <th>Due</th>
                    <th>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {pagedDetail.length === 0 ? (
                    <tr><td colSpan={13} className="empty-state">No IP final bills found.</td></tr>
                  ) : (
                    pagedDetail.map(r => (
                      <tr key={r.finalBillId}>
                        <td>
                          <b>{r.billNo}</b>
                          <small>{r.billDate}</small>
                        </td>
                        <td>
                          <b>{r.ipid}</b>
                          <small>{r.pmrn}</small>
                        </td>
                        <td>{r.patientName}</td>
                        <td>
                          {r.specialization || '-'}
                          <small>{r.doctor || '-'}</small>
                        </td>
                        <td>{r.wardName || '-'} ({r.bedType || '-'})</td>
                        <td>₹{formatMoney(r.grossAmount)}</td>
                        <td>₹{formatMoney(Number(r.discountAmount || 0) + Number(r.charityAmount || 0))}</td>
                        <td><b>₹{formatMoney(r.netAmount)}</b></td>
                        <td>₹{formatMoney(r.advanceAdjusted)}</td>
                        <td>₹{formatMoney(r.balancePaid)}</td>
                        <td>₹{formatMoney(r.refundAmount)}</td>
                        <td>₹{formatMoney(r.dueAmount)}</td>
                        <td><span className="badge">{r.status}</span></td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            )}
          </div>

          <PaginationBar
            totalItems={detailRows.length}
            currentPage={detailPage}
            pageSize={detailPageSize}
            onPageChange={setDetailPage}
            onPageSizeChange={size => {
              setDetailPageSize(size);
              setDetailPage(1);
            }}
          />
        </div>
      )}
    </div>
  );
}
