import React, { useEffect, useState } from 'react';
import { ClipboardList, RefreshCw } from 'lucide-react';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar, { usePagination } from './PaginationBar';
import {
  createBloodBankRequest,
  getBloodBankRequests,
  searchIpAdmissions
} from './api';
import { extractErrorMessage, formatDateTimePayload, getCurrentDateTimeLocal } from './opUtils';

const BLOOD_GROUPS = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-', 'Other'];
const COMPONENTS = [
  { key: 'WHOLE_BLOOD', label: 'Whole Blood' },
  { key: 'PRBC', label: 'PRBC' },
  { key: 'WASHED_RBC', label: 'Washed RBC' },
  { key: 'FFP', label: 'FFP' },
  { key: 'PRP', label: 'PRP' },
  { key: 'PLATELET_RDP', label: 'Platelet Concentrate' },
  { key: 'PLATELET_SDP', label: 'Single Donor Platelet' },
  { key: 'SINGLE_DONOR_PLASMA', label: 'Single Donor Plasma' },
  { key: 'CRYOPRECIPITATE', label: 'Cryo Precipitate' },
  { key: 'CRYO_POOR_PLASMA', label: 'Cryo Poor Plasma' },
  { key: 'OTHERS', label: 'Others' }
];

const EMPTY_REQUEST = {
  ipid: '',
  pmrn: '',
  opid: '',
  patientName: '',
  age: '',
  gender: '',
  wardOrDepartment: '',
  bedNumber: '',
  consultantDoctor: '',
  diagnosis: '',
  patientBloodGroup: '',
  componentRequired: '',
  unitsRequested: '',
  requiredDateTime: getCurrentDateTimeLocal(),
  priority: '',
  indication: '',
  specialRequirements: ''
};

