import React, { useEffect, useState } from 'react';
import { BarChart3, Download, Printer, RefreshCw } from 'lucide-react';
import { getMrdAnalytics } from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import { exportTablePdf } from './pdfReportUtils';
import { extractErrorMessage, getTodayIso } from './opUtils';

export default function MrdReportsScreen() {
  const { hasPermission } = useAuth();
  const canFilterSource = hasPermission('REPORT_PATIENT_SOURCE');

  const today = getTodayIso();
  const thirtyDaysAgo = new Date(Date.now() - 29 * 86400000).toISOString().slice(0, 10);

  const [fromDate, setFromDate] = useState(thirtyDaysAgo);
  const [toDate, setToDate] = useState(today);
  const [patientSource, setPatientSource] = useState('ALL');
  const [report, setReport] = useState(null);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  const load = async () => {
    setBusy(true);
    setError('');
    try {
      const res = await getMrdAnalytics({
        fromDate: fromDate || undefined,
        toDate: toDate || undefined,
        patientSource: canFilterSource ? patientSource : 'ALL'
      });
      setReport(res.data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load MRD analytics.'));
    } finally {
      setBusy(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const exportMorbidityPdf = action => {
    if (!report) return;
    exportTablePdf({
      action,
      filename: `mrd-morbidity-report-${report.fromDate}-to-${report.toDate}.pdf`,
      title: 'MRD Hospital Statistics & Top ICD-10 Morbidity Report',
      subtitle: `Period: ${report.fromDate} to ${report.toDate} · Scope: ${report.scope}`,
      summaryLine: `Discharges: ${report.totalDischarges} | ALOS: ${report.averageLengthOfStayDays}d | BOR: ${report.bedOccupancyRatePct}% (${report.totalActiveBeds} beds) | Death Rate: ${report.grossDeathRatePct}% | LAMA/DAMA: ${report.lamaDamaRatePct}% | MLC: ${report.mlcCount} | Births: ${report.birthCount}`,
      head: [['ICD-10 Code', 'Diagnosis / Condition', 'Encounter Count']],
      body: (report.topDiagnoses || []).map(r => [r.icdCode, r.icdTitle, String(r.count)])
    });
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><BarChart3 size={18} /></div>
          <div className="section-heading-row" style={{ flex: 1 }}>
            <div>
              <h2>MRD Statutory, NABH &amp; Morbidity Analytics</h2>
              <p>Hospital census indicators (ALOS, BOR, Mortality, LAMA/DAMA), ICD-10 morbidity ranking, and overdue audits.</p>
            </div>
            <div className="actions">
              <button type="button" className="btn outline btn-sm" onClick={() => exportMorbidityPdf('print')} disabled={!report}>
                <Printer size={14} /> Print PDF
              </button>
              <button type="button" className="btn light btn-sm" onClick={() => exportMorbidityPdf('download')} disabled={!report}>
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
          {canFilterSource && (
            <div className="field">
              <label>Patient Source</label>
              <select value={patientSource} onChange={e => setPatientSource(e.target.value)}>
                <option value="ALL">All Patients</option>
                <option value="ACTUAL">Actual Patients Only</option>
              </select>
            </div>
          )}
          <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
            <button type="button" className="btn primary" style={{ minHeight: 40 }} onClick={load} disabled={busy}>
              <RefreshCw size={14} /> {busy ? 'Running...' : 'Run Report'}
            </button>
          </div>
        </div>

        {error && <div className="notice error">{error}</div>}

        {report && (
          <div className="stats">
            <div className="stat">
              <div><small>Discharges / MRD Received</small><strong>{report.totalDischarges} / {report.mrdFilesReceived}</strong></div>
            </div>
            <div className="stat">
              <div><small>Average Length of Stay (ALOS)</small><strong>{report.averageLengthOfStayDays} days</strong></div>
            </div>
            <div className="stat">
              <div><small>Bed Occupancy Rate (BOR)</small><strong>{report.bedOccupancyRatePct}% ({report.totalActiveBeds} beds)</strong></div>
            </div>
            <div className="stat">
              <div><small>Gross Death Rate</small><strong>{report.deathCount} ({report.grossDeathRatePct}%)</strong></div>
            </div>
            <div className="stat">
              <div><small>LAMA / DAMA Rate</small><strong>{report.lamaDamaCount} ({report.lamaDamaRatePct}%)</strong></div>
            </div>
            <div className="stat">
              <div><small>MLC / Births / Coded Files</small><strong>{report.mlcCount} / {report.birthCount} / {report.mrdFilesCoded}</strong></div>
            </div>
          </div>
        )}
      </div>

      {report && (
        <>
          <div className="card search-card">
            <h3 style={{ marginTop: 0 }}>Top ICD-10 Diagnoses (Morbidity Index)</h3>
            {report.topDiagnoses.length === 0 ? (
              <div className="empty">No ICD-10 coded encounters in this date range yet.</div>
            ) : (
              <div className="table-wrap">
                <table className="data-table fit-page-table">
                  <thead>
                    <tr>
                      <th style={{ width: '8%' }}>#</th>
                      <th style={{ width: '16%' }}>ICD-10 Code</th>
                      <th style={{ width: '64%' }}>Diagnosis / Procedure Title</th>
                      <th style={{ width: '12%' }}>Cases</th>
                    </tr>
                  </thead>
                  <tbody>
                    {report.topDiagnoses.map((row, idx) => (
                      <tr key={`${row.icdCode}-${idx}`}>
                        <td>{idx + 1}</td>
                        <td><strong>{row.icdCode}</strong></td>
                        <td>{row.icdTitle}</td>
                        <td>{row.count}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <div className="card search-card">
            <h3 style={{ marginTop: 0 }}>Overdue Checked-Out Files ({report.overdueMovements.length})</h3>
            {report.overdueMovements.length === 0 ? (
              <div className="empty">No overdue physical case sheets.</div>
            ) : (
              <div className="table-wrap">
                <table className="data-table fit-page-table">
                  <thead>
                    <tr>
                      <th style={{ width: '16%' }}>MRD File #</th>
                      <th style={{ width: '24%' }}>Patient</th>
                      <th style={{ width: '18%' }}>Borrowed By</th>
                      <th style={{ width: '15%' }}>Department</th>
                      <th style={{ width: '15%' }}>Purpose</th>
                      <th style={{ width: '12%' }}>Due Date</th>
                    </tr>
                  </thead>
                  <tbody>
                    {report.overdueMovements.map(m => (
                      <tr key={m.id}>
                        <td><strong>{m.mrdFileNumber}</strong></td>
                        <td>{m.patientName} ({m.pmrn})</td>
                        <td>{m.borrowedBy}</td>
                        <td>{m.borrowerDepartment || '-'}</td>
                        <td>{m.purpose}</td>
                        <td><span className="badge inactive">{m.dueDate}</span></td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>

          <div className="card search-card">
            <h3 style={{ marginTop: 0 }}>Open NABH Case Sheet Deficiencies ({report.openDeficiencies.length})</h3>
            {report.openDeficiencies.length === 0 ? (
              <div className="empty">No open deficiencies.</div>
            ) : (
              <div className="table-wrap">
                <table className="data-table fit-page-table">
                  <thead>
                    <tr>
                      <th style={{ width: '15%' }}>MRD File #</th>
                      <th style={{ width: '21%' }}>Patient</th>
                      <th style={{ width: '27%' }}>Missing / Deficient Item</th>
                      <th style={{ width: '12%' }}>Category</th>
                      <th style={{ width: '14%' }}>Assigned To</th>
                      <th style={{ width: '11%' }}>Due Date</th>
                    </tr>
                  </thead>
                  <tbody>
                    {report.openDeficiencies.map(d => (
                      <tr key={d.id}>
                        <td><strong>{d.mrdFileNumber}</strong></td>
                        <td>{d.patientName} ({d.pmrn})</td>
                        <td>{d.itemName}</td>
                        <td>{d.category}</td>
                        <td>{d.assignedTo || '-'}</td>
                        <td>{d.dueDate || '-'}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            )}
          </div>
        </>
      )}
    </div>
  );
}
