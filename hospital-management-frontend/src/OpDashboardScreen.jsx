import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Activity,
  ArrowDown,
  ArrowUp,
  ArrowUpDown,
  CalendarDays,
  ChevronDown,
  ChevronRight,
  Download,
  ExternalLink,
  FileText,
  Filter,
  LayoutDashboard,
  MapPin,
  Printer,
  RefreshCw,
  RotateCcw,
  SlidersHorizontal,
  Stethoscope,
  TrendingDown,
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

const DATE_PRESETS = [
  { id: 'today', label: 'Today', days: 0 },
  { id: 'yesterday', label: 'Yesterday', days: 1, singleDay: true },
  { id: '7d', label: 'Last 7 days', days: 6 },
  { id: 'custom', label: 'Custom' }
];

const CLINICAL_TABS = [
  { id: 'specialization', label: 'Specialization', icon: Stethoscope },
  { id: 'doctor', label: 'Doctor & unit', icon: Users },
  { id: 'patientType', label: 'Patient type', icon: UserPlus },
  { id: 'caseType', label: 'Case type', icon: Activity }
];

const OPERATIONS_TABS = [
  { id: 'counter', label: 'Counter collection', icon: UserCog },
  { id: 'roster', label: "Today's roster", icon: CalendarDays },
  { id: 'geography', label: 'Geography', icon: MapPin }
];

function shiftIsoDate(isoDate, deltaDays) {
  const [y, m, d] = String(isoDate).split('-').map(Number);
  const dt = new Date(Date.UTC(y, (m || 1) - 1, d || 1));
  dt.setUTCDate(dt.getUTCDate() + deltaDays);
  return dt.toISOString().slice(0, 10);
}

function formatInr(val) {
  const num = Number(val ?? 0);
  if (Number.isNaN(num)) return '0';
  const hasDecimals = Math.abs(num - Math.round(num)) > 0.004;
  return new Intl.NumberFormat('en-IN', {
    minimumFractionDigits: hasDecimals ? 2 : 0,
    maximumFractionDigits: hasDecimals ? 2 : 0
  }).format(num);
}

function formatCount(val) {
  const num = Number(val ?? 0);
  return Number.isNaN(num) ? '0' : new Intl.NumberFormat('en-IN').format(num);
}

function formatDashZero(val) {
  const n = Number(val ?? 0);
  return n === 0 ? '-' : formatCount(n);
}

function formatPercent(part, whole) {
  if (!whole) return '0%';
  return `${Math.round((Number(part || 0) / Number(whole)) * 100)}%`;
}

function pctNum(part, whole) {
  if (!whole) return 0;
  return Math.max(0, Math.min(100, Math.round((Number(part || 0) / Number(whole)) * 100)));
}

function computeDelta(current, previous, presetId) {
  if (previous == null) return null;
  const curr = Number(current || 0);
  const prev = Number(previous || 0);
  const diff = curr - prev;
  const compareLabel =
    presetId === 'today'
      ? 'vs yesterday'
      : presetId === 'yesterday'
        ? 'vs prior day'
        : presetId === '7d'
          ? 'vs prev 7 days'
          : 'vs prev period';
  if (prev === 0 && curr === 0) {
    return { pctText: '0%', tone: 'neutral', dir: 'flat', label: compareLabel };
  }
  const pct = prev > 0 ? Math.round((diff / prev) * 100) : 100;
  return {
    pctText: `${Math.abs(pct)}%`,
    tone: diff > 0 ? 'up' : diff < 0 ? 'down' : 'neutral',
    dir: diff > 0 ? 'up' : diff < 0 ? 'down' : 'flat',
    label: compareLabel
  };
}

