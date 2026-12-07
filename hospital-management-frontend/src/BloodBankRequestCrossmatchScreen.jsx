import React, { useEffect, useMemo, useState } from 'react';
import { CheckSquare, ClipboardList, GitCompare, RefreshCw } from 'lucide-react';
import IpPatientPicker from './IpPatientPicker';
import {
  createBloodBankCrossmatch,
  createBloodBankRequest,
  getBloodBankCrossmatches,
  getBloodBankInventory,
  getBloodBankRequests,
  recordBloodSampleDecision,
  searchIpAdmissions,
  searchPatients
} from './api';
import { extractErrorMessage, formatDateTimePayload, getCurrentDateTimeLocal } from './opUtils';

const BLOOD_GROUPS = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'];
const COMPONENTS = ['WHOLE_BLOOD', 'PRBC', 'FFP', 'PLATELET_RDP', 'PLATELET_SDP', 'CRYOPRECIPITATE'];

export default function BloodBankRequestCrossmatchScreen({ canEdit = false, user, onJumpTab }) {
  const [requests, setRequests] = useState([]);
  const [crossmatches, setCrossmatches] = useState([]);
  const [availableUnits, setAvailableUnits] = useState([]);
  const [ipPatients, setIpPatients] = useState([]);
  const [opPatients, setOpPatients] = useState([]);
  const [opSearch, setOpSearch] = useState('');
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState({ type: '', text: '' });

  const [reqForm, setReqForm] = useState({
    patientScope: 'IP',
    ipid: '',
    pmrn: '',
    opid: '',
    patientName: '',
    age: '',
    gender: 'Male',
    wardOrDepartment: '',
    bedNumber: '',
    consultantDoctor: '',
    diagnosis: '',
    patientBloodGroup: '',
    componentRequired: 'PRBC',
    unitsRequested: '1',
    requiredDateTime: getCurrentDateTimeLocal(),
    priority: 'ROUTINE',
    indication: '',
    specialRequirements: ''
  });
  const [savingReq, setSavingReq] = useState(false);

  const [sampleModalReq, setSampleModalReq] = useState(null);
  const [sampleForm, setSampleForm] = useState({
    sampleId: '',
    sampleCollectionDate: getCurrentDateTimeLocal(),
    sampleType: 'EDTA',
    labelVerified: true,
    patientIdVerified: true,
    sampleCondition: 'ACCEPTABLE',
    sampleVolumeMl: '4',
    collectionStaff: user?.fullName || '',
    sampleDecision: 'ACCEPTED'
  });
  const [savingSample, setSavingSample] = useState(false);

  const [xmForm, setXmForm] = useState({
    requestId: '',
    componentUnitId: '',
    compatibilityMethod: 'IAT_GEL_CARD',
    crossmatchResult: 'COMPATIBLE',
    verifiedBy: user?.fullName || '',
    validityHours: '72'
  });
  const [savingXm, setSavingXm] = useState(false);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [rRes, xmRes, invRes, ipRes] = await Promise.all([
        getBloodBankRequests({}),
        getBloodBankCrossmatches({}),
        getBloodBankInventory({ stockStatus: 'AVAILABLE' }),
        searchIpAdmissions('', 'ADMITTED')
      ]);
      setRequests(rRes.data || []);
      setCrossmatches(xmRes.data || []);
      setAvailableUnits(invRes.data || []);
      setIpPatients(ipRes.data || []);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load requests and crossmatches.') });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleSearchOpPatients = async val => {
    setOpSearch(val);
    if (!val || val.trim().length < 2) {
      setOpPatients([]);
      return;
    }
    try {
      const { data } = await searchPatients(val.trim());
      setOpPatients((data || []).slice(0, 15));
    } catch {
      setOpPatients([]);
    }
  };

  const handleIpSelect = item => {
    if (!item) {
      setReqForm(prev => ({
        ...prev,
        ipid: '',
        pmrn: '',
        patientName: '',
        age: '',
        gender: 'Male',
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
      gender: item.gender || 'Male',
      wardOrDepartment: item.wardName || item.specialization || '',
      bedNumber: item.bedNumber || '',
      consultantDoctor: item.doctor || ''
    }));
  };

  const handleCreateRequest = async e => {
    e.preventDefault();
    setSavingReq(true);
    setNotice({ type: '', text: '' });
    try {
      const res = await createBloodBankRequest({
        ...reqForm,
        age: reqForm.age ? Number(reqForm.age) : null,
        unitsRequested: Number(reqForm.unitsRequested || 1),
        requiredDateTime: formatDateTimePayload(reqForm.requiredDateTime)
      });
      setNotice({
        type: 'success',
        text: `Blood Request ${res.data.requestCode} created for ${res.data.patientName}.`
      });
      setReqForm(prev => ({
        ...prev,
        ipid: '',
        pmrn: '',
        opid: '',
        patientName: '',
        age: '',
        wardOrDepartment: '',
        bedNumber: '',
        consultantDoctor: '',
        diagnosis: '',
        indication: '',
        specialRequirements: ''
      }));
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to create blood request.') });
    } finally {
      setSavingReq(false);
    }
  };

  const handleSaveSampleDecision = async e => {
    e.preventDefault();
    if (!sampleModalReq) return;
    setSavingSample(true);
    setNotice({ type: '', text: '' });
    try {
      const res = await recordBloodSampleDecision(sampleModalReq.id, {
        ...sampleForm,
        sampleCollectionDate: formatDateTimePayload(sampleForm.sampleCollectionDate),
        sampleVolumeMl: sampleForm.sampleVolumeMl ? Number(sampleForm.sampleVolumeMl) : null
      });
      setNotice({
        type: 'success',
        text: `Sample decision for ${res.data.requestCode}: ${res.data.sampleDecision}.`
      });
      setSampleModalReq(null);
      if (res.data.sampleDecision === 'ACCEPTED') {
        setXmForm(prev => ({ ...prev, requestId: String(res.data.id) }));
      }
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save sample decision.') });
    } finally {
      setSavingSample(false);
    }
  };

  const selectedXmReq = useMemo(
    () => requests.find(r => String(r.id) === String(xmForm.requestId)) || null,
    [requests, xmForm.requestId]
  );

  const candidateUnits = useMemo(() => {
    if (!selectedXmReq) return availableUnits;
    return [...availableUnits].sort((a, b) => {
      const aExact =
        a.bloodGroup === selectedXmReq.patientBloodGroup &&
        a.componentType === selectedXmReq.componentRequired
          ? 0
          : a.componentType === selectedXmReq.componentRequired
            ? 1
            : 2;
      const bExact =
        b.bloodGroup === selectedXmReq.patientBloodGroup &&
        b.componentType === selectedXmReq.componentRequired
          ? 0
          : b.componentType === selectedXmReq.componentRequired
            ? 1
            : 2;
      return aExact - bExact;
    });
  }, [availableUnits, selectedXmReq]);

  const handlePerformCrossmatch = async e => {
    e.preventDefault();
    setSavingXm(true);
    setNotice({ type: '', text: '' });
    try {
      const res = await createBloodBankCrossmatch({
        ...xmForm,
        requestId: Number(xmForm.requestId),
        componentUnitId: Number(xmForm.componentUnitId),
        validityHours: xmForm.validityHours ? Number(xmForm.validityHours) : 72
      });
      setNotice({
        type: 'success',
        text: `Crossmatch ${res.data.crossmatchCode} recorded (${res.data.crossmatchResult}).`
      });
      setXmForm(prev => ({ ...prev, componentUnitId: '' }));
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to record crossmatch.') });
    } finally {
      setSavingXm(false);
    }
  };

  const acceptedRequests = requests.filter(
    r => r.sampleDecision === 'ACCEPTED' && r.status !== 'ISSUED' && r.status !== 'CANCELLED'
  );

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
              <p>Raise IP, OP, or External blood requisitions with ward/bed linkage and clinical indication.</p>
            </div>
          </div>

          <form onSubmit={handleCreateRequest} className="form-grid">
            <div className="field">
              <label>Patient Scope</label>
              <select
                value={reqForm.patientScope}
                onChange={e =>
                  setReqForm({
                    ...reqForm,
                    patientScope: e.target.value,
                    ipid: '',
                    pmrn: '',
                    opid: '',
                    patientName: ''
                  })
                }
              >
                <option value="IP">IP Patient (Inpatient)</option>
                <option value="OP">OP Patient (Outpatient)</option>
                <option value="EXTERNAL">External Referral</option>
              </select>
            </div>

            {reqForm.patientScope === 'IP' && (
              <div className="field" style={{ gridColumn: 'span 2' }}>
                <label>Search Admitted IP Patient *</label>
                <IpPatientPicker
                  patients={ipPatients}
                  selectedIpid={reqForm.ipid}
                  onSelect={handleIpSelect}
                />
              </div>
            )}

            {reqForm.patientScope === 'OP' && (
              <div className="field" style={{ gridColumn: 'span 2' }}>
                <label>Search OP Patient (Name / PMRN / Mobile)</label>
                <input
                  value={opSearch}
                  onChange={e => handleSearchOpPatients(e.target.value)}
                  placeholder="Type at least 2 characters to search OP patient..."
                />
                {opPatients.length > 0 && (
                  <select
                    value=""
                    onChange={e => {
                      const p = opPatients.find(x => String(x.id) === e.target.value);
                      if (!p) return;
                      setReqForm(prev => ({
                        ...prev,
                        pmrn: p.pmrn || '',
                        patientName: `${p.firstName || ''} ${p.lastName || ''}`.trim() || p.fullName || '',
                        age: p.age ?? '',
                        gender: p.gender || 'Male',
                        wardOrDepartment: 'Outpatient'
                      }));
                      setOpPatients([]);
                      setOpSearch(`${p.pmrn || ''} · ${p.firstName || ''} ${p.lastName || ''}`.trim());
                    }}
                    style={{ marginTop: 6 }}
                  >
                    <option value="">-- Select Matching OP Patient --</option>
                    {opPatients.map(p => (
                      <option key={p.id} value={p.id}>
                        {p.pmrn} · {p.firstName} {p.lastName} ({p.gender}, {p.age}y)
                      </option>
                    ))}
                  </select>
                )}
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
              <label>UHID / PMRN</label>
              <input
                value={reqForm.pmrn}
                onChange={e => setReqForm({ ...reqForm, pmrn: e.target.value })}
                placeholder="PMRN"
              />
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
              />
            </div>
            <div className="field">
              <label>Ordering Doctor</label>
              <input
                value={reqForm.consultantDoctor}
                onChange={e => setReqForm({ ...reqForm, consultantDoctor: e.target.value })}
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
                value={reqForm.componentRequired}
                onChange={e => setReqForm({ ...reqForm, componentRequired: e.target.value })}
              >
                {COMPONENTS.map(c => (
                  <option key={c} value={c}>
                    {c}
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
              />
            </div>
            <div className="field">
              <label>Priority</label>
              <select
                value={reqForm.priority}
                onChange={e => setReqForm({ ...reqForm, priority: e.target.value })}
              >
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

      {sampleModalReq && (
        <div className="card form-card" style={{ border: '2px solid #0d9488', background: '#f0fdfa' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
            <div className="section-title" style={{ margin: 0 }}>
              <div className="section-icon" style={{ background: '#ccfbf1', color: '#0f766e' }}>
                <CheckSquare size={18} />
              </div>
              <div>
                <h2>Sample Acceptance / Rejection — {sampleModalReq.requestCode}</h2>
                <p>
                  Patient: {sampleModalReq.patientName} ({sampleModalReq.pmrn || sampleModalReq.ipid || '—'}) · Group{' '}
                  {sampleModalReq.patientBloodGroup}
                </p>
              </div>
            </div>
            <button type="button" className="btn outline btn-sm" onClick={() => setSampleModalReq(null)}>
              Close
            </button>
          </div>

          <form onSubmit={handleSaveSampleDecision} className="form-grid">
            <div className="field">
              <label>Sample ID / Barcode</label>
              <input
                value={sampleForm.sampleId}
                onChange={e => setSampleForm({ ...sampleForm, sampleId: e.target.value })}
                placeholder="Auto-generated if blank"
              />
            </div>
            <div className="field">
              <label>Sample Collection Date</label>
              <input
                type="datetime-local"
                value={sampleForm.sampleCollectionDate}
                onChange={e => setSampleForm({ ...sampleForm, sampleCollectionDate: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Sample Type</label>
              <select
                value={sampleForm.sampleType}
                onChange={e => setSampleForm({ ...sampleForm, sampleType: e.target.value })}
              >
                <option value="EDTA">EDTA</option>
                <option value="SERUM">Serum / Clot</option>
                <option value="OTHER">Other</option>
              </select>
            </div>
            <div className="field">
              <label>Sample Volume (mL)</label>
              <input
                type="number"
                value={sampleForm.sampleVolumeMl}
                onChange={e => setSampleForm({ ...sampleForm, sampleVolumeMl: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Sample Condition</label>
              <select
                value={sampleForm.sampleCondition}
                onChange={e => setSampleForm({ ...sampleForm, sampleCondition: e.target.value })}
              >
                <option value="ACCEPTABLE">Acceptable</option>
                <option value="HEMOLYZED">Hemolyzed</option>
                <option value="CLOTTED">Clotted</option>
                <option value="INSUFFICIENT">Insufficient Volume</option>
                <option value="UNLABELLED">Unlabelled</option>
              </select>
            </div>
            <div className="field">
              <label>Collection Staff</label>
              <input
                value={sampleForm.collectionStaff}
                onChange={e => setSampleForm({ ...sampleForm, collectionStaff: e.target.value })}
              />
            </div>
            <div className="field">
              <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                <input
                  type="checkbox"
                  checked={sampleForm.labelVerified}
                  onChange={e => setSampleForm({ ...sampleForm, labelVerified: e.target.checked })}
                  style={{ width: 'auto' }}
                />
                Label Verification Completed
              </label>
              <label style={{ display: 'flex', alignItems: 'center', gap: 6, marginTop: 6 }}>
                <input
                  type="checkbox"
                  checked={sampleForm.patientIdVerified}
                  onChange={e => setSampleForm({ ...sampleForm, patientIdVerified: e.target.checked })}
                  style={{ width: 'auto' }}
                />
                Patient Identification Verified
              </label>
            </div>
            <div className="field">
              <label>Sample Decision *</label>
              <select
                value={sampleForm.sampleDecision}
                onChange={e => setSampleForm({ ...sampleForm, sampleDecision: e.target.value })}
              >
                <option value="ACCEPTED">Accepted</option>
                <option value="REJECTED">Rejected</option>
                <option value="HOLD">Hold for Clarification</option>
              </select>
            </div>
            <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
              <button type="submit" className="btn primary" disabled={savingSample}>
                {savingSample ? 'Saving...' : 'Save Sample Decision'}
              </button>
            </div>
          </form>
        </div>
      )}

      {canEdit && (
        <div className="card form-card">
          <div className="section-title">
            <div className="section-icon" style={{ background: '#dbeafe', color: '#1d4ed8' }}>
              <GitCompare size={18} />
            </div>
            <div>
              <h2>6. Crossmatch &amp; Unit Reservation</h2>
              <p>Match ACCEPTED requests against AVAILABLE bags and reserve compatible units for issue.</p>
            </div>
          </div>

          <form onSubmit={handlePerformCrossmatch} className="form-grid">
            <div className="field" style={{ gridColumn: 'span 2' }}>
              <label>Sample-Accepted Request *</label>
              <select
                required
                value={xmForm.requestId}
                onChange={e => setXmForm({ ...xmForm, requestId: e.target.value, componentUnitId: '' })}
              >
                <option value="">-- Select Request --</option>
                {acceptedRequests.map(r => (
                  <option key={r.id} value={r.id}>
                    {r.requestCode} · {r.patientName} ({r.patientBloodGroup}) · Needs {r.componentRequired} (
                    {r.unitsIssued}/{r.unitsRequested} issued) · {r.priority}
                  </option>
                ))}
              </select>
            </div>
            <div className="field" style={{ gridColumn: 'span 2' }}>
              <label>Donor Component Bag (Available Stock) *</label>
              <select
                required
                value={xmForm.componentUnitId}
                onChange={e => setXmForm({ ...xmForm, componentUnitId: e.target.value })}
              >
                <option value="">-- Select Component Bag --</option>
                {candidateUnits.map(u => (
                  <option key={u.id} value={u.id}>
                    {u.componentBagNumber} · {u.bloodGroup} {u.componentType} ({u.volumeMl} mL) · Exp{' '}
                    {String(u.expiryDateTime || '').slice(0, 10)}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Compatibility Method</label>
              <select
                value={xmForm.compatibilityMethod}
                onChange={e => setXmForm({ ...xmForm, compatibilityMethod: e.target.value })}
              >
                <option value="IAT_GEL_CARD">IAT Gel Card</option>
                <option value="SALINE_TUBE">Saline Tube</option>
                <option value="IMMEDIATE_SPIN">Immediate Spin</option>
                <option value="ELECTRONIC_XM">Electronic Crossmatch</option>
              </select>
            </div>
            <div className="field">
              <label>Crossmatch Result *</label>
              <select
                value={xmForm.crossmatchResult}
                onChange={e => setXmForm({ ...xmForm, crossmatchResult: e.target.value })}
              >
                <option value="COMPATIBLE">Compatible (Reserve Bag)</option>
                <option value="INCOMPATIBLE">Incompatible</option>
              </select>
            </div>
            <div className="field">
              <label>Verified By</label>
              <input
                value={xmForm.verifiedBy}
                onChange={e => setXmForm({ ...xmForm, verifiedBy: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Reservation Validity (hrs)</label>
              <input
                type="number"
                min="1"
                value={xmForm.validityHours}
                onChange={e => setXmForm({ ...xmForm, validityHours: e.target.value })}
              />
            </div>
            <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
              <button type="submit" className="btn primary" disabled={savingXm}>
                {savingXm ? 'Recording...' : 'Record Crossmatch'}
              </button>
            </div>
          </form>
        </div>
      )}

      <div className="card search-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h2 style={{ margin: 0 }}>Blood Requests &amp; Sample Acceptance Queue ({requests.length})</h2>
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
                {canEdit && <th>Action</th>}
              </tr>
            </thead>
            <tbody>
              {requests.length === 0 ? (
                <tr>
                  <td colSpan={canEdit ? 8 : 7} style={{ textAlign: 'center', color: '#64748b' }}>
                    No blood requests found.
                  </td>
                </tr>
              ) : (
                requests.map(r => (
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
                    <td>
                      {r.unitsIssued} / {r.unitsRequested}
                    </td>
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
                    {canEdit && (
                      <td style={{ display: 'flex', gap: 6 }}>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => {
                            setSampleModalReq(r);
                            setSampleForm(prev => ({
                              ...prev,
                              sampleId: r.sampleId || '',
                              sampleDecision: r.sampleDecision === 'PENDING' ? 'ACCEPTED' : r.sampleDecision
                            }));
                          }}
                        >
                          Sample
                        </button>
                        {r.sampleDecision === 'ACCEPTED' && r.status !== 'ISSUED' && (
                          <button
                            type="button"
                            className="btn outline btn-sm"
                            onClick={() => setXmForm(prev => ({ ...prev, requestId: String(r.id) }))}
                          >
                            Crossmatch
                          </button>
                        )}
                      </td>
                    )}
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      <div className="card search-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12 }}>
          <h2 style={{ margin: 0 }}>Crossmatch Register ({crossmatches.length})</h2>
          {onJumpTab && (
            <button type="button" className="btn outline btn-sm" onClick={() => onJumpTab('issue')}>
              Go to Blood Issue &rarr;
            </button>
          )}
        </div>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Crossmatch ID</th>
                <th>Request &amp; Patient</th>
                <th>Bag No</th>
                <th>Group Match</th>
                <th>Method</th>
                <th>Result</th>
                <th>Valid Until</th>
                <th>Status</th>
              </tr>
            </thead>
            <tbody>
              {crossmatches.length === 0 ? (
                <tr>
                  <td colSpan={8} style={{ textAlign: 'center', color: '#64748b' }}>
                    No crossmatches performed yet.
                  </td>
                </tr>
              ) : (
                crossmatches.map(x => (
                  <tr key={x.id}>
                    <td><strong>{x.crossmatchCode}</strong></td>
                    <td>
                      <div>{x.requestCode} · {x.patientName}</div>
                      <div style={{ fontSize: 12, color: '#64748b' }}>{x.ipid || x.pmrn || '—'}</div>
                    </td>
                    <td><strong>{x.componentBagNumber}</strong> ({x.componentRequired})</td>
                    <td>Pt {x.patientBloodGroup} / Bag {x.donorBloodGroup}</td>
                    <td>{x.compatibilityMethod}</td>
                    <td>{x.crossmatchResult}</td>
                    <td>{String(x.validUntil || '').replace('T', ' ').slice(0, 16)}</td>
                    <td>
                      <span
                        className="pill"
                        style={
                          x.status === 'RESERVED'
                            ? { background: '#dbeafe', color: '#1d4ed8' }
                            : x.status === 'ISSUED'
                              ? { background: '#dcfce7', color: '#166534' }
                              : { background: '#fee2e2', color: '#991b1b' }
                        }
                      >
                        {x.status}
                      </span>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
