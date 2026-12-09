import React, { useEffect, useRef, useState } from 'react';
import { jsPDF } from 'jspdf';
import autoTable from 'jspdf-autotable';
import { CheckCircle2, ClipboardCheck, Printer, Save, Send } from 'lucide-react';
import { useAuth } from './AuthContext';
import {
  acknowledgeNursingHandover,
  generateNursingHandover,
  getNursingHandovers,
  submitNursingHandover,
  updateNursingHandover
} from './api';
import { extractErrorMessage, scrollElementIntoView } from './opUtils';
import PaginationBar, { usePagination } from './PaginationBar';
import { applyPageFooters, getPrintConfig } from './pdfReportUtils';

const SHIFTS = ['MORNING', 'EVENING', 'NIGHT'];

function printHandoverPdf(handover) {
  const doc = new jsPDF({ orientation: 'landscape', unit: 'mm', format: 'a4' });
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(12);
  doc.setTextColor(13, 148, 136);
  doc.text(`NURSING SHIFT HANDOVER REPORT (${handover.handoverCode})`, 12, 14);

  doc.setFont('helvetica', 'normal');
  doc.setFontSize(9);
  doc.setTextColor(30, 41, 59);
  doc.text(
    `Ward: ${handover.wardName}   |   Date: ${handover.shiftDate}   |   Shift: ${handover.shiftType}   |   Status: ${handover.status}`,
    12,
    21
  );
  doc.text(
    `Outgoing Nurse: ${handover.outgoingNurse || '-'}   |   Incoming Nurse: ${handover.incomingNurse || '-'}   |   Admitted: ${handover.admittedCount}   |   Critical: ${handover.criticalCount}`,
    12,
    26.5
  );

  autoTable(doc, {
    startY: 32,
    margin: { left: 12, right: 12, bottom: 14 },
    head: [['Bed', 'Patient / IPID', 'Vitals & Diet', 'S - Situation', 'B - Background', 'A - Assessment', 'R - Recommendation']],
    body: (handover.items || []).map(i => [
      i.bedNumber || '-',
      `${i.patientName}\n${i.ipid}`,
      `${i.latestVitalsSummary || '-'}\nDiet: ${i.activeDietSummary || '-'}\nTasks: ${i.pendingTasksCount} | Meds: ${i.dueMedsCount}`,
      i.situation || '-',
      i.background || '-',
      i.assessment || '-',
      i.recommendation || '-'
    ]),
    styles: { fontSize: 7.5, cellPadding: 2.2 }
  });

  applyPageFooters(doc, getPrintConfig(), `NURSING SHIFT HANDOVER REPORT (${handover.handoverCode})`, {
    marginX: 12,
    alwaysShowPageNumber: true
  });
  doc.save(`${handover.handoverCode}_${handover.wardName}.pdf`);
}

