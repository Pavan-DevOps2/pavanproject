import React, { useEffect, useState } from 'react';
import { AlertCircle, ClipboardList, PlusCircle, Syringe } from 'lucide-react';
import { useAuth } from './AuthContext';
import {
  createNursingLine,
  createNursingProgressNote,
  getNursingLines,
  getNursingProgressNotes,
  removeNursingLine,
  searchIpAdmissions
} from './api';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar, { usePagination } from './PaginationBar';
import { extractErrorMessage } from './opUtils';

const NOTE_TYPES = ['DAR', 'FALL_ASSESSMENT', 'WOUND', 'EDUCATION'];
const LINE_TYPES = ['IV_CANNULA', 'FOLEY_CATHETER', 'RT_TUBE', 'CENTRAL_LINE', 'SURGICAL_DRAIN'];

export default function NursingNotesLinesScreen({ wardName = '', preselectedIpid = '', embedded = false }) {
  const { hasPermission } = useAuth();
  const canCare = hasPermission('NURSING_CARE');

  const [subTab, setSubTab] = useState('notes');
  const [admitted, setAdmitted] = useState([]);
  const [filterIpid, setFilterIpid] = useState(preselectedIpid || '');
  const [notes, setNotes] = useState([]);
  const [lines, setLines] = useState([]);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);

  const [noteForm, setNoteForm] = useState({
    ipid: preselectedIpid || '',
    noteType: 'DAR',
    dataText: '',
    actionText: '',
    responseText: '',
    morseFallScore: '',
    bradenScore: ''
  });

  const [lineForm, setLineForm] = useState({
    ipid: preselectedIpid || '',
    lineType: 'IV_CANNULA',
    site: '',
    gaugeOrSize: '',
    dueReplacementAt: '',
    notes: ''
  });

  useEffect(() => {
    if (preselectedIpid) {
      setFilterIpid(preselectedIpid);
      setNoteForm(f => ({ ...f, ipid: preselectedIpid }));
      setLineForm(f => ({ ...f, ipid: preselectedIpid }));
    }
  }, [preselectedIpid]);

  const loadAll = async () => {
    try {
      const [admRes, notesRes, linesRes] = await Promise.all([
        searchIpAdmissions('', 'ADMITTED'),
        getNursingProgressNotes({ ipid: filterIpid || undefined, wardName: wardName || undefined }),
        getNursingLines({ ipid: filterIpid || undefined, wardName: wardName || undefined, status: 'ALL' })
      ]);
      setAdmitted((admRes.data || []).filter(a => !wardName || a.wardName === wardName));
      setNotes(notesRes.data || []);
      setLines(linesRes.data || []);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load nursing notes & lines.'));
    }
  };

  useEffect(() => {
    loadAll();
  }, [wardName, filterIpid]);

  const handleCreateNote = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      await createNursingProgressNote({
        ...noteForm,
        morseFallScore: noteForm.morseFallScore !== '' ? Number(noteForm.morseFallScore) : null,
        bradenScore: noteForm.bradenScore !== '' ? Number(noteForm.bradenScore) : null
      });
      setNotice(`Saved ${noteForm.noteType} nursing progress note for ${noteForm.ipid}.`);
      setNoteForm(f => ({ ...f, dataText: '', actionText: '', responseText: '', morseFallScore: '', bradenScore: '' }));
      loadAll();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to save nursing progress note.'));
    } finally {
      setBusy(false);
    }
  };

  const handleCreateLine = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      await createNursingLine({
        ...lineForm,
        dueReplacementAt: lineForm.dueReplacementAt || null
      });
      setNotice(`Added ${lineForm.lineType} tracker for ${lineForm.ipid}.`);
      setLineForm(f => ({ ...f, site: '', gaugeOrSize: '', dueReplacementAt: '', notes: '' }));
      loadAll();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to add invasive line.'));
    } finally {
      setBusy(false);
    }
  };

  const handleRemoveLine = async id => {
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      await removeNursingLine(id, 'Removed as per bedside protocol');
      setNotice('Line/tube marked as REMOVED.');
      loadAll();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to mark line removed.'));
    } finally {
      setBusy(false);
    }
  };

  const notesPag = usePagination(notes, 10);
  const linesPag = usePagination(lines, 10);
  const overdueCount = lines.filter(l => l.overdue).length;

  return (
    <div className="old-reg-stack">
      <div className="tabs" style={{ marginBottom: 12 }}>
        <button type="button" className={subTab === 'notes' ? 'selected' : ''} onClick={() => setSubTab('notes')}>
          <ClipboardList size={15} /> Nursing DAR Notes ({notes.length})
        </button>
        <button type="button" className={subTab === 'lines' ? 'selected' : ''} onClick={() => setSubTab('lines')}>
          <Syringe size={15} /> Lines, Tubes &amp; Drains ({lines.filter(l => l.status === 'ACTIVE').length} active
          {overdueCount > 0 ? ` · ${overdueCount} overdue` : ''})
        </button>
      </div>

      {notice && (
        <div className={`notice ${isError ? 'error' : 'success'}`}>
          <span>{notice}</span>
          <button type="button" className="notice-close" onClick={() => setNotice('')}>×</button>
        </div>
      )}

      {subTab === 'notes' && (
        <>
          {canCare && (
            <form className="card form-card" onSubmit={handleCreateNote}>
              <h2 style={{ marginTop: 0 }}>Record Nursing Progress Note (DAR / Risk Assessment)</h2>
              {!embedded && (
                <div className="field" style={{ marginBottom: 12 }}>
                  <label>Admitted Patient *</label>
                  <IpPatientPicker
                    patients={admitted}
                    selectedIpid={noteForm.ipid}
                    onSelect={p => setNoteForm(f => ({ ...f, ipid: p ? p.ipid : '' }))}
                  />
                </div>
              )}
              <div className="four-col-grid" style={{ marginBottom: 12 }}>
                <div className="field">
                  <label>Note Type</label>
                  <select value={noteForm.noteType} onChange={e => setNoteForm(f => ({ ...f, noteType: e.target.value }))}>
                    {NOTE_TYPES.map(t => <option key={t} value={t}>{t}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>Morse Fall Score (optional)</label>
                  <input type="number" min="0" max="125" value={noteForm.morseFallScore} onChange={e => setNoteForm(f => ({ ...f, morseFallScore: e.target.value }))} placeholder="0 - 125" />
                </div>
                <div className="field">
                  <label>Braden Ulcer Score (optional)</label>
                  <input type="number" min="6" max="23" value={noteForm.bradenScore} onChange={e => setNoteForm(f => ({ ...f, bradenScore: e.target.value }))} placeholder="6 - 23" />
                </div>
              </div>
              <div className="form-grid" style={{ marginBottom: 12 }}>
                <div className="field">
                  <label>D — Data (Observations / Assessment)</label>
                  <textarea rows={2} value={noteForm.dataText} onChange={e => setNoteForm(f => ({ ...f, dataText: e.target.value }))} />
                </div>
                <div className="field">
                  <label>A — Action (Nursing Intervention)</label>
                  <textarea rows={2} value={noteForm.actionText} onChange={e => setNoteForm(f => ({ ...f, actionText: e.target.value }))} />
                </div>
              </div>
              <div className="field" style={{ marginBottom: 12 }}>
                <label>R — Response (Patient Outcome / Education)</label>
                <textarea rows={2} value={noteForm.responseText} onChange={e => setNoteForm(f => ({ ...f, responseText: e.target.value }))} />
              </div>
              <button type="submit" className="btn primary" disabled={busy || !noteForm.ipid}>
                <PlusCircle size={15} /> Save DAR Note
              </button>
            </form>
          )}

          <div className="card search-card">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10, marginBottom: 10 }}>
              <h2 style={{ margin: 0 }}>Nursing Progress Notes History ({notes.length})</h2>
              {!embedded && (
                <div style={{ minWidth: 300 }}>
                  <IpPatientPicker patients={admitted} selectedIpid={filterIpid} onSelect={p => setFilterIpid(p ? p.ipid : '')} placeholder="Filter by patient..." />
                </div>
              )}
            </div>
            <div className="table-wrap">
              <table className="data-table fit-page-table">
                <thead>
                  <tr>
                    <th style={{ width: '16%' }}>Time / Type</th>
                    <th style={{ width: '18%' }}>Patient / Bed</th>
                    <th style={{ width: '40%' }}>DAR Summary</th>
                    <th style={{ width: '14%' }}>Scores</th>
                    <th style={{ width: '12%' }}>Nurse</th>
                  </tr>
                </thead>
                <tbody>
                  {notes.length === 0 ? (
                    <tr><td colSpan={5} className="empty">No nursing progress notes recorded.</td></tr>
                  ) : (
                    notesPag.pagedItems.map(n => (
                      <tr key={n.id}>
                        <td>
                          <b>{n.noteType}</b>
                          <small style={{ display: 'block' }}>{n.recordedAt ? new Date(n.recordedAt).toLocaleString('en-IN') : '-'}</small>
                        </td>
                        <td><b>{n.patientName}</b><small style={{ display: 'block' }}>{n.ipid} · {n.wardName}/{n.bedNumber}</small></td>
                        <td style={{ maxWidth: 340 }}>
                          {n.dataText && <div><b>D:</b> {n.dataText}</div>}
                          {n.actionText && <div><b>A:</b> {n.actionText}</div>}
                          {n.responseText && <div><b>R:</b> {n.responseText}</div>}
                        </td>
                        <td>
                          {n.morseFallScore != null && <span className="pill amber" style={{ marginRight: 4 }}>Morse: {n.morseFallScore}</span>}
                          {n.bradenScore != null && <span className="pill">Braden: {n.bradenScore}</span>}
                        </td>
                        <td>{n.recordedByNurse || '-'}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
            <PaginationBar {...notesPag.paginationProps} />
          </div>
        </>
      )}

      {subTab === 'lines' && (
        <>
          {canCare && (
            <form className="card form-card" onSubmit={handleCreateLine}>
              <h2 style={{ marginTop: 0 }}>Insert / Track Invasive Line, Tube, or Drain</h2>
              {!embedded && (
                <div className="field" style={{ marginBottom: 12 }}>
                  <label>Admitted Patient *</label>
                  <IpPatientPicker
                    patients={admitted}
                    selectedIpid={lineForm.ipid}
                    onSelect={p => setLineForm(f => ({ ...f, ipid: p ? p.ipid : '' }))}
                  />
                </div>
              )}
              <div className="four-col-grid" style={{ marginBottom: 12 }}>
                <div className="field">
                  <label>Device Type *</label>
                  <select value={lineForm.lineType} onChange={e => setLineForm(f => ({ ...f, lineType: e.target.value }))}>
                    {LINE_TYPES.map(lt => <option key={lt} value={lt}>{lt}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>Anatomical Site</label>
                  <input value={lineForm.site} onChange={e => setLineForm(f => ({ ...f, site: e.target.value }))} placeholder="Right forearm / Urethral..." />
                </div>
                <div className="field">
                  <label>Gauge / Size</label>
                  <input value={lineForm.gaugeOrSize} onChange={e => setLineForm(f => ({ ...f, gaugeOrSize: e.target.value }))} placeholder="20G / 16Fr..." />
                </div>
                <div className="field">
                  <label>Due Replacement At (auto +72h for IV)</label>
                  <input type="datetime-local" value={lineForm.dueReplacementAt} onChange={e => setLineForm(f => ({ ...f, dueReplacementAt: e.target.value }))} />
                </div>
              </div>
              <div className="field" style={{ marginBottom: 12 }}>
                <label>Notes</label>
                <input value={lineForm.notes} onChange={e => setLineForm(f => ({ ...f, notes: e.target.value }))} placeholder="Patent, dressing dry & intact..." />
              </div>
              <button type="submit" className="btn primary" disabled={busy || !lineForm.ipid}>
                <PlusCircle size={15} /> Log Invasive Line
              </button>
            </form>
          )}

          <div className="card search-card">
            <h2 style={{ marginTop: 0 }}>Invasive Lines, Tubes &amp; Drains Registry ({lines.length})</h2>
            <div className="table-wrap">
              <table className="data-table fit-page-table">
                <thead>
                  <tr>
                    <th style={{ width: '19%' }}>Line / Site</th>
                    <th style={{ width: '19%' }}>Patient / Bed</th>
                    <th style={{ width: '18%' }}>Inserted</th>
                    <th style={{ width: '20%' }}>Due Replacement</th>
                    <th style={{ width: '10%' }}>Status</th>
                    <th style={{ width: '14%' }}>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {lines.length === 0 ? (
                    <tr><td colSpan={6} className="empty">No invasive lines or tubes tracked.</td></tr>
                  ) : (
                    linesPag.pagedItems.map(l => (
                      <tr key={l.id} style={l.overdue ? { background: '#fef2f2' } : undefined}>
                        <td>
                          <b>{l.lineType}</b> {l.gaugeOrSize ? `(${l.gaugeOrSize})` : ''}
                          <small style={{ display: 'block' }}>{l.site || '-'}</small>
                        </td>
                        <td><b>{l.patientName}</b><small style={{ display: 'block' }}>{l.ipid} · {l.wardName}/{l.bedNumber}</small></td>
                        <td>{l.insertedAt ? new Date(l.insertedAt).toLocaleString('en-IN') : '-'}<small style={{ display: 'block' }}>{l.insertedBy}</small></td>
                        <td>
                          {l.dueReplacementAt ? new Date(l.dueReplacementAt).toLocaleString('en-IN') : '-'}
                          {l.overdue && <span className="pill red" style={{ marginLeft: 4 }}><AlertCircle size={11} /> OVERDUE</span>}
                        </td>
                        <td><span className={`pill ${l.status === 'ACTIVE' ? 'amber' : 'green'}`}>{l.status}</span></td>
                        <td>
                          {canCare && l.status === 'ACTIVE' && (
                            <button type="button" className="btn outline btn-sm" disabled={busy} onClick={() => handleRemoveLine(l.id)}>
                              Mark Removed
                            </button>
                          )}
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
            <PaginationBar {...linesPag.paginationProps} />
          </div>
        </>
      )}
    </div>
  );
}
