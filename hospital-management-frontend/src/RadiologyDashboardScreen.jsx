import React, { useEffect, useState } from 'react';
import {
  Activity,
  AlertTriangle,
  CheckCircle2,
  Clock,
  FileText,
  RefreshCw,
  Scan,
  Siren
} from 'lucide-react';
import { getRadiologyDashboard } from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import { extractErrorMessage, getTodayIso } from './opUtils';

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
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load radiology dashboard.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadDashboard();
  }, []);

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><Scan size={18} /></div>
          <div className="section-heading-row" style={{ flex: 1 }}>
            <div>
              <h2>Radiology &amp; Imaging Live Dashboard</h2>
              <p>Real-time modality workload matrix, pending scan &amp; reporting queues, STAT priorities, and critical finding alerts.</p>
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

        {error && <div className="notice error">{error}</div>}

        {dashboard && (
          <div className="stats" style={{ gridTemplateColumns: 'repeat(3, 1fr)', marginBottom: 0 }}>
            <div className="stat">
              <div className="stat-icon blue"><Scan /></div>
              <div>
                <small>TOTAL ORDERS (OP / IP)</small>
                <strong>{dashboard.totalOrders} ({dashboard.opOrders} / {dashboard.ipOrders})</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon" style={{ background: '#fef3c7', color: '#b45309' }}><Clock /></div>
              <div>
                <small>PENDING SCAN QUEUE</small>
                <strong>{dashboard.pendingScanQueue}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon purple"><FileText /></div>
              <div>
                <small>PENDING REPORTING / VERIFY</small>
                <strong>{dashboard.pendingReportingQueue}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon green"><CheckCircle2 /></div>
              <div>
                <small>VERIFIED REPORTS</small>
                <strong>{dashboard.verifiedCount}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}><Siren /></div>
              <div>
                <small>STAT ORDERS / CRITICAL</small>
                <strong>{dashboard.statOrders} / {dashboard.criticalFindingsCount}</strong>
              </div>
            </div>
            <div className="stat">
              <div className="stat-icon" style={{ background: '#ffedd5', color: '#c2410c' }}><AlertTriangle /></div>
              <div>
                <small>OVERDUE TAT ALERTS</small>
                <strong>{dashboard.overdueTatCount}</strong>
              </div>
            </div>
          </div>
        )}
      </div>

      {dashboard && (
        <>
          <div className="card search-card">
            <div className="section-title" style={{ marginTop: 0 }}>
              <div className="section-icon"><Activity size={18} /></div>
              <div>
                <h2>Modality &times; Status Workload Matrix</h2>
                <p>Live study queue breakdown across imaging modalities with average turnaround time (TAT).</p>
              </div>
            </div>

            <div className="table-wrap" style={{ overflowX: 'visible' }}>
              <table style={{ width: '100%', tableLayout: 'fixed' }}>
                <thead>
                  <tr>
                    <th style={{ width: '18%', padding: '8px 6px', whiteSpace: 'normal' }}>Modality</th>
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
                    <tr><td colSpan={9} className="empty">No modality data available.</td></tr>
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
