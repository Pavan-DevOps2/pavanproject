import React, { useEffect, useMemo, useState } from 'react';
import {
  Activity,
  BarChart3,
  CalendarDays,
  ExternalLink,
  FileText,
  Filter,
  IndianRupee,
  LayoutDashboard,
  MapPin,
  Printer,
  RefreshCw,
  RotateCcw,
  Sparkles,
  Stethoscope,
  TrendingUp,
  UserCheck,
  UserCog,
  UserPlus,
  Users
} from 'lucide-react';
import {
  fetchOpDashboard,
  getOpDepartments,
  getOpDoctorSchedules
} from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import PaginationBar, { usePagination } from './PaginationBar';
import { exportTablePdf } from './pdfReportUtils';
import {
  buildDoctorsMap,
  caseTypes,
  collectUnitOptions,
  extractErrorMessage,
  feeTypes,
  formatIsoToDdMmYyyy,
  formatMoney,
  getTodayIso,
  patientTypes
} from './opUtils';

const SOURCE_OPTIONS = [
  { id: 'ALL', title: 'All Patients', subtitle: 'Actual + System generated', icon: Users },
  { id: 'ACTUAL', title: 'Actual Patient List', subtitle: 'Manually registered patients', icon: UserCheck },
  { id: 'SYSTEM', title: 'System Generated List', subtitle: 'Bulk generated from DB pool', icon: Sparkles }
];

const BREAKDOWN_TABS = [
  { id: 'specialization', label: 'Specialization Wise', icon: Stethoscope },
  { id: 'doctor', label: 'Doctor & Unit Wise', icon: UserPlus },
  { id: 'patientType', label: 'Patient Type Wise', icon: Users },
  { id: 'caseType', label: 'Case Type Wise', icon: Activity },
  { id: 'counter', label: 'Counter / User Collection', icon: UserCog },
  { id: 'roster', label: "Today's Roster Load", icon: CalendarDays },
  { id: 'geography', label: 'Top Geography', icon: MapPin }
];

function formatPercent(part, whole) {
  if (!whole) return '0%';
  return `${Math.round((part / whole) * 100)}%`;
}

function formatDeltaBadge(current, previous, isMoney = false) {
  if (previous == null) return null;
  const curr = Number(current || 0);
  const prev = Number(previous || 0);
  const diff = curr - prev;
  if (prev === 0 && curr === 0) return { text: 'No change vs prev', tone: 'neutral' };
  const pct = prev > 0 ? Math.round((diff / prev) * 100) : 100;
  const sign = diff > 0 ? '+' : '';
  const diffLabel = isMoney ? `₹ ${formatMoney(Math.abs(diff))}` : `${Math.abs(diff)}`;
  const prefix = diff > 0 ? `+${diffLabel}` : diff < 0 ? `-${diffLabel}` : '0';
  return {
    text: `${prefix} (${sign}${pct}%) vs prev period`,
    tone: diff > 0 ? 'up' : diff < 0 ? 'down' : 'neutral'
  };
}

const createInitialFilters = () => {
  const today = getTodayIso();
  return {
    fromDate: today,
    toDate: today,
    regType: 'ALL',
    specialization: '',
    doctor: '',
    unitName: '',
    patientType: '',
    feeType: '',
    caseType: ''
  };
};

