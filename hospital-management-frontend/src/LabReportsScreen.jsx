import React, { useEffect, useMemo, useState } from 'react';
import {
  BarChart3,
  CalendarDays,
  CheckCircle2,
  Database,
  Download,
  FileText,
  Filter,
  FlaskConical,
  Printer,
  RotateCcw,
  Sparkles,
  UserCheck,
  Users
} from 'lucide-react';
import {
  fetchLabReport,
  getAddresses,
  getIpManagementOverview,
  getLabDepartments,
  getLabOrderById,
  getLabSampleTypes,
  getLabTests,
  getOpDepartments,
  getOpDoctorSchedules
} from './api';
import { useAuth } from './AuthContext';
import AddressFilterInput from './AddressFilterInput';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
import SuggestionSelectInput from './SuggestionSelectInput';
import { exportLabOrderTestPdf, exportTablePdf } from './pdfReportUtils';
import {
  buildDoctorsMap,
  collectUnitOptions,
  extractErrorMessage,
  feeTypes,
  formatAgeDisplay,
  formatIsoToDdMmYyyy,
  getTodayIso,
  patientTypes
} from './opUtils';

const SOURCE_OPTIONS = [
  { id: 'ALL', title: 'All Patients', subtitle: 'Actual + System generated', icon: Users },
  { id: 'ACTUAL', title: 'Actual Patient List', subtitle: 'Manually registered patients', icon: UserCheck },
  { id: 'SYSTEM', title: 'System Generated List', subtitle: 'Bulk generated from DB pool', icon: Sparkles }
];

const OP_GROUP_OPTIONS = [
  { value: 'labDepartment', label: 'Lab Department Wise' },
  { value: 'investigation', label: 'Investigation / Test Wise' },
  { value: 'sampleType', label: 'Sample Type Wise' },
  { value: 'testType', label: 'Test Type Wise' },
  { value: 'status', label: 'Processing Status Wise' },
  { value: 'billingStatus', label: 'Billing Type Wise (Billed / Free)' },
  { value: 'priority', label: 'Priority Wise' },
  { value: 'specialization', label: 'Specialization Wise' },
  { value: 'doctor', label: 'Doctor Wise' },
  { value: 'patientType', label: 'Patient Type Wise' },
  { value: 'unitName', label: 'Unit Wise' },
  { value: 'feeType', label: 'Fee Type Wise' },
  { value: 'orderDate', label: 'Order Date Wise' },
  { value: 'patient', label: 'Patient Wise' }
];

const IP_GROUP_OPTIONS = [
  { value: 'labDepartment', label: 'Lab Department Wise' },
  { value: 'investigation', label: 'Investigation / Test Wise' },
  { value: 'sampleType', label: 'Sample Type Wise' },
  { value: 'testType', label: 'Test Type Wise' },
  { value: 'status', label: 'Processing Status Wise' },
  { value: 'billingStatus', label: 'Billing Type Wise (Billed / Free)' },
  { value: 'priority', label: 'Priority Wise' },
  { value: 'specialization', label: 'Specialization Wise' },
  { value: 'doctor', label: 'Doctor Wise' },
  { value: 'wardName', label: 'Ward Wise' },
  { value: 'bedType', label: 'Bed Type Wise' },
  { value: 'patientType', label: 'Patient Type Wise' },
  { value: 'unitName', label: 'Unit Wise' },
  { value: 'feeType', label: 'Fee Type Wise' },
  { value: 'orderDate', label: 'Order Date Wise' },
  { value: 'patient', label: 'Patient / IPID Wise' }
];

const LAB_STATUSES = ['PENDING', 'COLLECTED', 'ENTERED', 'VERIFIED'];
const BILLING_TYPES = ['BILLED', 'FREE', 'UNBILLED'];
const PRIORITIES = ['ROUTINE', 'STAT'];
const TEST_TYPES = ['SINGLE', 'MULTI_PARAMETER', 'CULTURE', 'DESCRIPTIVE'];
const BED_TYPES = ['GENERAL', 'SEMI_PRIVATE', 'PRIVATE', 'ICU'];

