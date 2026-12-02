import React, { useEffect, useMemo, useState } from 'react';
import {
  BarChart3,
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
import { fetchRegistrationReport, getAddresses, getOpDepartments } from './api';
import AddressFilterInput from './AddressFilterInput';
import PaginationBar from './PaginationBar';
import { exportTablePdf } from './pdfReportUtils';
import {
  buildDoctorsMap,
  caseTypes,
  extractErrorMessage,
  feeTypes,
  formatAgeDisplay,
  formatDateTime,
  formatMoney,
  formatRecordAddress,
  getTodayIso,
  patientTypes,
  unitOptions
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

const createInitialFilters = () => {
  const todayIso = getTodayIso();
  return {
    fromDate: todayIso,
    toDate: todayIso,
    specialization: '',
    doctor: '',
    patientType: '',
    unitName: '',
    feeType: '',
    caseType: '',
    address: ''
  };
};

export default function Reports({ opDepartments: propDepts = [] }) {
  const [departments, setDepartments] = useState(propDepts);
  const [savedAddresses, setSavedAddresses] = useState([]);
  const [sourceFilter, setSourceFilter] = useState('ALL');
  const [filters, setFilters] = useState(createInitialFilters);
  const [report, setReport] = useState(null);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(25);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState('');

  useEffect(() => {
    if (propDepts.length > 0) {
      setDepartments(propDepts);
    } else {
      getOpDepartments(true)
        .then(({ data }) => setDepartments(data || []))
        .catch(() => {});
    }
  }, [propDepts]);

  useEffect(() => {
    getAddresses(true, true)
      .then(({ data }) => setSavedAddresses(data || []))
      .catch(() => {});
  }, []);

  const doctorsMap = useMemo(() => buildDoctorsMap(departments), [departments]);

  const allDoctors = useMemo(() => {
    if (filters.specialization && doctorsMap[filters.specialization]) {
      return doctorsMap[filters.specialization];
    }
    return Array.from(new Set(Object.values(doctorsMap).flat()));
  }, [filters.specialization, doctorsMap]);

  const loadReport = async (nextSource = sourceFilter, nextFilters = filters) => {
    setLoading(true);
    setNotice('');
    try {
      const params = { type: 'ALL', source: nextSource };
      if (nextFilters.fromDate) params.fromDate = nextFilters.fromDate;
      if (nextFilters.toDate) params.toDate = nextFilters.toDate;
      if (nextFilters.specialization) params.specialization = nextFilters.specialization;
      if (nextFilters.doctor) params.doctor = nextFilters.doctor;
      if (nextFilters.patientType) params.patientType = nextFilters.patientType;
      if (nextFilters.unitName) params.unitName = nextFilters.unitName;
      if (nextFilters.feeType) params.feeType = nextFilters.feeType;
      if (nextFilters.caseType) params.caseType = nextFilters.caseType;
      if (nextFilters.address?.trim()) params.address = nextFilters.address.trim();

      const { data } = await fetchRegistrationReport(params);
      setReport(data);
      setPage(1);
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Failed to fetch report. Check backend connection.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadReport('ALL', createInitialFilters());
  }, []);

  const handleSourceSelect = nextSource => {
    setSourceFilter(nextSource);
    loadReport(nextSource, filters);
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
    loadReport(sourceFilter, filters);
  };

  const handleReset = () => {
    const defaults = createInitialFilters();
    setFilters(defaults);
    loadReport(sourceFilter, defaults);
  };

  const applyTodayFilter = () => {
    const todayIso = getTodayIso();
    const next = { ...filters, fromDate: todayIso, toDate: todayIso };
    setFilters(next);
    loadReport(sourceFilter, next);
  };

  const applyAllDatesFilter = () => {
    const next = { ...filters, fromDate: '', toDate: '' };
    setFilters(next);
    loadReport(sourceFilter, next);
  };

  const exportCsv = () => {
    if (!report || !report.records?.length) return;
    const headers = [
      'PMRN',
      'OPID',
      'Source',
      'Registration Type',
      'Date',
      'Patient Name',
      'Age',
      'Gender',
      'Mobile',
      'Patient Type',
      'Specialization',
      'Doctor',
      'Unit',
      'Fee Type',
      'Con. Fee',
      'Charity',
      'Net Amount',
      'Case Type',
      'Address',
      'Locality',
      'Village',
      'Mandal',
      'District',
      'State',
      'Country',
      'Pin'
    ];
    const escapeCsv = val => `"${String(val ?? '').replace(/"/g, '""')}"`;
    const rows = report.records.map(r =>
      [
        r.pmrn,
        r.opid,
        r.dataSource,
        r.registrationType,
        formatDateTime(r.registrationDate, r.createdAt),
        r.patientName,
        formatAgeDisplay(r.age, r.ageUnit),
        r.gender,
        r.mobileNumber,
        r.patientType,
        r.specialization,
        r.doctor,
        r.unitName,
        r.feeType,
        formatMoney(r.consultationFee),
        formatMoney(r.charity),
        formatMoney(r.netAmount),
        r.caseType,
        r.address,
        r.locality,
        r.village,
        r.mandal,
        r.district,
        r.state,
        r.country,
        r.pin
      ]
        .map(escapeCsv)
        .join(',')
    );
    const csv = [headers.join(','), ...rows].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `op-report-${sourceFilter.toLowerCase()}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handleOpPdf = action => {
    if (!report) return;
    const sourceLabel =
      SOURCE_OPTIONS.find(s => s.id === sourceFilter)?.title || 'Total Registrations';
    const records = report.records || [];

    const activeFilterParts = [];
    if (filters.fromDate || filters.toDate) {
      activeFilterParts.push(`Date: ${filters.fromDate || 'Start'} to ${filters.toDate || 'Today'}`);
    }
    if (filters.specialization) activeFilterParts.push(`Specialization: ${filters.specialization}`);
    if (filters.doctor) activeFilterParts.push(`Doctor: ${filters.doctor}`);
    if (filters.patientType) activeFilterParts.push(`Patient Type: ${filters.patientType}`);
    if (filters.unitName) activeFilterParts.push(`Unit: ${filters.unitName}`);
    if (filters.feeType) activeFilterParts.push(`Fee Type: ${filters.feeType}`);
    if (filters.caseType) activeFilterParts.push(`Case Type: ${filters.caseType}`);
    if (filters.address?.trim()) activeFilterParts.push(`Address: ${filters.address.trim()}`);

    const totals = records.reduce(
      (acc, r) => {
        acc.fee += Number(r.consultationFee || 0);
        acc.charity += Number(r.charity || 0);
        acc.net += Number(r.netAmount || 0);
        return acc;
      },
      { fee: 0, charity: 0, net: 0 }
    );

    exportTablePdf({
      action,
      filename: `op-report-${sourceFilter.toLowerCase()}.pdf`,
      orientation: 'landscape',
      fontSize: 7,
      title: `OUT PATIENT REPORT - ${sourceLabel.toUpperCase()}`,
      filterSummary: activeFilterParts.join(' | ') || 'All Dates & All Visits',
      summaryLine: `Total: ${report.totalCount}  |  Actual: ${report.actualCount}  |  System: ${report.systemCount}  |  New: ${report.newCount}  |  Old: ${report.oldCount}`,
      head: [[
        'PMRN / OPID',
        'Src',
        'Type',
        'Date & Time',
        'Patient Name',
        'Age/Sex',
        'Pat. Type',
        'Specialization / Doctor',
        'Unit',
        'Address',
        'Fee Type',
        'Con. Fee',
        'Charity',
        'Net Amt',
        'Case'
      ]],
      body: records.map(r => [
        `${r.pmrn}\n${r.opid}`,
        r.dataSource,
        r.registrationType,
        formatDateTime(r.registrationDate, r.createdAt),
        r.mobileNumber ? `${r.patientName}\n${r.mobileNumber}` : r.patientName,
        `${formatAgeDisplay(r.age, r.ageUnit)} / ${r.gender || '-'}`,
        r.patientType || '-',
        `${r.specialization || '-'}\n${r.doctor || '-'}`,
        r.unitName || '-',
        formatRecordAddress(r),
        r.feeType || '-',
        formatMoney(r.consultationFee),
        formatMoney(r.charity),
        formatMoney(r.netAmount),
        r.caseType || '-'
      ]),
      foot: [[
        { content: `Total Records: ${records.length}`, colSpan: 11 },
        `Rs. ${formatMoney(totals.fee)}`,
        `Rs. ${formatMoney(totals.charity)}`,
        `Rs. ${formatMoney(totals.net)}`,
        ''
      ]],
      onPopupBlocked: msg => setNotice(msg)
    });
  };

  const activeSourceLabel = SOURCE_OPTIONS.find(s => s.id === sourceFilter)?.title || 'Total Registrations';
  const reportRecords = report?.records || [];
  const totalPages = Math.max(1, Math.ceil(reportRecords.length / pageSize));
  const safePage = Math.min(page, totalPages);
  const paginatedRecords = useMemo(() => {
    const start = (safePage - 1) * pageSize;
    return reportRecords.slice(start, start + pageSize);
  }, [reportRecords, safePage, pageSize]);

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        {notice && <div className="notice">{notice}</div>}

        <div className="section-title">
          <div className="section-icon">
            <Database size={18} />
          </div>
          <div>
            <h2>Patient List Source</h2>
            <p>View Total Registrations together, or separate the Actual Patient List and System Generated Patient List.</p>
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

        <form onSubmit={handleFetch}>
          <div className="section-title">
            <div className="section-icon">
              <Filter size={18} />
            </div>
            <div className="section-heading-row">
              <div>
                <h2>Out Patient reports</h2>
                <p>Fetch all registrations (including New and Old) filtered by date or visit details.</p>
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
              <label>From date</label>
              <input
                type="date"
                name="fromDate"
                value={filters.fromDate}
                onChange={handleFilterChange}
              />
            </div>
            <div className="field">
              <label>To date</label>
              <input
                type="date"
                name="toDate"
                value={filters.toDate}
                onChange={handleFilterChange}
              />
            </div>

            <div className="field">
              <label>Specialization</label>
              <select
                name="specialization"
                value={filters.specialization}
                onChange={handleFilterChange}
              >
                <option value="">All specializations</option>
                {departments.map(dept => (
                  <option key={dept.id || dept.name} value={dept.name}>
                    {dept.name}
                  </option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>Doctor</label>
              <select name="doctor" value={filters.doctor} onChange={handleFilterChange}>
                <option value="">All doctors</option>
                {allDoctors.map(doc => (
                  <option key={doc} value={doc}>
                    {doc}
                  </option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>Patient type</label>
              <select name="patientType" value={filters.patientType} onChange={handleFilterChange}>
                <option value="">All patient types</option>
                {patientTypes.map(t => (
                  <option key={t} value={t}>
                    {t}
                  </option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>Unit</label>
              <select name="unitName" value={filters.unitName} onChange={handleFilterChange}>
                <option value="">All units</option>
                {unitOptions.map(u => (
                  <option key={u} value={u}>
                    {u}
                  </option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>Fee type</label>
              <select name="feeType" value={filters.feeType} onChange={handleFilterChange}>
                <option value="">All fee types</option>
                {feeTypes.map(f => (
                  <option key={f} value={f}>
                    {f}
                  </option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>Case type</label>
              <select name="caseType" value={filters.caseType} onChange={handleFilterChange}>
                <option value="">All case types</option>
                {caseTypes.map(c => (
                  <option key={c} value={c}>
                    {c}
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
                  loadReport(sourceFilter, next);
                }}
              />
            </div>
          </div>

          <div className="form-actions report-actions">
            <button type="button" className="btn light" onClick={handleReset}>
              <RotateCcw size={16} /> Reset filters
            </button>
            <button
              type="button"
              className="btn outline"
              disabled={!report || !report.records?.length}
              onClick={exportCsv}
            >
              <Download size={16} /> Export CSV
            </button>
            <button
              type="button"
              className="btn outline"
              disabled={!report}
              onClick={() => handleOpPdf('download')}
            >
              <FileText size={16} /> Download PDF
            </button>
            <button
              type="button"
              className="btn outline"
              disabled={!report}
              onClick={() => handleOpPdf('print')}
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
                <small>Total fetched visits</small>
                <strong>{report.totalCount}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon green">
                <UserCheck />
              </div>
              <div>
                <small>Actual patient visits</small>
                <strong>{report.actualCount}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon teal">
                <Sparkles />
              </div>
              <div>
                <small>System generated visits</small>
                <strong>{report.systemCount}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon purple">
                <BarChart3 />
              </div>
              <div>
                <small>New / Old visits</small>
                <strong>
                  {report.newCount} / {report.oldCount}
                </strong>
              </div>
            </div>
          </div>

          <div className="card search-card">
            <div className="section-title">
              <div className="section-icon">
                <Users size={18} />
              </div>
              <div>
                <h2>
                  {activeSourceLabel} ({report.records?.length || 0})
                </h2>
                <p>Complete OP registration records including New and Old visits.</p>
              </div>
            </div>

            {report.records?.length > 0 ? (
              <>
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>PMRN / OPID</th>
                        <th>Source</th>
                        <th>Reg. type</th>
                        <th>Date</th>
                        <th>Patient name</th>
                        <th>Age / Gender</th>
                        <th>Patient type</th>
                        <th>Specialization / Doctor</th>
                        <th>Unit</th>
                        <th>Address</th>
                        <th>Fee / Case</th>
                      </tr>
                    </thead>
                    <tbody>
                      {paginatedRecords.map(r => (
                        <tr key={r.consultationId || r.opid}>
                          <td>
                            <b>{r.pmrn}</b>
                            <small>{r.opid}</small>
                          </td>
                          <td>
                            <span
                              className={`badge ${
                                r.dataSource === 'SYSTEM' ? 'source-system' : 'source-actual'
                              }`}
                            >
                              {r.dataSource}
                            </span>
                          </td>
                          <td>
                            <span
                              className={`badge ${
                                r.registrationType === 'NEW' ? 'reg-new' : 'reg-old'
                              }`}
                            >
                              {r.registrationType}
                            </span>
                          </td>
                          <td>{formatDateTime(r.registrationDate, r.createdAt)}</td>
                          <td>
                            <b>{r.patientName}</b>
                            <small>{r.mobileNumber || '—'}</small>
                          </td>
                          <td>
                            {formatAgeDisplay(r.age, r.ageUnit)} / {r.gender || '—'}
                          </td>
                          <td>{r.patientType}</td>
                          <td>
                            {r.specialization}
                            <small>{r.doctor}</small>
                          </td>
                          <td>{r.unitName}</td>
                          <td>{formatRecordAddress(r)}</td>
                          <td>
                            {r.feeType || '—'} · Net ₹{formatMoney(r.netAmount)}
                            <small>
                              Fee ₹{formatMoney(r.consultationFee)} · Charity ₹{formatMoney(r.charity)} · {r.caseType || '—'}
                            </small>
                          </td>
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                <PaginationBar
                  totalItems={reportRecords.length}
                  currentPage={safePage}
                  pageSize={pageSize}
                  onPageChange={setPage}
                  onPageSizeChange={setPageSize}
                />
              </>
            ) : (
              <div className="empty">No patient registrations found for the selected filters.</div>
            )}
          </div>
        </>
      )}
    </div>
  );
}