export default function OpDashboardScreen({ opDepartments: propDepts = [], onOpenReports }) {
  const { hasPermission } = useAuth();
  const canSelectSource = hasPermission('REPORT_PATIENT_SOURCE');

  const [departments, setDepartments] = useState(propDepts);
  const [doctorSchedules, setDoctorSchedules] = useState([]);
  const [sourceFilter, setSourceFilter] = useState('ALL');
  const [filters, setFilters] = useState(createInitialFilters);
  const [autoRefresh, setAutoRefresh] = useState(false);

  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [lastUpdated, setLastUpdated] = useState('');
  const [activeTab, setActiveTab] = useState('specialization');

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
    getOpDoctorSchedules({ includeInactive: true })
      .then(({ data }) => setDoctorSchedules(data || []))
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
    return Array.from(new Set(Object.values(doctorsMap).flat()));
  }, [filters.specialization, doctorsMap]);

  const effectiveSource = canSelectSource ? sourceFilter : 'ALL';

  const loadDashboard = async (nextSource = effectiveSource, nextFilters = filters) => {
    setLoading(true);
    setError('');
    try {
      const resolvedSource = canSelectSource ? nextSource || 'ALL' : 'ALL';
      const params = {
        type: nextFilters.regType || 'ALL',
        source: resolvedSource
      };
      if (nextFilters.fromDate) params.fromDate = nextFilters.fromDate;
      if (nextFilters.toDate) params.toDate = nextFilters.toDate;
      if (nextFilters.specialization) params.specialization = nextFilters.specialization;
      if (nextFilters.doctor) params.doctor = nextFilters.doctor;
      if (nextFilters.unitName) params.unitName = nextFilters.unitName;
      if (nextFilters.patientType) params.patientType = nextFilters.patientType;
      if (nextFilters.feeType) params.feeType = nextFilters.feeType;
      if (nextFilters.caseType) params.caseType = nextFilters.caseType;

      const { data } = await fetchOpDashboard(params);
      setDashboard(data);
      setLastUpdated(new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' }));
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load OP registration dashboard.'));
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

  const openFilteredReports = (extraOverrides = {}) => {
    if (!onOpenReports) return;
    onOpenReports({
      source: effectiveSource,
      filters: {
        fromDate: filters.fromDate,
        toDate: filters.toDate,
        regType: filters.regType,
        specialization: filters.specialization,
        doctor: filters.doctor,
        unitName: filters.unitName,
        patientType: filters.patientType,
        feeType: filters.feeType,
        caseType: filters.caseType,
        ...extraOverrides
      }
    });
  };

  const handleExportSummaryPdf = action => {
    if (!dashboard) return;
    const periodText =
      filters.fromDate || filters.toDate
        ? `${formatIsoToDdMmYyyy(filters.fromDate) || 'Start'} to ${formatIsoToDdMmYyyy(filters.toDate) || 'Today'}`
        : 'All Dates';
    const specRows = dashboard.specializationBreakdown || [];
    exportTablePdf({
      action,
      filename: `op-dashboard-summary-${effectiveSource.toLowerCase()}.pdf`,
      orientation: 'landscape',
      fontSize: 8,
      title: 'OP REGISTRATION DASHBOARD SUMMARY',
      subtitle: `Period: ${periodText}  |  Source: ${effectiveSource}`,
      summaryLine:
        `Total: ${dashboard.totalCount}  |  New: ${dashboard.newCount} (M: ${dashboard.newMaleCount}, F: ${dashboard.newFemaleCount})  |  ` +
        `Old: ${dashboard.oldCount} (M: ${dashboard.oldMaleCount}, F: ${dashboard.oldFemaleCount})  |  ` +
        `Net Collection: Rs. ${formatMoney(dashboard.netCollection)}`,
      head: [['Specialization', 'New M', 'New F', 'New Total', 'Old M', 'Old F', 'Old Total', 'Grand Total', 'Net Collection']],
      body: specRows.map(r => [
        r.groupKey,
        r.newMaleCount,
        r.newFemaleCount,
        r.newCount,
        r.oldMaleCount,
        r.oldFemaleCount,
        r.oldCount,
        r.totalCount,
        `Rs. ${formatMoney(r.netCollection)}`
      ]),
      foot: [[
        'TOTAL',
        dashboard.newMaleCount,
        dashboard.newFemaleCount,
        dashboard.newCount,
        dashboard.oldMaleCount,
        dashboard.oldFemaleCount,
        dashboard.oldCount,
        dashboard.totalCount,
        `Rs. ${formatMoney(dashboard.netCollection)}`
      ]],
      onPopupBlocked: msg => setError(msg)
    });
  };

  const specPag = usePagination(dashboard?.specializationBreakdown || [], 10);
  const docPag = usePagination(dashboard?.doctorUnitBreakdown || [], 10);
  const patTypePag = usePagination(dashboard?.patientTypeBreakdown || [], 10);
  const caseTypePag = usePagination(dashboard?.caseTypeBreakdown || [], 10);
  const counterPag = usePagination(dashboard?.counterBreakdown || [], 10);
  const rosterPag = usePagination(dashboard?.todayRosterLoad || [], 10);
  const geoPag = usePagination(dashboard?.topGeography || [], 12);

  const visitDelta = useMemo(
    () => formatDeltaBadge(dashboard?.totalCount, dashboard?.previousTotalCount, false),
    [dashboard]
  );
  const collectionDelta = useMemo(
    () => formatDeltaBadge(dashboard?.netCollection, dashboard?.previousNetCollection, true),
    [dashboard]
  );

  const dailyMaxTotal = useMemo(() => {
    const rows = dashboard?.dailyTrend || [];
    return Math.max(1, ...rows.map(r => r.totalCount || 0));
  }, [dashboard]);

  const feeMaxNet = useMemo(() => {
    const rows = dashboard?.feeTypeBreakdown || [];
    return Math.max(1, ...rows.map(r => Number(r.netCollection || 0)), ...rows.map(r => r.visitCount || 0));
  }, [dashboard]);

  const renderGroupTable = (pag, groupLabel, filterField, groupByKey, showGrossCharity = true) => {
    const colSpan = (showGrossCharity ? 12 : 10) + (onOpenReports ? 1 : 0);
    return (
      <>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>{groupLabel}</th>
                <th>New M</th>
                <th>New F</th>
                <th>New Total</th>
                <th>Old M</th>
                <th>Old F</th>
                <th>Old Total</th>
                <th>Grand Total</th>
                <th>Share</th>
                {showGrossCharity && <th>Gross Fee</th>}
                {showGrossCharity && <th>Charity</th>}
                <th>Net Collection</th>
                {onOpenReports && <th>Drill-down</th>}
              </tr>
            </thead>
            <tbody>
              {pag.pagedItems.length === 0 ? (
                <tr>
                  <td colSpan={colSpan} className="empty-cell">
                    No OP registrations match the current filters.
                  </td>
                </tr>
              ) : (
                pag.pagedItems.map(row => (
                  <tr key={row.groupKey}>
                    <td><strong>{row.groupKey}</strong></td>
                    <td>{row.newMaleCount}</td>
                    <td>{row.newFemaleCount}</td>
                    <td><strong>{row.newCount}</strong></td>
                    <td>{row.oldMaleCount}</td>
                    <td>{row.oldFemaleCount}</td>
                    <td><strong>{row.oldCount}</strong></td>
                    <td><span className="pill">{row.totalCount}</span></td>
                    <td>{formatPercent(row.totalCount, dashboard?.totalCount || 0)}</td>
                    {showGrossCharity && <td>₹ {formatMoney(row.grossFee)}</td>}
                    {showGrossCharity && <td>₹ {formatMoney(row.charity)}</td>}
                    <td><strong>₹ {formatMoney(row.netCollection)}</strong></td>
                    {onOpenReports && (
                      <td>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          disabled={row.groupKey === 'Unspecified'}
                          onClick={() => openFilteredReports({ [filterField]: row.groupKey, groupBy: groupByKey })}
                        >
                          <ExternalLink size={12} /> View
                        </button>
                      </td>
                    )}
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar {...pag.paginationProps} />
      </>
    );
  };

  const ageTotal = (dashboard?.pediatricCount || 0) + (dashboard?.adultCount || 0) + (dashboard?.seniorCount || 0);
  const newNet = Number(dashboard?.newNetCollection || 0);
  const oldNet = Number(dashboard?.oldNetCollection || 0);
  const totalNet = Number(dashboard?.netCollection || 0);

  return (
    <div className="old-reg-stack">
      {/* Header & Filter Card */}
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><LayoutDashboard size={18} /></div>
          <div className="section-heading-row" style={{ flex: 1 }}>
            <div>
              <h2>OP Registration &amp; Collection Dashboard</h2>
              <p>
                New/Old patient volume, gender split, OP registration fee collections, counter reconciliation, and doctor roster load.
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
                  onClick={() => openFilteredReports()}
                >
                  <ExternalLink size={14} /> Open Detailed Reports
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
          <div className="five-col-grid" style={{ marginBottom: 14 }}>
            <div className="field">
              <label>From Date</label>
              <DateInput name="fromDate" value={filters.fromDate} onChange={handleFilterChange} />
            </div>
            <div className="field">
              <label>To Date</label>
              <DateInput name="toDate" value={filters.toDate} onChange={handleFilterChange} />
            </div>
            <div className="field">
              <label>Registration Type</label>
              <select name="regType" value={filters.regType} onChange={handleFilterChange}>
                <option value="ALL">All (New + Old)</option>
                <option value="NEW">New Only</option>
                <option value="OLD">Old / Revisit Only</option>
              </select>
            </div>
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
              <label>Patient Type</label>
              <select name="patientType" value={filters.patientType} onChange={handleFilterChange}>
                <option value="">All Patient Types</option>
                {patientTypes.map(t => (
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
            <div className="field">
              <label>Case Type</label>
              <select name="caseType" value={filters.caseType} onChange={handleFilterChange}>
                <option value="">All Case Types</option>
                {caseTypes.map(c => (
                  <option key={c} value={c}>{c}</option>
                ))}
              </select>
            </div>
          </div>

          <div className="form-actions report-actions" style={{ marginBottom: 0 }}>
            <button type="button" className="btn light btn-sm" onClick={handleReset}>
              <RotateCcw size={14} /> Reset to Today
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
          {/* Section A: Registration & Gender Volume KPIs */}
          <div className="op-dash-kpis">
            <div className="stat op-kpi-card">
              <div className="stat-icon blue"><Users /></div>
              <div className="op-kpi-body">
                <small>Total OP Registrations</small>
                <strong>{dashboard.totalCount}</strong>
                <span className="op-kpi-sub">
                  {dashboard.uniquePatientCount} unique patients
                  {canSelectSource ? ` · Actual ${dashboard.actualCount} / Sys ${dashboard.systemCount}` : ''}
                </span>
                {visitDelta && (
                  <span className={`op-delta-badge ${visitDelta.tone}`}>{visitDelta.text}</span>
                )}
              </div>
            </div>

            <div className="stat op-kpi-card">
              <div className="stat-icon green"><UserPlus /></div>
              <div className="op-kpi-body">
                <small>New Registrations ({formatPercent(dashboard.newCount, dashboard.totalCount)})</small>
                <strong>{dashboard.newCount}</strong>
                <span className="op-kpi-sub">
                  Male: <b>{dashboard.newMaleCount}</b> · Female: <b>{dashboard.newFemaleCount}</b>
                  {dashboard.newOtherCount > 0 ? ` · Other: ${dashboard.newOtherCount}` : ''}
                </span>
              </div>
            </div>

            <div className="stat op-kpi-card">
              <div className="stat-icon purple"><UserCheck /></div>
              <div className="op-kpi-body">
                <small>Old / Revisit ({formatPercent(dashboard.oldCount, dashboard.totalCount)})</small>
                <strong>{dashboard.oldCount}</strong>
                <span className="op-kpi-sub">
                  Male: <b>{dashboard.oldMaleCount}</b> · Female: <b>{dashboard.oldFemaleCount}</b>
                  {dashboard.oldOtherCount > 0 ? ` · Other: ${dashboard.oldOtherCount}` : ''}
                </span>
              </div>
            </div>

            <div className="stat op-kpi-card">
              <div className="stat-icon teal"><BarChart3 /></div>
              <div className="op-kpi-body">
                <small>Gender Wise Total</small>
                <strong>M {dashboard.totalMaleCount} / F {dashboard.totalFemaleCount}</strong>
                <span className="op-kpi-sub">
                  Male {formatPercent(dashboard.totalMaleCount, dashboard.totalCount)} · Female {formatPercent(dashboard.totalFemaleCount, dashboard.totalCount)}
                  {dashboard.totalOtherCount > 0 ? ` · Other ${dashboard.totalOtherCount}` : ''}
                </span>
              </div>
            </div>
          </div>

          {/* Section B: OP Registration Collection KPIs */}
          <div className="op-dash-kpis two-col">
            <div className="stat op-kpi-card">
              <div className="stat-icon green"><IndianRupee /></div>
              <div className="op-kpi-body">
                <small>Net OP Registration Collection</small>
                <strong>₹ {formatMoney(dashboard.netCollection)}</strong>
                <span className="op-kpi-sub">
                  Avg ₹ {formatMoney(dashboard.averageNetFee)} / visit · {dashboard.paidVisitCount} paid
                </span>
                {collectionDelta && (
                  <span className={`op-delta-badge ${collectionDelta.tone}`}>{collectionDelta.text}</span>
                )}
              </div>
            </div>

            <div className="stat op-kpi-card">
              <div className="stat-icon purple"><TrendingUp /></div>
              <div className="op-kpi-body">
                <small>New vs Old Collection</small>
                <strong>₹ {formatMoney(newNet)} / ₹ {formatMoney(oldNet)}</strong>
                <span className="op-kpi-sub">
                  New {formatPercent(newNet, totalNet)} · Old {formatPercent(oldNet, totalNet)}
                </span>
              </div>
            </div>
          </div>

          {/* Fee-Type Collection + Demographics/Flags + Daily Trend */}
          <div className="op-dash-grid">
            {/* Fee-Type Breakdown */}
            <div className="card form-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon"><IndianRupee size={18} /></div>
                <div>
                  <h2>Collection by Fee Type</h2>
                  <p>Cash, Credit, Insurance, and Free registration breakdown.</p>
                </div>
              </div>
              {(dashboard.feeTypeBreakdown || []).length === 0 ? (
                <p className="empty-note">No fee data in the selected range.</p>
              ) : (
                <div className="op-bar-list">
                  {dashboard.feeTypeBreakdown.map(ft => {
                    const netNum = Number(ft.netCollection || 0);
                    const pct = totalNet > 0
                      ? Math.round((netNum / totalNet) * 100)
                      : Math.round((ft.visitCount / Math.max(1, dashboard.totalCount)) * 100);
                    const barWidth = Math.max(
                      4,
                      Math.round(((netNum > 0 ? netNum : ft.visitCount) / feeMaxNet) * 100)
                    );
                    return (
                      <div key={ft.feeType} className="op-bar-row">
                        <div className="op-bar-head">
                          <span>
                            <strong>{ft.feeType}</strong>{' '}
                            <small className="muted-inline">({ft.visitCount} visits · New {ft.newCount} / Old {ft.oldCount})</small>
                          </span>
                          <span>
                            <strong>₹ {formatMoney(ft.netCollection)}</strong>{' '}
                            <small className="muted-inline">({pct}%)</small>
                          </span>
                        </div>
                        <div className="op-bar-track">
                          <div className="op-bar-fill teal" style={{ width: `${barWidth}%` }} />
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>

            {/* Demographics & Clinical/Digital Flags */}
            <div className="card form-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon"><Users size={18} /></div>
                <div>
                  <h2>Age Demographics &amp; Special Flags</h2>
                  <p>Age groups, Medico-Legal (MLC) count, ABHA ID, and Aadhar coverage.</p>
                </div>
              </div>
              <div className="op-bar-list">
                {[
                  { label: 'Pediatric (< 18 yrs)', count: dashboard.pediatricCount, cls: 'blue' },
                  { label: 'Adult (18 – 59 yrs)', count: dashboard.adultCount, cls: 'teal' },
                  { label: 'Senior (60+ yrs)', count: dashboard.seniorCount, cls: 'purple' }
                ].map(b => (
                  <div key={b.label} className="op-bar-row">
                    <div className="op-bar-head">
                      <span><strong>{b.label}</strong></span>
                      <span><strong>{b.count}</strong> ({formatPercent(b.count, ageTotal)})</span>
                    </div>
                    <div className="op-bar-track">
                      <div
                        className={`op-bar-fill ${b.cls}`}
                        style={{ width: `${ageTotal > 0 ? Math.max(b.count > 0 ? 4 : 0, Math.round((b.count / ageTotal) * 100)) : 0}%` }}
                      />
                    </div>
                  </div>
                ))}
              </div>

              <div className="op-flag-pills">
                <div className="op-flag-box warn">
                  <small>MLC Cases</small>
                  <strong>{dashboard.mlcCount}</strong>
                  <span>{formatPercent(dashboard.mlcCount, dashboard.totalCount)} of visits</span>
                </div>
                <div className="op-flag-box info">
                  <small>ABHA Linked Visits</small>
                  <strong>{dashboard.abhaLinkedCount}</strong>
                  <span>{formatPercent(dashboard.abhaLinkedCount, dashboard.totalCount)} coverage</span>
                </div>
                <div className="op-flag-box neutral">
                  <small>Aadhar Linked Visits</small>
                  <strong>{dashboard.aadharLinkedCount}</strong>
                  <span>{formatPercent(dashboard.aadharLinkedCount, dashboard.totalCount)} coverage</span>
                </div>
              </div>
            </div>
          </div>

          {/* Daily Trend (shown when range spans multiple days) */}
          {(dashboard.dailyTrend || []).length > 1 && (
            <div className="card form-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon"><TrendingUp size={18} /></div>
                <div>
                  <h2>Daily Registration &amp; Collection Trend</h2>
                  <p>Day-by-day New vs Old OP visits and net registration collection across the selected period.</p>
                </div>
              </div>
              <div className="op-trend-scroll">
                <div className="op-trend-bars">
                  {dashboard.dailyTrend.map(day => {
                    const totalH = Math.max(day.totalCount > 0 ? 8 : 2, Math.round((day.totalCount / dailyMaxTotal) * 120));
                    const newH = day.totalCount > 0 ? Math.round((day.newCount / day.totalCount) * totalH) : 0;
                    const oldH = Math.max(0, totalH - newH);
                    return (
                      <div
                        key={day.date}
                        className="op-trend-col"
                        title={`${formatIsoToDdMmYyyy(day.date)}: Total ${day.totalCount} (New ${day.newCount}, Old ${day.oldCount}) · ₹ ${formatMoney(day.netCollection)}`}
                      >
                        <div className="op-trend-val">{day.totalCount}</div>
                        <div className="op-trend-stack" style={{ height: 120 }}>
                          <div className="op-trend-seg old" style={{ height: oldH }} />
                          <div className="op-trend-seg new" style={{ height: newH }} />
                        </div>
                        <div className="op-trend-date">{String(day.date).slice(5)}</div>
                        <div className="op-trend-amt">₹{Math.round(Number(day.netCollection || 0))}</div>
                      </div>
                    );
                  })}
                </div>
              </div>
              <div className="op-trend-legend">
                <span><i className="dot new" /> New Visits</span>
                <span><i className="dot old" /> Old / Revisit</span>
              </div>
            </div>
          )}

          {/* Detailed Breakdown Tabs */}
          <div className="card form-card">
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

            {activeTab === 'specialization' && renderGroupTable(specPag, 'Specialization', 'specialization', 'specialization', false)}
            {activeTab === 'patientType' && renderGroupTable(patTypePag, 'Patient Type', 'patientType', 'patientType')}
            {activeTab === 'caseType' && renderGroupTable(caseTypePag, 'Case Type', 'caseType', 'caseType')}

            {activeTab === 'doctor' && (
              <>
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Doctor</th>
                        <th>Specialization</th>
                        <th>Unit</th>
                        <th>New</th>
                        <th>Old</th>
                        <th>Total Visits</th>
                        <th>Gross Fee</th>
                        <th>Charity</th>
                        <th>Net Collection</th>
                        {onOpenReports && <th>Drill-down</th>}
                      </tr>
                    </thead>
                    <tbody>
                      {docPag.pagedItems.length === 0 ? (
                        <tr>
                          <td colSpan={onOpenReports ? 10 : 9} className="empty-cell">
                            No doctor consultations match the current filters.
                          </td>
                        </tr>
                      ) : (
                        docPag.pagedItems.map((row, idx) => (
                          <tr key={`${row.doctor}-${row.specialization}-${row.unitName}-${idx}`}>
                            <td><strong>{row.doctor}</strong></td>
                            <td>{row.specialization}</td>
                            <td>{row.unitName}</td>
                            <td>{row.newCount}</td>
                            <td>{row.oldCount}</td>
                            <td><span className="pill">{row.totalCount}</span></td>
                            <td>₹ {formatMoney(row.grossFee)}</td>
                            <td>₹ {formatMoney(row.charity)}</td>
                            <td><strong>₹ {formatMoney(row.netCollection)}</strong></td>
                            {onOpenReports && (
                              <td>
                                <button
                                  type="button"
                                  className="btn outline btn-sm"
                                  disabled={row.doctor === 'Unspecified'}
                                  onClick={() => openFilteredReports({
                                    doctor: row.doctor,
                                    specialization: row.specialization !== 'Unspecified' ? row.specialization : '',
                                    unitName: row.unitName !== 'Unspecified' ? row.unitName : '',
                                    groupBy: 'doctor'
                                  })}
                                >
                                  <ExternalLink size={12} /> View
                                </button>
                              </td>
                            )}
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>
                <PaginationBar {...docPag.paginationProps} />
              </>
            )}

            {activeTab === 'counter' && (
              <>
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Counter / User</th>
                        <th>New</th>
                        <th>Old</th>
                        <th>Total Visits</th>
                        <th>Cash Net</th>
                        <th>Non-Cash Net</th>
                        <th>Gross Fee</th>
                        <th>Charity</th>
                        <th>Total Net Collection</th>
                      </tr>
                    </thead>
                    <tbody>
                      {counterPag.pagedItems.length === 0 ? (
                        <tr>
                          <td colSpan={9} className="empty-cell">
                            No counter activity found for the selected filters.
                          </td>
                        </tr>
                      ) : (
                        counterPag.pagedItems.map(row => (
                          <tr key={row.username}>
                            <td><strong>{row.username}</strong></td>
                            <td>{row.newCount}</td>
                            <td>{row.oldCount}</td>
                            <td><span className="pill">{row.totalCount}</span></td>
                            <td>₹ {formatMoney(row.cashCollection)}</td>
                            <td>₹ {formatMoney(row.nonCashCollection)}</td>
                            <td>₹ {formatMoney(row.grossFee)}</td>
                            <td>₹ {formatMoney(row.charity)}</td>
                            <td><strong>₹ {formatMoney(row.netCollection)}</strong></td>
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>
                <PaginationBar {...counterPag.paginationProps} />
              </>
            )}

            {activeTab === 'roster' && (
              <>
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>Specialization</th>
                        <th>Rostered Doctor</th>
                        <th>Unit</th>
                        <th>Scheduled Fee</th>
                        <th>Today New</th>
                        <th>Today Old</th>
                        <th>Today Total</th>
                        <th>Today Net Collection</th>
                      </tr>
                    </thead>
                    <tbody>
                      {rosterPag.pagedItems.length === 0 ? (
                        <tr>
                          <td colSpan={8} className="empty-cell">
                            No active doctor schedules found for today.
                          </td>
                        </tr>
                      ) : (
                        rosterPag.pagedItems.map((row, idx) => (
                          <tr key={`${row.specialization}-${row.doctorName}-${row.unitName}-${idx}`}>
                            <td>{row.specialization}</td>
                            <td><strong>{row.doctorName}</strong></td>
                            <td>{row.unitName}</td>
                            <td>₹ {formatMoney(row.scheduledFee)}</td>
                            <td>{row.todayNewCount}</td>
                            <td>{row.todayOldCount}</td>
                            <td>
                              <span className={`pill ${row.todayTotalCount === 0 ? 'warn' : ''}`}>
                                {row.todayTotalCount}
                              </span>
                            </td>
                            <td><strong>₹ {formatMoney(row.todayNetCollection)}</strong></td>
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>
                <PaginationBar {...rosterPag.paginationProps} />
              </>
            )}

            {activeTab === 'geography' && (
              <>
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>District / City</th>
                        <th>Mandal</th>
                        <th>Village</th>
                        <th>OP Visits</th>
                        <th>Unique Patients</th>
                        <th>Net Collection</th>
                      </tr>
                    </thead>
                    <tbody>
                      {geoPag.pagedItems.length === 0 ? (
                        <tr>
                          <td colSpan={6} className="empty-cell">
                            No geographic data available for the selected filters.
                          </td>
                        </tr>
                      ) : (
                        geoPag.pagedItems.map((row, idx) => (
                          <tr key={`${row.district}-${row.mandal}-${row.village}-${idx}`}>
                            <td><strong>{row.district}</strong></td>
                            <td>{row.mandal}</td>
                            <td>{row.village}</td>
                            <td><span className="pill">{row.visitCount}</span></td>
                            <td>{row.uniquePatients}</td>
                            <td><strong>₹ {formatMoney(row.netCollection)}</strong></td>
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>
                <PaginationBar {...geoPag.paginationProps} />
              </>
            )}
          </div>
        </>
      )}
    </div>
  );
}