export default function NursingBloodRequestScreen({
  canEdit = false,
  wardName = '',
  preselectedIpid = '',
  embedded = false
}) {
  const [requests, setRequests] = useState([]);
  const [ipPatients, setIpPatients] = useState([]);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState({ type: '', text: '' });
  const [reqForm, setReqForm] = useState(EMPTY_REQUEST);
  const [savingReq, setSavingReq] = useState(false);
  const visibleRequests =
    embedded && preselectedIpid ? requests.filter(r => r.ipid === preselectedIpid) : requests;
  const requestsPag = usePagination(visibleRequests, 10);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [rRes, ipRes] = await Promise.all([
        getBloodBankRequests({}),
        searchIpAdmissions('', 'ADMITTED')
      ]);
      setRequests(rRes.data || []);
      const admList = (ipRes.data || []).filter(a => !wardName || a.wardName === wardName);
      setIpPatients(admList);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load blood requests.') });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, [wardName]);

  useEffect(() => {
    if (!preselectedIpid || ipPatients.length === 0) return;
    const match = ipPatients.find(p => p.ipid === preselectedIpid);
    if (match) {
      setReqForm(prev => ({
        ...prev,
        ipid: match.ipid || '',
        pmrn: match.pmrn || '',
        patientName: match.patientName || '',
        age: match.age ?? '',
        gender: match.gender || '',
        wardOrDepartment: match.wardName || match.specialization || '',
        bedNumber: match.bedNumber || '',
        consultantDoctor: match.doctor || ''
      }));
    }
  }, [preselectedIpid, ipPatients]);

  const handleIpSelect = item => {
    if (!item) {
      setReqForm(prev => ({
        ...prev,
        ipid: '',
        pmrn: '',
        patientName: '',
        age: '',
        gender: '',
        wardOrDepartment: '',
        bedNumber: '',
        consultantDoctor: ''
      }));
      return;
    }
    setReqForm(prev => ({
      ...prev,
      ipid: item.ipid || '',
      pmrn: item.pmrn || '',
      patientName: item.patientName || '',
      age: item.age ?? '',
      gender: item.gender || '',
      wardOrDepartment: item.wardName || item.specialization || '',
      bedNumber: item.bedNumber || '',
      consultantDoctor: item.doctor || ''
    }));
  };

  const handleCreateRequest = async e => {
    e.preventDefault();
    if (!reqForm.ipid) {
      setNotice({ type: 'error', text: 'Please select an admitted IP patient.' });
      return;
    }
    setSavingReq(true);
    setNotice({ type: '', text: '' });
    try {
      const res = await createBloodBankRequest({
        ...reqForm,
        patientScope: 'IP',
        age: reqForm.age ? Number(reqForm.age) : null,
        unitsRequested: Number(reqForm.unitsRequested || 1),
        requiredDateTime: formatDateTimePayload(reqForm.requiredDateTime)
      });
      setNotice({
        type: 'success',
        text: `Blood Request ${res.data.requestCode} created for ${res.data.patientName}.`
      });
      setReqForm(prev => ({
        ...EMPTY_REQUEST,
        requiredDateTime: getCurrentDateTimeLocal(),
        ...(preselectedIpid
          ? {
              ipid: prev.ipid,
              pmrn: prev.pmrn,
              patientName: prev.patientName,
              age: prev.age,
              gender: prev.gender,
              wardOrDepartment: prev.wardOrDepartment,
              bedNumber: prev.bedNumber,
              consultantDoctor: prev.consultantDoctor
            }
          : {})
      }));
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to create blood request.') });
    } finally {
      setSavingReq(false);
    }
  };

  return (
    <div className="old-reg-stack">
      {notice.text && (
        <div className={`notice ${notice.type === 'error' ? 'error' : 'success'}`}>{notice.text}</div>
      )}

      {canEdit && (
        <div className="card form-card">
          <div className="section-title">
            <div className="section-icon" style={{ background: '#fef3c7', color: '#b45309' }}>
              <ClipboardList size={18} />
            </div>
            <div>
              <h2>Patient Blood Request</h2>
              <p>Raise IP blood requisitions to the Blood Centre with ward/bed linkage and clinical indication.</p>
            </div>
          </div>

          <form onSubmit={handleCreateRequest} className="form-grid">
            {!embedded && (
              <div className="field" style={{ gridColumn: 'span 2' }}>
                <label>Search Admitted IP Patient *</label>
                <IpPatientPicker
                  patients={ipPatients}
                  selectedIpid={reqForm.ipid}
                  onSelect={handleIpSelect}
                />
              </div>
            )}

            <div className="field">
              <label>Patient Name *</label>
              <input
                required
                value={reqForm.patientName}
                onChange={e => setReqForm({ ...reqForm, patientName: e.target.value })}
                placeholder="Patient name"
              />
            </div>
            <div className="field">
              <label>UHID</label>
              <input
                value={reqForm.pmrn}
                onChange={e => setReqForm({ ...reqForm, pmrn: e.target.value })}
                placeholder="UHID"
              />
            </div>
            <div className="field">
              <label>Gender</label>
              <select
                value={reqForm.gender}
                onChange={e => setReqForm({ ...reqForm, gender: e.target.value })}
              >
                <option value="">-- Select Gender --</option>
                <option value="Male">Male</option>
                <option value="Female">Female</option>
                <option value="Other">Other</option>
              </select>
            </div>
            <div className="field">
              <label>Department / Ward</label>
              <input
                value={reqForm.wardOrDepartment}
                onChange={e => setReqForm({ ...reqForm, wardOrDepartment: e.target.value })}
                placeholder="ICU / OT / Ward"
              />
            </div>
            <div className="field">
              <label>Bed Number</label>
              <input
                value={reqForm.bedNumber}
                onChange={e => setReqForm({ ...reqForm, bedNumber: e.target.value })}
                placeholder="Bed number"
              />
            </div>
            <div className="field">
              <label>Ordering Doctor</label>
              <input
                value={reqForm.consultantDoctor}
                onChange={e => setReqForm({ ...reqForm, consultantDoctor: e.target.value })}
                placeholder="Ordering doctor name"
              />
            </div>
            <div className="field">
              <label>Patient Blood Group *</label>
              <select
                required
                value={reqForm.patientBloodGroup}
                onChange={e => setReqForm({ ...reqForm, patientBloodGroup: e.target.value })}
              >
                <option value="">-- Select Blood Group --</option>
                {BLOOD_GROUPS.map(bg => (
                  <option key={bg} value={bg}>
                    {bg}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Component Required *</label>
              <select
                required
                value={reqForm.componentRequired}
                onChange={e => setReqForm({ ...reqForm, componentRequired: e.target.value })}
              >
                <option value="">-- Select Component --</option>
                {COMPONENTS.map(c => (
                  <option key={c.key} value={c.key}>
                    {c.label}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Units Requested *</label>
              <input
                type="number"
                min="1"
                required
                value={reqForm.unitsRequested}
                onChange={e => setReqForm({ ...reqForm, unitsRequested: e.target.value })}
                placeholder="No. of units"
              />
            </div>
            <div className="field">
              <label>Priority *</label>
              <select
                required
                value={reqForm.priority}
                onChange={e => setReqForm({ ...reqForm, priority: e.target.value })}
              >
                <option value="">-- Select Priority --</option>
                <option value="ROUTINE">Routine</option>
                <option value="URGENT">Urgent</option>
                <option value="STAT_EMERGENCY">Stat / Emergency Uncrossmatched</option>
              </select>
            </div>
            <div className="field">
              <label>Required Date &amp; Time</label>
              <input
                type="datetime-local"
                value={reqForm.requiredDateTime}
                onChange={e => setReqForm({ ...reqForm, requiredDateTime: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Clinical Indication / Diagnosis</label>
              <input
                value={reqForm.indication}
                onChange={e => setReqForm({ ...reqForm, indication: e.target.value })}
                placeholder="e.g. Severe anemia Hb 6.2, OT standby"
              />
            </div>
            <div className="field">
              <label>Special Requirements</label>
              <input
                value={reqForm.specialRequirements}
                onChange={e => setReqForm({ ...reqForm, specialRequirements: e.target.value })}
                placeholder="Leukoreduced / Irradiated / Washed"
              />
            </div>
            <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
              <button type="submit" className="btn primary" disabled={savingReq}>
                {savingReq ? 'Submitting...' : 'Submit Blood Request'}
              </button>
            </div>
          </form>
        </div>
      )}

      <div className="card search-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h2 style={{ margin: 0 }}>Submitted Blood Requests ({visibleRequests.length})</h2>
          <button type="button" className="btn outline btn-sm" onClick={loadAll} disabled={loading}>
            <RefreshCw size={14} /> Refresh
          </button>
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Request ID</th>
                <th>Patient / Ward</th>
                <th>Blood &amp; Component</th>
                <th>Units (Iss/Req)</th>
                <th>Priority</th>
                <th>Sample Decision</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {visibleRequests.length === 0 ? (
                <tr>
                  <td colSpan={7} style={{ textAlign: 'center', color: '#64748b' }}>
                    No blood requests found.
                  </td>
                </tr>
              ) : (
                requestsPag.pagedItems.map(r => (
                  <tr key={r.id}>
                    <td><strong>{r.requestCode}</strong></td>
                    <td>
                      <div>
                        <strong>{r.patientName}</strong> ({r.patientScope})
                      </div>
                      <div style={{ fontSize: 12, color: '#64748b' }}>
                        {r.ipid || r.pmrn || '—'} · {r.wardOrDepartment || '—'} {r.bedNumber ? `(${r.bedNumber})` : ''}
                      </div>
                    </td>
                    <td>
                      <span className="pill" style={{ background: '#fee2e2', color: '#991b1b', fontWeight: 700 }}>
                        {r.patientBloodGroup}
                      </span>{' '}
                      {r.componentRequired}
                    </td>
                    <td>{r.unitsIssued} / {r.unitsRequested}</td>
                    <td>{r.priority}</td>
                    <td>
                      <span
                        className="pill"
                        style={
                          r.sampleDecision === 'ACCEPTED'
                            ? { background: '#dcfce7', color: '#166534' }
                            : r.sampleDecision === 'REJECTED'
                              ? { background: '#fee2e2', color: '#991b1b' }
                              : { background: '#fef3c7', color: '#92400e' }
                        }
                      >
                        {r.sampleDecision}
                      </span>
                    </td>
                    <td>{r.status}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar {...requestsPag.paginationProps} />
      </div>
    </div>
  );
}
