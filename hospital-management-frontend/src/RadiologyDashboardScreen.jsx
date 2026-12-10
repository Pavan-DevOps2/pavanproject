import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Activity,
  AlertTriangle,
  CheckCircle2,
  Clock,
  FileText,
  RefreshCw,
  Scan,
  Siren,
  X
} from 'lucide-react';
import { getRadiologyDashboard, getRadiologyOrders } from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import PaginationBar, { usePagination } from './PaginationBar';
import { extractErrorMessage, getTodayIso, scrollElementIntoView } from './opUtils';

export default function RadiologyDashboardScreen({ onOpenOrder }) {
  const { hasPermission } = useAuth();
  const canFilterSource = hasPermission('REPORT_PATIENT_SOURCE');

  const today = getTodayIso();
  const [fromDate, setFromDate] = useState(today);
  const [toDate, setToDate] = useState(today);
  const [encounterType, setEncounterType] = useState('');
  const [patientSource, setPatientSource] = useState('ALL');
  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const [activeKpi, setActiveKpi] = useState(null);
  const [detailBusy, setDetailBusy] = useState(false);
  const [detailError, setDetailError] = useState('');
  const [ordersPool, setOrdersPool] = useState([]);
  const [orderScopeFilter, setOrderScopeFilter] = useState('ALL');
  const [statFilter, setStatFilter] = useState('stat');
  const detailRef = useRef(null);

  const loadOrdersPool = async (f = fromDate, t = toDate, enc = encounterType) => {
    setDetailBusy(true);
    setDetailError('');
    try {
      const res = await getRadiologyOrders({
        fromDate: f || undefined,
        toDate: t || undefined,
        encounterType: enc || undefined,
        page: 0,
        size: 500
      });
      setOrdersPool((res.data?.content || []).filter(o => o.status !== 'CANCELLED'));
    } catch (err) {
      setDetailError(extractErrorMessage(err, 'Unable to load radiology orders list.'));
    } finally {
      setDetailBusy(false);
    }
  };

  const loadDashboard = async (f = fromDate, t = toDate, enc = encounterType, src = patientSource) => {
    setLoading(true);
    setError('');
    try {
      const res = await getRadiologyDashboard({
        fromDate: f || undefined,
        toDate: t || undefined,
        encounterType: enc || undefined,
        patientSource: canFilterSource ? src : 'ALL'
      });
      setDashboard(res.data);
      if (activeKpi) {
        await loadOrdersPool(f, t, enc);
      }
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load radiology dashboard.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, []);

  const handleSelectKpi = kpiKey => {
    if (activeKpi === kpiKey) {
      setActiveKpi(null);
      setDetailError('');
      return;
    }
    if (kpiKey === 'totalOrders') setOrderScopeFilter('ALL');
    if (kpiKey === 'statCritical') {
      if ((dashboard?.statOrders || 0) > 0) setStatFilter('stat');
      else setStatFilter('critical');
    }
    setActiveKpi(kpiKey);
    loadOrdersPool();
    requestAnimationFrame(() => {
      if (detailRef.current) scrollElementIntoView(detailRef.current, 'start');
    });
  };

  const filteredDetailOrders = useMemo(() => {
    if (!activeKpi) return [];
    if (activeKpi === 'totalOrders') {
      if (orderScopeFilter === 'ALL') return ordersPool;
      return ordersPool.filter(o => o.encounterType === orderScopeFilter);
    }
    if (activeKpi === 'pendingScan') {
      return ordersPool.filter(o =>
        (o.items || []).some(it => it.itemStatus === 'ORDERED' || it.itemStatus === 'SCHEDULED')
      );
    }
    if (activeKpi === 'pendingReporting') {
      return ordersPool.filter(o =>
        (o.items || []).some(it => it.itemStatus === 'SCAN_COMPLETED' || it.itemStatus === 'REPORTED')
      );
    }
    if (activeKpi === 'verified') {
      return ordersPool.filter(o => (o.items || []).some(it => it.itemStatus === 'VERIFIED'));
    }
    if (activeKpi === 'statCritical') {
      if (statFilter === 'critical') return ordersPool.filter(o => o.hasCriticalFinding);
      return ordersPool.filter(o => o.priority === 'STAT');
    }
    if (activeKpi === 'overdueTat') {
      return ordersPool.filter(o => o.hasOverdueTat);
    }
    return [];
  }, [activeKpi, ordersPool, orderScopeFilter, statFilter]);

  const detailOrdersPag = usePagination(filteredDetailOrders, 10);

  const kpiMeta = {
    totalOrders: {
      title: `Radiology Orders (${filteredDetailOrders.length})`,
      subtitle: 'All active OP and IP radiology orders matching the selected date and scope.'
    },
    pendingScan: {
      title: `Pending Scan Queue (${filteredDetailOrders.length})`,
      subtitle: 'Orders with studies waiting for scan acquisition (ORDERED / SCHEDULED).'
    },
    pendingReporting: {
      title: `Pending Reporting / Verify (${filteredDetailOrders.length})`,
      subtitle: 'Orders with completed scans waiting for reporting or radiologist verification.'
    },
    verified: {
      title: `Verified Reports (${filteredDetailOrders.length})`,
      subtitle: 'Orders with finalized verified radiology reports.'
    },
    statCritical: {
      title: `STAT Orders & Critical Findings (${filteredDetailOrders.length})`,
      subtitle: 'High-priority STAT orders and studies flagged with critical findings.'
    },
    overdueTat: {
      title: `Overdue TAT Alerts (${filteredDetailOrders.length})`,
      subtitle: 'Orders exceeding expected turnaround time.'
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><Scan size={18} /></div>
          <div className="section-heading-row" style={{ flex: 1 }}>
            <div>
              <h2>Radiology &amp; Imaging Live Dashboard</h2>
              <p>Real-time investigation workload matrix, pending scan &amp; reporting queues, STAT priorities, and critical finding alerts.</p>
            </div>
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

        <div className="four-col-grid" style={{ marginBottom: 16 }}>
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
              <option value="OP">OP Radiology</option>
              <option value="IP">IP Radiology</option>
            </select>
          </div>
          {canFilterSource ? (
            <div className="field">
              <label>Patient Source</label>
              <select value={patientSource} onChange={e => setPatientSource(e.target.value)}>
                <option value="ALL">All Patients</option>
                <option value="ACTUAL">Actual Patients</option>
                <option value="SYSTEM">System Generated</option>
              </select>
            </div>
          ) : (
            <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
              <button type="button" className="btn primary" style={{ width: '100%' }} onClick={() => loadDashboard()}>
                Apply Filters
              </button>
            </div>
          )}
        </div>
        {canFilterSource && (
          <div className="form-actions" style={{ marginBottom: 16 }}>
            <button type="button" className="btn primary btn-sm" onClick={() => loadDashboard()}>
              Apply Dashboard Filters
            </button>
          </div>
        )}

        {error && (
          <div className="notice error">
            <span>{error}</span>
            <button type="button" className="notice-close" onClick={() => setError('')} aria-label="Dismiss message">
              ×
            </button>
          </div>
        )}

        {dashboard && (
          <div className="stats" style={{ gridTemplateColumns: 'repeat(3, 1fr)', marginBottom: 0 }}>
            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'totalOrders' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('totalOrders')}
            >
              <div className="stat-icon blue"><Scan /></div>
              <div>
                <small>Total Orders (OP / IP)</small>
                <strong>{dashboard.totalOrders} ({dashboard.opOrders} / {dashboard.ipOrders})</strong>
              </div>
            </button>
            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'pendingScan' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('pendingScan')}
            >
              <div className="stat-icon" style={{ background: '#fef3c7', color: '#b45309' }}><Clock /></div>
              <div>
                <small>Pending Scan Queue</small>
                <strong>{dashboard.pendingScanQueue}</strong>
              </div>
            </button>
            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'pendingReporting' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('pendingReporting')}
            >
              <div className="stat-icon purple"><FileText /></div>
              <div>
                <small>Pending Reporting / Verify</small>
                <strong>{dashboard.pendingReportingQueue}</strong>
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
                <strong>{dashboard.verifiedCount}</strong>
              </div>
            </button>
            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'statCritical' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('statCritical')}
            >
              <div className="stat-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}><Siren /></div>
              <div>
                <small>STAT Orders / Critical</small>
                <strong>{dashboard.statOrders} / {dashboard.criticalFindingsCount}</strong>
              </div>
            </button>
            <button
              type="button"
              className={`stat stat-clickable ${activeKpi === 'overdueTat' ? 'active' : ''}`}
              onClick={() => handleSelectKpi('overdueTat')}
            >
              <div className="stat-icon" style={{ background: '#ffedd5', color: '#c2410c' }}><AlertTriangle /></div>
              <div>
                <small>Overdue TAT Alerts</small>
                <strong>{dashboard.overdueTatCount}</strong>
              </div>
            </button>
          </div>
        )}
      </div>

      {dashboard && activeKpi && (
        <div ref={detailRef} className="card search-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><Scan size={18} /></div>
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
              <button
                type="button"
                className={`btn btn-sm ${orderScopeFilter === 'ALL' ? 'primary' : 'outline'}`}
                onClick={() => setOrderScopeFilter('ALL')}
              >
                All ({ordersPool.length})
              </button>
              <button
                type="button"
                className={`btn btn-sm ${orderScopeFilter === 'OP' ? 'primary' : 'outline'}`}
                onClick={() => setOrderScopeFilter('OP')}
              >
                OP ({ordersPool.filter(o => o.encounterType === 'OP').length})
              </button>
              <button
                type="button"
                className={`btn btn-sm ${orderScopeFilter === 'IP' ? 'primary' : 'outline'}`}
                onClick={() => setOrderScopeFilter('IP')}
              >
                IP ({ordersPool.filter(o => o.encounterType === 'IP').length})
              </button>
            </div>
          )}

          {activeKpi === 'statCritical' && (
            <div className="actions" style={{ marginBottom: 14 }}>
              <button
                type="button"
                className={`btn btn-sm ${statFilter === 'stat' ? 'primary' : 'outline'}`}
                onClick={() => setStatFilter('stat')}
              >
                STAT Orders ({dashboard.statOrders})
              </button>
              <button
                type="button"
                className={`btn btn-sm ${statFilter === 'critical' ? 'primary' : 'outline'}`}
                onClick={() => setStatFilter('critical')}
              >
                Critical Findings ({dashboard.criticalFindingsCount})
              </button>
            </div>
          )}

          {detailError && (
            <div className="notice error">
              <span>{detailError}</span>
              <button type="button" className="notice-close" onClick={() => setDetailError('')} aria-label="Dismiss message">
                ×
              </button>
            </div>
          )}

          {detailBusy ? (
            <div className="empty">Loading orders...</div>
          ) : filteredDetailOrders.length === 0 ? (
            <div className="empty">No matching radiology orders found for this metric.</div>
          ) : (
            <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Order / Accession</th>
                    <th>Patient</th>
                    <th>Encounter</th>
                    <th>Studies</th>
                    <th>Priority / Flags</th>
                    <th>Status</th>
                    {onOpenOrder && <th>Action</th>}
                  </tr>
                </thead>
                <tbody>
                  {detailOrdersPag.pagedItems.map(o => (
                    <tr key={o.id}>
                      <td>
                        <b>{o.radOrderNo}</b>
                        <small>{o.accessionNo}</small>
                      </td>
                      <td>
                        <b>{o.patientName}</b>
                        <small>{o.pmrn}</small>
                      </td>
                      <td>
                        <span className="badge locked-badge">{o.encounterType}</span>
                        <small>{o.ipid || o.opid || '-'}</small>
                      </td>
                      <td style={{ whiteSpace: 'normal' }}>
                        {(o.items || []).map(i => i.studyName).join(', ')}
                      </td>
                      <td>
                        {o.priority === 'STAT' && (
                          <span className="badge" style={{ background: '#fee2e2', color: '#b91c1c' }}>STAT</span>
                        )}{' '}
                        {o.hasCriticalFinding && (
                          <span className="badge" style={{ background: '#fee2e2', color: '#991b1b' }}>CRITICAL</span>
                        )}{' '}
                        {o.hasOverdueTat && (
                          <span className="badge source-system">OVERDUE TAT</span>
                        )}
                      </td>
                      <td><span className="badge source-system">{o.status}</span></td>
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
            </>
          )}
        </div>
      )}

      {dashboard && (
        <>
          <div className="card search-card">
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon"><Activity size={18} /></div>
              <div>
                <h2>Investigation &times; Status Workload Matrix</h2>
                <p>Live study queue breakdown across imaging investigations with average turnaround time (TAT).</p>
              </div>
            </div>

            <div className="table-wrap" style={{ overflowX: 'visible' }}>
              <table style={{ width: '100%', tableLayout: 'fixed' }}>
                <thead>
                  <tr>
                    <th style={{ width: '18%', padding: '8px 6px', whiteSpace: 'normal' }}>Investigation</th>
                    <th style={{ textAlign: 'center', padding: '8px 4px', whiteSpace: 'normal' }}>Ordered</th>
                    <th style={{ textAlign: 'center', padding: '8px 4px', whiteSpace: 'normal' }}>Scheduled</th>
                    <th style={{ textAlign: 'center', padding: '8px 4px', whiteSpace: 'normal' }}>Scan Done</th>
                    <th style={{ textAlign: 'center', padding: '8px 4px', whiteSpace: 'normal' }}>Reported</th>
                    <th style={{ textAlign: 'center', padding: '8px 4px', whiteSpace: 'normal' }}>Verified</th>
                    <th style={{ textAlign: 'center', padding: '8px 4px', whiteSpace: 'normal' }}>STAT Pending</th>
                    <th style={{ textAlign: 'center', padding: '8px 4px', whiteSpace: 'normal' }}>Avg TAT (h)</th>
                    <th style={{ textAlign: 'center', padding: '8px 4px', whiteSpace: 'normal' }}>Total</th>
                  </tr>
                </thead>
                <tbody>
                  {!dashboard.modalityMatrix || dashboard.modalityMatrix.length === 0 ? (
                    <tr><td colSpan={9} className="empty">No investigation data available.</td></tr>
                  ) : dashboard.modalityMatrix.map(row => (
                    <tr key={row.modalityType}>
                      <td style={{ padding: '8px 6px', whiteSpace: 'normal' }}>
                        <b>{row.modalityName}</b>
                        <small>{row.modalityType}</small>
                      </td>
                      <td style={{ textAlign: 'center', padding: '8px 4px' }}>{row.orderedCount}</td>
                      <td style={{ textAlign: 'center', padding: '8px 4px' }}>{row.scheduledCount}</td>
                      <td style={{ textAlign: 'center', padding: '8px 4px' }}>{row.scanCompletedCount}</td>
                      <td style={{ textAlign: 'center', padding: '8px 4px' }}>{row.reportedCount}</td>
                      <td style={{ textAlign: 'center', padding: '8px 4px', color: '#166534', fontWeight: 700 }}>
                        {row.verifiedCount}
                      </td>
                      <td style={{ textAlign: 'center', padding: '8px 4px', color: row.statPendingCount > 0 ? '#b91c1c' : '#64748b', fontWeight: 700 }}>
                        {row.statPendingCount}
                      </td>
                      <td style={{ textAlign: 'center', padding: '8px 4px' }}>{row.avgTatHours}h</td>
                      <td style={{ textAlign: 'center', padding: '8px 4px', fontWeight: 700 }}>{row.totalCount}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>

          <div className="card search-card">
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}><Siren size={18} /></div>
              <div>
                <h2>Urgent STAT &amp; Overdue TAT Queue ({(dashboard.urgentQueue || []).length})</h2>
                <p>Orders prioritized for immediate scan acquisition or radiologist sign-off.</p>
              </div>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Order / Accession</th>
                    <th>Patient</th>
                    <th>Encounter</th>
                    <th>Studies</th>
                    <th>Priority / Flags</th>
                    <th>Status</th>
                    {onOpenOrder && <th>Action</th>}
                  </tr>
                </thead>
                <tbody>
                  {!dashboard.urgentQueue || dashboard.urgentQueue.length === 0 ? (
                    <tr><td colSpan={onOpenOrder ? 7 : 6} className="empty">No pending STAT or overdue TAT studies.</td></tr>
                  ) : dashboard.urgentQueue.map(o => (
                    <tr key={o.id}>
                      <td>
                        <b>{o.radOrderNo}</b>
                        <small>{o.accessionNo}</small>
                      </td>
                      <td>
                        <b>{o.patientName}</b>
                        <small>{o.pmrn}</small>
                      </td>
                      <td>
                        <span className="badge locked-badge">{o.encounterType}</span>
                        <small>{o.ipid || o.opid || '-'}</small>
                      </td>
                      <td style={{ whiteSpace: 'normal' }}>
                        {(o.items || []).map(i => i.studyName).join(', ')}
                      </td>
                      <td>
                        {o.priority === 'STAT' && (
                          <span className="badge" style={{ background: '#fee2e2', color: '#b91c1c' }}>STAT</span>
                        )}{' '}
                        {o.hasOverdueTat && (
                          <span className="badge source-system">OVERDUE TAT</span>
                        )}
                      </td>
                      <td><span className="badge source-system">{o.status}</span></td>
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
          </div>

          {dashboard.criticalAlerts && dashboard.criticalAlerts.length > 0 && (
            <div className="card search-card">
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon" style={{ background: '#fee2e2', color: '#991b1b' }}><AlertTriangle size={18} /></div>
                <div>
                  <h2>Critical Findings Log ({dashboard.criticalAlerts.length})</h2>
                  <p>Verified or reported studies flagged with urgent critical clinical findings.</p>
                </div>
              </div>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Order No</th>
                      <th>Patient</th>
                      <th>Study &amp; Impression</th>
                      <th>Notified To</th>
                      {onOpenOrder && <th>Action</th>}
                    </tr>
                  </thead>
                  <tbody>
                    {dashboard.criticalAlerts.map(o => (
                      <tr key={o.id}>
                        <td><b>{o.radOrderNo}</b><small>{o.encounterType}</small></td>
                        <td><b>{o.patientName}</b><small>{o.pmrn}</small></td>
                        <td style={{ whiteSpace: 'normal' }}>
                          {(o.items || []).filter(i => i.criticalFinding).map(i => `${i.studyName}: ${i.impression}`).join(' | ')}
                        </td>
                        <td>
                          {(o.items || []).filter(i => i.criticalFinding).map(i => i.criticalNotifiedTo || '-').join(', ')}
                        </td>
                        {onOpenOrder && (
                          <td>
                            <button type="button" className="btn outline btn-sm" onClick={() => onOpenOrder(o)}>
                              View
                            </button>
                          </td>
                        )}
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
}
