import React, { useEffect, useMemo, useRef, useState } from 'react';
import { ArrowLeftRight, CheckCircle2, RefreshCw, Search } from 'lucide-react';
import { checkoutMrdFile, getMrdFiles, getMrdMovements, returnMrdFile } from './api';
import { useAuth } from './AuthContext';
import DateInput from './DateInput';
import SuggestionSelectInput from './SuggestionSelectInput';
import { extractErrorMessage, scrollElementIntoView } from './opUtils';

export default function MrdFileMovementScreen() {
  const { hasPermission } = useAuth();
  const canEdit = hasPermission('MRD_FILES');

  const [inMrdFiles, setInMrdFiles] = useState([]);
  const [selectedFile, setSelectedFile] = useState(null);
  const [fileQuery, setFileQuery] = useState('');

  const [movForm, setMovForm] = useState({
    borrowedBy: '',
    borrowerDepartment: '',
    purpose: 'CLINICAL_REVIEW',
    dueDate: '',
    remarks: ''
  });

  const [movements, setMovements] = useState([]);
  const [statusFilter, setStatusFilter] = useState('CHECKED_OUT');
  const [searchQ, setSearchQ] = useState('');

  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);
  const noticeRef = useRef(null);

  const showMsg = (msg, err = false) => {
    setNotice(msg);
    setIsError(err);
    requestAnimationFrame(() => {
      if (noticeRef.current) scrollElementIntoView(noticeRef.current, 'center');
    });
  };

  const loadData = async () => {
    try {
      const [filesRes, movRes] = await Promise.all([
        getMrdFiles({ movementStatus: 'IN_MRD', page: 0, size: 100 }),
        getMrdMovements({})
      ]);
      setInMrdFiles(filesRes.data?.content || []);
      setMovements(movRes.data || []);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to load case sheet movement records.'), true);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const handleCheckout = async e => {
    e.preventDefault();
    if (!selectedFile) {
      showMsg('Please select an MRD case sheet file to check out.', true);
      return;
    }
    setBusy(true);
    try {
      await checkoutMrdFile(selectedFile.id, {
        ...movForm,
        dueDate: movForm.dueDate || undefined
      });
      showMsg(`Checked out ${selectedFile.mrdFileNumber} (${selectedFile.patientName}).`);
      setSelectedFile(null);
      setFileQuery('');
      setMovForm({
        borrowedBy: '',
        borrowerDepartment: '',
        purpose: 'CLINICAL_REVIEW',
        dueDate: '',
        remarks: ''
      });
      await loadData();
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to check out case sheet.'), true);
    } finally {
      setBusy(false);
    }
  };

  const handleReturn = async mov => {
    setBusy(true);
    try {
      await returnMrdFile(mov.mrdFileId, { remarks: 'Returned to MRD custody' });
      showMsg(`Returned ${mov.mrdFileNumber} to MRD vault.`);
      await loadData();
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to record return.'), true);
    } finally {
      setBusy(false);
    }
  };

  const filteredMovements = useMemo(() => {
    const needle = searchQ.trim().toLowerCase();
    return movements.filter(m => {
      if (statusFilter === 'OVERDUE' && !m.overdue) return false;
      if (statusFilter === 'CHECKED_OUT' && m.status !== 'CHECKED_OUT') return false;
      if (statusFilter === 'RETURNED' && m.status !== 'RETURNED') return false;
      if (!needle) return true;
      return [m.movementCode, m.mrdFileNumber, m.pmrn, m.ipid, m.patientName, m.borrowedBy, m.borrowerDepartment]
        .some(v => v && String(v).toLowerCase().includes(needle));
    });
  }, [movements, statusFilter, searchQ]);

  const activeCheckedOutCount = movements.filter(m => m.status === 'CHECKED_OUT').length;
  const overdueCount = movements.filter(m => m.overdue).length;

  return (
    <div className="old-reg-stack">
      {notice && (
        <div ref={noticeRef} className={`notice ${isError ? 'error' : 'success'}`}>
          <span>{notice}</span>
          <button type="button" className="notice-close" onClick={() => setNotice('')}>×</button>
        </div>
      )}

      {canEdit && (
        <div className="card form-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><ArrowLeftRight size={18} /></div>
            <div>
              <h2>Issue / Check Out Physical Case Sheet</h2>
              <p>Log physical case sheet borrowing by doctors, audit teams, TPA/insurance desks, or legal authorities.</p>
            </div>
          </div>

          <form onSubmit={handleCheckout} className="four-col-grid">
            <div className="field span-2">
              <label>Select MRD Case Sheet (Currently In MRD) <b>*</b></label>
              <SuggestionSelectInput
                options={inMrdFiles}
                value={fileQuery}
                filterQuery={selectedFile && fileQuery === `${selectedFile.mrdFileNumber} — ${selectedFile.patientName}` ? '' : fileQuery}
                minChars={0}
                onChange={val => {
                  setFileQuery(val);
                  if (!val) setSelectedFile(null);
                }}
                onSelect={f => {
                  setSelectedFile(f);
                  setFileQuery(`${f.mrdFileNumber} — ${f.patientName}`);
                }}
                clearOnSelect={false}
                getOptionKey={f => f.id}
                getSearchText={f => `${f.mrdFileNumber} ${f.pmrn} ${f.ipid || ''} ${f.opid || ''} ${f.patientName}`}
                renderPrimary={f => `${f.mrdFileNumber} — ${f.patientName}`}
                renderSecondary={f => `UHID: ${f.pmrn} · ${f.encounterType}: ${f.ipid || f.opid || '-'} · Rack: ${f.rackCode || 'Unassigned'}`}
                placeholder="Click to browse or search MRD File #, UHID, IPID, Patient..."
                emptyText="No available MRD files currently in vault."
              />
            </div>
            <div className="field">
              <label>Borrowed By (Staff / Doctor) <b>*</b></label>
              <input
                value={movForm.borrowedBy}
                onChange={e => setMovForm({ ...movForm, borrowedBy: e.target.value })}
                required
                placeholder="e.g. Dr. Arjun"
              />
            </div>
            <div className="field">
              <label>Department / Desk</label>
              <input
                value={movForm.borrowerDepartment}
                onChange={e => setMovForm({ ...movForm, borrowerDepartment: e.target.value })}
                placeholder="e.g. Insurance TPA / Ortho"
              />
            </div>
            <div className="field">
              <label>Purpose <b>*</b></label>
              <select value={movForm.purpose} onChange={e => setMovForm({ ...movForm, purpose: e.target.value })}>
                <option value="CLINICAL_REVIEW">CLINICAL_REVIEW</option>
                <option value="AUDIT">AUDIT</option>
                <option value="INSURANCE_TPA">INSURANCE_TPA</option>
                <option value="COURT_LEGAL">COURT_LEGAL</option>
                <option value="RESEARCH">RESEARCH</option>
                <option value="OTHER">OTHER</option>
              </select>
            </div>
            <div className="field">
              <label>Return Due Date</label>
              <DateInput value={movForm.dueDate} onChange={v => setMovForm({ ...movForm, dueDate: v })} placeholder="dd/mm/yyyy" />
            </div>
            <div className="field span-2">
              <label>Remarks</label>
              <input
                value={movForm.remarks}
                onChange={e => setMovForm({ ...movForm, remarks: e.target.value })}
                placeholder="Optional tracking notes"
              />
            </div>
            <div className="field wide form-actions">
              <button type="submit" className="btn primary btn-sm" disabled={busy}>
                <ArrowLeftRight size={14} /> Issue Case Sheet
              </button>
            </div>
          </form>
        </div>
      )}

      <div className="card search-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><Search size={18} /></div>
          <div className="section-heading-row" style={{ flex: 1 }}>
            <div>
              <h2>Case Sheet Movement &amp; Custody Register</h2>
              <p>Active check-outs: {activeCheckedOutCount} · Overdue: {overdueCount}</p>
            </div>
            <button type="button" className="btn light btn-sm" onClick={loadData}>
              <RefreshCw size={14} /> Refresh
            </button>
          </div>
        </div>

        <div className="tabs" style={{ marginBottom: 12 }}>
          <button type="button" className={statusFilter === 'CHECKED_OUT' ? 'selected' : ''} onClick={() => setStatusFilter('CHECKED_OUT')}>
            Active Checked Out ({activeCheckedOutCount})
          </button>
          <button type="button" className={statusFilter === 'OVERDUE' ? 'selected' : ''} onClick={() => setStatusFilter('OVERDUE')}>
            Overdue ({overdueCount})
          </button>
          <button type="button" className={statusFilter === 'RETURNED' ? 'selected' : ''} onClick={() => setStatusFilter('RETURNED')}>
            Returned
          </button>
          <button type="button" className={statusFilter === 'ALL' ? 'selected' : ''} onClick={() => setStatusFilter('ALL')}>
            All Movements ({movements.length})
          </button>
        </div>

        <div className="searchbar" style={{ margin: '0 0 16px' }}>
          <input
            value={searchQ}
            onChange={e => setSearchQ(e.target.value)}
            placeholder="Search Mov #, MRD File #, UHID, IPID, Patient, Borrower..."
          />
        </div>

        <div className="table-wrap">
          <table className="data-table fit-page-table">
            <thead>
              <tr>
                <th style={{ width: '14%' }}>Mov # / File #</th>
                <th style={{ width: '18%' }}>Patient (UHID / IPID)</th>
                <th style={{ width: '15%' }}>Borrowed By</th>
                <th style={{ width: '12%' }}>Purpose</th>
                <th style={{ width: '13%' }}>Issued / Due</th>
                <th style={{ width: '10%' }}>Returned At</th>
                <th style={{ width: '8%' }}>Status</th>
                <th style={{ width: '10%' }}>Action</th>
              </tr>
            </thead>
            <tbody>
              {filteredMovements.length === 0 ? (
                <tr><td colSpan={8} style={{ textAlign: 'center', color: '#64748b' }}>No movement records match this filter.</td></tr>
              ) : filteredMovements.map(m => (
                <tr key={m.id}>
                  <td>
                    <strong>{m.movementCode}</strong>
                    <div><small>{m.mrdFileNumber}</small></div>
                  </td>
                  <td>{m.patientName} ({m.pmrn}{m.ipid ? ` / ${m.ipid}` : ''})</td>
                  <td>{m.borrowedBy}{m.borrowerDepartment ? ` (${m.borrowerDepartment})` : ''}</td>
                  <td>{m.purpose}</td>
                  <td>
                    {m.issuedAt ? new Date(m.issuedAt).toLocaleDateString('en-IN') : '-'}
                    <div><small>Due: {m.dueDate || '-'}</small></div>
                  </td>
                  <td>{m.returnedAt ? new Date(m.returnedAt).toLocaleDateString('en-IN') : '-'}</td>
                  <td>
                    <span className={`badge ${m.status === 'CHECKED_OUT' ? 'inactive' : 'active'}`}>
                      {m.overdue ? 'OVERDUE' : m.status}
                    </span>
                  </td>
                  <td>
                    {canEdit && m.status === 'CHECKED_OUT' && (
                      <button type="button" className="btn primary btn-sm" disabled={busy} onClick={() => handleReturn(m)}>
                        <CheckCircle2 size={13} /> Return
                      </button>
                    )}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
