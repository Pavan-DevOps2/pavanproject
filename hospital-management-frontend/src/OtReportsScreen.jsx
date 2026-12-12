import React, { useEffect, useRef, useState } from 'react';
import { BarChart3, Download, RefreshCw } from 'lucide-react';
import { getOtReports, getOtRooms } from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import { extractErrorMessage, formatMoney, getTodayIso, scrollElementIntoView } from './opUtils';

function monthAgoIso() {
  const d = new Date();
  d.setDate(d.getDate() - 30);
  return d.toISOString().slice(0, 10);
}

export default function OtReportsScreen({ onOpenCase }) {
  const { hasPermission } = useAuth();
  const canFilterSource = hasPermission('REPORT_PATIENT_SOURCE');

  const [fromDate, setFromDate] = useState(monthAgoIso());
  const [toDate, setToDate] = useState(getTodayIso());
  const [roomId, setRoomId] = useState('');
  const [patientSource, setPatientSource] = useState('ALL');
  const [rooms, setRooms] = useState([]);
  const [report, setReport] = useState(null);
  const [viewMode, setViewMode] = useState('register');
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const tableRef = useRef(null);

  const loadReport = async () => {
    setLoading(true);
    setError('');
    try {
      const [rRes, repRes] = await Promise.all([
        getOtRooms(),
        getOtReports({
          fromDate: fromDate || undefined,
          toDate: toDate || undefined,
          roomId: roomId || undefined,
          patientSource: canFilterSource ? patientSource : 'ALL'
        })
      ]);
      setRooms(rRes.data || []);
      setReport(repRes.data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load OT reports.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadReport();
  }, []);

  const exportCsv = () => {
    if (!report) return;
    const rows = viewMode === 'implants'
      ? [
          ['OT Case #', 'Date', 'UHID', 'Patient', 'IPID', 'Procedure', 'Surgeon', 'Implant', 'Manufacturer', 'Lot/Serial', 'UDI', 'Qty', 'Amount'],
          ...(report.implants || []).map(i => [
            i.otCaseNo, i.scheduledDate || '', i.pmrn, i.patientName, i.ipid || '', i.procedureName,
            i.primarySurgeon, i.itemName, i.manufacturer || '', i.lotSerialNo || '', i.udiCode || '', i.quantity, i.totalAmount
          ])
        ]
      : [
          ['OT Case #', 'Date', 'UHID', 'Patient', 'IPID/OPID', 'Procedure', 'Specialty', 'Suite', 'Surgeon', 'Anesthetist', 'Priority', 'Status', 'Billed Amount', 'Remarks'],
          ...(report.cases || []).map(c => [
            c.otCaseNo, c.scheduledDate || '', c.pmrn, c.patientName, c.ipid || c.opid || '',
            c.procedureName, c.specialty, c.otRoomCode || '', c.primarySurgeon, c.anesthetist || '',
            c.priority, c.status, c.billedAmount || 0, c.remarks || ''
          ])
        ];
    const csv = rows.map(r => r.map(v => `"${String(v ?? '').replace(/"/g, '""')}"`).join(',')).join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `ot-${viewMode}-${fromDate}-to-${toDate}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><BarChart3 size={18} /></div>
          <div className="section-heading-row" style={{ flex: 1 }}>
            <div>
              <h2>OT Surgery Register, Implant Traceability &amp; NABH Indicators</h2>
              <p>Analyze OT utilization, WHO Surgical Safety compliance, antibiotic timing, cancellations, and implant UDI logs.</p>
            </div>
            <div style={{ display: 'flex', gap: 8 }}>
              <button type="button" className="btn outline btn-sm" onClick={exportCsv} disabled={!report}>
                <Download size={14} /> Export CSV
              </button>
              <button type="button" className="btn primary btn-sm" onClick={loadReport} disabled={loading}>
                <RefreshCw size={14} /> {loading ? 'Loading...' : 'Run Report'}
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
            <label>OT Suite</label>
            <select value={roomId} onChange={e => setRoomId(e.target.value)}>
              <option value="">All OT Suites</option>
              {rooms.map(r => <option key={r.id} value={r.id}>{r.roomCode} — {r.roomName}</option>)}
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

        {error && <div className="notice error">{error}</div>}

        {report && (
          <div className="stats" style={{ gridTemplateColumns: 'repeat(4, 1fr)', marginBottom: 0 }}>
            <div className="stat">
              <div>
                <small>Total / Completed Cases</small>
                <strong>{report.totalCases} / {report.completedCases}</strong>
              </div>
            </div>
            <div className="stat">
              <div>
                <small>WHO Checklist Compliance</small>
                <strong>{report.whoChecklistCompliancePct}%</strong>
              </div>
            </div>
            <div className="stat">
              <div>
                <small>Abx &le; 60m / Cancel Rate</small>
                <strong>{report.antibiotic60MinCompliancePct}% / {report.cancellationRatePct}%</strong>
              </div>
            </div>
            <div className="stat">
              <div>
                <small>Avg Duration / Billed</small>
                <strong>{report.averageDurationMinutes}m · {formatMoney(report.totalBilledAmount)}</strong>
              </div>
            </div>
          </div>
        )}
      </div>

      <div className="tabs">
        <button type="button" className={viewMode === 'register' ? 'selected' : ''} onClick={() => { setViewMode('register'); setTimeout(() => scrollElementIntoView(tableRef.current, 'start'), 40); }}>
          OT Surgery Register ({report?.cases?.length || 0})
        </button>
        <button type="button" className={viewMode === 'implants' ? 'selected' : ''} onClick={() => { setViewMode('implants'); setTimeout(() => scrollElementIntoView(tableRef.current, 'start'), 40); }}>
          Implant Traceability Register ({report?.implants?.length || 0})
        </button>
      </div>

      {report && viewMode === 'register' && (
        <div ref={tableRef} className="card search-card">
          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th>Case # / Date</th>
                  <th>Patient</th>
                  <th>Procedure &amp; Suite</th>
                  <th>Surgeon / Anesthetist</th>
                  <th>WHO / Note</th>
                  <th>Remarks</th>
                  <th>Status / Billing</th>
                </tr>
              </thead>
              <tbody>
                {(report.cases || []).length === 0 ? (
                  <tr><td colSpan={7} className="empty">No OT cases in selected range.</td></tr>
                ) : (
                  report.cases.map(c => (
                    <tr key={c.id}>
                      <td>
                        <b>{c.otCaseNo}</b>
                        <small>{c.scheduledDate || '-'}</small>
                      </td>
                      <td>
                        <b>{c.patientName}</b>
                        <small>{c.pmrn} · {c.ipid || c.opid || 'OP'}</small>
                      </td>
                      <td>
                        <b>{c.procedureName}</b>
                        <small>{c.specialty} · {c.otRoomCode || '-'}</small>
                      </td>
                      <td>
                        <b>{c.primarySurgeon}</b>
                        <small>Anesth: {c.anesthetist || '-'}</small>
                      </td>
                      <td>
                        <small>WHO: {c.whoSignInDone ? 'Y' : 'N'}/{c.whoTimeOutDone ? 'Y' : 'N'}/{c.whoSignOutDone ? 'Y' : 'N'}</small>
                        <small>Note Signed: {c.operativeNoteSigned ? 'Yes' : 'No'}</small>
                      </td>
                      <td><small>{c.remarks || '-'}</small></td>
                      <td>
                        <span className="pill">{c.status}</span>
                        <small>{c.billingStatus} · {formatMoney(c.billedAmount)}</small>
                        {onOpenCase && (
                          <button type="button" className="btn light btn-sm" style={{ marginTop: 4 }} onClick={() => onOpenCase(c.id)}>
                            View
                          </button>
                        )}
                      </td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {report && viewMode === 'implants' && (
        <div ref={tableRef} className="card search-card">
          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th>Case # / Date</th>
                  <th>Patient</th>
                  <th>Procedure / Surgeon</th>
                  <th>Implant &amp; Manufacturer</th>
                  <th>Lot / Serial / UDI</th>
                  <th>Qty / Amount</th>
                </tr>
              </thead>
              <tbody>
                {(report.implants || []).length === 0 ? (
                  <tr><td colSpan={6} className="empty">No implants logged in selected range.</td></tr>
                ) : (
                  report.implants.map((i, idx) => (
                    <tr key={`${i.otCaseNo}-${idx}`}>
                      <td><b>{i.otCaseNo}</b><small>{i.scheduledDate}</small></td>
                      <td><b>{i.patientName}</b><small>{i.pmrn} · {i.ipid || '-'}</small></td>
                      <td><b>{i.procedureName}</b><small>{i.primarySurgeon}</small></td>
                      <td><b>{i.itemName}</b><small>{i.manufacturer || '-'}</small></td>
                      <td>Lot: {i.lotSerialNo || '-'}<small>UDI: {i.udiCode || '-'}</small></td>
                      <td>{i.quantity} · {formatMoney(i.totalAmount)}</td>
                    </tr>
                  ))
                )}
              </tbody>
            </table>
          </div>
        </div>
      )}
    </div>
  );
}
