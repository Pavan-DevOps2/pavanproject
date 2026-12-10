import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Activity,
  AlertTriangle,
  BarChart3,
  CheckCircle2,
  Clock,
  FlaskConical,
  LayoutDashboard,
  Microscope,
  PhoneCall,
  RefreshCw,
  RotateCcw,
  Send,
  ShieldAlert,
  Siren,
  TestTube2,
  Timer,
  X
} from 'lucide-react';
import { getLabDashboard, recordLabCriticalNotify } from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import PaginationBar, { usePagination } from './PaginationBar';
import { extractErrorMessage, getTodayIso, scrollElementIntoView } from './opUtils';

function formatDateTimeShort(dt) {
  if (!dt) return '—';
  return String(dt).replace('T', ' ').slice(0, 16);
}

export default function LabDashboardScreen({ onOpenOrder }) {
  const { user, hasAnyPermission } = useAuth();
  const canNotifyCritical = hasAnyPermission('LAB_WORKBENCH', 'LAB_VERIFY');
  const actorName = user?.fullName || user?.username || 'Lab Staff';

  const today = getTodayIso();
  const [fromDate, setFromDate] = useState(today);
  const [toDate, setToDate] = useState(today);
  const [encounterType, setEncounterType] = useState('');
  const [department, setDepartment] = useState('');
  const [sampleType, setSampleType] = useState('');
  const [autoRefresh, setAutoRefresh] = useState(false);

  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const [lastUpdated, setLastUpdated] = useState('');

  const [activeKpi, setActiveKpi] = useState(null);
  const [orderScopeFilter, setOrderScopeFilter] = useState('ALL');
  const [statOrOverdueFilter, setStatOrOverdueFilter] = useState('stat');
  const [rejOrOutFilter, setRejOrOutFilter] = useState('rejected');
  const detailRef = useRef(null);

  // Inline critical value call-back notification form state
  const [notifyTarget, setNotifyTarget] = useState(null);
  const [notifyTo, setNotifyTo] = useState('');
  const [notifyNote, setNotifyNote] = useState('');
  const [notifyBusy, setNotifyBusy] = useState(false);
  const [notifyFeedback, setNotifyFeedback] = useState('');

  const loadDashboard = async (
    f = fromDate,
    t = toDate,
    enc = encounterType,
    dept = department,
    samp = sampleType
  ) => {
    setLoading(true);
    setError('');
    try {
      const res = await getLabDashboard({
        fromDate: f || undefined,
        toDate: t || undefined,
        encounterType: enc || undefined,
        department: dept || undefined,
        sampleType: samp || undefined
      });
      setDashboard(res.data);
      setLastUpdated(new Date().toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', second: '2-digit' }));
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load laboratory dashboard.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, []);

  useEffect(() => {
    if (!autoRefresh) return undefined;
    const timer = setInterval(() => {
      loadDashboard(fromDate, toDate, encounterType, department, sampleType);
    }, 30000);
    return () => clearInterval(timer);
  }, [autoRefresh, fromDate, toDate, encounterType, department, sampleType]);

  const handleResetFilters = () => {
    const t = getTodayIso();
    setFromDate(t);
    setToDate(t);
    setEncounterType('');
    setDepartment('');
    setSampleType('');
    loadDashboard(t, t, '', '', '');
  };

  const handleSelectKpi = kpiKey => {
    if (activeKpi === kpiKey) {
      setActiveKpi(null);
      return;
    }
    if (kpiKey === 'totalOrders') setOrderScopeFilter('ALL');
    if (kpiKey === 'statOverdue') {
      setStatOrOverdueFilter((dashboard?.statPendingTests || 0) > 0 ? 'stat' : 'overdue');
    }
    if (kpiKey === 'rejectedOutsourced') {
      setRejOrOutFilter((dashboard?.rejectedSamplesCount || 0) > 0 ? 'rejected' : 'outsourced');
    }
    setActiveKpi(kpiKey);
    requestAnimationFrame(() => {
      if (detailRef.current) scrollElementIntoView(detailRef.current, 'start');
    });
  };

  const filteredDetailOrders = useMemo(() => {
    const pool = dashboard?.orders || [];
    if (!activeKpi) return [];
    if (activeKpi === 'totalOrders') {
      if (orderScopeFilter === 'ALL') return pool;
      return pool.filter(o => o.encounterType === orderScopeFilter);
    }
    if (activeKpi === 'pendingCollection') {
      return pool.filter(o => o.hasPendingCollection);
    }
    if (activeKpi === 'collectedInLab') {
      return pool.filter(o => o.hasCollected);
    }
    if (activeKpi === 'pendingVerify') {
      return pool.filter(o => o.hasEntered);
    }
    if (activeKpi === 'verified') {
      return pool.filter(o => o.hasVerified);
    }
    if (activeKpi === 'statOverdue') {
      if (statOrOverdueFilter === 'overdue') return pool.filter(o => o.hasOverdueTat);
      return pool.filter(o => o.priority === 'STAT' && (o.hasPendingCollection || o.hasCollected || o.hasEntered));
    }
    if (activeKpi === 'criticalAlerts') {
      return pool.filter(o => o.hasCriticalValue);
    }
    if (activeKpi === 'rejectedOutsourced') {
      if (rejOrOutFilter === 'outsourced') return pool.filter(o => o.hasOutsourced);
      return pool.filter(o => o.hasRejectedSample);
    }
    return [];
  }, [activeKpi, dashboard, orderScopeFilter, statOrOverdueFilter, rejOrOutFilter]);

  const detailOrdersPag = usePagination(filteredDetailOrders, 10);
  const urgentPag = usePagination(dashboard?.urgentQueue || [], 8);
  const criticalPag = usePagination(dashboard?.criticalAlerts || [], 8);

  const kpiMeta = {
    totalOrders: {
      title: `Laboratory Orders (${filteredDetailOrders.length})`,
      subtitle: 'All OP and IP laboratory orders matching the selected date and department filters.'
    },
    pendingCollection: {
      title: `Pending Sample Collection (${filteredDetailOrders.length})`,
      subtitle: 'Orders with investigations awaiting phlebotomy specimen collection or redraw.'
    },
    collectedInLab: {
      title: `In-Lab / Pending Result Entry (${filteredDetailOrders.length})`,
      subtitle: 'Orders with collected specimens queued for analyzer or technician result entry.'
    },
    pendingVerify: {
      title: `Pending Pathologist Verification (${filteredDetailOrders.length})`,
      subtitle: 'Orders with entered results awaiting pathologist sign-off.'
    },
    verified: {
      title: `Verified Laboratory Reports (${filteredDetailOrders.length})`,
      subtitle: 'Orders with finalized, verified investigation reports ready for printing.'
    },
    statOverdue: {
      title: `STAT Pending & Overdue TAT Orders (${filteredDetailOrders.length})`,
      subtitle: 'Urgent STAT orders or tests exceeding expected test turnaround time (TAT).'
    },
    criticalAlerts: {
      title: `Critical Value Orders (${filteredDetailOrders.length})`,
      subtitle: 'Orders containing CRITICAL_LOW or CRITICAL_HIGH parameter flags.'
    },
    rejectedOutsourced: {
      title: `Rejected Samples & Outsourced Orders (${filteredDetailOrders.length})`,
      subtitle: 'Specimens flagged for redraw or send-out reference lab investigations.'
    }
  };

  const deptTotals = useMemo(() => {
    const rows = dashboard?.departmentMatrix || [];
    return rows.reduce(
      (acc, r) => ({
        pending: acc.pending + (r.pendingCount || 0),
        collected: acc.collected + (r.collectedCount || 0),
        entered: acc.entered + (r.enteredCount || 0),
        verified: acc.verified + (r.verifiedCount || 0),
        statPending: acc.statPending + (r.statPendingCount || 0),
        overdue: acc.overdue + (r.overdueTatCount || 0),
        total: acc.total + (r.totalCount || 0)
      }),
      { pending: 0, collected: 0, entered: 0, verified: 0, statPending: 0, overdue: 0, total: 0 }
    );
  }, [dashboard]);

  const hourlyStats = useMemo(() => {
    const rows = dashboard?.hourlyLoad || [];
    const maxTests = Math.max(1, ...rows.map(r => r.testsCount || 0));
    let peakHour = null;
    for (const r of rows) {
      if ((r.testsCount || 0) > 0 && (!peakHour || r.testsCount > peakHour.testsCount)) {
        peakHour = r;
      }
    }
    return { rows, maxTests, peakHour };
  }, [dashboard]);

  const tatStageSummary = useMemo(() => {
    const t = dashboard?.tatBreakdown;
    if (!t) return null;
    const c1 = t.avgOrderToCollectMinutes || 0;
    const c2 = t.avgCollectToEnterMinutes || 0;
    const c3 = t.avgEnterToVerifyMinutes || 0;
    const sum = Math.max(1, c1 + c2 + c3);
    return {
      ...t,
      pctCollect: Math.round((c1 / sum) * 100),
      pctEnter: Math.round((c2 / sum) * 100),
      pctVerify: Math.max(0, 100 - Math.round((c1 / sum) * 100) - Math.round((c2 / sum) * 100))
    };
  }, [dashboard]);

  const openNotifyModal = row => {
    setNotifyTarget(row);
    setNotifyTo(row.criticalNotifiedTo || row.orderingDoctor || '');
    setNotifyNote(row.criticalNotificationNote || '');
    setNotifyFeedback('');
  };

  const handleSaveNotify = async e => {
    e.preventDefault();
    if (!notifyTarget || !notifyTo.trim()) return;
    setNotifyBusy(true);
    setNotifyFeedback('');
    try {
      await recordLabCriticalNotify(notifyTarget.orderTestId, {
        notifiedTo: notifyTo.trim(),
        note: notifyNote.trim() || null,
        notifiedBy: actorName
      });
      setNotifyTarget(null);
      setNotifyFeedback('Critical value notification logged.');
      await loadDashboard();
    } catch (err) {
      setNotifyFeedback(extractErrorMessage(err, 'Failed to record critical notification.'));
    } finally {
      setNotifyBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><LayoutDashboard size={18} /></div>
          <div className="section-heading-row" style={{ flex: 1 }}>
            <div>
              <h2>Central Laboratory Live Dashboard</h2>
              <p>
                Real-time phlebotomy queues, department workload matrix, stage-wise TAT analytics, critical call-back alerts, and sample rejection tracking.
                {lastUpdated ? ` · Updated ${lastUpdated}` : ''}
              </p>
            </div>
            <div className="actions">
              <label className="check-pill" style={{ background: '#f8fafc', border: '1px solid #cbd5e1', borderRadius: 7, padding: '6px 10px' }}>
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
                onClick={() => loadDashboard()}
                disabled={loading}
              >
                <RefreshCw size={14} /> {loading ? 'Refreshing...' : 'Refresh'}
              </button>
            </div>
          </div>
        </div>

        <div className="five-col-grid" style={{ marginBottom: 14 }}>
          <div className="field">
            <label>From Date</label>
            <DateInput value={fromDate} onChange={setFromDate} />
          </div>
          <div className="field">
            <label>To Date</label>
            <DateInput value={toDate} onChange={setToDate} />
          </div>
          <div className="field">
            <label>Encounter Scope</label>
            <select value={encounterType} onChange={e => setEncounterType(e.target.value)}>
              <option value="">All (OP + IP)</option>
              <option value="OP">OP Laboratory</option>
              <option value="IP">IP Laboratory</option>
            </select>
          </div>
          <div className="field">
            <label>Lab Department</label>
            <select value={department} onChange={e => setDepartment(e.target.value)}>
              <option value="">All Departments</option>
              {(dashboard?.availableDepartments || []).map(d => (
                <option key={d} value={d}>{d}</option>
              ))}
            </select>
          </div>
          <div className="field">
            <label>Sample Type</label>
            <select value={sampleType} onChange={e => setSampleType(e.target.value)}>
              <option value="">All Sample Types</option>
              {(dashboard?.availableSampleTypes || []).map(s => (
                <option key={s} value={s}>{s}</option>
              ))}
            </select>
          </div>
        </div>

        <div className="form-actions" style={{ marginBottom: 18, paddingTop: 12 }}>
          <button type="button" className="btn light btn-sm" onClick={handleResetFilters}>
            <RotateCcw size={13} /> Reset to Today
          </button>
          <button type="button" className="btn primary btn-sm" onClick={() => loadDashboard()} disabled={loading}>
            Apply Dashboard Filters
          </button>
        </div>

        {error && (
          <div className="notice error">
            <span>{error}</span>
            <button type="button" className="notice-close" onClick={() => setError('')} aria-label="Dismiss message">
              ×
            </button>
          </div>
        )}

        {notifyFeedback && (
          <div className="notice success">
            <span>{notifyFeedback}</span>
            <button type="button" className="notice-close" onClick={() => setNotifyFeedback('')} aria-label="Dismiss message">
              ×
            </button>
          </div>
        )}

        {dashboard && (
          <div className="stats lab-kpi-grid">
            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'totalOrders' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('totalOrders')}
            >
              <div className="stat-icon blue"><FlaskConical /></div>
              <div>
                <small>Total Orders (OP / IP)</small>
                <strong>{dashboard.totalOrders} ({dashboard.opOrders} / {dashboard.ipOrders})</strong>
                <small style={{ marginTop: 2 }}>{dashboard.totalTests} Investigations</small>
              </div>
            </button>

            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'pendingCollection' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('pendingCollection')}
            >
              <div className="stat-icon" style={{ background: '#fef3c7', color: '#b45309' }}><TestTube2 /></div>
              <div>
                <small>Pending Sample Collection</small>
                <strong>{dashboard.pendingCollectionCount} Tests</strong>
                <small style={{ marginTop: 2 }}>Phlebotomy queue</small>
              </div>
            </button>

            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'collectedInLab' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('collectedInLab')}
            >
              <div className="stat-icon teal"><Microscope /></div>
              <div>
                <small>In-Lab / Pending Entry</small>
                <strong>{dashboard.collectedInLabCount} Tests</strong>
                <small style={{ marginTop: 2 }}>Collected &amp; processing</small>
              </div>
            </button>

            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'pendingVerify' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('pendingVerify')}
            >
              <div className="stat-icon purple"><Clock /></div>
              <div>
                <small>Pending Verification</small>
                <strong>{dashboard.pendingVerifyCount} Tests</strong>
                <small style={{ marginTop: 2 }}>Awaiting pathologist sign-off</small>
              </div>
            </button>

            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'verified' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('verified')}
            >
              <div className="stat-icon green"><CheckCircle2 /></div>
              <div>
                <small>Verified Reports</small>
                <strong>{dashboard.verifiedCount} Tests</strong>
                <small style={{ marginTop: 2 }}>Ready for delivery / print</small>
              </div>
            </button>

            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'statOverdue' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('statOverdue')}
            >
              <div className="stat-icon" style={{ background: '#ffedd5', color: '#c2410c' }}><Siren /></div>
              <div>
                <small>STAT Pending / Overdue TAT</small>
                <strong>{dashboard.statPendingTests} / {dashboard.overdueTatCount}</strong>
                <small style={{ marginTop: 2 }}>{dashboard.statOrders} total STAT orders</small>
              </div>
            </button>

            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'criticalAlerts' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('criticalAlerts')}
            >
              <div className="stat-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}><ShieldAlert /></div>
              <div>
                <small>Critical Value Alerts</small>
                <strong>{dashboard.criticalAlertsCount} Tests</strong>
                <small style={{ marginTop: 2, color: dashboard.criticalUnnotifiedCount > 0 ? '#b91c1c' : '#475569' }}>
                  {dashboard.criticalUnnotifiedCount} call-back pending
                </small>
              </div>
            </button>

            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'rejectedOutsourced' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('rejectedOutsourced')}
            >
              <div className="stat-icon" style={{ background: '#f1f5f9', color: '#334155' }}><RotateCcw /></div>
              <div>
                <small>Rejected / Outsourced</small>
                <strong>{dashboard.rejectedSamplesCount} / {dashboard.outsourcedCount}</strong>
                <small style={{ marginTop: 2 }}>{dashboard.totalRedrawsCount} redraws total</small>
              </div>
            </button>
          </div>
        )}
      </div>

      {dashboard && activeKpi && (
        <div ref={detailRef} className="card search-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><FlaskConical size={18} /></div>
            <div className="section-heading-row">
              <div>
                <h2>{kpiMeta[activeKpi]?.title}</h2>
                <p>{kpiMeta[activeKpi]?.subtitle}</p>
              </div>
              <button type="button" className="btn light btn-sm" onClick={() => setActiveKpi(null)}>
                <X size={14} /> Close
              </button>
            </div>
          </div>

          {activeKpi === 'totalOrders' && (
            <div className="actions" style={{ marginBottom: 14 }}>
              {['ALL', 'OP', 'IP'].map(sc => (
                <button
                  key={sc}
                  type="button"
                  className={`btn btn-sm ${orderScopeFilter === sc ? 'primary' : 'outline'}`}
                  onClick={() => setOrderScopeFilter(sc)}
                >
                  {sc === 'ALL' ? `All (${dashboard.totalOrders})` : sc === 'OP' ? `OP (${dashboard.opOrders})` : `IP (${dashboard.ipOrders})`}
                </button>
              ))}
            </div>
          )}

          {activeKpi === 'statOverdue' && (
            <div className="actions" style={{ marginBottom: 14 }}>
              <button
                type="button"
                className={`btn btn-sm ${statOrOverdueFilter === 'stat' ? 'primary' : 'outline'}`}
                onClick={() => setStatOrOverdueFilter('stat')}
              >
                STAT Pending ({dashboard.statPendingTests})
              </button>
              <button
                type="button"
                className={`btn btn-sm ${statOrOverdueFilter === 'overdue' ? 'primary' : 'outline'}`}
                onClick={() => setStatOrOverdueFilter('overdue')}
              >
                Overdue TAT ({dashboard.overdueTatCount})
              </button>
            </div>
          )}

          {activeKpi === 'rejectedOutsourced' && (
            <div className="actions" style={{ marginBottom: 14 }}>
              <button
                type="button"
                className={`btn btn-sm ${rejOrOutFilter === 'rejected' ? 'primary' : 'outline'}`}
                onClick={() => setRejOrOutFilter('rejected')}
              >
                Rejected / Redraw ({dashboard.rejectedSamplesCount})
              </button>
              <button
                type="button"
                className={`btn btn-sm ${rejOrOutFilter === 'outsourced' ? 'primary' : 'outline'}`}
                onClick={() => setRejOrOutFilter('outsourced')}
              >
                Outsourced ({dashboard.outsourcedCount})
              </button>
            </div>
          )}

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Order / Date</th>
                  <th>Patient / UHID</th>
                  <th>Encounter / Ward</th>
                  <th>Investigations &amp; Barcodes</th>
                  <th>Priority / Flags</th>
                  <th>Status</th>
                  {onOpenOrder && <th>Action</th>}
                </tr>
              </thead>
              <tbody>
                {detailOrdersPag.pagedItems.length === 0 ? (
                  <tr><td colSpan={onOpenOrder ? 7 : 6} className="empty">No matching laboratory orders found.</td></tr>
                ) : detailOrdersPag.pagedItems.map(o => (
                  <tr key={o.id}>
                    <td>
                      <b>{o.labOrderNo}</b>
                      <small>{formatDateTimeShort(o.orderDateTime)}</small>
                    </td>
                    <td>
                      <b>{o.patientName}</b>
                      <small>{o.pmrn}</small>
                    </td>
                    <td>
                      <span className="badge locked-badge">{o.encounterType}</span>
                      <small>{o.visitRef}{o.wardBed && o.wardBed !== '-' ? ` · ${o.wardBed}` : ''}</small>
                    </td>
                    <td style={{ whiteSpace: 'normal' }}>
                      <b>{o.testNames}</b>
                      <small>{o.departmentNames} · {o.sampleBarcodes}</small>
                    </td>
                    <td>
                      {o.priority === 'STAT' && (
                        <span className="badge" style={{ background: '#fee2e2', color: '#b91c1c' }}>STAT</span>
                      )}{' '}
                      {o.hasCriticalValue && (
                        <span className="badge" style={{ background: '#fee2e2', color: '#991b1b' }}>CRITICAL</span>
                      )}{' '}
                      {o.hasOverdueTat && (
                        <span className="badge source-system">OVERDUE TAT</span>
                      )}{' '}
                      {o.hasRejectedSample && (
                        <span className="badge" style={{ background: '#fef3c7', color: '#92400e' }}>REDRAW</span>
                      )}
                      {o.priority !== 'STAT' && !o.hasCriticalValue && !o.hasOverdueTat && !o.hasRejectedSample && (
                        <span className="badge locked-badge">ROUTINE</span>
                      )}
                    </td>
                    <td>
                      <span className={`badge ${o.status === 'VERIFIED' ? 'reg-new' : 'source-system'}`}>{o.status}</span>
                    </td>
                    {onOpenOrder && (
                      <td>
                        <button type="button" className="btn outline btn-sm" onClick={() => onOpenOrder(o)}>
                          Open
                        </button>
                      </td>
                    )}
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <PaginationBar {...detailOrdersPag.paginationProps} />
        </div>
      )}

      {dashboard && (
        <>
          {/* Department x Status Workload Matrix */}
          <div className="card search-card">
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon"><Activity size={18} /></div>
              <div>
                <h2>Department &times; Status Workload Matrix</h2>
                <p>Live test distribution across laboratory departments with STAT pending, overdue counts, and average turnaround time (TAT).</p>
              </div>
            </div>

            <div className="table-wrap">
              <table className="lab-matrix-table">
                <thead>
                  <tr>
                    <th>Lab Department</th>
                    <th style={{ textAlign: 'center' }}>Pending Collect</th>
                    <th style={{ textAlign: 'center' }}>Collected</th>
                    <th style={{ textAlign: 'center' }}>Entered (Verify)</th>
                    <th style={{ textAlign: 'center' }}>Verified</th>
                    <th style={{ textAlign: 'center' }}>STAT Pending</th>
                    <th style={{ textAlign: 'center' }}>Overdue TAT</th>
                    <th style={{ textAlign: 'center' }}>Avg TAT (h)</th>
                    <th style={{ textAlign: 'center' }}>Total</th>
                  </tr>
                </thead>
                <tbody>
                  {!dashboard.departmentMatrix || dashboard.departmentMatrix.length === 0 ? (
                    <tr><td colSpan={9} className="empty">No laboratory tests found in this date range.</td></tr>
                  ) : (
                    <>
                      {dashboard.departmentMatrix.map(row => (
                        <tr
                          key={row.departmentName}
                          className="clickable-row"
                          onClick={() => {
                            const nextDept = department === row.departmentName ? '' : row.departmentName;
                            setDepartment(nextDept);
                            loadDashboard(fromDate, toDate, encounterType, nextDept, sampleType);
                          }}
                          title="Click to filter dashboard by this department"
                        >
                          <td>
                            <b>{row.departmentName}</b>
                            {department === row.departmentName && <small style={{ color: '#0f766e' }}>Filtered</small>}
                          </td>
                          <td style={{ textAlign: 'center' }}>{row.pendingCount}</td>
                          <td style={{ textAlign: 'center' }}>{row.collectedCount}</td>
                          <td style={{ textAlign: 'center' }}>{row.enteredCount}</td>
                          <td style={{ textAlign: 'center', color: '#166534', fontWeight: 700 }}>{row.verifiedCount}</td>
                          <td style={{ textAlign: 'center', color: row.statPendingCount > 0 ? '#b91c1c' : '#64748b', fontWeight: 700 }}>
                            {row.statPendingCount}
                          </td>
                          <td style={{ textAlign: 'center', color: row.overdueTatCount > 0 ? '#c2410c' : '#64748b', fontWeight: 700 }}>
                            {row.overdueTatCount}
                          </td>
                          <td style={{ textAlign: 'center' }}>{row.avgTatHours}h</td>
                          <td style={{ textAlign: 'center', fontWeight: 700 }}>{row.totalCount}</td>
                        </tr>
                      ))}
                      <tr className="matrix-total-row">
                        <td><b>Total</b></td>
                        <td style={{ textAlign: 'center' }}><b>{deptTotals.pending}</b></td>
                        <td style={{ textAlign: 'center' }}><b>{deptTotals.collected}</b></td>
                        <td style={{ textAlign: 'center' }}><b>{deptTotals.entered}</b></td>
                        <td style={{ textAlign: 'center', color: '#166534' }}><b>{deptTotals.verified}</b></td>
                        <td style={{ textAlign: 'center', color: deptTotals.statPending > 0 ? '#b91c1c' : '#0f172a' }}><b>{deptTotals.statPending}</b></td>
                        <td style={{ textAlign: 'center', color: deptTotals.overdue > 0 ? '#c2410c' : '#0f172a' }}><b>{deptTotals.overdue}</b></td>
                        <td style={{ textAlign: 'center' }}><b>{dashboard.tatBreakdown?.avgTotalTatHours ?? 0}h</b></td>
                        <td style={{ textAlign: 'center' }}><b>{deptTotals.total}</b></td>
                      </tr>
                    </>
                  )}
                </tbody>
              </table>
            </div>
          </div>

          {/* Stage-Wise TAT Analytics + Hourly Sample Load Trend */}
          <div className="lab-two-col-grid">
            <div className="card search-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon"><Timer size={18} /></div>
                <div>
                  <h2>Stage-Wise Turnaround Time (TAT)</h2>
                  <p>Pipeline bottlenecks from Order &rarr; Sample Collection &rarr; Result Entry &rarr; Verification.</p>
                </div>
              </div>

              {tatStageSummary && (
                <div style={{ display: 'flex', flexDirection: 'column', gap: 14 }}>
                  <div className="id-row" style={{ margin: 0 }}>
                    <div>
                      <small>End-to-End Avg TAT</small>
                      <strong>{tatStageSummary.avgTotalTatHours} hrs</strong>
                    </div>
                    <div>
                      <small>Within Target SLA</small>
                      <strong style={{ color: tatStageSummary.withinSlaPercent >= 85 ? '#0c8563' : '#b45309' }}>
                        {tatStageSummary.withinSlaPercent}%
                      </strong>
                    </div>
                    <div>
                      <small>Verified / Overdue</small>
                      <strong>{tatStageSummary.withinSlaCount} / {tatStageSummary.overdueVerifiedCount}</strong>
                    </div>
                  </div>

                  {/* Proportional Stacked Bar */}
                  <div>
                    <div style={{ display: 'flex', height: 14, borderRadius: 999, overflow: 'hidden', background: '#e2e8f0' }}>
                      <div
                        style={{ width: `${tatStageSummary.pctCollect}%`, background: '#f59e0b' }}
                        title={`Order → Collect: ${tatStageSummary.avgOrderToCollectMinutes} min`}
                      />
                      <div
                        style={{ width: `${tatStageSummary.pctEnter}%`, background: '#0d9488' }}
                        title={`Collect → Entry: ${tatStageSummary.avgCollectToEnterMinutes} min`}
                      />
                      <div
                        style={{ width: `${tatStageSummary.pctVerify}%`, background: '#6366f1' }}
                        title={`Entry → Verify: ${tatStageSummary.avgEnterToVerifyMinutes} min`}
                      />
                    </div>
                    <div style={{ display: 'flex', justifyContent: 'space-between', marginTop: 10, fontSize: 12, color: '#334155', flexWrap: 'wrap', gap: 8 }}>
                      <span><b style={{ color: '#b45309' }}>&#9632;</b> Order &rarr; Collect: <b>{tatStageSummary.avgOrderToCollectMinutes} min</b></span>
                      <span><b style={{ color: '#0f766e' }}>&#9632;</b> Collect &rarr; Entry: <b>{tatStageSummary.avgCollectToEnterMinutes} min</b></span>
                      <span><b style={{ color: '#4f46e5' }}>&#9632;</b> Entry &rarr; Verify: <b>{tatStageSummary.avgEnterToVerifyMinutes} min</b></span>
                    </div>
                  </div>
                </div>
              )}
            </div>

            <div className="card search-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon"><BarChart3 size={18} /></div>
                <div>
                  <h2>Hourly Sample &amp; Order Load Trend</h2>
                  <p>
                    24-hour investigation volume distribution
                    {hourlyStats.peakHour ? ` · Peak: ${hourlyStats.peakHour.label} (${hourlyStats.peakHour.testsCount} tests)` : ''}.
                  </p>
                </div>
              </div>

              <div className="lab-hourly-bars">
                {hourlyStats.rows.map(r => {
                  const heightPct = r.testsCount > 0 ? Math.max(8, Math.round((r.testsCount / hourlyStats.maxTests) * 100)) : 3;
                  const isPeak = hourlyStats.peakHour && hourlyStats.peakHour.hour === r.hour && r.testsCount > 0;
                  return (
                    <div
                      key={r.hour}
                      style={{ flex: 1, display: 'flex', flexDirection: 'column', alignItems: 'center', height: '100%', justifyContent: 'flex-end' }}
                      title={`${r.label}: ${r.ordersCount} orders, ${r.testsCount} tests (${r.statCount} STAT)`}
                    >
                      <div
                        style={{
                          width: '100%',
                          height: `${heightPct}%`,
                          borderRadius: '4px 4px 0 0',
                          background: r.testsCount === 0 ? '#e2e8f0' : (isPeak ? '#0f766e' : '#38bdf8'),
                          transition: 'height .2s'
                        }}
                      />
                    </div>
                  );
                })}
              </div>
              <div style={{ display: 'flex', justifyContent: 'space-between', fontSize: 10, color: '#64748b', marginTop: 6 }}>
                <span>00:00</span>
                <span>06:00</span>
                <span>12:00</span>
                <span>18:00</span>
                <span>23:00</span>
              </div>
            </div>
          </div>

          {/* Sample Type / Phlebotomy Tube Breakdown */}
          <div className="card search-card">
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon"><TestTube2 size={18} /></div>
              <div>
                <h2>Sample Type &amp; Phlebotomy Container Breakdown</h2>
                <p>Tube and specimen counts by processing stage for phlebotomy and sample receiving desks.</p>
              </div>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Sample / Specimen</th>
                    <th>Code</th>
                    <th style={{ textAlign: 'center' }}>Pending Collect</th>
                    <th style={{ textAlign: 'center' }}>Awaiting Redraw</th>
                    <th style={{ textAlign: 'center' }}>Collected</th>
                    <th style={{ textAlign: 'center' }}>Entered</th>
                    <th style={{ textAlign: 'center' }}>Verified</th>
                    <th style={{ textAlign: 'center' }}>Total</th>
                  </tr>
                </thead>
                <tbody>
                  {!dashboard.sampleTypeBreakdown || dashboard.sampleTypeBreakdown.length === 0 ? (
                    <tr><td colSpan={8} className="empty">No specimen data available.</td></tr>
                  ) : dashboard.sampleTypeBreakdown.map(s => (
                    <tr key={s.sampleName}>
                      <td><b>{s.sampleName}</b></td>
                      <td><span className="badge locked-badge">{s.sampleCode}</span></td>
                      <td style={{ textAlign: 'center' }}>{s.pendingCount}</td>
                      <td style={{ textAlign: 'center', color: s.redrawCount > 0 ? '#b45309' : '#64748b', fontWeight: s.redrawCount > 0 ? 700 : 400 }}>{s.redrawCount}</td>
                      <td style={{ textAlign: 'center' }}>{s.collectedCount}</td>
                      <td style={{ textAlign: 'center' }}>{s.enteredCount}</td>
                      <td style={{ textAlign: 'center', color: '#166534', fontWeight: 700 }}>{s.verifiedCount}</td>
                      <td style={{ textAlign: 'center', fontWeight: 700 }}>{s.totalCount}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          {/* Urgent STAT & Overdue TAT Live Queue */}
          <div className="card search-card">
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}><Siren size={18} /></div>
              <div>
                <h2>Urgent STAT &amp; Overdue TAT Queue ({(dashboard.urgentQueue || []).length})</h2>
                <p>Prioritized investigations needing immediate sample collection, processing, or pathologist verification.</p>
              </div>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Order / Barcode</th>
                    <th>Patient</th>
                    <th>Encounter / Ward</th>
                    <th>Test &amp; Department</th>
                    <th>Elapsed vs TAT</th>
                    <th>Flags</th>
                    <th>Status</th>
                    {onOpenOrder && <th>Action</th>}
                  </tr>
                </thead>
                <tbody>
                  {urgentPag.pagedItems.length === 0 ? (
                    <tr><td colSpan={onOpenOrder ? 8 : 7} className="empty">No pending STAT or overdue TAT investigations.</td></tr>
                  ) : urgentPag.pagedItems.map(u => (
                    <tr key={u.orderTestId}>
                      <td>
                        <b>{u.labOrderNo}</b>
                        <small>{u.sampleBarcode || '-'}</small>
                      </td>
                      <td>
                        <b>{u.patientName}</b>
                        <small>{u.pmrn}</small>
                      </td>
                      <td>
                        <span className="badge locked-badge">{u.encounterType}</span>
                        <small>{u.visitRef}{u.wardBed && u.wardBed !== '-' ? ` · ${u.wardBed}` : ''}</small>
                      </td>
                      <td style={{ whiteSpace: 'normal' }}>
                        <b>{u.testName}</b>
                        <small>{u.departmentName}</small>
                      </td>
                      <td>
                        <b>{u.elapsedHours}h</b>
                        <small>Target: {u.expectedTatHours}h</small>
                      </td>
                      <td>
                        {u.priority === 'STAT' && (
                          <span className="badge" style={{ background: '#fee2e2', color: '#b91c1c' }}>STAT</span>
                        )}{' '}
                        {u.overdue && (
                          <span className="badge source-system">OVERDUE</span>
                        )}
                      </td>
                      <td><span className="badge source-system">{u.status}</span></td>
                      {onOpenOrder && (
                        <td>
                          <button
                            type="button"
                            className="btn outline btn-sm"
                            onClick={() => onOpenOrder({ id: u.orderId, encounterType: u.encounterType })}
                          >
                            Open
                          </button>
                        </td>
                      )}
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...urgentPag.paginationProps} />
          </div>

          {/* Critical Value Alerts & Call-Back Notification Log */}
          <div className="card search-card">
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon" style={{ background: '#fee2e2', color: '#991b1b' }}><AlertTriangle size={18} /></div>
              <div>
                <h2>Critical Value Alerts &amp; Call-Back Log ({(dashboard.criticalAlerts || []).length})</h2>
                <p>Investigations with CRITICAL_LOW or CRITICAL_HIGH parameters and physician call-back notification status.</p>
              </div>
            </div>

            {notifyTarget && (
              <form
                onSubmit={handleSaveNotify}
                className="form-section"
                style={{ background: '#fef2f2', borderColor: '#fecaca', marginBottom: 16 }}
              >
                <div className="old-reg-header" style={{ marginBottom: 12, paddingBottom: 10 }}>
                  <div>
                    <b style={{ color: '#991b1b' }}>Log Critical Value Call-Back: {notifyTarget.testName}</b>
                    <small style={{ display: 'block', color: '#475569' }}>
                      {notifyTarget.labOrderNo} · {notifyTarget.patientName} ({notifyTarget.pmrn}) — {notifyTarget.criticalSummary}
                    </small>
                  </div>
                  <button type="button" className="btn light btn-sm" onClick={() => setNotifyTarget(null)}>
                    Cancel
                  </button>
                </div>
                <div className="form-grid" style={{ marginBottom: 12 }}>
                  <div className="field">
                    <label>Notified Clinician / Ward Nurse <b>*</b></label>
                    <input
                      required
                      value={notifyTo}
                      onChange={e => setNotifyTo(e.target.value)}
                      placeholder="e.g. Dr. Rao / ICU Duty Nurse"
                    />
                  </div>
                  <div className="field span-2">
                    <label>Call-Back / Read-Back Notes</label>
                    <input
                      value={notifyNote}
                      onChange={e => setNotifyNote(e.target.value)}
                      placeholder="e.g. Read-back confirmed via phone at ward extension 204"
                    />
                  </div>
                </div>
                <div className="form-actions" style={{ paddingTop: 10 }}>
                  <button type="submit" className="btn primary btn-sm" disabled={notifyBusy}>
                    <PhoneCall size={13} /> {notifyBusy ? 'Saving...' : 'Save Call-Back Notification'}
                  </button>
                </div>
              </form>
            )}

            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Order / Patient</th>
                    <th>Test &amp; Doctor</th>
                    <th>Critical Parameter Findings</th>
                    <th>Call-Back Status</th>
                    <th>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {criticalPag.pagedItems.length === 0 ? (
                    <tr><td colSpan={5} className="empty">No critical value alerts recorded in this period.</td></tr>
                  ) : criticalPag.pagedItems.map(c => (
                    <tr key={c.orderTestId}>
                      <td>
                        <b>{c.labOrderNo}</b> ({c.encounterType})
                        <small>{c.patientName} · {c.pmrn}</small>
                      </td>
                      <td>
                        <b>{c.testName}</b>
                        <small>{c.orderingDoctor || '-'}{c.wardBed && c.wardBed !== '-' ? ` · ${c.wardBed}` : ''}</small>
                      </td>
                      <td style={{ whiteSpace: 'normal', color: '#991b1b', fontWeight: 600 }}>
                        {c.criticalSummary}
                      </td>
                      <td style={{ whiteSpace: 'normal' }}>
                        {c.criticalNotifiedTo ? (
                          <div>
                            <span className="badge reg-new">Notified: {c.criticalNotifiedTo}</span>
                            <small>{formatDateTimeShort(c.criticalNotifiedAt)} · {c.criticalNotifiedBy || ''}</small>
                            {c.criticalNotificationNote && <small>{c.criticalNotificationNote}</small>}
                          </div>
                        ) : (
                          <span className="badge" style={{ background: '#fee2e2', color: '#b91c1c' }}>Call-Back Pending</span>
                        )}
                      </td>
                      <td>
                        <div className="row-actions">
                          {canNotifyCritical && (
                            <button
                              type="button"
                              className="badge-btn"
                              onClick={() => openNotifyModal(c)}
                            >
                              <PhoneCall size={12} /> {c.criticalNotifiedTo ? 'Update' : 'Log Call-Back'}
                            </button>
                          )}
                          {onOpenOrder && (
                            <button
                              type="button"
                              className="btn outline btn-sm"
                              onClick={() => onOpenOrder({ id: c.orderId, encounterType: c.encounterType })}
                            >
                              View
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...criticalPag.paginationProps} />
          </div>

          {/* Sample Rejections & Redraw Log + Outsourced Tests Log */}
          <div className="lab-two-col-grid">
            <div className="card search-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon" style={{ background: '#fef3c7', color: '#b45309' }}><RotateCcw size={18} /></div>
                <div>
                  <h2>Sample Rejections &amp; Redraws ({(dashboard.rejectedSamples || []).length})</h2>
                  <p>Specimens rejected for hemolysis, QNS, or clotted tube and queued for re-collection.</p>
                </div>
              </div>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Order / Barcode</th>
                      <th>Patient / Test</th>
                      <th>Reason &amp; Redraws</th>
                      {onOpenOrder && <th>Action</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {!dashboard.rejectedSamples || dashboard.rejectedSamples.length === 0 ? (
                      <tr><td colSpan={onOpenOrder ? 4 : 3} className="empty">No sample rejections or redraws recorded.</td></tr>
                    ) : dashboard.rejectedSamples.map(r => (
                      <tr key={r.orderTestId}>
                        <td>
                          <b>{r.labOrderNo}</b>
                          <small>{r.sampleBarcode}</small>
                        </td>
                        <td style={{ whiteSpace: 'normal' }}>
                          <b>{r.patientName}</b>
                          <small>{r.testName} ({r.sampleName})</small>
                        </td>
                        <td style={{ whiteSpace: 'normal' }}>
                          <span className="badge" style={{ background: r.sampleRejected ? '#fef3c7' : '#e2f7ef', color: r.sampleRejected ? '#92400e' : '#0c8563' }}>
                            {r.sampleRejected ? 'Awaiting Redraw' : 'Recollected'} (#{r.redrawCount})
                          </span>
                          <small>{r.sampleRejectionReason || '-'}</small>
                        </td>
                        {onOpenOrder && (
                          <td>
                            <button
                              type="button"
                              className="btn outline btn-sm"
                              onClick={() => onOpenOrder({ id: r.orderId, encounterType: r.encounterType })}
                            >
                              Open
                            </button>
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>

            <div className="card search-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon"><Send size={18} /></div>
                <div>
                  <h2>Outsourced / Send-Out Tests ({(dashboard.outsourcedTests || []).length})</h2>
                  <p>Investigations routed to external reference laboratories and their SLA status.</p>
                </div>
              </div>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Order / Patient</th>
                      <th>Test / Dept</th>
                      <th>Elapsed / Status</th>
                      {onOpenOrder && <th>Action</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {!dashboard.outsourcedTests || dashboard.outsourcedTests.length === 0 ? (
                      <tr><td colSpan={onOpenOrder ? 4 : 3} className="empty">No outsourced tests in this period.</td></tr>
                    ) : dashboard.outsourcedTests.map(o => (
                      <tr key={o.orderTestId}>
                        <td>
                          <b>{o.labOrderNo}</b>
                          <small>{o.patientName} ({o.pmrn})</small>
                        </td>
                        <td style={{ whiteSpace: 'normal' }}>
                          <b>{o.testName}</b>
                          <small>{o.departmentName}</small>
                        </td>
                        <td>
                          <span className={`badge ${o.status === 'VERIFIED' ? 'reg-new' : 'source-system'}`}>{o.status}</span>
                          <small>{o.elapsedHours}h / {o.expectedTatHours}h {o.overdue ? '(OVERDUE)' : ''}</small>
                        </td>
                        {onOpenOrder && (
                          <td>
                            <button
                              type="button"
                              className="btn outline btn-sm"
                              onClick={() => onOpenOrder({ id: o.orderId, encounterType: o.encounterType })}
                            >
                              Open
                            </button>
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          </div>
        </>
      )}
    </div>
  );
}