const createInitialFilters = () => {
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
    labDepartment: '',
    testId: '',
    investigation: '',
    sampleType: '',
    testType: '',
    status: '',
    billingStatus: '',
    priority: '',
    wardName: '',
    bedType: '',
    admissionStatus: '',
    search: '',
    groupBy: 'labDepartment'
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

export default function LabReportsScreen({ scope = 'OP' }) {
  const { hasPermission } = useAuth();
  const canSelectSource = hasPermission('REPORT_PATIENT_SOURCE');
  const isIp = scope === 'IP';
  const [sourceFilter, setSourceFilter] = useState('ALL');
  const [viewMode, setViewMode] = useState('BOTH');
  const [filters, setFilters] = useState(createInitialFilters);

  const [report, setReport] = useState(null);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState('');

  const [sumPage, setSumPage] = useState(1);
  const [sumPageSize, setSumPageSize] = useState(10);
  const [detailPage, setDetailPage] = useState(1);
  const [detailPageSize, setDetailPageSize] = useState(25);

  const [opDepts, setOpDepts] = useState([]);
  const [ipMgmt, setIpMgmt] = useState({ departments: [], wards: [] });
  const [labDepts, setLabDepts] = useState([]);
  const [labTests, setLabTests] = useState([]);
  const [sampleTypes, setSampleTypes] = useState([]);
  const [savedAddresses, setSavedAddresses] = useState([]);
  const [doctorSchedules, setDoctorSchedules] = useState([]);

  useEffect(() => {
    Promise.allSettled([
      getOpDepartments(true),
      getIpManagementOverview(),
      getLabDepartments({ size: 200 }),
      getLabTests({ size: 500 }),
      getLabSampleTypes({ size: 200 }),
      getAddresses(true, true),
      getOpDoctorSchedules({ includeInactive: true })
    ]).then(([opRes, ipRes, deptRes, testRes, sampleRes, addrRes, schedRes]) => {
      if (opRes.status === 'fulfilled') setOpDepts(extractList(opRes.value.data));
      if (ipRes.status === 'fulfilled') setIpMgmt(ipRes.value.data || { departments: [], wards: [] });
      if (deptRes.status === 'fulfilled') setLabDepts(extractList(deptRes.value.data));
      if (testRes.status === 'fulfilled') setLabTests(extractList(testRes.value.data));
      if (sampleRes.status === 'fulfilled') setSampleTypes(extractList(sampleRes.value.data));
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
    if (isIp) {
      (ipMgmt.departments || []).forEach(d => {
        if (d.departmentName || d.name) names.add(d.departmentName || d.name);
      });
    }
    return Array.from(names).sort();
  }, [isIp, opDepts, ipMgmt.departments]);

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

  const runReport = async (nextSource = sourceFilter, nextFilters = filters) => {
    setLoading(true);
    setNotice('');
    try {
      const resolvedSource = canSelectSource ? nextSource || 'ALL' : 'ALL';
      const params = {
        encounterType: scope,
        dataSource: resolvedSource
      };
      Object.entries(nextFilters).forEach(([k, v]) => {
        if (v !== null && v !== undefined && String(v).trim() !== '') {
          params[k] = String(v).trim();
        }
      });
      const { data } = await fetchLabReport(params);
      setReport(data);
      setSumPage(1);
      setDetailPage(1);
    } catch (err) {
      setNotice(extractErrorMessage(err, `Failed to load ${scope} laboratory report.`));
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
      if (name === 'labDepartment') next.testId = '';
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
    const reset = createInitialFilters();
    setFilters(reset);
    runReport(sourceFilter, reset);
  };

  const handlePrintSinglePatientReport = async (row, action) => {
    try {
      const { data } = await getLabOrderById(row.orderId);
      const ot = (data.tests || []).find(t => t.id === row.orderTestId) || data.tests?.[0];
      if (!ot) {
        setNotice('Investigation detail not found.');
        return;
      }
      exportLabOrderTestPdf({
        order: data,
        ot,
        action,
        onPopupBlocked: msg => setNotice(msg)
      });
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Failed to load lab report PDF.'));
    }
  };

  const summaryRows = report?.breakdown || [];
  const detailRows = report?.records || [];

  const pagedSummary = useMemo(() => {
    const start = (sumPage - 1) * sumPageSize;
    return summaryRows.slice(start, start + sumPageSize);
  }, [summaryRows, sumPage, sumPageSize]);

  const pagedDetail = useMemo(() => {
    const start = (detailPage - 1) * detailPageSize;
    return detailRows.slice(start, start + detailPageSize);
  }, [detailRows, detailPage, detailPageSize]);

  const groupOptions = isIp ? IP_GROUP_OPTIONS : OP_GROUP_OPTIONS;

  const buildFilterSummaryText = () => {
    const parts = [];
    if (canSelectSource && sourceFilter !== 'ALL') parts.push(`Source: ${sourceFilter}`);
    if (filters.fromDate || filters.toDate) {
      parts.push(
        `Date: ${formatIsoToDdMmYyyy(filters.fromDate) || 'Start'} to ${formatIsoToDdMmYyyy(filters.toDate) || 'Today'}`
      );
    }
    if (filters.labDepartment) parts.push(`Lab Dept: ${filters.labDepartment}`);
    if (filters.investigation) parts.push(`Investigation: ${filters.investigation}`);
    if (filters.sampleType) parts.push(`Sample: ${filters.sampleType}`);
    if (filters.status) parts.push(`Status: ${filters.status}`);
    if (filters.billingStatus) parts.push(`Billing: ${filters.billingStatus}`);
    if (filters.priority) parts.push(`Priority: ${filters.priority}`);
    if (filters.specialization) parts.push(`Specialization: ${filters.specialization}`);
    if (filters.doctor) parts.push(`Doctor: ${filters.doctor}`);
    if (isIp && filters.wardName) parts.push(`Ward: ${filters.wardName}`);
    if (filters.address?.trim()) parts.push(`Address: ${filters.address.trim()}`);
    if (filters.search?.trim()) parts.push(`Search: ${filters.search.trim()}`);
    return parts.length > 0 ? parts.join(' | ') : 'All Dates & All Investigations';
  };

  const handleExportCsv = () => {
    if (!report) return;
    if (viewMode === 'SUMMARY') {
      const headers = ['Group', 'Sub-Group', 'Orders', 'Total Tests', 'Pending', 'Collected', 'Entered', 'Verified', 'Billed', 'Free Bulk', 'STAT'];
      const rows = summaryRows.map(r => [
        r.label, r.subLabel, r.orderCount, r.testCount, r.pendingCount,
        r.collectedCount, r.enteredCount, r.verifiedCount, r.billedCount, r.freeCount, r.statCount
      ]);
      downloadCsv(headers, rows, `${scope.toLowerCase()}-lab-summary-${getTodayIso()}.csv`);
      return;
    }

    const headers = [
      'Order No', 'Order Date', 'PMRN', isIp ? 'IPID' : 'OPID', 'Patient Name',
      'Age / Gender',
      ...(canSelectSource ? ['Source'] : []),
      'Specialization', 'Doctor',
      ...(isIp ? ['Ward / Bed'] : []),
      'Lab Department', 'Test Code', 'Investigation', 'Test Type',
      'Sample Type', 'Barcode', 'Priority', 'Billing Type', 'Bill Ref', 'Status', 'Verified By'
    ];
    const rows = detailRows.map(r => [
      r.labOrderNo, formatDateTimeCell(r.orderDateTime), r.pmrn, r.encounterNo, r.patientName,
      `${formatAgeDisplay(r.age, r.ageUnit)} / ${r.gender || '-'}`,
      ...(canSelectSource ? [r.dataSource] : []),
      r.specialization, r.doctor,
      ...(isIp ? [`${r.wardName || '-'} / ${r.bedNumber || '-'}`] : []),
      r.labDepartment, r.testCode, r.testName, r.testType,
      r.sampleName || '-', r.sampleBarcode || '-', r.priority, r.billingStatus, r.billRefNo || '-', r.status, r.verifiedBy || '-'
    ]);
    downloadCsv(headers, rows, `${scope.toLowerCase()}-lab-report-${getTodayIso()}.csv`);
  };

  const handleExportPdf = action => {
    if (!report) return;
    const filterSummary = buildFilterSummaryText();
    const summaryLine = `Orders: ${report.totalOrders} | Tests: ${report.totalTests} | Verified: ${report.verifiedTests} | Pending: ${report.pendingTests} | Collected: ${report.collectedTests} | Entered: ${report.enteredTests} | Billed: ${report.billedTests} | Free Bulk: ${report.freeBulkTests}`;

    if (viewMode === 'SUMMARY') {
      exportTablePdf({
        action,
        filename: `${scope.toLowerCase()}-lab-summary-${getTodayIso()}.pdf`,
        title: `${scope} LABORATORY SUMMARY REPORT (${report.groupBy})`,
        filterSummary,
        summaryLine,
        head: [['Group', 'Sub-Group', 'Orders', 'Tests', 'Pending', 'Collected', 'Entered', 'Verified', 'Billed', 'Free', 'STAT']],
        body: summaryRows.map(r => [
          r.label, r.subLabel || '-', r.orderCount, r.testCount, r.pendingCount,
          r.collectedCount, r.enteredCount, r.verifiedCount, r.billedCount, r.freeCount, r.statCount
        ]),
        onPopupBlocked: msg => setNotice(msg)
      });
      return;
    }

    exportTablePdf({
      action,
      filename: `${scope.toLowerCase()}-lab-report-${getTodayIso()}.pdf`,
      title: `${scope} LABORATORY REGISTER REPORT`,
      filterSummary,
      summaryLine,
      head: [[
        'Order No / Date', 'PMRN / ID', 'Patient', 'Spec / Doctor',
        'Lab Dept', 'Investigation', 'Sample / Barcode', 'Billing / Ref', 'Status'
      ]],
      body: detailRows.map(r => [
        `${r.labOrderNo}\n${formatDateTimeCell(r.orderDateTime)}`,
        `${r.pmrn}\n${r.encounterNo || '-'}`,
        `${r.patientName}\n${formatAgeDisplay(r.age, r.ageUnit)} / ${r.gender || '-'}`,
        `${r.specialization || '-'}\n${r.doctor || '-'}`,
        r.labDepartment || '-',
        `${r.testName} (${r.testCode})`,
        `${r.sampleName || '-'}\n${r.sampleBarcode || '-'}`,
        `${r.billingStatus}${r.billRefNo ? `\n${r.billRefNo}` : ''}`,
        `${r.status} (${r.priority})`
      ]),
      fontSize: 6.5,
      onPopupBlocked: msg => setNotice(msg)
    });
  };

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
                <p>View all {scope} laboratory orders together, or filter Actual vs System generated patients.</p>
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
                <h2>{scope} Laboratory Reports</h2>
                <p>Filter by dates, lab department, investigation, sample type, processing status, billing type, doctor, or patient details.</p>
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
                {patientTypes.map(pt => <option key={pt} value={pt}>{pt}</option>)}
              </select>
            </div>
            <div className="field">
              <label>Unit</label>
              <select value={filters.unitName} onChange={e => updateFilter('unitName', e.target.value)}>
                <option value="">All units</option>
                {availableUnits.map(u => <option key={u} value={u}>{u}</option>)}
              </select>
            </div>

            <div className="field">
              <label>Fee type</label>
              <select value={filters.feeType} onChange={e => updateFilter('feeType', e.target.value)}>
                <option value="">All fee types</option>
                {feeTypes.map(ft => <option key={ft} value={ft}>{ft}</option>)}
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
              <label>Investigation / Test</label>
              <SuggestionSelectInput
                options={labTests}
                value={filters.investigation}
                clearOnSelect={false}
                placeholder="Enter min 3 characters to search CBC, LFT, Culture..."
                getOptionKey={item => item.id}
                getSearchText={item => `${item.testName} ${item.testCode} ${item.departmentName || ''}`}
                renderPrimary={item => `${item.testName} (${item.testCode})`}
                renderSecondary={item => `${item.departmentName || '-'} · ${item.testType}`}
                onChange={val => {
                  setFilters(prev => ({ ...prev, investigation: val, testId: '' }));
                }}
                onSelect={item => {
                  setFilters(prev => ({ ...prev, investigation: item.testName, testId: String(item.id) }));
                }}
              />
            </div>

            <div className="field">
              <label>Sample Type</label>
              <select value={filters.sampleType} onChange={e => updateFilter('sampleType', e.target.value)}>
                <option value="">All sample types</option>
                {sampleTypes.map(s => (
                  <option key={s.id} value={s.sampleName}>{s.sampleName} ({s.sampleCode})</option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>Test Type</label>
              <select value={filters.testType} onChange={e => updateFilter('testType', e.target.value)}>
                <option value="">All test types</option>
                {TEST_TYPES.map(t => <option key={t} value={t}>{t}</option>)}
              </select>
            </div>

            <div className="field">
              <label>Processing Status</label>
              <select value={filters.status} onChange={e => updateFilter('status', e.target.value)}>
                <option value="">All statuses</option>
                {LAB_STATUSES.map(s => <option key={s} value={s}>{s}</option>)}
              </select>
            </div>

            <div className="field">
              <label>Billing Type</label>
              <select value={filters.billingStatus} onChange={e => updateFilter('billingStatus', e.target.value)}>
                <option value="">All (Billed + Free Bulk + Unbilled)</option>
                {BILLING_TYPES.map(b => <option key={b} value={b}>{b}</option>)}
              </select>
            </div>

            <div className="field">
              <label>Priority</label>
              <select value={filters.priority} onChange={e => updateFilter('priority', e.target.value)}>
                <option value="">All priorities</option>
                {PRIORITIES.map(p => <option key={p} value={p}>{p}</option>)}
              </select>
            </div>

            {isIp && (
              <>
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
                    <option value="">All</option>
                    <option value="ADMITTED">ADMITTED</option>
                    <option value="DISCHARGED">DISCHARGED</option>
                  </select>
                </div>
              </>
            )}

            <div className="field">
              <label>Search (Order, Bill Ref, PMRN, {isIp ? 'IPID' : 'OPID'}, Name)</label>
              <input
                type="text"
                placeholder="Order No, Barcode, PMRN, Patient..."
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

      {report && (
        <div className="report-stats">
          <div className="stat">
            <div className="stat-icon blue"><FlaskConical /></div>
            <div>
              <small>Orders / Total Investigations</small>
              <strong>{report.totalOrders} / {report.totalTests}</strong>
            </div>
          </div>
          <div className="stat">
            <div className="stat-icon green"><CheckCircle2 /></div>
            <div>
              <small>Verified / Entered Reports</small>
              <strong>{report.verifiedTests} / {report.enteredTests}</strong>
            </div>
          </div>
          <div className="stat">
            <div className="stat-icon purple"><BarChart3 /></div>
            <div>
              <small>Pending / Sample Collected</small>
              <strong>{report.pendingTests} / {report.collectedTests}</strong>
            </div>
          </div>
          <div className="stat">
            <div className="stat-icon teal"><Sparkles /></div>
            <div>
              <small>Billed / Free Bulk (STAT: {report.statTests})</small>
              <strong>{report.billedTests} / {report.freeBulkTests}</strong>
            </div>
          </div>
        </div>
      )}

      {report && (viewMode === 'BOTH' || viewMode === 'SUMMARY') && (
        <div className="card search-card">
          <div className="section-title">
            <div className="section-icon"><BarChart3 size={18} /></div>
            <div>
              <h2>
                {scope} Lab Summary: {groupOptions.find(g => g.value === report.groupBy)?.label || report.groupBy}
              </h2>
              <p>Breakdown of lab orders and investigation stages across {summaryRows.length} group(s).</p>
            </div>
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Group</th>
                  <th>Sub-Group</th>
                  <th>Orders</th>
                  <th>Total Tests</th>
                  <th>Pending</th>
                  <th>Collected</th>
                  <th>Entered</th>
                  <th>Verified</th>
                  <th>Billed</th>
                  <th>Free Bulk</th>
                  <th>STAT</th>
                </tr>
              </thead>
              <tbody>
                {pagedSummary.length === 0 ? (
                  <tr><td colSpan={11} className="empty-state">No summary records found.</td></tr>
                ) : (
                  pagedSummary.map((r, idx) => (
                    <tr key={`${r.label}-${idx}`}>
                      <td><b>{r.label}</b></td>
                      <td>{r.subLabel || '-'}</td>
                      <td>{r.orderCount}</td>
                      <td><b>{r.testCount}</b></td>
                      <td>{r.pendingCount}</td>
                      <td>{r.collectedCount}</td>
                      <td>{r.enteredCount}</td>
                      <td><span className="badge reg-new">{r.verifiedCount}</span></td>
                      <td>{r.billedCount}</td>
                      <td>{r.freeCount}</td>
                      <td>{r.statCount}</td>
                    </tr>
                  ))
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
            <div className="section-icon"><FileText size={18} /></div>
            <div>
              <h2>{scope} Laboratory Investigations ({detailRows.length})</h2>
              <p>Detailed investigation status register with direct verified report printing.</p>
            </div>
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Order No / Date</th>
                  <th>PMRN / {isIp ? 'IPID' : 'OPID'}</th>
                  <th>Patient</th>
                  <th>Specialization / Doctor</th>
                  {isIp && <th>Ward / Bed</th>}
                  <th>Lab Dept</th>
                  <th>Investigation</th>
                  <th>Sample / Barcode</th>
                  <th>Billing / Ref</th>
                  <th>Status</th>
                  <th>Report</th>
                </tr>
              </thead>
              <tbody>
                {pagedDetail.length === 0 ? (
                  <tr><td colSpan={isIp ? 11 : 10} className="empty-state">No {scope} laboratory records found.</td></tr>
                ) : (
                  pagedDetail.map(r => (
                    <tr key={r.orderTestId}>
                      <td>
                        <b>{r.labOrderNo}</b>
                        <small>{formatDateTimeCell(r.orderDateTime)}</small>
                      </td>
                      <td>
                        <b>{r.pmrn}</b>
                        <small>{r.encounterNo || '-'}</small>
                      </td>
                      <td>
                        <b>{r.patientName}</b>
                        <small>{formatAgeDisplay(r.age, r.ageUnit)} / {r.gender || '-'}</small>
                      </td>
                      <td>
                        {r.specialization || '-'}
                        <small>{r.doctor || '-'}</small>
                      </td>
                      {isIp && (
                        <td>
                          {r.wardName || '-'} / {r.bedNumber || '-'}
                          <small>{r.bedType || '-'}</small>
                        </td>
                      )}
                      <td>{r.labDepartment || '-'}</td>
                      <td>
                        <b>{r.testName}</b>
                        <small>{r.testCode} · {r.testType}</small>
                      </td>
                      <td>
                        {r.sampleName || '-'}
                        <small>{r.sampleBarcode || '-'}</small>
                      </td>
                      <td>
                        <span className={`badge ${r.billingStatus === 'FREE' ? 'source-system' : 'source-actual'}`}>
                          {r.billingStatus}
                        </span>
                        <small>{r.billRefNo || '-'}</small>
                      </td>
                      <td>
                        <span className={`badge ${r.status === 'VERIFIED' ? 'reg-new' : ''}`}>
                          {r.status}
                        </span>
                        <small>{r.priority}</small>
                      </td>
                      <td>
                        {r.status === 'VERIFIED' ? (
                          <div className="row-actions" style={{ gap: 4 }}>
                            <button
                              type="button"
                              className="btn outline btn-sm"
                              onClick={() => handlePrintSinglePatientReport(r, 'print')}
                              title="Print Patient Report"
                            >
                              <Printer size={13} /> Print
                            </button>
                            <button
                              type="button"
                              className="btn light btn-sm"
                              onClick={() => handlePrintSinglePatientReport(r, 'download')}
                              title="Download Patient Report"
                            >
                              <Download size={13} />
                            </button>
                          </div>
                        ) : (
                          <span style={{ fontSize: 12, color: '#64748b' }}>Pending Verify</span>
                        )}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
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
