import React, { useEffect, useRef, useState } from 'react';
import {
  AlertTriangle,
  Archive,
  CheckCircle2,
  ClipboardCheck,
  FolderOpen,
  Lock,
  Plus,
  Printer,
  RefreshCw,
  Save,
  Search
} from 'lucide-react';
import {
  addMrdFileDeficiency,
  archiveMrdFile,
  getIpCaseSheetDossier,
  getMrdFileDetail,
  getMrdFiles,
  getMrdPendingIpQueue,
  getMrdRacks,
  receiveMrdFile,
  resolveMrdDeficiency,
  seedMrdFileChecklist,
  updateMrdFileLocation
} from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
import { extractErrorMessage, scrollElementIntoView } from './opUtils';
import { exportCompleteCaseSheetPdf } from './pdfReportUtils';

export default function MrdFileTrackingScreen({ initialFileId = null }) {
  const { hasPermission } = useAuth();
  const canEditFiles = hasPermission('MRD_FILES');

  const [subView, setSubView] = useState('files');
  const [racks, setRacks] = useState([]);
  const [pendingIp, setPendingIp] = useState([]);
  const [pendingQuery, setPendingQuery] = useState('');

  const [files, setFiles] = useState([]);
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(15);
  const [totalElements, setTotalElements] = useState(0);
  const [q, setQ] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [movementFilter, setMovementFilter] = useState('');
  const [mlcOnly, setMlcOnly] = useState(false);

  const [receiveTarget, setReceiveTarget] = useState(null);
  const [receiveForm, setReceiveForm] = useState({
    encounterType: 'IP',
    opid: '',
    rackLocationId: '',
    shelfCode: 'S1',
    boxNumber: '',
    retentionYears: 7,
    legalHold: false,
    runChecklist: true,
    remarks: ''
  });

  const [selectedDetail, setSelectedDetail] = useState(null);
  const [locForm, setLocForm] = useState({ rackLocationId: '', shelfCode: '', boxNumber: '', legalHold: false, retentionYears: 7, remarks: '' });
  const [defForm, setDefForm] = useState({ itemName: '', category: 'CLINICAL', assignedTo: '', dueDate: '', notes: '' });

  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);
  const viewRef = useRef(null);
  const receiveFormRef = useRef(null);
  const detailRef = useRef(null);
  const noticeRef = useRef(null);

  const showMsg = (msg, err = false) => {
    setNotice(msg);
    setIsError(err);
    requestAnimationFrame(() => {
      if (noticeRef.current) scrollElementIntoView(noticeRef.current, 'center');
    });
  };

  const switchSubView = nextView => {
    setSubView(nextView);
    setTimeout(() => {
      if (viewRef.current) scrollElementIntoView(viewRef.current, 'start');
    }, 40);
  };

  const loadRacks = async () => {
    try {
      const res = await getMrdRacks({ activeOnly: true });
      const list = res.data || [];
      setRacks(list);
      if (list.length > 0 && !receiveForm.rackLocationId) {
        setReceiveForm(f => ({ ...f, rackLocationId: String(list[0].id) }));
      }
    } catch {
      // ignore
    }
  };

  const loadPendingIp = async (needle = pendingQuery) => {
    try {
      const res = await getMrdPendingIpQueue({ q: needle });
      setPendingIp(res.data || []);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to load pending ward discharges.'), true);
    }
  };

  const loadFiles = async (targetPage = page, targetSize = size) => {
    try {
      const res = await getMrdFiles({
        q: q || undefined,
        status: statusFilter || undefined,
        movementStatus: movementFilter || undefined,
        mlcOnly,
        page: targetPage - 1,
        size: targetSize
      });
      setFiles(res.data?.content || []);
      setTotalElements(res.data?.totalElements || 0);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to load MRD file register.'), true);
    }
  };

  const openDetail = async fileId => {
    try {
      const res = await getMrdFileDetail(fileId);
      setSelectedDetail(res.data);
      const f = res.data.file;
      setLocForm({
        rackLocationId: f.rackLocationId ? String(f.rackLocationId) : '',
        shelfCode: f.shelfCode || '',
        boxNumber: f.boxNumber || '',
        legalHold: Boolean(f.legalHold),
        retentionYears: f.retentionYears || 7,
        remarks: f.remarks || ''
      });
      setTimeout(() => {
        if (detailRef.current) scrollElementIntoView(detailRef.current, 'start');
      }, 50);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to load MRD file details.'), true);
    }
  };

  useEffect(() => {
    loadRacks();
    loadPendingIp('');
    loadFiles(1);
    if (initialFileId) {
      openDetail(initialFileId);
    }
  }, []);

  const handleOpenReceiveIp = adm => {
    const mlcRack = racks.find(r => r.rackCode === 'RACK-MLC');
    const defaultRack = adm.mlc && mlcRack ? mlcRack : racks[0];
    setReceiveTarget(adm);
    setReceiveForm({
      encounterType: 'IP',
      opid: '',
      rackLocationId: defaultRack ? String(defaultRack.id) : '',
      shelfCode: 'S1',
      boxNumber: '',
      retentionYears: adm.mlc || adm.dischargeType === 'EXPIRED' ? 25 : 7,
      legalHold: Boolean(adm.mlc),
      runChecklist: true,
      remarks: ''
    });
    setTimeout(() => {
      if (receiveFormRef.current) scrollElementIntoView(receiveFormRef.current, 'start');
    }, 50);
  };

  const submitReceive = async e => {
    e.preventDefault();
    setBusy(true);
    try {
      const payload = {
        encounterType: receiveForm.encounterType,
        ipAdmissionId: receiveForm.encounterType === 'IP' ? receiveTarget?.admissionId : null,
        opid: receiveForm.encounterType === 'OP' ? receiveForm.opid : null,
        rackLocationId: receiveForm.rackLocationId ? Number(receiveForm.rackLocationId) : null,
        shelfCode: receiveForm.shelfCode,
        boxNumber: receiveForm.boxNumber,
        retentionYears: Number(receiveForm.retentionYears || 7),
        legalHold: receiveForm.legalHold,
        runChecklist: receiveForm.runChecklist,
        remarks: receiveForm.remarks
      };
      const res = await receiveMrdFile(payload);
      showMsg(`MRD File ${res.data.mrdFileNumber} received and indexed.`);
      setReceiveTarget(null);
      setSubView('files');
      await Promise.all([loadPendingIp(), loadFiles(1), openDetail(res.data.id)]);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to receive file into MRD.'), true);
    } finally {
      setBusy(false);
    }
  };

  const handleUpdateLocation = async e => {
    e.preventDefault();
    if (!selectedDetail) return;
    setBusy(true);
    try {
      await updateMrdFileLocation(selectedDetail.file.id, {
        rackLocationId: locForm.rackLocationId ? Number(locForm.rackLocationId) : null,
        shelfCode: locForm.shelfCode,
        boxNumber: locForm.boxNumber,
        legalHold: locForm.legalHold,
        retentionYears: Number(locForm.retentionYears || 7),
        remarks: locForm.remarks
      });
      showMsg('Rack location & retention policy updated.');
      await Promise.all([loadFiles(page), openDetail(selectedDetail.file.id)]);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to update file location.'), true);
    } finally {
      setBusy(false);
    }
  };

  const handlePrintCaseSheet = async ipid => {
    if (!ipid) return;
    try {
      const res = await getIpCaseSheetDossier(ipid);
      exportCompleteCaseSheetPdf({ dossier: res.data, action: 'print' });
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Unable to load IP case sheet dossier.'), true);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="tabs" style={{ marginBottom: 12 }}>
        <button type="button" className={subView === 'files' ? 'selected' : ''} onClick={() => switchSubView('files')}>
          <Archive size={15} /> MRD File Register ({totalElements})
        </button>
        <button type="button" className={subView === 'pending' ? 'selected' : ''} onClick={() => switchSubView('pending')}>
          <FolderOpen size={15} /> Pending Ward Discharges ({pendingIp.length})
        </button>
        {canEditFiles && (
          <button
            type="button"
            className={subView === 'opRegister' ? 'selected' : ''}
            onClick={() => {
              setReceiveTarget(null);
              setReceiveForm(f => ({ ...f, encounterType: 'OP', runChecklist: false }));
              switchSubView('opRegister');
            }}
          >
            <Plus size={15} /> Register OP / MLC File
          </button>
        )}
      </div>

      {notice && (
        <div ref={noticeRef} className={`notice ${isError ? 'error' : 'success'}`}>
          <span>{notice}</span>
          <button type="button" className="notice-close" onClick={() => setNotice('')}>×</button>
        </div>
      )}

      {subView === 'pending' && (
        <div ref={viewRef} className="card form-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><FolderOpen size={18} /></div>
            <div>
              <h2>Discharged IP Queue Awaiting MRD Receipt</h2>
              <p>Discharged inpatient charts not yet received and indexed in Medical Records.</p>
            </div>
          </div>

          <div className="searchbar" style={{ margin: '0 0 16px' }}>
            <input
              value={pendingQuery}
              onChange={e => setPendingQuery(e.target.value)}
              placeholder="Search IPID, UHID, Patient, Doctor, Specialization..."
            />
            <button type="button" className="btn light" onClick={() => loadPendingIp(pendingQuery)}>
              <Search size={14} /> Filter
            </button>
          </div>

          {pendingIp.length === 0 ? (
            <div className="empty">All discharged IP admissions have been received into MRD.</div>
          ) : (
            <div className="table-wrap">
              <table className="data-table fit-page-table">
                <thead>
                  <tr>
                    <th style={{ width: '11%' }}>IPID</th>
                    <th style={{ width: '11%' }}>UHID</th>
                    <th style={{ width: '15%' }}>Patient</th>
                    <th style={{ width: '17%' }}>Dept / Consultant</th>
                    <th style={{ width: '10%' }}>Discharged</th>
                    <th style={{ width: '10%' }}>Type / MLC</th>
                    <th style={{ width: '14%' }}>Diagnosis</th>
                    <th style={{ width: '12%' }}>Action</th>
                  </tr>
                </thead>
                <tbody>
                  {pendingIp.map(adm => (
                    <tr key={adm.admissionId}>
                      <td><strong>{adm.ipid}</strong></td>
                      <td>{adm.pmrn}</td>
                      <td>{adm.patientName}</td>
                      <td>{adm.department} / {adm.doctorName}</td>
                      <td>{adm.dischargeDateTime ? new Date(adm.dischargeDateTime).toLocaleDateString('en-IN') : '-'}</td>
                      <td>
                        {adm.dischargeType || 'NORMAL'}
                        {adm.mlc && <span className="badge inactive" style={{ marginLeft: 6 }}>MLC</span>}
                      </td>
                      <td>{adm.finalDiagnosis || '-'}</td>
                      <td>
                        {canEditFiles && (
                          <button type="button" className="btn primary btn-sm" onClick={() => handleOpenReceiveIp(adm)}>
                            Receive in MRD
                          </button>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}

          {receiveTarget && canEditFiles && (
            <form ref={receiveFormRef} onSubmit={submitReceive} className="card" style={{ marginTop: 16, padding: 16, background: '#f8fafc' }}>
              <h3 style={{ marginTop: 0 }}>Receive File: {receiveTarget.patientName} ({receiveTarget.ipid})</h3>
              <div className="four-col-grid">
                <div className="field">
                  <label>Storage Rack</label>
                  <select value={receiveForm.rackLocationId} onChange={e => setReceiveForm({ ...receiveForm, rackLocationId: e.target.value })}>
                    <option value="">-- Unassigned --</option>
                    {racks.map(r => (
                      <option key={r.id} value={r.id}>{r.rackCode} · {r.rackLabel}</option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Shelf Code</label>
                  <input value={receiveForm.shelfCode} onChange={e => setReceiveForm({ ...receiveForm, shelfCode: e.target.value })} />
                </div>
                <div className="field">
                  <label>Box / Bundle #</label>
                  <input value={receiveForm.boxNumber} onChange={e => setReceiveForm({ ...receiveForm, boxNumber: e.target.value })} />
                </div>
                <div className="field">
                  <label>Retention (Years)</label>
                  <input type="number" min="1" value={receiveForm.retentionYears} onChange={e => setReceiveForm({ ...receiveForm, retentionYears: e.target.value })} />
                </div>
                <div className="field">
                  <label>Run NABH Checklist?</label>
                  <select value={receiveForm.runChecklist ? 'YES' : 'NO'} onChange={e => setReceiveForm({ ...receiveForm, runChecklist: e.target.value === 'YES' })}>
                    <option value="YES">Yes — Open Mandatory Audit Items</option>
                    <option value="NO">No — Mark Ready for Coding</option>
                  </select>
                </div>
                <div className="field">
                  <label>Legal Hold</label>
                  <select value={receiveForm.legalHold ? 'YES' : 'NO'} onChange={e => setReceiveForm({ ...receiveForm, legalHold: e.target.value === 'YES' })}>
                    <option value="NO">Standard</option>
                    <option value="YES">Locked (MLC / Legal Hold)</option>
                  </select>
                </div>
                <div className="field span-2">
                  <label>Remarks</label>
                  <input value={receiveForm.remarks} onChange={e => setReceiveForm({ ...receiveForm, remarks: e.target.value })} />
                </div>
              </div>
              <div className="actions" style={{ marginTop: 12 }}>
                <button type="submit" className="btn primary btn-sm" disabled={busy}>
                  <Save size={14} /> Confirm MRD Receipt
                </button>
                <button type="button" className="btn light btn-sm" onClick={() => setReceiveTarget(null)}>Cancel</button>
              </div>
            </form>
          )}
        </div>
      )}

      {subView === 'opRegister' && canEditFiles && (
        <div ref={viewRef} className="card form-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><Plus size={18} /></div>
            <div>
              <h2>Register OP / Outpatient MLC Case File</h2>
              <p>Index an outpatient visit (by OPID) into MRD rack storage for coding or medico-legal retention.</p>
            </div>
          </div>
          <form onSubmit={submitReceive} className="four-col-grid">
            <div className="field">
              <label>OPID <b>*</b></label>
              <input value={receiveForm.opid} onChange={e => setReceiveForm({ ...receiveForm, opid: e.target.value })} required placeholder="e.g. OP26..." />
            </div>
            <div className="field">
              <label>Storage Rack</label>
              <select value={receiveForm.rackLocationId} onChange={e => setReceiveForm({ ...receiveForm, rackLocationId: e.target.value })}>
                <option value="">-- Unassigned --</option>
                {racks.map(r => (
                  <option key={r.id} value={r.id}>{r.rackCode} · {r.rackLabel}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Shelf Code</label>
              <input value={receiveForm.shelfCode} onChange={e => setReceiveForm({ ...receiveForm, shelfCode: e.target.value })} />
            </div>
            <div className="field">
              <label>Retention (Years)</label>
              <input type="number" min="1" value={receiveForm.retentionYears} onChange={e => setReceiveForm({ ...receiveForm, retentionYears: e.target.value })} />
            </div>
            <div className="field wide">
              <label>Remarks</label>
              <input value={receiveForm.remarks} onChange={e => setReceiveForm({ ...receiveForm, remarks: e.target.value })} />
            </div>
            <div className="field wide form-actions">
              <button type="submit" className="btn primary btn-sm" disabled={busy}>
                <Save size={14} /> Register OP File
              </button>
            </div>
          </form>
        </div>
      )}

      {subView === 'files' && (
        <div ref={viewRef} className="card form-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><Archive size={18} /></div>
            <div>
              <h2>MRD File Register &amp; Case Sheet Audit</h2>
              <p>Search indexed case files, assign rack locations, audit NABH deficiencies, and view digital dossiers.</p>
            </div>
          </div>

          <div className="searchbar" style={{ margin: '0 0 16px', alignItems: 'center' }}>
            <input value={q} onChange={e => setQ(e.target.value)} placeholder="Search MRD File #, UHID, IPID, Patient..." />
            <select value={statusFilter} onChange={e => setStatusFilter(e.target.value)}>
              <option value="">All Statuses</option>
              <option value="DEFICIENT">DEFICIENT</option>
              <option value="READY_FOR_CODING">READY_FOR_CODING</option>
              <option value="CODED">CODED</option>
              <option value="ARCHIVED">ARCHIVED</option>
            </select>
            <select value={movementFilter} onChange={e => setMovementFilter(e.target.value)}>
              <option value="">All Custody</option>
              <option value="IN_MRD">IN_MRD</option>
              <option value="CHECKED_OUT">CHECKED_OUT</option>
            </select>
            <label className="check-pill" style={{ whiteSpace: 'nowrap' }}>
              <input type="checkbox" checked={mlcOnly} onChange={e => setMlcOnly(e.target.checked)} style={{ width: 16, height: 16, minHeight: 0 }} /> MLC Only
            </label>
            <button type="button" className="btn primary" onClick={() => { setPage(1); loadFiles(1, size); }}>
              <RefreshCw size={14} /> Search
            </button>
          </div>

          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th style={{ width: '14%' }}>MRD File #</th>
                  <th style={{ width: '18%' }}>Patient / UHID</th>
                  <th style={{ width: '13%' }}>Encounter</th>
                  <th style={{ width: '13%' }}>Rack / Shelf</th>
                  <th style={{ width: '13%' }}>Status</th>
                  <th style={{ width: '6%' }}>Def.</th>
                  <th style={{ width: '11%' }}>Custody</th>
                  <th style={{ width: '12%' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {files.length === 0 ? (
                  <tr><td colSpan={8} style={{ textAlign: 'center', color: '#64748b' }}>No MRD files found. Check Pending Ward Discharges to receive files.</td></tr>
                ) : files.map(f => (
                  <tr key={f.id} className={selectedDetail?.file?.id === f.id ? 'row-selected' : ''}>
                    <td>
                      <strong>{f.mrdFileNumber}</strong>
                      {f.mlcFlag && <span className="badge inactive" style={{ marginLeft: 6 }}>MLC</span>}
                      {f.legalHold && <Lock size={12} style={{ marginLeft: 4 }} />}
                    </td>
                    <td>{f.patientName} ({f.pmrn})</td>
                    <td>{f.encounterType}: {f.ipid || f.opid || '-'}</td>
                    <td>{f.rackCode ? `${f.rackCode} / ${f.shelfCode || '-'}` : 'Unassigned'}</td>
                    <td><span className={`badge ${f.status === 'DEFICIENT' ? 'inactive' : 'active'}`}>{f.status}</span></td>
                    <td>{f.openDeficiencyCount}</td>
                    <td><span className={`badge ${f.currentMovementStatus === 'CHECKED_OUT' ? 'inactive' : 'active'}`}>{f.currentMovementStatus}</span></td>
                    <td>
                      <div className="actions" style={{ gap: 6 }}>
                        <button type="button" className="btn light btn-sm" onClick={() => openDetail(f.id)}>Inspect</button>
                        {f.ipid && (
                          <button type="button" className="btn outline btn-sm" onClick={() => handlePrintCaseSheet(f.ipid)} title="Print Complete IP Case Sheet">
                            <Printer size={13} />
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>

          <PaginationBar
            totalItems={totalElements}
            currentPage={page}
            pageSize={size}
            onPageChange={p => { setPage(p); loadFiles(p, size); }}
            onPageSizeChange={s => { setSize(s); setPage(1); loadFiles(1, s); }}
          />
        </div>
      )}

      {selectedDetail && (
        <div ref={detailRef} className="card search-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><ClipboardCheck size={18} /></div>
            <div className="section-heading-row" style={{ flex: 1 }}>
              <div>
                <h2>{selectedDetail.file.mrdFileNumber} · {selectedDetail.file.patientName} ({selectedDetail.file.pmrn})</h2>
                <p>
                  {selectedDetail.file.encounterType} {selectedDetail.file.ipid || selectedDetail.file.opid} · Dept: {selectedDetail.file.department || '-'} · Consultant: {selectedDetail.file.doctorName || '-'} · Retention Until: {selectedDetail.file.retentionUntil || '-'}
                </p>
              </div>
              <div className="actions">
                {selectedDetail.file.ipid && (
                  <button type="button" className="btn outline btn-sm" onClick={() => handlePrintCaseSheet(selectedDetail.file.ipid)}>
                    <Printer size={14} /> Digital Case Sheet PDF
                  </button>
                )}
                {canEditFiles && selectedDetail.file.status !== 'ARCHIVED' && (
                  <button
                    type="button"
                    className="btn primary btn-sm"
                    onClick={async () => {
                      try {
                        await archiveMrdFile(selectedDetail.file.id);
                        showMsg('File marked ARCHIVED.');
                        await Promise.all([loadFiles(page), openDetail(selectedDetail.file.id)]);
                      } catch (err) {
                        showMsg(extractErrorMessage(err, 'Cannot archive file.'), true);
                      }
                    }}
                  >
                    <Archive size={14} /> Archive File
                  </button>
                )}
                <button type="button" className="btn light btn-sm" onClick={() => setSelectedDetail(null)}>Close</button>
              </div>
            </div>
          </div>

          {canEditFiles && (
            <form onSubmit={handleUpdateLocation} className="four-col-grid" style={{ marginBottom: 18, padding: 12, background: '#f8fafc', borderRadius: 8 }}>
              <div className="field">
                <label>Rack Vault</label>
                <select value={locForm.rackLocationId} onChange={e => setLocForm({ ...locForm, rackLocationId: e.target.value })}>
                  <option value="">-- Unassigned --</option>
                  {racks.map(r => (
                    <option key={r.id} value={r.id}>{r.rackCode} · {r.rackLabel}</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Shelf</label>
                <input value={locForm.shelfCode} onChange={e => setLocForm({ ...locForm, shelfCode: e.target.value })} />
              </div>
              <div className="field">
                <label>Box / Bundle #</label>
                <input value={locForm.boxNumber} onChange={e => setLocForm({ ...locForm, boxNumber: e.target.value })} />
              </div>
              <div className="field">
                <label>Retention (Years)</label>
                <input type="number" min="1" value={locForm.retentionYears} onChange={e => setLocForm({ ...locForm, retentionYears: e.target.value })} />
              </div>
              <div className="field wide form-actions" style={{ justifyContent: 'space-between', alignItems: 'center' }}>
                <label className="check-pill">
                  <input type="checkbox" checked={locForm.legalHold} onChange={e => setLocForm({ ...locForm, legalHold: e.target.checked })} /> Legal Hold (Lock Retention)
                </label>
                <button type="submit" className="btn primary btn-sm" disabled={busy}><Save size={13} /> Save Location</button>
              </div>
            </form>
          )}

          {/* NABH Deficiencies */}
          <div style={{ marginBottom: 18 }}>
            <div className="section-heading-row" style={{ marginBottom: 8 }}>
              <h3 style={{ margin: 0 }}><AlertTriangle size={15} /> NABH Deficiency Checklist ({selectedDetail.deficiencies.length})</h3>
              {canEditFiles && (
                <button
                  type="button"
                  className="btn light btn-sm"
                  onClick={async () => {
                    await seedMrdFileChecklist(selectedDetail.file.id);
                    await Promise.all([loadFiles(page), openDetail(selectedDetail.file.id)]);
                  }}
                >
                  Seed Standard Mandatory Items
                </button>
              )}
            </div>

            {canEditFiles && (
              <form
                onSubmit={async e => {
                  e.preventDefault();
                  await addMrdFileDeficiency(selectedDetail.file.id, {
                    ...defForm,
                    dueDate: defForm.dueDate || undefined
                  });
                  setDefForm({ itemName: '', category: 'CLINICAL', assignedTo: '', dueDate: '', notes: '' });
                  await Promise.all([loadFiles(page, size), openDetail(selectedDetail.file.id)]);
                }}
                className="four-col-grid"
                style={{ marginBottom: 12 }}
              >
                <div className="field span-2">
                  <label>Missing Form / Signature</label>
                  <input value={defForm.itemName} onChange={e => setDefForm({ ...defForm, itemName: e.target.value })} required placeholder="Add custom missing form / signature..." />
                </div>
                <div className="field">
                  <label>Category</label>
                  <select value={defForm.category} onChange={e => setDefForm({ ...defForm, category: e.target.value })}>
                    <option value="CLINICAL">CLINICAL</option>
                    <option value="CONSENT">CONSENT</option>
                    <option value="NURSING">NURSING</option>
                    <option value="DIAGNOSTIC">DIAGNOSTIC</option>
                    <option value="DISCHARGE">DISCHARGE</option>
                    <option value="BILLING">BILLING</option>
                  </select>
                </div>
                <div className="field">
                  <label>Due Date</label>
                  <DateInput value={defForm.dueDate} onChange={v => setDefForm({ ...defForm, dueDate: v })} placeholder="dd/mm/yyyy" />
                </div>
                <div className="field wide form-actions">
                  <button type="submit" className="btn primary btn-sm"><Plus size={13} /> Add Deficiency</button>
                </div>
              </form>
            )}

            <div className="table-wrap">
              <table className="data-table fit-page-table">
                <thead>
                  <tr>
                    <th style={{ width: '30%' }}>Checklist Item</th>
                    <th style={{ width: '13%' }}>Category</th>
                    <th style={{ width: '17%' }}>Assigned To</th>
                    <th style={{ width: '12%' }}>Due Date</th>
                    <th style={{ width: '11%' }}>Status</th>
                    <th style={{ width: '17%' }}>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {selectedDetail.deficiencies.length === 0 ? (
                    <tr><td colSpan={6} style={{ textAlign: 'center', color: '#64748b' }}>No deficiencies logged for this file.</td></tr>
                  ) : selectedDetail.deficiencies.map(d => (
                    <tr key={d.id}>
                      <td>{d.itemName}</td>
                      <td>{d.category}</td>
                      <td>{d.assignedTo || '-'}</td>
                      <td>{d.dueDate || '-'}</td>
                      <td><span className={`badge ${d.status === 'OPEN' ? 'inactive' : 'active'}`}>{d.status}</span></td>
                      <td>
                        {canEditFiles && d.status === 'OPEN' && (
                          <div className="actions" style={{ gap: 6 }}>
                            <button type="button" className="btn primary btn-sm" onClick={async () => {
                              await resolveMrdDeficiency(d.id, { status: 'RESOLVED' });
                              await Promise.all([loadFiles(page, size), openDetail(selectedDetail.file.id)]);
                            }}><CheckCircle2 size={12} /> Resolve</button>
                            <button type="button" className="btn light btn-sm" onClick={async () => {
                              await resolveMrdDeficiency(d.id, { status: 'WAIVED' });
                              await Promise.all([loadFiles(page, size), openDetail(selectedDetail.file.id)]);
                            }}>Waive</button>
                          </div>
                        )}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      )}
    </div>
  );
}
