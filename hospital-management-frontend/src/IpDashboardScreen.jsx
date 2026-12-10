import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Activity,
  BedDouble,
  ClipboardList,
  ExternalLink,
  FileText,
  Filter,
  LayoutDashboard,
  Printer,
  RefreshCw,
  RotateCcw,
  Sparkles,
  Stethoscope,
  UserCheck,
  UserPlus,
  Users
} from 'lucide-react';
import {
  fetchIpDashboard,
  getIpBedStatus,
  getOpDepartments,
  getOpDoctorSchedules
} from './api';
import { useAuth } from './AuthContext';
import PaginationBar, { usePagination } from './PaginationBar';
import { exportTablePdf } from './pdfReportUtils';
import {
  buildDoctorsMap,
  collectUnitOptions,
  extractErrorMessage,
  feeTypes,
  formatAgeDisplay,
  formatDateTime,
  formatIsoToDdMmYyyy,
  getTodayIso,
  patientTypes,
  scrollElementIntoView
} from './opUtils';

const SOURCE_OPTIONS = [
  { id: 'ALL', title: 'All Patients', subtitle: 'Actual + System generated', icon: Users },
  { id: 'ACTUAL', title: 'Actual Patient List', subtitle: 'Manually admitted patients', icon: UserCheck },
  { id: 'SYSTEM', title: 'System Generated List', subtitle: 'Bulk IP admissions from pool', icon: Sparkles }
];

const ADMISSION_TYPES = ['NORMAL', 'EMERGENCY', 'MLC', 'DAYCARE', 'NEWBORN'];
const IP_STATUSES = ['ADMITTED', 'DISCHARGED', 'CANCELLED'];

const BREAKDOWN_TABS = [
  { id: 'specialization', label: 'Specialization Wise', icon: Stethoscope },
  { id: 'doctor', label: 'Doctor & Unit Wise', icon: UserPlus },
  { id: 'wardOccupancy', label: 'Ward Bed Occupancy', icon: BedDouble },
  { id: 'ward', label: 'Ward Admissions', icon: BedDouble },
  { id: 'admissionType', label: 'Admission Type Wise', icon: Activity },
  { id: 'patientType', label: 'Patient Type Wise', icon: Users }
];

function formatPercent(part, whole) {
  if (!whole) return '0%';
  return `${Math.round((part / whole) * 100)}%`;
}

function formatDeltaBadge(current, previous) {
  if (previous == null) return null;
  const curr = Number(current || 0);
  const prev = Number(previous || 0);
  const diff = curr - prev;
  if (prev === 0 && curr === 0) return { text: 'No change vs prev', tone: 'neutral' };
  const pct = prev > 0 ? Math.round((diff / prev) * 100) : 100;
  const sign = diff > 0 ? '+' : '';
  const prefix = diff > 0 ? `+${diff}` : `${diff}`;
  return {
    text: `${prefix} (${sign}${pct}%) vs prev period`,
    tone: diff > 0 ? 'up' : diff < 0 ? 'down' : 'neutral'
  };
}

const createInitialFilters = () => ({
  specialization: '',
  doctor: '',
  unitName: '',
  wardName: '',
  status: '',
  admissionType: '',
  feeType: ''
});

