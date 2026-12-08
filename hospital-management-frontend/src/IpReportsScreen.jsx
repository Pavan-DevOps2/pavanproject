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
  RotateCcw,
  Sparkles,
  UserCheck,
  Users
} from 'lucide-react';
import { fetchIpReport, getAddresses, getIpBedStatus, getOpDepartments } from './api';
import { useAuth } from './AuthContext';
import AddressFilterInput from './AddressFilterInput';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
import { exportTablePdf } from './pdfReportUtils';
import {
  buildDoctorsMap,
  extractErrorMessage,
  formatAgeDisplay,
  formatDateTime,
  formatIsoToDdMmYyyy,
  formatRecordAddress,
  getTodayIso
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
    subtitle: 'Manually admitted patients',
    icon: UserCheck
  },
  {
    id: 'SYSTEM',
    title: 'System Generated List',
    subtitle: 'Bulk IP admissions from pool',
    icon: Sparkles
  }
];

const ADMISSION_TYPES = ['NORMAL', 'EMERGENCY', 'MLC', 'DAYCARE', 'NEWBORN'];
const IP_STATUSES = ['ADMITTED', 'DISCHARGED', 'CANCELLED'];
const IP_FEE_TYPES = ['CASH', 'CREDIT', 'INSURANCE', 'FREE'];

const createInitialFilters = () => {
  const todayIso = getTodayIso();
  return {
    fromDate: todayIso,
    toDate: todayIso,
    specialization: '',
    doctor: '',
    wardName: '',
    status: '',
    admissionType: '',
    feeType: '',
    address: ''
  };
};

