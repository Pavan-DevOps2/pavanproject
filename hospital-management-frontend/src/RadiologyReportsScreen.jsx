import React, { useEffect, useState } from 'react';
import { BarChart3, Download, Printer, Search } from 'lucide-react';
import { fetchRadiologyReportSummary } from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import PaginationBar, { usePagination } from './PaginationBar';
import { exportRadiologyReportPdf, exportTablePdf } from './pdfReportUtils';
import { extractErrorMessage, getTodayIso } from './opUtils';

export default function RadiologyReportsScreen() {
  const { hasPermission } = useAuth();
  const canFilterSource = hasPermission('REPORT_PATIENT_SOURCE');

  const today = getTodayIso();
  const [fromDate, setFromDate] = useState(today);
  const [toDate, setToDate] = useState(today);
  const [encounterType, setEncounterType] = useState('');
  const [modalityType, setModalityType] = useState('');
  const [status, setStatus] = useState('');
  const [priority, setPriority] = useState('');
  const [patientSource, setPatientSource] = useState('ALL');
  const [groupBy, setGroupBy] = useState('modality');
  const [report, setReport] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const groupedPag = usePagination(report?.groupedBreakdown || [], 10);
  const ordersPag = usePagination(report?.orders || [], 10);

  const load = async () => {
    setBusy(true);
    setError('');
    try {
      const res = await fetchRadiologyReportSummary({
        fromDate: fromDate || undefined,
        toDate: toDate || undefined,
        encounterType: encounterType || undefined,
        modalityType: modalityType || undefined,
        status: status || undefined,
        priority: priority || undefined,
        patientSource: canFilterSource ? patientSource : 'ALL',
        groupBy
      });
      setReport(res.data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load radiology report.'));
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const exportRegisterPdf = action => {
    if (!report) return;
    exportTablePdf({
      action,
      filename: `radiology-register-${report.fromDate}-to-${report.toDate}.pdf`,
      title: 'Radiology & Imaging Register',
      subtitle: `Period: ${report.fromDate} to ${report.toDate} · Scope: ${report.scope}`,
      summaryLine: `Orders: ${report.totalOrders} | Studies: ${report.totalStudies} | Verified: ${report.verifiedStudies} | STAT: ${report.statOrders} | Critical: ${report.criticalFindings}`,
      head: [['Order No', 'Accession', 'Type', 'Patient', 'Studies', 'Priority', 'Status', 'Critical']],
      body: (report.orders || []).map(o => [
        o.radOrderNo,
        o.accessionNo,
        o.encounterType,
        `${o.patientName} (${o.pmrn})`,
        (o.items || []).map(i => i.studyName).join(', '),
        o.priority,
        o.status,
        o.hasCriticalFinding ? 'YES' : 'NO'
      ])
    });
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><BarChart3 size={18} /></div>
          <div className="section-heading-row" style={{ flex: 1 }}>
            <div>
              <h2>Radiology Analytics &amp; Imaging Register</h2>
              <p>Investigation, study, doctor, and TAT performance analytics across OP &amp; IP imaging orders.</p>
            </div>
            <div className="actions">
              <button type="button" className="btn outline btn-sm" onClick={() => exportRegisterPdf('print')} disabled={!report}>
                <Printer size={14} /> Print Register
              </button>
              <button type="button" className="btn light btn-sm" onClick={() => exportRegisterPdf('download')} disabled={!report}>
                <Download size={14} /> Export PDF
              </button>
            </div>
          </div>
        </div>

        <div className="four-col-grid" style={{ marginBottom: 14 }}>
          <div className="field">
            <label>From Date</label>
            <DateInput value={fromDate} onChange={setFromDate} />
          </div>
          <div className="field">
            <label>To Date</label>
            <DateInput value={toDate} onChange={setToDate} />
          </div>
          <div className="field">
            <label>Encounter</label>
            <select value={encounterType} onChange={e => setEncounterType(e.target.value)}>
              <option value="">All (OP + IP)</option>
              <option value="OP">OP</option>
              <option value="IP">IP</option>
            </select>
          </div>
          <div className="field">
            <label>Investigation</label>
            <select value={modalityType} onChange={e => setModalityType(e.target.value)}>
              <option value="">All Investigations</option>
              <option value="XRAY">X-Ray</option>
              <option value="USG">USG</option>
              <option value="CT">CT</option>
              <option value="MRI">MRI</option>
              <option value="ECG">ECG</option>
              <option value="ECHO">ECHO</option>
            </select>
          </div>
          <div className="field">
            <label>Order Status</label>
            <select value={status} onChange={e => setStatus(e.target.value)}>
              <option value="">All Statuses</option>
              <option value="ORDERED">Ordered</option>
              <option value="SCHEDULED">Scheduled</option>
              <option value="SCAN_COMPLETED">Scan Completed</option>
              <option value="REPORTED">Reported</option>
              <option value="VERIFIED">Verified</option>
            </select>
          </div>
          <div className="field">
            <label>Priority</label>
            <select value={priority} onChange={e => setPriority(e.target.value)}>
              <option value="">All Priorities</option>
              <option value="ROUTINE">Routine</option>
              <option value="STAT">STAT</option>
            </select>
          </div>
          <div className="field">
            <label>Group Analytics By</label>
            <select value={groupBy} onChange={e => setGroupBy(e.target.value)}>
              <option value="modality">Investigation Wise</option>
              <option value="study">Study / Procedure Wise</option>
              <option value="doctor">Ordering Doctor Wise</option>
              <option value="status">Status Wise</option>
              <option value="priority">Priority Wise</option>
              <option value="encounter">Encounter (OP/IP) Wise</option>
              <option value="orderDate">Order Date Wise</option>
            </select>
          </div>
          {canFilterSource && (
            <div className="field">
              <label>Patient Source</label>
              <select value={patientSource} onChange={e => setPatientSource(e.target.value)}>
                <option value="ALL">All Patients</option>
                <option value="ACTUAL">Actual Patients</option>
                <option value="SYSTEM">System Generated</option>
              </select>
            </div>
          )}
        </div>
        <div className="form-actions" style={{ marginBottom: 16 }}>
          <button type="button" className="btn primary" onClick={load} disabled={busy}>
            <Search size={14} /> {busy ? 'Loading...' : 'Generate Radiology Report'}
          </button>
        </div>

        {error && <div className="notice error">{error}</div>}

        {report && (
          <div className="report-stats">
            <div className="stat"><div><small>TOTAL ORDERS / STUDIES</small><strong>{report.totalOrders} / {report.totalStudies}</strong></div></div>
            <div className="stat"><div><small>VERIFIED / PENDING</small><strong>{report.verifiedStudies} / {report.pendingStudies}</strong></div></div>
            <div className="stat"><div><small>STAT ORDERS</small><strong>{report.statOrders}</strong></div></div>
            <div className="stat"><div><small>CRITICAL / OVERDUE TAT</small><strong>{report.criticalFindings} / {report.overdueTatCount}</strong></div></div>
          </div>
        )}
      </div>

      {report && (
        <>
          <div className="card search-card">
            <h2 style={{ marginTop: 0 }}>Grouped Breakdown ({(report.groupedBreakdown || []).length})</h2>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Group</th>
                    <th>Orders</th>
                    <th>Studies</th>
                    <th>Verified</th>
                    <th>STAT</th>
                    <th>Critical Findings</th>
                  </tr>
                </thead>
                <tbody>
                  {!report.groupedBreakdown || report.groupedBreakdown.length === 0 ? (
                    <tr><td colSpan={6} className="empty">No data for selected filters.</td></tr>
                  ) : groupedPag.pagedItems.map(g => (
                    <tr key={g.groupKey}>
                      <td><b>{g.groupKey}</b></td>
                      <td>{g.orderCount}</td>
                      <td>{g.studyCount}</td>
                      <td>{g.verifiedCount}</td>
                      <td>{g.statCount}</td>
                      <td>{g.criticalCount}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...groupedPag.paginationProps} />
          </div>

          <div className="card search-card">
            <h2 style={{ marginTop: 0 }}>Imaging Order Register ({(report.orders || []).length})</h2>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Order / Accession</th>
                    <th>Type</th>
                    <th>Patient</th>
                    <th>Studies</th>
                    <th>Doctor</th>
                    <th>Status</th>
                    <th>Report</th>
                  </tr>
                </thead>
                <tbody>
                  {!report.orders || report.orders.length === 0 ? (
                    <tr><td colSpan={7} className="empty">No radiology orders found.</td></tr>
                  ) : ordersPag.pagedItems.map(o => (
                    <tr key={o.id}>
                      <td><b>{o.radOrderNo}</b><small>{o.accessionNo}</small></td>
                      <td><span className="badge locked-badge">{o.encounterType}</span></td>
                      <td><b>{o.patientName}</b><small>{o.ipid || o.opid || o.pmrn}</small></td>
                      <td style={{ whiteSpace: 'normal' }}>{(o.items || []).map(i => i.studyName).join(', ')}</td>
                      <td>{o.orderingDoctor || '-'}</td>
                      <td><span className="badge source-actual">{o.status}</span></td>
                      <td>
                        <button
                          type="button"
                          className="btn light btn-sm"
                          onClick={() => exportRadiologyReportPdf({ order: o, action: 'print' })}
                        >
                          <Printer size={13} /> Print
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...ordersPag.paginationProps} />
          </div>
        </>
      )}
    </div>
  );
}