export default function ShiftHandoverScreen({ wardName, wards = [] }) {
  const { hasPermission } = useAuth();
  const canCare = hasPermission('NURSING_CARE');

  const [selectedWard, setSelectedWard] = useState(wardName || (wards[0]?.wardName || ''));
  const [shiftDate, setShiftDate] = useState(() => new Date().toISOString().slice(0, 10));
  const [shiftType, setShiftType] = useState('MORNING');
  const [history, setHistory] = useState([]);
  const [activeHandover, setActiveHandover] = useState(null);
  const [openSeq, setOpenSeq] = useState(0);
  const handoverFormRef = useRef(null);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);
  const [busy, setBusy] = useState(false);
  const handoverItemsPag = usePagination(activeHandover?.items || [], 10);
  const historyPag = usePagination(history, 10);

  useEffect(() => {
    if (activeHandover && openSeq > 0 && handoverFormRef.current) {
      scrollElementIntoView(handoverFormRef.current, 'start');
    }
  }, [activeHandover, openSeq]);

  useEffect(() => {
    if (wardName) setSelectedWard(wardName);
    else if (!selectedWard && wards.length > 0) setSelectedWard(wards[0].wardName);
  }, [wardName, wards]);

  const loadHistory = async () => {
    try {
      const { data } = await getNursingHandovers({
        wardName: selectedWard || undefined,
        status: 'ALL'
      });
      setHistory(data || []);
    } catch {
      setHistory([]);
    }
  };

  useEffect(() => {
    loadHistory();
  }, [selectedWard]);

  const handleGenerate = async () => {
    if (!selectedWard) {
      setIsError(true);
      setNotice('Please select a specific ward to generate a shift handover.');
      return;
    }
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const { data } = await generateNursingHandover(shiftDate, shiftType, selectedWard);
      setActiveHandover(data);
      setNotice(`Loaded ${data.handoverCode} (${data.status}) with ${data.items?.length || 0} patients.`);
      loadHistory();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to generate shift handover.'));
    } finally {
      setBusy(false);
    }
  };

  const updateItemField = (itemId, field, value) => {
    setActiveHandover(prev => ({
      ...prev,
      items: (prev.items || []).map(it => (it.id === itemId ? { ...it, [field]: value } : it))
    }));
  };

  const handleSaveNotes = async () => {
    if (!activeHandover) return;
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const payload = {
        wardSummaryNotes: activeHandover.wardSummaryNotes || '',
        items: (activeHandover.items || []).map(it => ({
          itemId: it.id,
          situation: it.situation,
          background: it.background,
          assessment: it.assessment,
          recommendation: it.recommendation
        }))
      };
      const { data } = await updateNursingHandover(activeHandover.id, payload);
      setActiveHandover(data);
      setNotice(`Saved SBAR handover notes for ${data.handoverCode}.`);
      loadHistory();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to update handover.'));
    } finally {
      setBusy(false);
    }
  };

  const handleSubmit = async () => {
    if (!activeHandover) return;
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      await handleSaveNotes();
      const { data } = await submitNursingHandover(activeHandover.id);
      setActiveHandover(data);
      setNotice(`Submitted shift handover ${data.handoverCode} for incoming nurse review.`);
      loadHistory();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to submit handover.'));
    } finally {
      setBusy(false);
    }
  };

  const handleAcknowledge = async () => {
    if (!activeHandover) return;
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const { data } = await acknowledgeNursingHandover(activeHandover.id);
      setActiveHandover(data);
      setNotice(`Acknowledged ${data.handoverCode} by ${data.incomingNurse}.`);
      loadHistory();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to acknowledge handover.'));
    } finally {
      setBusy(false);
    }
  };

  const locked = activeHandover?.status === 'ACKNOWLEDGED';

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon">
            <ClipboardCheck size={18} />
          </div>
          <div>
            <h2>Handover &amp; Shift Reports (SBAR)</h2>
            <p>
              Generate ward handover from live census, update SBAR patient notes, submit outgoing
              handover, and record incoming nurse acknowledgement.
            </p>
          </div>
        </div>

        <div className="four-col-grid" style={{ marginBottom: 12 }}>
          <div className="field">
            <label>Ward *</label>
            <select value={selectedWard} onChange={e => setSelectedWard(e.target.value)}>
              <option value="">-- Select Ward --</option>
              {wards.map(w => (
                <option key={w.wardName} value={w.wardName}>
                  {w.wardName}
                </option>
              ))}
            </select>
          </div>
          <div className="field">
            <label>Shift Date</label>
            <input
              type="date"
              value={shiftDate}
              onChange={e => setShiftDate(e.target.value)}
            />
          </div>
          <div className="field">
            <label>Shift</label>
            <select value={shiftType} onChange={e => setShiftType(e.target.value)}>
              {SHIFTS.map(s => (
                <option key={s} value={s}>
                  {s}
                </option>
              ))}
            </select>
          </div>
          <div className="field" style={{ justifyContent: 'flex-end' }}>
            <button
              type="button"
              className="btn primary"
              onClick={handleGenerate}
              disabled={busy || !selectedWard}
            >
              Generate / Load Shift Handover
            </button>
          </div>
        </div>
      </div>

      {notice && <div className={`notice ${isError ? 'error' : 'success'}`}>{notice}</div>}

      {activeHandover && (
        <div ref={handoverFormRef} className="card form-card">
          <div className="saved-ticket" style={{ marginBottom: 14 }}>
            <div>
              <strong>
                {activeHandover.handoverCode} · {activeHandover.wardName} ({activeHandover.shiftDate}{' '}
                · {activeHandover.shiftType})
              </strong>
              <small style={{ display: 'block', marginTop: 4 }}>
                Outgoing: <b>{activeHandover.outgoingNurse}</b> · Incoming:{' '}
                <b>{activeHandover.incomingNurse || 'Pending'}</b> · Census:{' '}
                {activeHandover.admittedCount} · Critical: {activeHandover.criticalCount}
              </small>
            </div>
            <div className="row-actions">
              <span className={`pill ${activeHandover.status === 'ACKNOWLEDGED' ? 'green' : ''}`}>
                {activeHandover.status}
              </span>
              <button
                type="button"
                className="btn outline btn-sm"
                onClick={() => printHandoverPdf(activeHandover)}
              >
                <Printer size={14} /> Print Report PDF
              </button>
            </div>
          </div>

          <div className="field" style={{ marginBottom: 16 }}>
            <label>General Ward Shift Summary Notes</label>
            <textarea
              rows={2}
              disabled={locked}
              value={activeHandover.wardSummaryNotes || ''}
              onChange={e =>
                setActiveHandover(prev => ({ ...prev, wardSummaryNotes: e.target.value }))
              }
              placeholder="Equipment check, narcotic count, pending admissions/transfers..."
            />
          </div>

          {(activeHandover.items || []).length === 0 ? (
            <div className="empty">No active admitted patients in this ward during generation.</div>
          ) : (
            <>
            <div style={{ display: 'flex', flexDirection: 'column', gap: 12 }}>
              {handoverItemsPag.pagedItems.map(item => (
                <div
                  key={item.id}
                  style={{
                    border: '1px solid #e2e8f0',
                    borderRadius: 10,
                    padding: 12,
                    background: '#f8fafc'
                  }}
                >
                  <div
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      flexWrap: 'wrap',
                      gap: 8,
                      marginBottom: 8
                    }}
                  >
                    <strong>
                      Bed {item.bedNumber} · {item.patientName} ({item.ipid}) · {item.doctor}
                    </strong>
                    <small style={{ color: '#475569' }}>
                      {item.latestVitalsSummary} · Diet: <b>{item.activeDietSummary}</b> · Tasks:{' '}
                      <b>{item.pendingTasksCount}</b> · Due Meds: <b>{item.dueMedsCount}</b>
                    </small>
                  </div>
                  <div className="four-col-grid" style={{ marginBottom: 0 }}>
                    <div className="field">
                      <label>S · Situation</label>
                      <input
                        disabled={locked}
                        value={item.situation || ''}
                        onChange={e => updateItemField(item.id, 'situation', e.target.value)}
                      />
                    </div>
                    <div className="field">
                      <label>B · Background</label>
                      <input
                        disabled={locked}
                        value={item.background || ''}
                        onChange={e => updateItemField(item.id, 'background', e.target.value)}
                      />
                    </div>
                    <div className="field">
                      <label>A · Assessment</label>
                      <input
                        disabled={locked}
                        value={item.assessment || ''}
                        onChange={e => updateItemField(item.id, 'assessment', e.target.value)}
                      />
                    </div>
                    <div className="field">
                      <label>R · Recommendation</label>
                      <input
                        disabled={locked}
                        value={item.recommendation || ''}
                        onChange={e => updateItemField(item.id, 'recommendation', e.target.value)}
                      />
                    </div>
                  </div>
                </div>
              ))}
            </div>
            <PaginationBar {...handoverItemsPag.paginationProps} />
            </>
          )}

          {canCare && !locked && (
            <div className="actions" style={{ marginTop: 16 }}>
              <button
                type="button"
                className="btn outline"
                disabled={busy}
                onClick={handleSaveNotes}
              >
                <Save size={15} /> Save Draft Notes
              </button>
              {activeHandover.status === 'DRAFT' && (
                <button
                  type="button"
                  className="btn primary"
                  disabled={busy}
                  onClick={handleSubmit}
                >
                  <Send size={15} /> Submit Handover
                </button>
              )}
              <button
                type="button"
                className="btn primary"
                disabled={busy}
                onClick={handleAcknowledge}
              >
                <CheckCircle2 size={15} /> Incoming Nurse Acknowledge
              </button>
            </div>
          )}
        </div>
      )}

      <div className="card search-card">
        <h2 style={{ marginTop: 0 }}>Shift Handover Reports History ({history.length})</h2>
        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Code</th>
                <th>Date / Shift / Ward</th>
                <th>Census / Critical</th>
                <th>Outgoing / Incoming</th>
                <th>Status</th>
                <th />
              </tr>
            </thead>
            <tbody>
              {history.length === 0 ? (
                <tr>
                  <td colSpan={6} className="empty">
                    No shift handovers recorded yet.
                  </td>
                </tr>
              ) : (
                historyPag.pagedItems.map(h => (
                  <tr key={h.id}>
                    <td>
                      <b>{h.handoverCode}</b>
                    </td>
                    <td>
                      {h.shiftDate} · {h.shiftType} · <b>{h.wardName}</b>
                    </td>
                    <td>
                      {h.admittedCount} pts / {h.criticalCount} critical
                    </td>
                    <td>
                      {h.outgoingNurse} → {h.incomingNurse || 'Pending'}
                    </td>
                    <td>
                      <span className={`pill ${h.status === 'ACKNOWLEDGED' ? 'green' : ''}`}>
                        {h.status}
                      </span>
                    </td>
                    <td>
                      <div className="row-actions">
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => {
                            setActiveHandover(h);
                            setOpenSeq(s => s + 1);
                          }}
                        >
                          Open
                        </button>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => printHandoverPdf(h)}
                        >
                          <Printer size={13} /> PDF
                        </button>
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar {...historyPag.paginationProps} />
      </div>
    </div>
  );
}