export default function IpReportsScreen() {
  const { hasPermission } = useAuth();
  const canSelectSource = hasPermission('REPORT_PATIENT_SOURCE');
  const [departments, setDepartments] = useState([]);
  const [wards, setWards] = useState([]);
  const [savedAddresses, setSavedAddresses] = useState([]);
  const [sourceFilter, setSourceFilter] = useState('ALL');
  const [viewMode, setViewMode] = useState('BOTH');
  const [filters, setFilters] = useState(createInitialFilters);
  const [report, setReport] = useState(null);
  const [summaryPage, setSummaryPage] = useState(1);
  const [summaryPageSize, setSummaryPageSize] = useState(10);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(25);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState('');

  useEffect(() => {
    getOpDepartments(true)
      .then(({ data }) => setDepartments(data || []))
      .catch(() => {});
    getIpBedStatus({})
      .then(({ data }) => setWards((data?.wards || []).map(w => w.wardName).filter(Boolean)))
      .catch(() => {});
    getAddresses(true, true)
      .then(({ data }) => setSavedAddresses(data || []))
      .catch(() => {});
  }, []);

  const specializationOptions = useMemo(() => {
    const names = new Set(departments.map(d => d.name).filter(Boolean));
    (report?.detailRows || []).forEach(r => {
      if (r.specialization) names.add(r.specialization);
    });
    return Array.from(names).sort((a, b) => a.localeCompare(b));
  }, [departments, report?.detailRows]);

  const doctorsMap = useMemo(() => buildDoctorsMap(departments), [departments]);

  const doctorOptions = useMemo(() => {
    if (filters.specialization && doctorsMap[filters.specialization]) {
      return doctorsMap[filters.specialization];
    }
    const set = new Set(Object.values(doctorsMap).flat());
    (report?.detailRows || []).forEach(r => {
      if (r.doctor) set.add(r.doctor);
    });
    return Array.from(set).sort((a, b) => a.localeCompare(b));
  }, [filters.specialization, doctorsMap, report?.detailRows]);

  const wardOptions = useMemo(() => {
    const set = new Set(wards);
    (report?.detailRows || []).forEach(r => {
      if (r.wardName) set.add(r.wardName);
    });
    return Array.from(set).sort((a, b) => a.localeCompare(b));
  }, [wards, report?.detailRows]);

  const effectiveSource = canSelectSource ? sourceFilter : 'ALL';

  const loadReport = async (
    nextSource = effectiveSource,
    nextFilters = filters,
    nextViewMode = viewMode
  ) => {
    setLoading(true);
    setNotice('');
    try {
      const resolvedSource = canSelectSource ? nextSource || 'ALL' : 'ALL';
      const params = {
        source: resolvedSource,
        classification: 'DEPT_WISE',
        viewMode: nextViewMode || 'BOTH'
      };
      if (nextFilters.fromDate) params.fromDate = nextFilters.fromDate;
      if (nextFilters.toDate) params.toDate = nextFilters.toDate;
      if (nextFilters.specialization) params.specialization = nextFilters.specialization;
      if (nextFilters.doctor) params.doctor = nextFilters.doctor;
      if (nextFilters.wardName) params.wardName = nextFilters.wardName;
      if (nextFilters.status) params.status = nextFilters.status;
      if (nextFilters.admissionType) params.admissionType = nextFilters.admissionType;
      if (nextFilters.feeType) params.feeType = nextFilters.feeType;
      if (nextFilters.address?.trim()) params.address = nextFilters.address.trim();

      const { data } = await fetchIpReport(params);
      setReport(data);
      setSummaryPage(1);
      setPage(1);
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Failed to fetch IP report. Check backend connection.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadReport('ALL', createInitialFilters(), 'BOTH');
  }, []);

  useEffect(() => {
    if (!canSelectSource && sourceFilter !== 'ALL') {
      setSourceFilter('ALL');
      loadReport('ALL', filters, viewMode);
    }
  }, [canSelectSource]);

  const handleSourceSelect = nextSource => {
    if (!canSelectSource) return;
    setSourceFilter(nextSource);
    loadReport(nextSource, filters, viewMode);
  };

  const handleFilterChange = e => {
    const { name, value } = e.target;
    setFilters(prev => {
      const updated = { ...prev, [name]: value };
      if (name === 'specialization') {
        updated.doctor = '';
      }
      return updated;
    });
  };

  const handleFetch = e => {
    e.preventDefault();
    loadReport(sourceFilter, filters, viewMode);
  };

  const handleReset = () => {
    const defaults = createInitialFilters();
    setFilters(defaults);
    loadReport(sourceFilter, defaults, viewMode);
  };

  const applyTodayFilter = () => {
    const todayIso = getTodayIso();
    const next = { ...filters, fromDate: todayIso, toDate: todayIso };
    setFilters(next);
    loadReport(sourceFilter, next, viewMode);
  };

  const applyAllDatesFilter = () => {
    const next = { ...filters, fromDate: '', toDate: '' };
    setFilters(next);
    loadReport(sourceFilter, next, viewMode);
  };

  const exportCsv = () => {
    if (!report) return;
    const escapeCsv = val => `"${String(val ?? '').replace(/"/g, '""')}"`;

    if (viewMode === 'SUMMARY') {
      const summary = report.summaryRows || [];
      if (!summary.length) return;
      const headers = ['Department / Specialization', 'Male', 'Female', 'Admitted', 'Discharged', 'Cancelled', 'Total'];
      const rows = summary.map(r => [
        r.label,
        r.maleCount ?? 0,
        r.femaleCount ?? 0,
        r.admittedCount,
        r.dischargedCount,
        r.cancelledCount,
        r.totalCount
      ]);
      rows.push([
        'TOTAL',
        report.maleCount ?? 0,
        report.femaleCount ?? 0,
        report.admittedCount,
        report.dischargedCount,
        report.cancelledCount,
        report.totalCount
      ]);
      const csv = [headers.join(','), ...rows.map(r => r.map(escapeCsv).join(','))].join('\n');
      const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
      const url = URL.createObjectURL(blob);
      const a = document.createElement('a');
      a.href = url;
      a.download = `ip-summary-${effectiveSource.toLowerCase()}.csv`;
      a.click();
      URL.revokeObjectURL(url);
      return;
    }

    if (!report.detailRows?.length) return;
    const headers = [
      'IPID',
      'UHID',
      'OPID',
      ...(canSelectSource ? ['Source'] : []),
      'Status',
      'Admit Date & Time',
      'Discharge Date & Time',
      'Patient Name',
      'Age / Gender',
      'Mobile',
      'Patient Type',
      'Admission Type',
      'Fee Type',
      'Specialization',
      'Doctor',
      'Unit',
      'Ward',
      'Bed Number',
      'Bed Type',
      'Address'
    ];
    const rows = report.detailRows.map(r =>
      [
        r.ipid,
        r.pmrn,
        r.opid,
        ...(canSelectSource ? [r.dataSource || 'ACTUAL'] : []),
        r.status,
        formatDateTime(null, r.admitDateTime),
        r.dischargeDateTime ? formatDateTime(null, r.dischargeDateTime) : '',
        r.patientName,
        `${formatAgeDisplay(r.age)} / ${r.gender || '-'}`,
        r.mobileNumber,
        r.patientType,
        r.admissionType,
        r.feeType,
        r.specialization,
        r.doctor,
        r.unitName,
        r.wardName,
        r.bedNumber,
        r.bedType,
        formatRecordAddress(r)
      ]
        .map(escapeCsv)
        .join(',')
    );
    const csv = [headers.join(','), ...rows].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `ip-report-${effectiveSource.toLowerCase()}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleIpPdf = action => {
    if (!report) return;
    const sourceLabel = canSelectSource
      ? SOURCE_OPTIONS.find(s => s.id === effectiveSource)?.title || 'All Patients'
      : 'All Patients';

    const activeFilterParts = [];
    if (filters.fromDate || filters.toDate) {
      activeFilterParts.push(
        `Admit Date: ${formatIsoToDdMmYyyy(filters.fromDate) || 'Start'} to ${formatIsoToDdMmYyyy(filters.toDate) || 'Today'}`
      );
    }
    if (filters.specialization) activeFilterParts.push(`Specialization: ${filters.specialization}`);
    if (filters.doctor) activeFilterParts.push(`Doctor: ${filters.doctor}`);
    if (filters.wardName) activeFilterParts.push(`Ward: ${filters.wardName}`);
    if (filters.status) activeFilterParts.push(`Status: ${filters.status}`);
    if (filters.admissionType) activeFilterParts.push(`Adm. Type: ${filters.admissionType}`);
    if (filters.feeType) activeFilterParts.push(`Fee Type: ${filters.feeType}`);
    if (filters.address?.trim()) activeFilterParts.push(`Address: ${filters.address.trim()}`);

    const summaryLine = `Total: ${report.totalCount} (M: ${report.maleCount ?? 0}, F: ${report.femaleCount ?? 0})  |  Admitted: ${report.admittedCount}  |  Discharged: ${report.dischargedCount}  |  Cancelled: ${report.cancelledCount}`;

    if (viewMode === 'SUMMARY') {
      const rows = report.summaryRows || [];
      exportTablePdf({
        action,
        filename: `ip-summary-${effectiveSource.toLowerCase()}.pdf`,
        orientation: 'portrait',
        fontSize: 8.5,
        title: `INPATIENT SUMMARY REPORT - ${sourceLabel.toUpperCase()}`,
        subtitle: 'Department / Specialization Summary',
        filterSummary: activeFilterParts.join(' | ') || 'All Dates & All Admissions',
        summaryLine,
        head: [['Department / Specialization', 'Male', 'Female', 'Admitted', 'Discharged', 'Cancelled', 'Total']],
        body: rows.map(r => [
          r.label,
          r.maleCount ?? 0,
          r.femaleCount ?? 0,
          r.admittedCount,
          r.dischargedCount,
          r.cancelledCount,
          r.totalCount
        ]),
        foot: [[
          'TOTAL',
          report.maleCount ?? 0,
          report.femaleCount ?? 0,
          report.admittedCount,
          report.dischargedCount,
          report.cancelledCount,
          report.totalCount
        ]],
        onPopupBlocked: msg => setNotice(msg)
      });
      return;
    }

    const rows = report.detailRows || [];
    exportTablePdf({
      action,
      filename: `ip-report-${effectiveSource.toLowerCase()}.pdf`,
      orientation: 'landscape',
      fontSize: 7,
      title: `INPATIENT REPORT - ${sourceLabel.toUpperCase()}`,
      subtitle: `${rows.length} record${rows.length === 1 ? '' : 's'}`,
      filterSummary: activeFilterParts.join(' | ') || 'All Dates & All Admissions',
      summaryLine: canSelectSource
        ? `${summaryLine}  |  Actual: ${report.actualCount ?? 0}  |  System: ${report.systemCount ?? 0}`
        : summaryLine,
      head: [[
        'IPID / UHID',
        ...(canSelectSource ? ['Src'] : []),
        'Status',
        'Admit Date & Time',
        'Patient Name',
        'Age/Sex',
        'Adm / Fee',
        'Specialization / Doctor',
        'Ward / Bed',
        'Address'
      ]],
      body: rows.map(r => [
        `${r.ipid}\n${r.pmrn}`,
        ...(canSelectSource ? [r.dataSource || 'ACTUAL'] : []),
        r.status,
        formatDateTime(null, r.admitDateTime),
        r.mobileNumber ? `${r.patientName}\n${r.mobileNumber}` : r.patientName,
        `${formatAgeDisplay(r.age)} / ${r.gender || '-'}`,
        `${r.admissionType || '-'}\n${r.feeType || '-'}`,
        `${r.specialization || '-'}\n${r.doctor || '-'}`,
        `${r.wardName || '-'}\n${r.bedNumber || '-'}${r.bedType ? ` (${r.bedType})` : ''}`,
        formatRecordAddress(r)
      ]),
      foot: [[
        { content: `Total IP Records: ${rows.length}`, colSpan: canSelectSource ? 10 : 9 }
      ]],
      onPopupBlocked: msg => setNotice(msg)
    });
  };

  const activeSourceLabel = canSelectSource
    ? SOURCE_OPTIONS.find(s => s.id === effectiveSource)?.title || 'All Patients'
    : 'All Patients';

  const summaryRows = report?.summaryRows || [];
  const totalSummaryPages = Math.max(1, Math.ceil(summaryRows.length / summaryPageSize));
  const safeSummaryPage = Math.min(summaryPage, totalSummaryPages);
  const paginatedSummary = useMemo(() => {
    const start = (safeSummaryPage - 1) * summaryPageSize;
    return summaryRows.slice(start, start + summaryPageSize);
  }, [summaryRows, safeSummaryPage, summaryPageSize]);

  const detailRows = report?.detailRows || [];
  const totalPages = Math.max(1, Math.ceil(detailRows.length / pageSize));
  const safePage = Math.min(page, totalPages);
  const paginatedDetails = useMemo(() => {
    const start = (safePage - 1) * pageSize;
    return detailRows.slice(start, start + pageSize);
  }, [detailRows, safePage, pageSize]);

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
                <p>
                  View Total IP Admissions together, or separate the Actual Patient List and System
                  Generated Patient List.
                </p>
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

        <form onSubmit={handleFetch}>
          <div className="section-title">
            <div className="section-icon">
              <Filter size={18} />
            </div>
            <div className="section-heading-row">
              <div>
                <h2>Inpatient Reports</h2>
                <p>
                  Filter inpatient admissions by date, ward, doctor, status, admission type, or
                  address.
                </p>
              </div>
              <div className="row-actions">
                <button type="button" className="btn outline btn-sm" onClick={applyTodayFilter}>
                  <CalendarDays size={14} /> Today
                </button>
                <button type="button" className="btn light btn-sm" onClick={applyAllDatesFilter}>
                  All Dates
                </button>
              </div>
            </div>
          </div>

          <div className="form-grid report-filter-grid">
            <div className="field">
              <label>Admission Date From</label>
              <DateInput name="fromDate" value={filters.fromDate} onChange={handleFilterChange} />
            </div>
            <div className="field">
              <label>Admission Date To</label>
              <DateInput name="toDate" value={filters.toDate} onChange={handleFilterChange} />
            </div>
            <div className="field">
              <label>Specialization</label>
              <select
                name="specialization"
                value={filters.specialization}
                onChange={handleFilterChange}
              >
                <option value="">All specializations</option>
                {specializationOptions.map(s => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Doctor</label>
              <select name="doctor" value={filters.doctor} onChange={handleFilterChange}>
                <option value="">All doctors</option>
                {doctorOptions.map(doc => (
                  <option key={doc} value={doc}>
                    {doc}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Ward</label>
              <select name="wardName" value={filters.wardName} onChange={handleFilterChange}>
                <option value="">All wards</option>
                {wardOptions.map(w => (
                  <option key={w} value={w}>
                    {w}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Status</label>
              <select name="status" value={filters.status} onChange={handleFilterChange}>
                <option value="">All statuses</option>
                {IP_STATUSES.map(st => (
                  <option key={st} value={st}>
                    {st}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Admission Type</label>
              <select
                name="admissionType"
                value={filters.admissionType}
                onChange={handleFilterChange}
              >
                <option value="">All admission types</option>
                {ADMISSION_TYPES.map(t => (
                  <option key={t} value={t}>
                    {t}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Fee Type</label>
              <select name="feeType" value={filters.feeType} onChange={handleFilterChange}>
                <option value="">All fee types</option>
                {IP_FEE_TYPES.map(f => (
                  <option key={f} value={f}>
                    {f}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Address</label>
              <AddressFilterInput
                value={filters.address}
                savedAddresses={savedAddresses}
                onChange={val => setFilters(prev => ({ ...prev, address: val }))}
                onSelect={selected => {
                  const next = { ...filters, address: selected };
                  setFilters(next);
                  loadReport(sourceFilter, next, viewMode);
                }}
              />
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
            <button type="button" className="btn light" onClick={handleReset}>
              <RotateCcw size={16} /> Reset filters
            </button>
            <button
              type="button"
              className="btn outline"
              disabled={
                !report ||
                (viewMode === 'SUMMARY' ? !report.summaryRows?.length : !report.detailRows?.length)
              }
              onClick={exportCsv}
            >
              <Download size={16} /> Export CSV
            </button>
            <button
              type="button"
              className="btn outline"
              disabled={!report}
              onClick={() => handleIpPdf('download')}
            >
              <FileText size={16} /> Download PDF
            </button>
            <button
              type="button"
              className="btn outline"
              disabled={!report}
              onClick={() => handleIpPdf('print')}
            >
              <Printer size={16} /> Print PDF
            </button>
            <button type="submit" className="btn primary" disabled={loading}>
              <BarChart3 size={16} /> {loading ? 'Fetching...' : 'Fetch report'}
            </button>
          </div>
        </form>
      </div>

      {report && (
        <>
          <div className="report-stats">
            <div className="stat">
              <div className="stat-icon blue">
                <Users />
              </div>
              <div>
                <small>
                  Total IP Admissions (M: {report.maleCount ?? 0} · F: {report.femaleCount ?? 0})
                </small>
                <strong>{report.totalCount}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon green">
                <BedDouble />
              </div>
              <div>
                <small>
                  Admitted On Bed (M: {report.admittedMaleCount ?? 0} · F:{' '}
                  {report.admittedFemaleCount ?? 0})
                </small>
                <strong>{report.admittedCount}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon purple">
                <UserCheck />
              </div>
              <div>
                <small>
                  Discharged (M: {report.dischargedMaleCount ?? 0} · F:{' '}
                  {report.dischargedFemaleCount ?? 0}) / Cancelled
                </small>
                <strong>
                  {report.dischargedCount} / {report.cancelledCount}
                </strong>
              </div>
            </div>
            {canSelectSource ? (
              <div className="stat">
                <div className="stat-icon teal">
                  <Sparkles />
                </div>
                <div>
                  <small>Actual / System Admissions</small>
                  <strong>
                    {report.actualCount ?? 0} / {report.systemCount ?? 0}
                  </strong>
                </div>
              </div>
            ) : (
              <div className="stat">
                <div className="stat-icon teal">
                  <Users />
                </div>
                <div>
                  <small>Male / Female Admissions</small>
                  <strong>
                    {report.maleCount ?? 0} / {report.femaleCount ?? 0}
                  </strong>
                </div>
              </div>
            )}
          </div>

          {(viewMode === 'BOTH' || viewMode === 'SUMMARY') && (
            <div className="card search-card">
              <div className="section-title">
                <div className="section-icon">
                  <BarChart3 size={18} />
                </div>
                <div>
                  <h2>IP Admission Summary — Department Wise</h2>
                  <p>
                    Total: {report.totalCount} (Male: {report.maleCount ?? 0}, Female:{' '}
                    {report.femaleCount ?? 0}) · Admitted: {report.admittedCount} · Discharged:{' '}
                    {report.dischargedCount} · Cancelled: {report.cancelledCount}
                  </p>
                </div>
              </div>

              {summaryRows.length > 0 ? (
                <>
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>Department / Specialization</th>
                          <th>Male</th>
                          <th>Female</th>
                          <th>Admitted</th>
                          <th>Discharged</th>
                          <th>Cancelled</th>
                          <th>Total</th>
                        </tr>
                      </thead>
                      <tbody>
                        {paginatedSummary.map(row => (
                          <tr key={row.label}>
                            <td>
                              <b>{row.label}</b>
                            </td>
                            <td>{row.maleCount ?? 0}</td>
                            <td>{row.femaleCount ?? 0}</td>
                            <td>
                              <span className="badge reg-new">{row.admittedCount}</span>
                            </td>
                            <td>
                              <span className="badge reg-old">{row.dischargedCount}</span>
                            </td>
                            <td>
                              <span className="badge locked-badge">{row.cancelledCount}</span>
                            </td>
                            <td>
                              <b>{row.totalCount}</b>
                            </td>
                          </tr>
                        ))}
                      </tbody>
                      <tfoot>
                        <tr>
                          <td>
                            <b>TOTAL</b>
                          </td>
                          <td>
                            <b>{report.maleCount ?? 0}</b>
                          </td>
                          <td>
                            <b>{report.femaleCount ?? 0}</b>
                          </td>
                          <td>
                            <b>{report.admittedCount}</b>
                          </td>
                          <td>
                            <b>{report.dischargedCount}</b>
                          </td>
                          <td>
                            <b>{report.cancelledCount}</b>
                          </td>
                          <td>
                            <b>{report.totalCount}</b>
                          </td>
                        </tr>
                      </tfoot>
                    </table>
                  </div>
                  <PaginationBar
                    totalItems={summaryRows.length}
                    currentPage={safeSummaryPage}
                    pageSize={summaryPageSize}
                    onPageChange={setSummaryPage}
                    onPageSizeChange={size => {
                      setSummaryPageSize(size);
                      setSummaryPage(1);
                    }}
                  />
                </>
              ) : (
                <div className="empty">No summary breakdown found for the selected filters.</div>
              )}
            </div>
          )}

          {(viewMode === 'BOTH' || viewMode === 'DETAIL') && (
            <div className="card search-card">
              <div className="section-title">
                <div className="section-icon">
                  <Users size={18} />
                </div>
                <div>
                  <h2>
                    {activeSourceLabel} ({detailRows.length})
                  </h2>
                  <p>Complete IP admission records with ward/bed allotment, status, and contact details.</p>
                </div>
              </div>

              {detailRows.length > 0 ? (
                <>
                  <div className="table-wrap">
                    <table>
                      <thead>
                        <tr>
                          <th>IPID / UHID / OPID</th>
                          {canSelectSource && <th>Source</th>}
                          <th>Status</th>
                          <th>Admit Date &amp; Time</th>
                          <th>Patient Name</th>
                          <th>Age / Gender</th>
                          <th>Adm. Type / Fee</th>
                          <th>Specialization / Doctor</th>
                          <th>Ward / Bed</th>
                          <th>Address</th>
                        </tr>
                      </thead>
                      <tbody>
                        {paginatedDetails.map(r => (
                          <tr key={r.id || r.ipid}>
                            <td>
                              <b>{r.ipid}</b>
                              <small>
                                {r.pmrn} · {r.opid}
                              </small>
                            </td>
                            {canSelectSource && (
                              <td>
                                <span
                                  className={`badge ${
                                    r.dataSource === 'SYSTEM' ? 'source-system' : 'source-actual'
                                  }`}
                                >
                                  {r.dataSource || 'ACTUAL'}
                                </span>
                              </td>
                            )}
                            <td>
                              <span
                                className={`badge ${
                                  r.status === 'ADMITTED'
                                    ? 'reg-new'
                                    : r.status === 'DISCHARGED'
                                      ? 'reg-old'
                                      : 'locked-badge'
                                }`}
                              >
                                {r.status}
                              </span>
                            </td>
                            <td>
                              {formatDateTime(null, r.admitDateTime)}
                              {r.dischargeDateTime && (
                                <small>Disch: {formatDateTime(null, r.dischargeDateTime)}</small>
                              )}
                            </td>
                            <td>
                              <b>{r.patientName}</b>
                              <small>{r.mobileNumber || '—'}</small>
                            </td>
                            <td>
                              {formatAgeDisplay(r.age)} / {r.gender || '—'}
                            </td>
                            <td>
                              {r.admissionType || '—'}
                              <small>
                                {r.patientType || '—'} · {r.feeType || '—'}
                              </small>
                            </td>
                            <td>
                              {r.specialization || '—'}
                              <small>
                                {r.doctor || '—'}
                                {r.unitName ? ` · ${r.unitName}` : ''}
                              </small>
                            </td>
                            <td>
                              {r.wardName || '—'}
                              <small>
                                {r.bedNumber || '—'}
                                {r.bedType ? ` (${r.bedType})` : ''}
                              </small>
                            </td>
                            <td>{formatRecordAddress(r)}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                  <PaginationBar
                    totalItems={detailRows.length}
                    currentPage={safePage}
                    pageSize={pageSize}
                    onPageChange={setPage}
                    onPageSizeChange={setPageSize}
                  />
                </>
              ) : (
                <div className="empty">No inpatient admissions found for the selected filters.</div>
              )}
            </div>
          )}
        </>
      )}
    </div>
  );
}