function formatTimeShort(date) {
  return date.toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit', hour12: true }).toLowerCase();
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

function GenderSplitBar({ male, female, other = 0, total }) {
  const mPct = pctNum(male, total);
  const fPct = pctNum(female, total);
  const oPct = Math.max(0, 100 - mPct - fPct);
  return (
    <div>
      <div className="op-v2-gender-bar">
        {mPct > 0 && <div className="op-v2-gender-m" style={{ width: `${mPct}%` }} />}
        {fPct > 0 && <div className="op-v2-gender-f" style={{ width: `${fPct}%` }} />}
        {other > 0 && oPct > 0 && <div className="op-v2-gender-o" style={{ width: `${oPct}%` }} />}
      </div>
      <div className="op-v2-gender-legend">
        <span><i className="op-v2-dot m" /> Male {formatCount(male)} ({mPct}%)</span>
        <span><i className="op-v2-dot f" /> Female {formatCount(female)} ({fPct}%)</span>
        {other > 0 && <span><i className="op-v2-dot o" /> Other {formatCount(other)}</span>}
      </div>
    </div>
  );
}

function CollectionSparkline({ dailyTrend = [] }) {
  const values = (dailyTrend || []).map(d => Number(d.netCollection || 0));
  const width = 220;
  const height = 38;
  const padY = 4;

  let linePoints = '';
  let areaPath = '';

  if (values.length >= 2) {
    const min = Math.min(...values);
    const max = Math.max(...values);
    const span = max - min || 1;
    const coords = values.map((v, i) => {
      const x = (i / (values.length - 1)) * width;
      const y = height - padY - ((v - min) / span) * (height - padY * 2);
      return [Number(x.toFixed(1)), Number(y.toFixed(1))];
    });
    linePoints = coords.map(([x, y]) => `${x},${y}`).join(' ');
    areaPath = `M 0,${height} L ${coords.map(([x, y]) => `${x},${y}`).join(' L ')} L ${width},${height} Z`;
  } else {
    const y = values.length === 1 && values[0] > 0 ? 14 : height - 6;
    linePoints = `0,${y} ${width},${y}`;
    areaPath = `M 0,${height} L 0,${y} L ${width},${y} L ${width},${height} Z`;
  }

  return (
    <svg className="op-v2-spark-svg" viewBox={`0 0 ${width} ${height}`} preserveAspectRatio="none" aria-hidden="true">
      <defs>
        <linearGradient id="opV2SparkGrad" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="#0d9488" stopOpacity="0.22" />
          <stop offset="100%" stopColor="#0d9488" stopOpacity="0.01" />
        </linearGradient>
      </defs>
      <path d={areaPath} fill="url(#opV2SparkGrad)" />
      <polyline fill="none" stroke="#0d9488" strokeWidth="1.8" strokeLinejoin="round" strokeLinecap="round" points={linePoints} />
    </svg>
  );
}

export default function OpDashboardScreen({ opDepartments: propDepts = [], onOpenReports }) {
  const { hasPermission } = useAuth();
  const canSelectSource = hasPermission('REPORT_PATIENT_SOURCE');

  const [departments, setDepartments] = useState(propDepts);
  const [doctorSchedules, setDoctorSchedules] = useState([]);
  const [sourceFilter, setSourceFilter] = useState('ALL');
  const [datePreset, setDatePreset] = useState('today');
  const [filters, setFilters] = useState(createInitialFilters);
  const [autoRefresh, setAutoRefresh] = useState(false);
  const [showMoreFilters, setShowMoreFilters] = useState(false);
  const [exportMenuOpen, setExportMenuOpen] = useState(false);
  const exportWrapRef = useRef(null);

  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [lastUpdated, setLastUpdated] = useState('');
  const [activeTab, setActiveTab] = useState('specialization');
  const [sortState, setSortState] = useState({ key: 'totalCount', dir: 'desc' });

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

  useEffect(() => {
    if (!exportMenuOpen) return undefined;
    const onDown = e => {
      if (exportWrapRef.current && !exportWrapRef.current.contains(e.target)) {
        setExportMenuOpen(false);
      }
    };
    const onEsc = e => {
      if (e.key === 'Escape') setExportMenuOpen(false);
    };
    document.addEventListener('mousedown', onDown);
    window.addEventListener('keydown', onEsc);
    return () => {
      document.removeEventListener('mousedown', onDown);
      window.removeEventListener('keydown', onEsc);
    };
  }, [exportMenuOpen]);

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
      setLastUpdated(formatTimeShort(new Date()));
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

  const handleSelectPreset = preset => {
    setDatePreset(preset.id);
    if (preset.id === 'custom') {
      return;
    }
    const today = getTodayIso();
    const fromDate = preset.days ? shiftIsoDate(today, -preset.days) : today;
    const toDate = preset.singleDay ? fromDate : today;
    const nextFilters = { ...filters, fromDate, toDate };
    setFilters(nextFilters);
    loadDashboard(effectiveSource, nextFilters);
  };

  const handlePrimarySelect = e => {
    const { name, value } = e.target;
    const updated = { ...filters, [name]: value };
    if (name === 'specialization') {
      updated.doctor = '';
    }
    setFilters(updated);
    loadDashboard(effectiveSource, updated);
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

  const handleReset = () => {
    const defaults = createInitialFilters();
    setDatePreset('today');
    setSourceFilter('ALL');
    setFilters(defaults);
    loadDashboard('ALL', defaults);
  };

  const extraFilterCount = [
    filters.regType !== 'ALL' ? filters.regType : '',
    filters.unitName,
    filters.patientType,
    filters.feeType,
    filters.caseType,
    canSelectSource && sourceFilter !== 'ALL' ? sourceFilter : ''
  ].filter(Boolean).length;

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
    setExportMenuOpen(false);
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

  const handleTabChange = tabId => {
    setActiveTab(tabId);
    const defaultKeys = {
      specialization: 'totalCount',
      doctor: 'totalCount',
      patientType: 'totalCount',
      caseType: 'totalCount',
      counter: 'netCollection',
      roster: 'todayTotalCount',
      geography: 'visitCount'
    };
    setSortState({ key: defaultKeys[tabId] || 'totalCount', dir: 'desc' });
  };

  const toggleSort = key => {
    setSortState(prev =>
      prev.key === key
        ? { key, dir: prev.dir === 'desc' ? 'asc' : 'desc' }
        : { key, dir: typeof key === 'string' && ['groupKey', 'doctor', 'username', 'doctorName', 'district'].includes(key) ? 'asc' : 'desc' }
    );
  };

  const renderSortIcon = key => {
    if (sortState.key !== key) return <ArrowUpDown size={12} style={{ opacity: 0.4 }} />;
    return sortState.dir === 'asc' ? <ArrowUp size={12} /> : <ArrowDown size={12} />;
  };

  const sortRows = (rows = []) => {
    const list = [...rows];
    const { key, dir } = sortState;
    list.sort((a, b) => {
      const av = a?.[key];
      const bv = b?.[key];
      const aNum = Number(av);
      const bNum = Number(bv);
      let cmp = 0;
      if (av != null && bv != null && !Number.isNaN(aNum) && !Number.isNaN(bNum) && typeof av !== 'string') {
        cmp = aNum - bNum;
      } else {
        cmp = String(av ?? '').localeCompare(String(bv ?? ''), undefined, { numeric: true, sensitivity: 'base' });
      }
      return dir === 'asc' ? cmp : -cmp;
    });
    return list;
  };

  const sortedSpec = useMemo(() => sortRows(dashboard?.specializationBreakdown), [dashboard?.specializationBreakdown, sortState]);
  const sortedDoc = useMemo(() => sortRows(dashboard?.doctorUnitBreakdown), [dashboard?.doctorUnitBreakdown, sortState]);
  const sortedPatType = useMemo(() => sortRows(dashboard?.patientTypeBreakdown), [dashboard?.patientTypeBreakdown, sortState]);
  const sortedCaseType = useMemo(() => sortRows(dashboard?.caseTypeBreakdown), [dashboard?.caseTypeBreakdown, sortState]);
  const sortedCounter = useMemo(() => sortRows(dashboard?.counterBreakdown), [dashboard?.counterBreakdown, sortState]);
  const sortedRoster = useMemo(() => sortRows(dashboard?.todayRosterLoad), [dashboard?.todayRosterLoad, sortState]);
  const sortedGeo = useMemo(() => sortRows(dashboard?.topGeography), [dashboard?.topGeography, sortState]);

  const specPag = usePagination(sortedSpec, 25);
  const docPag = usePagination(sortedDoc, 25);
  const patTypePag = usePagination(sortedPatType, 25);
  const caseTypePag = usePagination(sortedCaseType, 25);
  const counterPag = usePagination(sortedCounter, 25);
  const rosterPag = usePagination(sortedRoster, 25);
  const geoPag = usePagination(sortedGeo, 25);

  const visitDelta = useMemo(
    () => computeDelta(dashboard?.totalCount, dashboard?.previousTotalCount, datePreset),
    [dashboard, datePreset]
  );
  const collectionDelta = useMemo(
    () => computeDelta(dashboard?.netCollection, dashboard?.previousNetCollection, datePreset),
    [dashboard, datePreset]
  );

  const renderGroupTable = (pag, allRows, groupLabel, filterField, groupByKey) => {
    const totalAll = Number(dashboard?.totalCount || 0);
    const sumNewM = allRows.reduce((s, r) => s + Number(r.newMaleCount || 0), 0);
    const sumNewF = allRows.reduce((s, r) => s + Number(r.newFemaleCount || 0), 0);
    const sumNew = allRows.reduce((s, r) => s + Number(r.newCount || 0), 0);
    const sumOldM = allRows.reduce((s, r) => s + Number(r.oldMaleCount || 0), 0);
    const sumOldF = allRows.reduce((s, r) => s + Number(r.oldFemaleCount || 0), 0);
    const sumOld = allRows.reduce((s, r) => s + Number(r.oldCount || 0), 0);
    const sumTotal = allRows.reduce((s, r) => s + Number(r.totalCount || 0), 0);
    const sumNet = allRows.reduce((s, r) => s + Number(r.netCollection || 0), 0);

    return (
      <>
        <div className="op-v2-table-scroll">
          <table className="op-v2-table">
            <thead>
              <tr>
                <th onClick={() => toggleSort('groupKey')}>
                  <span className="op-v2-th-inner">{groupLabel} {renderSortIcon('groupKey')}</span>
                </th>
                <th onClick={() => toggleSort('newMaleCount')}>
                  <span className="op-v2-th-inner">New M {renderSortIcon('newMaleCount')}</span>
                </th>
                <th onClick={() => toggleSort('newFemaleCount')}>
                  <span className="op-v2-th-inner">New F {renderSortIcon('newFemaleCount')}</span>
                </th>
                <th onClick={() => toggleSort('newCount')}>
                  <span className="op-v2-th-inner">New total {renderSortIcon('newCount')}</span>
                </th>
                <th onClick={() => toggleSort('oldMaleCount')}>
                  <span className="op-v2-th-inner">Old M {renderSortIcon('oldMaleCount')}</span>
                </th>
                <th onClick={() => toggleSort('oldFemaleCount')}>
                  <span className="op-v2-th-inner">Old F {renderSortIcon('oldFemaleCount')}</span>
                </th>
                <th onClick={() => toggleSort('oldCount')}>
                  <span className="op-v2-th-inner">Old total {renderSortIcon('oldCount')}</span>
                </th>
                <th onClick={() => toggleSort('totalCount')}>
                  <span className="op-v2-th-inner">Total {renderSortIcon('totalCount')}</span>
                </th>
                <th className="no-sort">Share</th>
                <th onClick={() => toggleSort('netCollection')}>
                  <span className="op-v2-th-inner">Collection {renderSortIcon('netCollection')}</span>
                </th>
              </tr>
            </thead>
            <tbody>
              {pag.pagedItems.length === 0 ? (
                <tr>
                  <td colSpan={10} className="empty-cell">
                    No OP registrations match the current filters.
                  </td>
                </tr>
              ) : (
                pag.pagedItems.map(row => {
                  const share = pctNum(row.totalCount, totalAll);
                  const canDrill = Boolean(onOpenReports) && row.groupKey !== 'Unspecified';
                  return (
                    <tr
                      key={row.groupKey}
                      className={canDrill ? 'clickable' : ''}
                      onClick={() => canDrill && openFilteredReports({ [filterField]: row.groupKey, groupBy: groupByKey })}
                      title={canDrill ? `View detailed report for ${row.groupKey}` : undefined}
                    >
                      <td>{row.groupKey}</td>
                      <td>{formatDashZero(row.newMaleCount)}</td>
                      <td>{formatDashZero(row.newFemaleCount)}</td>
                      <td><b>{formatCount(row.newCount)}</b></td>
                      <td>{formatDashZero(row.oldMaleCount)}</td>
                      <td>{formatDashZero(row.oldFemaleCount)}</td>
                      <td><b>{formatCount(row.oldCount)}</b></td>
                      <td><b>{formatCount(row.totalCount)}</b></td>
                      <td>
                        <div className="op-v2-share-cell">
                          <div className="op-v2-share-track">
                            <div className="op-v2-share-fill" style={{ width: `${Math.max(share > 0 ? 6 : 0, share)}%` }} />
                          </div>
                          <span>{share}%</span>
                        </div>
                      </td>
                      <td>
                        ₹{formatInr(row.netCollection)}
                        {canDrill && <ChevronRight size={14} className="op-v2-chev" />}
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
            {allRows.length > 0 && (
              <tfoot>
                <tr>
                  <td>Total · {allRows.length} rows</td>
                  <td>{formatCount(sumNewM)}</td>
                  <td>{formatCount(sumNewF)}</td>
                  <td>{formatCount(sumNew)}</td>
                  <td>{formatCount(sumOldM)}</td>
                  <td>{formatCount(sumOldF)}</td>
                  <td>{formatCount(sumOld)}</td>
                  <td>{formatCount(sumTotal)}</td>
                  <td>{formatPercent(sumTotal, totalAll)}</td>
                  <td>₹{formatInr(sumNet)}</td>
                </tr>
              </tfoot>
            )}
          </table>
        </div>
        {allRows.length > 25 && (
          <div style={{ padding: '0 16px 12px' }}>
            <PaginationBar {...pag.paginationProps} />
          </div>
        )}
      </>
    );
  };

  const newNet = Number(dashboard?.newNetCollection || 0);
  const oldNet = Number(dashboard?.oldNetCollection || 0);
  const totalNet = Number(dashboard?.netCollection || 0);
  const trendDays = (dashboard?.dailyTrend || []).length || 1;

  return (
    <div className="op-v2-stack">
      {/* Header & Compact Filter Card */}
      <div className="op-v2-card">
        <div className="op-v2-header-top">
          <div className="op-v2-title-group">
            <div className="op-v2-title-icon">
              <LayoutDashboard size={20} />
            </div>
            <div>
              <h2>OP Registration &amp; Collection</h2>
              <p>Patient volume, fee collection and doctor load</p>
            </div>
          </div>

          <div className="op-v2-header-actions">
            {lastUpdated && (
              <span className="op-v2-updated">
                <span className={`op-v2-updated-dot ${autoRefresh ? 'live' : ''}`} />
                Updated {lastUpdated}
              </span>
            )}

            <label className="op-v2-switch" title="Auto-refresh every 30 seconds">
              <input
                type="checkbox"
                checked={autoRefresh}
                onChange={e => setAutoRefresh(e.target.checked)}
              />
              <span className="op-v2-switch-track" />
              <span>Auto-refresh</span>
            </label>

            <button
              type="button"
              className="op-v2-btn"
              onClick={() => loadDashboard(effectiveSource, filters)}
              disabled={loading}
            >
              <RefreshCw size={14} className={loading ? 'spin' : ''} />
              {loading ? 'Refreshing...' : 'Refresh'}
            </button>

            <div className="op-v2-dropdown-wrap" ref={exportWrapRef}>
              <button
                type="button"
                className="op-v2-btn"
                aria-expanded={exportMenuOpen}
                onClick={() => setExportMenuOpen(o => !o)}
              >
                <Download size={14} /> Export <ChevronDown size={13} />
              </button>
              {exportMenuOpen && (
                <div className="op-v2-dropdown" role="menu">
                  <button type="button" disabled={!dashboard} onClick={() => handleExportSummaryPdf('download')}>
                    <FileText size={14} /> Download Summary PDF
                  </button>
                  <button type="button" disabled={!dashboard} onClick={() => handleExportSummaryPdf('print')}>
                    <Printer size={14} /> Print Summary
                  </button>
                  {onOpenReports && (
                    <button
                      type="button"
                      onClick={() => {
                        setExportMenuOpen(false);
                        openFilteredReports();
                      }}
                    >
                      <ExternalLink size={14} /> Open Detailed Reports
                    </button>
                  )}
                </div>
              )}
            </div>
          </div>
        </div>

        <div className="op-v2-filter-row">
          <div className="op-v2-presets" role="group" aria-label="Date range presets">
            {DATE_PRESETS.map(p => (
              <button
                key={p.id}
                type="button"
                className={`op-v2-preset-btn ${datePreset === p.id ? 'active' : ''}`}
                onClick={() => handleSelectPreset(p)}
              >
                {p.id === 'custom' && <CalendarDays size={13} />}
                {p.label}
              </button>
            ))}
          </div>

          <select
            className="op-v2-select"
            name="specialization"
            value={filters.specialization}
            onChange={handlePrimarySelect}
            aria-label="Filter by specialization"
          >
            <option value="">All specializations</option>
            {departments.map(d => (
              <option key={d.id || d.name} value={d.name}>{d.name}</option>
            ))}
          </select>

          <select
            className="op-v2-select"
            name="doctor"
            value={filters.doctor}
            onChange={handlePrimarySelect}
            aria-label="Filter by doctor"
          >
            <option value="">All doctors</option>
            {allDoctors.map(doc => (
              <option key={doc} value={doc}>{doc}</option>
            ))}
          </select>

          <button
            type="button"
            className={`op-v2-btn ${showMoreFilters || extraFilterCount > 0 ? 'active' : ''}`}
            onClick={() => setShowMoreFilters(v => !v)}
          >
            <SlidersHorizontal size={14} />
            More filters
            {extraFilterCount > 0 && <span className="op-v2-filter-badge">{extraFilterCount}</span>}
          </button>
        </div>

        {(datePreset === 'custom' || showMoreFilters) && (
          <form
            className="op-v2-more-panel"
            onSubmit={e => {
              e.preventDefault();
              loadDashboard(effectiveSource, filters);
            }}
          >
            {datePreset === 'custom' && (
              <>
                <div className="field">
                  <label>From Date</label>
                  <DateInput name="fromDate" value={filters.fromDate} onChange={handleFilterChange} />
                </div>
                <div className="field">
                  <label>To Date</label>
                  <DateInput name="toDate" value={filters.toDate} onChange={handleFilterChange} />
                </div>
              </>
            )}

            {showMoreFilters && (
              <>
                <div className="field">
                  <label>Registration Type</label>
                  <select name="regType" value={filters.regType} onChange={handleFilterChange}>
                    <option value="ALL">All (New + Old)</option>
                    <option value="NEW">New Only</option>
                    <option value="OLD">Old / Revisit Only</option>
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
                {canSelectSource && (
                  <div className="field">
                    <label>Patient Source</label>
                    <select
                      value={sourceFilter}
                      onChange={e => {
                        const nextSrc = e.target.value;
                        setSourceFilter(nextSrc);
                        loadDashboard(nextSrc, filters);
                      }}
                    >
                      <option value="ALL">All Patients (Actual + System)</option>
                      <option value="ACTUAL">Actual Patient List</option>
                      <option value="SYSTEM">System Generated List</option>
                    </select>
                  </div>
                )}
              </>
            )}

            <div className="op-v2-more-actions">
              <button type="button" className="op-v2-btn" onClick={handleReset}>
                <RotateCcw size={13} /> Reset
              </button>
              <button type="submit" className="op-v2-btn primary" disabled={loading}>
                <Filter size={13} /> Apply Filters
              </button>
            </div>
          </form>
        )}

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
          {/* 4-Column KPI Row */}
          <div className="op-v2-kpi-grid">
            {/* Card 1: Total Registrations */}
            <div className="op-v2-kpi-card">
              <div>
                <div className="op-v2-kpi-head">
                  <span className="op-v2-kpi-ico"><Users size={14} /></span>
                  <span>Total registrations</span>
                </div>
                <div className="op-v2-kpi-val">{formatCount(dashboard.totalCount)}</div>
                <div className="op-v2-delta-row">
                  {visitDelta ? (
                    <>
                      <span className={`op-v2-delta-pill ${visitDelta.tone}`}>
                        {visitDelta.dir === 'up' ? <TrendingUp size={11} /> : visitDelta.dir === 'down' ? <TrendingDown size={11} /> : null}
                        {visitDelta.pctText}
                      </span>
                      <span className="op-v2-delta-sub">{visitDelta.label}</span>
                    </>
                  ) : (
                    <span className="op-v2-delta-sub">Selected period total</span>
                  )}
                </div>
              </div>
              <div>
                <GenderSplitBar
                  male={dashboard.totalMaleCount}
                  female={dashboard.totalFemaleCount}
                  other={dashboard.totalOtherCount}
                  total={dashboard.totalCount}
                />
                <div className="op-v2-kpi-foot">
                  {formatCount(dashboard.uniquePatientCount)} unique patients
                  {canSelectSource ? ` · Actual ${formatCount(dashboard.actualCount)} / Sys ${formatCount(dashboard.systemCount)}` : ''}
                </div>
              </div>
            </div>

            {/* Card 2: New Registrations */}
            <div className="op-v2-kpi-card">
              <div>
                <div className="op-v2-kpi-head">
                  <span className="op-v2-kpi-ico"><UserPlus size={14} /></span>
                  <span>New · {formatPercent(dashboard.newCount, dashboard.totalCount)} of total</span>
                </div>
                <div className="op-v2-kpi-val">{formatCount(dashboard.newCount)}</div>
                <div className="op-v2-delta-row">
                  <span className="op-v2-delta-sub">First-time OP visits</span>
                </div>
              </div>
              <GenderSplitBar
                male={dashboard.newMaleCount}
                female={dashboard.newFemaleCount}
                other={dashboard.newOtherCount}
                total={dashboard.newCount}
              />
            </div>

            {/* Card 3: Old / Revisit */}
            <div className="op-v2-kpi-card">
              <div>
                <div className="op-v2-kpi-head">
                  <span className="op-v2-kpi-ico"><UserCheck size={14} /></span>
                  <span>Old / revisit · {formatPercent(dashboard.oldCount, dashboard.totalCount)} of total</span>
                </div>
                <div className="op-v2-kpi-val">{formatCount(dashboard.oldCount)}</div>
                <div className="op-v2-delta-row">
                  <span className="op-v2-delta-sub">Follow-up OP visits</span>
                </div>
              </div>
              <GenderSplitBar
                male={dashboard.oldMaleCount}
                female={dashboard.oldFemaleCount}
                other={dashboard.oldOtherCount}
                total={dashboard.oldCount}
              />
            </div>

            {/* Card 4: Total Collection */}
            <div className="op-v2-kpi-card">
              <div>
                <div className="op-v2-kpi-head">
                  <span className="op-v2-kpi-ico">₹</span>
                  <span>Total collection</span>
                </div>
                <div className="op-v2-kpi-val">₹{formatInr(totalNet)}</div>
                <div className="op-v2-delta-row">
                  {collectionDelta ? (
                    <>
                      <span className={`op-v2-delta-pill ${collectionDelta.tone}`}>
                        {collectionDelta.dir === 'up' ? <TrendingUp size={11} /> : collectionDelta.dir === 'down' ? <TrendingDown size={11} /> : null}
                        {collectionDelta.pctText}
                      </span>
                      <span className="op-v2-delta-sub">{collectionDelta.label}</span>
                    </>
                  ) : (
                    <span className="op-v2-delta-sub">Net OP fee collected</span>
                  )}
                </div>
              </div>
              <div>
                <div className="op-v2-coll-split">
                  <div>
                    <small>New</small>
                    <strong>₹{formatInr(newNet)}</strong>
                  </div>
                  <div>
                    <small>Old / revisit</small>
                    <strong>₹{formatInr(oldNet)}</strong>
                  </div>
                </div>
                <div className="op-v2-spark-wrap">
                  <CollectionSparkline dailyTrend={dashboard.dailyTrend} />
                  <div className="op-v2-kpi-foot" style={{ marginTop: 2 }}>
                    Daily trend, {trendDays} {trendDays === 1 ? 'day' : 'days'} · {formatCount(dashboard.paidVisitCount)} paid visits
                  </div>
                </div>
              </div>
            </div>
          </div>

          {/* Special Flags Strip */}
          <div className="op-v2-flags-strip">
            <div className="op-v2-flag-item">
              <span>MLC cases</span>
              <strong>{formatCount(dashboard.mlcCount)}</strong>
              <small>{formatPercent(dashboard.mlcCount, dashboard.totalCount)} of visits</small>
            </div>
            <div className="op-v2-flag-item">
              <span>ABHA linked</span>
              <strong>{formatCount(dashboard.abhaLinkedCount)}</strong>
              <small>{formatPercent(dashboard.abhaLinkedCount, dashboard.totalCount)} coverage</small>
            </div>
            <div className="op-v2-flag-item">
              <span>Aadhaar linked</span>
              <strong>{formatCount(dashboard.aadharLinkedCount)}</strong>
              <small>{formatPercent(dashboard.aadharLinkedCount, dashboard.totalCount)} coverage</small>
            </div>
          </div>

          {/* Categorized Breakdown Table Card */}
          <div className="op-v2-table-card">
            <div className="op-v2-tab-groups">
              <div className="op-v2-tab-group">
                <div className="op-v2-tab-group-label">Clinical</div>
                <div className="op-v2-tab-group-btns">
                  {CLINICAL_TABS.map(t => {
                    const Icon = t.icon;
                    return (
                      <button
                        key={t.id}
                        type="button"
                        className={`op-v2-tab-btn ${activeTab === t.id ? 'active' : ''}`}
                        onClick={() => handleTabChange(t.id)}
                      >
                        <Icon size={14} /> {t.label}
                      </button>
                    );
                  })}
                </div>
              </div>

              <div className="op-v2-tab-group">
                <div className="op-v2-tab-group-label">Operations</div>
                <div className="op-v2-tab-group-btns">
                  {OPERATIONS_TABS.map(t => {
                    const Icon = t.icon;
                    return (
                      <button
                        key={t.id}
                        type="button"
                        className={`op-v2-tab-btn ${activeTab === t.id ? 'active' : ''}`}
                        onClick={() => handleTabChange(t.id)}
                      >
                        <Icon size={14} /> {t.label}
                      </button>
                    );
                  })}
                </div>
              </div>
            </div>

            {activeTab === 'specialization' && renderGroupTable(specPag, sortedSpec, 'Specialization', 'specialization', 'specialization')}
            {activeTab === 'patientType' && renderGroupTable(patTypePag, sortedPatType, 'Patient Type', 'patientType', 'patientType')}
            {activeTab === 'caseType' && renderGroupTable(caseTypePag, sortedCaseType, 'Case Type', 'caseType', 'caseType')}

            {activeTab === 'doctor' && (
              <>
                <div className="op-v2-table-scroll">
                  <table className="op-v2-table">
                    <thead>
                      <tr>
                        <th onClick={() => toggleSort('doctor')}><span className="op-v2-th-inner">Doctor {renderSortIcon('doctor')}</span></th>
                        <th onClick={() => toggleSort('specialization')}><span className="op-v2-th-inner">Specialization {renderSortIcon('specialization')}</span></th>
                        <th onClick={() => toggleSort('unitName')}><span className="op-v2-th-inner">Unit {renderSortIcon('unitName')}</span></th>
                        <th onClick={() => toggleSort('newCount')}><span className="op-v2-th-inner">New {renderSortIcon('newCount')}</span></th>
                        <th onClick={() => toggleSort('oldCount')}><span className="op-v2-th-inner">Old {renderSortIcon('oldCount')}</span></th>
                        <th onClick={() => toggleSort('totalCount')}><span className="op-v2-th-inner">Total {renderSortIcon('totalCount')}</span></th>
                        <th className="no-sort">Share</th>
                        <th onClick={() => toggleSort('netCollection')}><span className="op-v2-th-inner">Collection {renderSortIcon('netCollection')}</span></th>
                      </tr>
                    </thead>
                    <tbody>
                      {docPag.pagedItems.length === 0 ? (
                        <tr><td colSpan={8} className="empty-cell">No doctor consultations match the current filters.</td></tr>
                      ) : (
                        docPag.pagedItems.map((row, idx) => {
                          const share = pctNum(row.totalCount, dashboard.totalCount);
                          const canDrill = Boolean(onOpenReports) && row.doctor !== 'Unspecified';
                          return (
                            <tr
                              key={`${row.doctor}-${row.specialization}-${row.unitName}-${idx}`}
                              className={canDrill ? 'clickable' : ''}
                              onClick={() => canDrill && openFilteredReports({
                                doctor: row.doctor,
                                specialization: row.specialization !== 'Unspecified' ? row.specialization : '',
                                unitName: row.unitName !== 'Unspecified' ? row.unitName : '',
                                groupBy: 'doctor'
                              })}
                            >
                              <td>{row.doctor}</td>
                              <td style={{ textAlign: 'left', color: '#475569' }}>{row.specialization}</td>
                              <td style={{ textAlign: 'left', color: '#475569' }}>{row.unitName}</td>
                              <td>{formatDashZero(row.newCount)}</td>
                              <td>{formatDashZero(row.oldCount)}</td>
                              <td><b>{formatCount(row.totalCount)}</b></td>
                              <td>
                                <div className="op-v2-share-cell">
                                  <div className="op-v2-share-track">
                                    <div className="op-v2-share-fill" style={{ width: `${Math.max(share > 0 ? 6 : 0, share)}%` }} />
                                  </div>
                                  <span>{share}%</span>
                                </div>
                              </td>
                              <td>
                                ₹{formatInr(row.netCollection)}
                                {canDrill && <ChevronRight size={14} className="op-v2-chev" />}
                              </td>
                            </tr>
                          );
                        })
                      )}
                    </tbody>
                    {sortedDoc.length > 0 && (
                      <tfoot>
                        <tr>
                          <td colSpan={3}>Total · {sortedDoc.length} rows</td>
                          <td>{formatCount(sortedDoc.reduce((s, r) => s + Number(r.newCount || 0), 0))}</td>
                          <td>{formatCount(sortedDoc.reduce((s, r) => s + Number(r.oldCount || 0), 0))}</td>
                          <td>{formatCount(sortedDoc.reduce((s, r) => s + Number(r.totalCount || 0), 0))}</td>
                          <td>{formatPercent(sortedDoc.reduce((s, r) => s + Number(r.totalCount || 0), 0), dashboard.totalCount)}</td>
                          <td>₹{formatInr(sortedDoc.reduce((s, r) => s + Number(r.netCollection || 0), 0))}</td>
                        </tr>
                      </tfoot>
                    )}
                  </table>
                </div>
                {sortedDoc.length > 25 && (
                  <div style={{ padding: '0 16px 12px' }}>
                    <PaginationBar {...docPag.paginationProps} />
                  </div>
                )}
              </>
            )}

            {activeTab === 'counter' && (
              <>
                <div className="op-v2-table-scroll">
                  <table className="op-v2-table">
                    <thead>
                      <tr>
                        <th onClick={() => toggleSort('username')}><span className="op-v2-th-inner">Counter / User {renderSortIcon('username')}</span></th>
                        <th onClick={() => toggleSort('newCount')}><span className="op-v2-th-inner">New {renderSortIcon('newCount')}</span></th>
                        <th onClick={() => toggleSort('oldCount')}><span className="op-v2-th-inner">Old {renderSortIcon('oldCount')}</span></th>
                        <th onClick={() => toggleSort('totalCount')}><span className="op-v2-th-inner">Total {renderSortIcon('totalCount')}</span></th>
                        <th onClick={() => toggleSort('cashCollection')}><span className="op-v2-th-inner">Cash Net {renderSortIcon('cashCollection')}</span></th>
                        <th onClick={() => toggleSort('nonCashCollection')}><span className="op-v2-th-inner">Non-Cash Net {renderSortIcon('nonCashCollection')}</span></th>
                        <th onClick={() => toggleSort('charity')}><span className="op-v2-th-inner">Charity {renderSortIcon('charity')}</span></th>
                        <th onClick={() => toggleSort('netCollection')}><span className="op-v2-th-inner">Net Collection {renderSortIcon('netCollection')}</span></th>
                      </tr>
                    </thead>
                    <tbody>
                      {counterPag.pagedItems.length === 0 ? (
                        <tr><td colSpan={8} className="empty-cell">No counter activity found for the selected filters.</td></tr>
                      ) : (
                        counterPag.pagedItems.map(row => (
                          <tr key={row.username}>
                            <td>{row.username}</td>
                            <td>{formatDashZero(row.newCount)}</td>
                            <td>{formatDashZero(row.oldCount)}</td>
                            <td><b>{formatCount(row.totalCount)}</b></td>
                            <td>₹{formatInr(row.cashCollection)}</td>
                            <td>₹{formatInr(row.nonCashCollection)}</td>
                            <td>₹{formatInr(row.charity)}</td>
                            <td><b>₹{formatInr(row.netCollection)}</b></td>
                          </tr>
                        ))
                      )}
                    </tbody>
                    {sortedCounter.length > 0 && (
                      <tfoot>
                        <tr>
                          <td>Total · {sortedCounter.length} counters</td>
                          <td>{formatCount(sortedCounter.reduce((s, r) => s + Number(r.newCount || 0), 0))}</td>
                          <td>{formatCount(sortedCounter.reduce((s, r) => s + Number(r.oldCount || 0), 0))}</td>
                          <td>{formatCount(sortedCounter.reduce((s, r) => s + Number(r.totalCount || 0), 0))}</td>
                          <td>₹{formatInr(sortedCounter.reduce((s, r) => s + Number(r.cashCollection || 0), 0))}</td>
                          <td>₹{formatInr(sortedCounter.reduce((s, r) => s + Number(r.nonCashCollection || 0), 0))}</td>
                          <td>₹{formatInr(sortedCounter.reduce((s, r) => s + Number(r.charity || 0), 0))}</td>
                          <td>₹{formatInr(sortedCounter.reduce((s, r) => s + Number(r.netCollection || 0), 0))}</td>
                        </tr>
                      </tfoot>
                    )}
                  </table>
                </div>
                {sortedCounter.length > 25 && (
                  <div style={{ padding: '0 16px 12px' }}>
                    <PaginationBar {...counterPag.paginationProps} />
                  </div>
                )}
              </>
            )}

            {activeTab === 'roster' && (
              <>
                <div className="op-v2-table-scroll">
                  <table className="op-v2-table">
                    <thead>
                      <tr>
                        <th onClick={() => toggleSort('doctorName')}><span className="op-v2-th-inner">Rostered Doctor {renderSortIcon('doctorName')}</span></th>
                        <th onClick={() => toggleSort('specialization')}><span className="op-v2-th-inner">Specialization {renderSortIcon('specialization')}</span></th>
                        <th onClick={() => toggleSort('unitName')}><span className="op-v2-th-inner">Unit {renderSortIcon('unitName')}</span></th>
                        <th onClick={() => toggleSort('scheduledFee')}><span className="op-v2-th-inner">Fee {renderSortIcon('scheduledFee')}</span></th>
                        <th onClick={() => toggleSort('todayNewCount')}><span className="op-v2-th-inner">Today New {renderSortIcon('todayNewCount')}</span></th>
                        <th onClick={() => toggleSort('todayOldCount')}><span className="op-v2-th-inner">Today Old {renderSortIcon('todayOldCount')}</span></th>
                        <th onClick={() => toggleSort('todayTotalCount')}><span className="op-v2-th-inner">Today Total {renderSortIcon('todayTotalCount')}</span></th>
                        <th onClick={() => toggleSort('todayNetCollection')}><span className="op-v2-th-inner">Today Collection {renderSortIcon('todayNetCollection')}</span></th>
                      </tr>
                    </thead>
                    <tbody>
                      {rosterPag.pagedItems.length === 0 ? (
                        <tr><td colSpan={8} className="empty-cell">No active doctor schedules found for today.</td></tr>
                      ) : (
                        rosterPag.pagedItems.map((row, idx) => (
                          <tr key={`${row.specialization}-${row.doctorName}-${row.unitName}-${idx}`}>
                            <td>{row.doctorName}</td>
                            <td style={{ textAlign: 'left', color: '#475569' }}>{row.specialization}</td>
                            <td style={{ textAlign: 'left', color: '#475569' }}>{row.unitName}</td>
                            <td>₹{formatInr(row.scheduledFee)}</td>
                            <td>{formatDashZero(row.todayNewCount)}</td>
                            <td>{formatDashZero(row.todayOldCount)}</td>
                            <td>
                              <span className={`pill ${row.todayTotalCount === 0 ? 'warn' : ''}`}>
                                {formatCount(row.todayTotalCount)}
                              </span>
                            </td>
                            <td><b>₹{formatInr(row.todayNetCollection)}</b></td>
                          </tr>
                        ))
                      )}
                    </tbody>
                    {sortedRoster.length > 0 && (
                      <tfoot>
                        <tr>
                          <td colSpan={4}>Total · {sortedRoster.length} rostered</td>
                          <td>{formatCount(sortedRoster.reduce((s, r) => s + Number(r.todayNewCount || 0), 0))}</td>
                          <td>{formatCount(sortedRoster.reduce((s, r) => s + Number(r.todayOldCount || 0), 0))}</td>
                          <td>{formatCount(sortedRoster.reduce((s, r) => s + Number(r.todayTotalCount || 0), 0))}</td>
                          <td>₹{formatInr(sortedRoster.reduce((s, r) => s + Number(r.todayNetCollection || 0), 0))}</td>
                        </tr>
                      </tfoot>
                    )}
                  </table>
                </div>
                {sortedRoster.length > 25 && (
                  <div style={{ padding: '0 16px 12px' }}>
                    <PaginationBar {...rosterPag.paginationProps} />
                  </div>
                )}
              </>
            )}

            {activeTab === 'geography' && (
              <>
                <div className="op-v2-table-scroll">
                  <table className="op-v2-table">
                    <thead>
                      <tr>
                        <th onClick={() => toggleSort('district')}><span className="op-v2-th-inner">District / City {renderSortIcon('district')}</span></th>
                        <th onClick={() => toggleSort('mandal')}><span className="op-v2-th-inner">Mandal {renderSortIcon('mandal')}</span></th>
                        <th onClick={() => toggleSort('village')}><span className="op-v2-th-inner">Village {renderSortIcon('village')}</span></th>
                        <th onClick={() => toggleSort('visitCount')}><span className="op-v2-th-inner">OP Visits {renderSortIcon('visitCount')}</span></th>
                        <th onClick={() => toggleSort('uniquePatients')}><span className="op-v2-th-inner">Unique Patients {renderSortIcon('uniquePatients')}</span></th>
                        <th className="no-sort">Share</th>
                        <th onClick={() => toggleSort('netCollection')}><span className="op-v2-th-inner">Collection {renderSortIcon('netCollection')}</span></th>
                      </tr>
                    </thead>
                    <tbody>
                      {geoPag.pagedItems.length === 0 ? (
                        <tr><td colSpan={7} className="empty-cell">No geographic data available for the selected filters.</td></tr>
                      ) : (
                        geoPag.pagedItems.map((row, idx) => {
                          const share = pctNum(row.visitCount, dashboard.totalCount);
                          return (
                            <tr key={`${row.district}-${row.mandal}-${row.village}-${idx}`}>
                              <td>{row.district}</td>
                              <td style={{ textAlign: 'left', color: '#475569' }}>{row.mandal}</td>
                              <td style={{ textAlign: 'left', color: '#475569' }}>{row.village}</td>
                              <td><b>{formatCount(row.visitCount)}</b></td>
                              <td>{formatCount(row.uniquePatients)}</td>
                              <td>
                                <div className="op-v2-share-cell">
                                  <div className="op-v2-share-track">
                                    <div className="op-v2-share-fill" style={{ width: `${Math.max(share > 0 ? 6 : 0, share)}%` }} />
                                  </div>
                                  <span>{share}%</span>
                                </div>
                              </td>
                              <td><b>₹{formatInr(row.netCollection)}</b></td>
                            </tr>
                          );
                        })
                      )}
                    </tbody>
                    {sortedGeo.length > 0 && (
                      <tfoot>
                        <tr>
                          <td colSpan={3}>Total · {sortedGeo.length} locations</td>
                          <td>{formatCount(sortedGeo.reduce((s, r) => s + Number(r.visitCount || 0), 0))}</td>
                          <td>{formatCount(sortedGeo.reduce((s, r) => s + Number(r.uniquePatients || 0), 0))}</td>
                          <td>{formatPercent(sortedGeo.reduce((s, r) => s + Number(r.visitCount || 0), 0), dashboard.totalCount)}</td>
                          <td>₹{formatInr(sortedGeo.reduce((s, r) => s + Number(r.netCollection || 0), 0))}</td>
                        </tr>
                      </tfoot>
                    )}
                  </table>
                </div>
                {sortedGeo.length > 25 && (
                  <div style={{ padding: '0 16px 12px' }}>
                    <PaginationBar {...geoPag.paginationProps} />
                  </div>
                )}
              </>
            )}
          </div>
        </>
      )}
    </div>
  );
}