export default function IpDashboardScreen({ onAdmitAdvised, onOpenBeds, onOpenReports }) {
  const { hasPermission } = useAuth();
  const canSelectSource = hasPermission('REPORT_PATIENT_SOURCE');
  const canAdmit = hasPermission('IP_ADMIT');

  const [departments, setDepartments] = useState([]);
  const [doctorSchedules, setDoctorSchedules] = useState([]);
  const [wards, setWards] = useState([]);
  const [sourceFilter, setSourceFilter] = useState('ALL');
  const [filters, setFilters] = useState(createInitialFilters);
  const [autoRefresh, setAutoRefresh] = useState(false);

  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [lastUpdated, setLastUpdated] = useState('');
  const [activeTab, setActiveTab] = useState('specialization');
  const [showAllAdvised, setShowAllAdvised] = useState(false);
  const [wardSearch, setWardSearch] = useState('');
  const breakdownRef = useRef(null);

  useEffect(() => {
    getOpDepartments(true)
      .then(({ data }) => setDepartments(data || []))
      .catch(() => {});
    getOpDoctorSchedules({ includeInactive: true })
      .then(({ data }) => setDoctorSchedules(data || []))
      .catch(() => {});
    getIpBedStatus({})
      .then(({ data }) => setWards((data?.wards || []).map(w => w.wardName).filter(Boolean)))
      .catch(() => {});
  }, []);

  const availableUnits = useMemo(
    () => collectUnitOptions(doctorSchedules, filters.specialization),
    [doctorSchedules, filters.specialization]
  );

  const doctorsMap = useMemo(() => buildDoctorsMap(departments), [departments]);

  const allDoctors = useMemo(() => {
    if (filters.specialization && doctorsMap[filters.specialization]) {
      return doctorsMap[filters.specialization];
    }
    return Array.from(new Set(Object.values(doctorsMap).flat())).sort((a, b) => a.localeCompare(b));
  }, [filters.specialization, doctorsMap]);

  const effectiveSource = canSelectSource ? sourceFilter : 'ALL';

  const loadDashboard = async (nextSource = effectiveSource, nextFilters = filters) => {
    setLoading(true);
    setError('');
    try {
      const resolvedSource = canSelectSource ? nextSource || 'ALL' : 'ALL';
      const todayIso = getTodayIso();
      const params = {
        source: resolvedSource,
        fromDate: todayIso,
        toDate: todayIso
      };
      if (nextFilters.specialization) params.specialization = nextFilters.specialization;
      if (nextFilters.doctor) params.doctor = nextFilters.doctor;
      if (nextFilters.unitName) params.unitName = nextFilters.unitName;
      if (nextFilters.wardName) params.wardName = nextFilters.wardName;
      if (nextFilters.status) params.status = nextFilters.status;
      if (nextFilters.admissionType) params.admissionType = nextFilters.admissionType;
      if (nextFilters.feeType) params.feeType = nextFilters.feeType;

      const { data } = await fetchIpDashboard(params);
      setDashboard(data);
      setLastUpdated(new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' }));
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load IP registration dashboard.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard('ALL', createInitialFilters());
  }, []);

  useEffect(() => {
    if (!canSelectSource && sourceFilter !== 'ALL') {
      setSourceFilter('ALL');
      loadDashboard('ALL', filters);
    }
  }, [canSelectSource]);

  useEffect(() => {
    if (!autoRefresh) return undefined;
    const timer = setInterval(() => {
      loadDashboard(effectiveSource, filters);
    }, 30000);
    return () => clearInterval(timer);
  }, [autoRefresh, effectiveSource, filters]);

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

  const handleReset = () => {
    const defaults = createInitialFilters();
    setFilters(defaults);
    loadDashboard(effectiveSource, defaults);
  };

  const handleSourceSelect = nextSource => {
    if (!canSelectSource) return;
    setSourceFilter(nextSource);
    loadDashboard(nextSource, filters);
  };

  const handleExportSummaryPdf = action => {
    if (!dashboard) return;
    const periodText = formatIsoToDdMmYyyy(getTodayIso());
    const specRows = dashboard.specializationBreakdown || [];
    exportTablePdf({
      action,
      filename: `ip-dashboard-summary-${effectiveSource.toLowerCase()}.pdf`,
      orientation: 'landscape',
      fontSize: 8,
      title: 'IP REGISTRATION DASHBOARD SUMMARY',
      subtitle: `Period: ${periodText}  |  Source: ${effectiveSource}`,
      summaryLine:
        `Total Admissions: ${dashboard.totalAdmissions}  |  Active Census: ${dashboard.activeAdmittedCount}  |  ` +
        `Discharged: ${dashboard.dischargedInPeriodCount}  |  Beds Occupied: ${dashboard.occupiedBeds}/${dashboard.totalBeds}  |  ` +
        `Pending Doctor Advised: ${dashboard.pendingAdvisedCount}`,
      head: [['Specialization', 'Male', 'Female', 'Admitted', 'Discharged', 'Cancelled', 'Unique Patients', 'Total']],
      body: specRows.map(r => [
        r.groupKey,
        r.maleCount,
        r.femaleCount,
        r.admittedCount,
        r.dischargedCount,
        r.cancelledCount,
        r.uniquePatients,
        r.totalCount
      ]),
      foot: [[
        'TOTAL',
        dashboard.maleCount,
        dashboard.femaleCount,
        dashboard.periodActiveCount,
        dashboard.dischargedInPeriodCount,
        dashboard.cancelledInPeriodCount,
        dashboard.uniquePatientCount,
        dashboard.totalAdmissions
      ]],
      onPopupBlocked: msg => setError(msg)
    });
  };

  const visibleAdvised = useMemo(() => {
    const list = dashboard?.advisedAdmissions || [];
    if (showAllAdvised) return list;
    return list.filter(item => !item.alreadyAdmitted);
  }, [dashboard?.advisedAdmissions, showAllAdvised]);

  const filteredWardOccupancy = useMemo(() => {
    const list = dashboard?.wardOccupancy || [];
    const q = wardSearch.trim().toLowerCase();
    const filtered = q
      ? list.filter(
          w =>
            (w.wardName || '').toLowerCase().includes(q) ||
            (w.specialization || '').toLowerCase().includes(q)
        )
      : list;
    return [...filtered].sort((a, b) => {
      const pctA = a.total > 0 ? a.occupied / a.total : 0;
      const pctB = b.total > 0 ? b.occupied / b.total : 0;
      return pctB - pctA || (a.wardName || '').localeCompare(b.wardName || '');
    });
  }, [dashboard?.wardOccupancy, wardSearch]);

  const advisedPag = usePagination(visibleAdvised, 8);
  const specPag = usePagination(dashboard?.specializationBreakdown || [], 10);
  const docPag = usePagination(dashboard?.doctorUnitBreakdown || [], 10);
  const wardOccupancyPag = usePagination(filteredWardOccupancy, 10);
  const wardPag = usePagination(dashboard?.wardBreakdown || [], 10);
  const admTypePag = usePagination(dashboard?.admissionTypeBreakdown || [], 10);
  const patTypePag = usePagination(dashboard?.patientTypeBreakdown || [], 10);

  const admissionDelta = useMemo(
    () => formatDeltaBadge(dashboard?.totalAdmissions, dashboard?.previousTotalAdmissions),
    [dashboard]
  );

  const renderGroupTable = (pag, groupLabel) => (
    <>
      <div className="table-wrap">
        <table>
          <thead>
            <tr>
              <th>{groupLabel}</th>
              <th>Male</th>
              <th>Female</th>
              <th>Admitted</th>
              <th>Discharged</th>
              <th>Cancelled</th>
              <th>Unique Patients</th>
              <th>Total</th>
              <th>Share</th>
            </tr>
          </thead>
          <tbody>
            {pag.pagedItems.length === 0 ? (
              <tr>
                <td colSpan={9} className="empty-cell">
                  No IP admissions match the current filters.
                </td>
              </tr>
            ) : (
              pag.pagedItems.map(row => (
                <tr key={row.groupKey}>
                  <td><strong>{row.groupKey}</strong></td>
                  <td>{row.maleCount}</td>
                  <td>{row.femaleCount}</td>
                  <td>{row.admittedCount}</td>
                  <td>{row.dischargedCount}</td>
                  <td>{row.cancelledCount}</td>
                  <td>{row.uniquePatients}</td>
                  <td><span className="pill">{row.totalCount}</span></td>
                  <td>{formatPercent(row.totalCount, dashboard?.totalAdmissions || 0)}</td>
                </tr>
              ))
            )}
          </tbody>
        </table>
      </div>
      <PaginationBar {...pag.paginationProps} />
    </>
  );

  return (
    <div className="old-reg-stack">
      {/* Header & Filters */}
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><LayoutDashboard size={18} /></div>
          <div className="section-heading-row" style={{ flex: 1 }}>
            <div>
              <h2>IP Registration &amp; Bed Census Dashboard</h2>
              <p>
                Today&apos;s inpatient admissions ({formatIsoToDdMmYyyy(getTodayIso())}), live bed occupancy, doctor-advised admission queue, and department/ward breakdown.
                {lastUpdated ? ` · Updated ${lastUpdated}` : ''}
              </p>
            </div>
            <div className="actions">
              <label
                className="check-pill"
                style={{ background: '#f8fafc', border: '1px solid #cbd5e1', borderRadius: 7, padding: '6px 10px' }}
              >
                <input
                  type="checkbox"
                  checked={autoRefresh}
                  onChange={e => setAutoRefresh(e.target.checked)}
                />
                Auto-refresh (30s)
              </label>
              <button
                type="button"
                className="btn outline btn-sm"
                onClick={() => loadDashboard(effectiveSource, filters)}
                disabled={loading}
              >
                <RefreshCw size={14} /> {loading ? 'Refreshing...' : 'Refresh'}
              </button>
              {onOpenReports && (
                <button
                  type="button"
                  className="btn outline btn-sm"
                  onClick={onOpenReports}
                >
                  <ExternalLink size={14} /> Open IP Reports
                </button>
              )}
            </div>
          </div>
        </div>

        {canSelectSource && (
          <div className="source-modes" style={{ marginBottom: 16 }}>
            {SOURCE_OPTIONS.map(opt => {
              const Icon = opt.icon;
              return (
                <button
                  key={opt.id}
                  type="button"
                  className={`report-mode-card ${sourceFilter === opt.id ? 'active' : ''}`}
                  onClick={() => handleSourceSelect(opt.id)}
                >
                  <div className="report-mode-icon"><Icon size={18} /></div>
                  <div>
                    <strong>{opt.title}</strong>
                    <small>{opt.subtitle}</small>
                  </div>
                </button>
              );
            })}
          </div>
        )}

        <form
          onSubmit={e => {
            e.preventDefault();
            loadDashboard(effectiveSource, filters);
          }}
        >
          <div className="four-col-grid" style={{ marginBottom: 14 }}>
            <div className="field">
              <label>Specialization</label>
              <select name="specialization" value={filters.specialization} onChange={handleFilterChange}>
                <option value="">All Specializations</option>
                {departments.map(d => (
                  <option key={d.id || d.name} value={d.name}>{d.name}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Doctor</label>
              <select name="doctor" value={filters.doctor} onChange={handleFilterChange}>
                <option value="">All Doctors</option>
                {allDoctors.map(doc => (
                  <option key={doc} value={doc}>{doc}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Unit</label>
              <select name="unitName" value={filters.unitName} onChange={handleFilterChange}>
                <option value="">All Units</option>
                {availableUnits.map(u => (
                  <option key={u} value={u}>{u}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Ward</label>
              <select name="wardName" value={filters.wardName} onChange={handleFilterChange}>
                <option value="">All Wards</option>
                {wards.map(w => (
                  <option key={w} value={w}>{w}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Status</label>
              <select name="status" value={filters.status} onChange={handleFilterChange}>
                <option value="">All Statuses</option>
                {IP_STATUSES.map(s => (
                  <option key={s} value={s}>{s}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Admission Type</label>
              <select name="admissionType" value={filters.admissionType} onChange={handleFilterChange}>
                <option value="">All Admission Types</option>
                {ADMISSION_TYPES.map(t => (
                  <option key={t} value={t}>{t}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Fee Type</label>
              <select name="feeType" value={filters.feeType} onChange={handleFilterChange}>
                <option value="">All Fee Types</option>
                {feeTypes.map(f => (
                  <option key={f} value={f}>{f}</option>
                ))}
              </select>
            </div>
          </div>

          <div className="form-actions report-actions" style={{ marginBottom: 0 }}>
            <button type="button" className="btn light btn-sm" onClick={handleReset}>
              <RotateCcw size={14} /> Reset Filters
            </button>
            <button
              type="button"
              className="btn outline btn-sm"
              disabled={!dashboard}
              onClick={() => handleExportSummaryPdf('download')}
            >
              <FileText size={14} /> Download Summary PDF
            </button>
            <button
              type="button"
              className="btn outline btn-sm"
              disabled={!dashboard}
              onClick={() => handleExportSummaryPdf('print')}
            >
              <Printer size={14} /> Print Summary
            </button>
            <button type="submit" className="btn primary btn-sm" disabled={loading}>
              <Filter size={14} /> {loading ? 'Loading...' : 'Apply Filters'}
            </button>
          </div>
        </form>

        {error && (
          <div className="notice error" style={{ marginTop: 14 }}>
            <span>{error}</span>
            <button type="button" className="notice-close" onClick={() => setError('')} aria-label="Dismiss message">
              ×
            </button>
          </div>
        )}
      </div>

      {dashboard && (
        <>
          {/* Section A: IP Admission & Census KPIs */}
          <div className="op-dash-kpis">
            <div className="stat op-kpi-card">
              <div className="stat-icon blue"><UserPlus /></div>
              <div className="op-kpi-body">
                <small>Total IP Admissions</small>
                <strong>{dashboard.totalAdmissions}</strong>
                <span className="op-kpi-sub">
                  {dashboard.uniquePatientCount} unique patients
                  {canSelectSource ? ` · Actual ${dashboard.actualCount} / Sys ${dashboard.systemCount}` : ''}
                </span>
                {admissionDelta && (
                  <span className={`op-delta-badge ${admissionDelta.tone}`}>{admissionDelta.text}</span>
                )}
              </div>
            </div>

            <div className="stat op-kpi-card">
              <div className="stat-icon green"><Users /></div>
              <div className="op-kpi-body">
                <small>Active Inpatient Census</small>
                <strong>{dashboard.activeAdmittedCount}</strong>
                <span className="op-kpi-sub">
                  Gender: M <b>{dashboard.maleCount}</b> · F <b>{dashboard.femaleCount}</b>
                  {dashboard.otherCount > 0 ? ` · O ${dashboard.otherCount}` : ''}
                </span>
              </div>
            </div>

            <div className="stat op-kpi-card">
              <div className="stat-icon purple"><UserCheck /></div>
              <div className="op-kpi-body">
                <small>Discharged (In Period)</small>
                <strong>{dashboard.dischargedInPeriodCount}</strong>
                <span className="op-kpi-sub">
                  Cancelled: <b>{dashboard.cancelledInPeriodCount}</b> · Active from period: <b>{dashboard.periodActiveCount}</b>
                </span>
              </div>
            </div>

            <div
              className={`stat op-kpi-card ${onOpenBeds ? 'stat-clickable' : ''}`}
              onClick={onOpenBeds || undefined}
              role={onOpenBeds ? 'button' : undefined}
              tabIndex={onOpenBeds ? 0 : undefined}
              onKeyDown={e => {
                if (onOpenBeds && (e.key === 'Enter' || e.key === ' ')) {
                  e.preventDefault();
                  onOpenBeds();
                }
              }}
            >
              <div className="stat-icon teal"><BedDouble /></div>
              <div className="op-kpi-body">
                <small>Bed Occupancy ({formatPercent(dashboard.occupiedBeds, dashboard.totalBeds)})</small>
                <strong>{dashboard.occupiedBeds} / {dashboard.totalBeds}</strong>
                <span className="op-kpi-sub">
                  Available: <b>{dashboard.availableBeds}</b> · Cleaning/Maint: <b>{dashboard.cleaningBeds + dashboard.maintenanceBeds}</b>
                </span>
              </div>
            </div>
          </div>

          {/* Doctor Advised for IP Admission Worklist */}
          <div className="card form-card" style={{ borderColor: dashboard.pendingAdvisedCount > 0 ? '#fecaca' : undefined }}>
            <div className="section-title" style={{ marginTop: 0 }}>
              <div
                className="section-icon"
                style={dashboard.pendingAdvisedCount > 0 ? { background: '#fef2f2', color: '#b91c1c' } : undefined}
              >
                <ClipboardList size={18} />
              </div>
              <div className="section-heading-row" style={{ flex: 1 }}>
                <div>
                  <h2>
                    Doctor Advised for IP Admission ({dashboard.pendingAdvisedCount})
                  </h2>
                  <p>
                    OP patients advised by doctors for inpatient admission.
                    {dashboard.advisedAdmissions?.length > dashboard.pendingAdvisedCount
                      ? ` (${dashboard.advisedAdmissions.length - dashboard.pendingAdvisedCount} already admitted)`
                      : ''}
                  </p>
                </div>
                <div className="actions">
                  <label
                    className="check-pill"
                    style={{ background: '#f8fafc', border: '1px solid #cbd5e1', borderRadius: 7, padding: '6px 10px' }}
                  >
                    <input
                      type="checkbox"
                      checked={showAllAdvised}
                      onChange={e => setShowAllAdvised(e.target.checked)}
                    />
                    Show Already Admitted
                  </label>
                </div>
              </div>
            </div>

            {advisedPag.pagedItems.length === 0 ? (
              <p className="empty-note">
                {showAllAdvised
                  ? 'No doctor-advised IP admissions found for the current filters.'
                  : 'No pending doctor-advised IP admissions.'}
              </p>
            ) : (
              <>
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>OPID / UHID</th>
                        <th>Patient</th>
                        <th>Age / Sex</th>
                        <th>Doctor &amp; Specialization</th>
                        <th>Provisional Diagnosis &amp; Notes</th>
                        <th>Advised At</th>
                        <th>Status</th>
                        {canAdmit && onAdmitAdvised && <th>Action</th>}
                      </tr>
                    </thead>
                    <tbody>
                      {advisedPag.pagedItems.map(item => (
                        <tr key={item.opid}>
                          <td>
                            <b>{item.opid}</b>
                            <small>{item.pmrn || '—'}</small>
                          </td>
                          <td>
                            <strong>{item.patientName}</strong>
                            {item.mobileNumber && <small>{item.mobileNumber}</small>}
                          </td>
                          <td>
                            {formatAgeDisplay(item.age, item.ageUnit)} / {item.gender || '—'}
                          </td>
                          <td>
                            <strong>{item.doctor || '—'}</strong>
                            <small>{item.specialization || '—'}{item.unitName ? ` · ${item.unitName}` : ''}</small>
                          </td>
                          <td>
                            <span>{item.provisionalDiagnosis || '—'}</span>
                            {item.admissionAdviceNotes && (
                              <small>{item.admissionAdviceNotes}</small>
                            )}
                          </td>
                          <td>
                            {item.advisedAt
                              ? formatDateTime(
                                  item.registrationDate ? formatIsoToDdMmYyyy(item.registrationDate) : '',
                                  item.advisedAt
                                )
                              : formatIsoToDdMmYyyy(item.registrationDate) || '—'}
                          </td>
                          <td>
                            {item.alreadyAdmitted ? (
                              <span className="pill">Admitted ({item.existingIpid})</span>
                            ) : (
                              <span className="pill warn">Pending Admission</span>
                            )}
                          </td>
                          {canAdmit && onAdmitAdvised && (
                            <td>
                              <button
                                type="button"
                                className="btn primary btn-sm"
                                disabled={item.alreadyAdmitted}
                                onClick={() => onAdmitAdvised(item)}
                              >
                                <UserPlus size={13} /> {item.alreadyAdmitted ? 'Admitted' : 'Admit'}
                              </button>
                            </td>
                          )}
                        </tr>
                      ))}
                    </tbody>
                  </table>
                </div>
                <PaginationBar {...advisedPag.paginationProps} />
              </>
            )}
          </div>

          {/* Special Flags + Ward Bed Occupancy */}
          <div className="op-dash-grid">
            <div className="card form-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon"><Users size={18} /></div>
                <div>
                  <h2>Special Flags &amp; Safety Indicators</h2>
                  <p>MLC, ABHA, Aadhar coverage, Emergency admissions, and active safety flags.</p>
                </div>
              </div>

              <div className="op-flag-pills">
                <div className="op-flag-box warn">
                  <small>MLC Cases</small>
                  <strong>{dashboard.mlcCount}</strong>
                  <span>{formatPercent(dashboard.mlcCount, dashboard.totalAdmissions)} of admissions</span>
                </div>
                <div className="op-flag-box info">
                  <small>ABHA Linked</small>
                  <strong>{dashboard.abhaLinkedCount}</strong>
                  <span>{formatPercent(dashboard.abhaLinkedCount, dashboard.totalAdmissions)} coverage</span>
                </div>
                <div className="op-flag-box neutral">
                  <small>Aadhar Linked</small>
                  <strong>{dashboard.aadharLinkedCount}</strong>
                  <span>{formatPercent(dashboard.aadharLinkedCount, dashboard.totalAdmissions)} coverage</span>
                </div>
                <div className="op-flag-box warn">
                  <small>Emergency Admissions</small>
                  <strong>{dashboard.emergencyCount}</strong>
                  <span>{formatPercent(dashboard.emergencyCount, dashboard.totalAdmissions)} of period</span>
                </div>
                <div className="op-flag-box neutral">
                  <small>High Fall Risk (Active)</small>
                  <strong>{dashboard.highFallRiskActiveCount}</strong>
                  <span>{formatPercent(dashboard.highFallRiskActiveCount, dashboard.activeAdmittedCount)} of census</span>
                </div>
                <div className="op-flag-box info">
                  <small>Isolation (Active)</small>
                  <strong>{dashboard.isolationActiveCount}</strong>
                  <span>{formatPercent(dashboard.isolationActiveCount, dashboard.activeAdmittedCount)} of census</span>
                </div>
              </div>
            </div>

            <div className="card form-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon"><BedDouble size={18} /></div>
                <div className="section-heading-row" style={{ flex: 1 }}>
                  <div>
                    <h2>Bed Status Overview</h2>
                    <p>
                      Hospital-wide bed distribution across {(dashboard.wardOccupancy || []).length} wards ({dashboard.totalBeds} beds).
                    </p>
                  </div>
                  <button
                    type="button"
                    className="btn outline btn-sm"
                    onClick={() => {
                      setActiveTab('wardOccupancy');
                      scrollElementIntoView(breakdownRef.current);
                    }}
                  >
                    View All Wards
                  </button>
                </div>
              </div>

              {dashboard.totalBeds === 0 ? (
                <p className="empty-note">No beds configured for the selected filter.</p>
              ) : (
                <div className="op-bar-list">
                  {[
                    { label: 'Occupied', count: dashboard.occupiedBeds, cls: 'purple' },
                    { label: 'Available', count: dashboard.availableBeds, cls: 'teal' },
                    { label: 'To Be Available', count: dashboard.toBeAvailableBeds, cls: 'blue' },
                    { label: 'Cleaning', count: dashboard.cleaningBeds, cls: 'blue' },
                    { label: 'Maintenance', count: dashboard.maintenanceBeds, cls: 'purple' }
                  ].map(b => {
                    const pct = dashboard.totalBeds > 0 ? Math.round((b.count / dashboard.totalBeds) * 100) : 0;
                    const barWidth = b.count > 0 ? Math.max(4, pct) : 0;
                    return (
                      <div key={b.label} className="op-bar-row">
                        <div className="op-bar-head">
                          <span><strong>{b.label}</strong></span>
                          <span><strong>{b.count}</strong> ({pct}%)</span>
                        </div>
                        <div className="op-bar-track">
                          <div className={`op-bar-fill ${b.cls}`} style={{ width: `${barWidth}%` }} />
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          </div>

          {/* Detailed Breakdown Tabs */}
          <div className="card form-card" ref={breakdownRef}>
            <div className="tabs" style={{ flexWrap: 'wrap' }}>
              {BREAKDOWN_TABS.map(t => {
                const Icon = t.icon;
                return (
                  <button
                    key={t.id}
                    type="button"
                    className={activeTab === t.id ? 'selected' : ''}
                    onClick={() => setActiveTab(t.id)}
                  >
                    <Icon size={15} /> {t.label}
                  </button>
                );
              })}
            </div>

            {activeTab === 'specialization' && renderGroupTable(specPag, 'Specialization')}

            {activeTab === 'doctor' && (
              <>
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Doctor</th>
                        <th>Specialization</th>
                        <th>Unit</th>
                        <th>Male</th>
                        <th>Female</th>
                        <th>Admitted</th>
                        <th>Discharged</th>
                        <th>Cancelled</th>
                        <th>Total</th>
                        <th>Share</th>
                      </tr>
                    </thead>
                    <tbody>
                      {docPag.pagedItems.length === 0 ? (
                        <tr>
                          <td colSpan={10} className="empty-cell">
                            No doctor admissions match the current filters.
                          </td>
                        </tr>
                      ) : (
                        docPag.pagedItems.map((row, idx) => (
                          <tr key={`${row.doctor}-${row.specialization}-${row.unitName}-${idx}`}>
                            <td><strong>{row.doctor}</strong></td>
                            <td>{row.specialization}</td>
                            <td>{row.unitName}</td>
                            <td>{row.maleCount}</td>
                            <td>{row.femaleCount}</td>
                            <td>{row.admittedCount}</td>
                            <td>{row.dischargedCount}</td>
                            <td>{row.cancelledCount}</td>
                            <td><span className="pill">{row.totalCount}</span></td>
                            <td>{formatPercent(row.totalCount, dashboard.totalAdmissions)}</td>
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>
                <PaginationBar {...docPag.paginationProps} />
              </>
            )}

            {activeTab === 'wardOccupancy' && (
              <>
                <div className="field" style={{ maxWidth: 340, marginBottom: 12 }}>
                  <input
                    type="text"
                    value={wardSearch}
                    onChange={e => setWardSearch(e.target.value)}
                    placeholder="Search ward or specialization..."
                  />
                </div>
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Ward</th>
                        <th>Specialization</th>
                        <th>Total Beds</th>
                        <th>Occupied</th>
                        <th>Available</th>
                        <th>To Be Available</th>
                        <th>Cleaning</th>
                        <th>Maintenance</th>
                        <th>Occupancy</th>
                      </tr>
                    </thead>
                    <tbody>
                      {wardOccupancyPag.pagedItems.length === 0 ? (
                        <tr>
                          <td colSpan={9} className="empty-cell">
                            No wards match the current filter.
                          </td>
                        </tr>
                      ) : (
                        wardOccupancyPag.pagedItems.map(w => {
                          const pct = w.total > 0 ? Math.round((w.occupied / w.total) * 100) : 0;
                          return (
                            <tr key={w.wardName}>
                              <td><strong>{w.wardName}</strong></td>
                              <td>{w.specialization || '—'}</td>
                              <td>{w.total}</td>
                              <td><strong>{w.occupied}</strong></td>
                              <td>{w.available}</td>
                              <td>{w.toBeAvailable}</td>
                              <td>{w.cleaning}</td>
                              <td>{w.maintenance}</td>
                              <td>
                                <span className={`pill ${pct >= 85 ? 'warn' : ''}`}>{pct}%</span>
                              </td>
                            </tr>
                          );
                        })
                      )}
                    </tbody>
                  </table>
                </div>
                <PaginationBar {...wardOccupancyPag.paginationProps} />
              </>
            )}

            {activeTab === 'ward' && renderGroupTable(wardPag, 'Ward')}
            {activeTab === 'admissionType' && renderGroupTable(admTypePag, 'Admission Type')}
            {activeTab === 'patientType' && renderGroupTable(patTypePag, 'Patient Type')}
          </div>
        </>
      )}
    </div>
  );
}
