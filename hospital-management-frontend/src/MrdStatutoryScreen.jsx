import React, { useEffect, useRef, useState } from 'react';
import { Baby, ExternalLink, FileCheck2, FileText, Printer, RefreshCw, Save, ShieldAlert, Skull } from 'lucide-react';
import {
  createMrdBirth,
  createMrdDeath,
  createMrdMlc,
  createMrdReleaseRequest,
  getMrdBirthList,
  getMrdDeathList,
  getMrdMlcList,
  getMrdReleaseRequests,
  searchIpAdmissions,
  searchPatients,
  updateMrdBirth,
  updateMrdDeath,
  updateMrdMlc,
  updateMrdReleaseRequestStatus
} from './api';
import { useAuth } from './AuthContext';
import AsyncPatientSearchInput from './AsyncPatientSearchInput';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar from './PaginationBar';
import {
  extractErrorMessage,
  formatPatientName,
  isValidIndianMobile,
  sanitizeMobileInput,
  scrollElementIntoView
} from './opUtils';
import {
  exportMrdBirthCertificatePdf,
  exportMrdDeathMccdPdf,
  exportMrdReleaseCertificatePdf,
  exportMrdWoundCertificatePdf
} from './pdfReportUtils';

const ID_PROOF_TYPES = ['Aadhaar', 'PAN', 'Driving License', 'Passport'];

const blankMlc = {
  pmrn: '',
  ipid: '',
  opid: '',
  mlcNumber: '',
  caseCategory: 'RTA',
  incidentDateTime: '',
  incidentPlace: '',
  broughtBy: '',
  broughtByRelation: '',
  policeStation: '',
  firNumber: '',
  constableName: '',
  constableBadge: '',
  intimationSent: false,
  intimationAckBy: '',
  injurySummary: '',
  opinionGiven: '',
  examiningDoctor: '',
  woundCertificateIssued: false,
  status: 'OPEN',
  remarks: ''
};

const blankBirth = {
  motherPmrn: '',
  motherName: '',
  motherGender: '',
  motherIpid: '',
  fatherName: '',
  babyName: '',
  babyGender: 'Male',
  birthDateTime: '',
  birthWeightKg: '3.100',
  apgar1Min: 8,
  apgar5Min: 9,
  deliveryType: '',
  attendingDoctor: '',
  pediatrician: '',
  liveBirth: true,
  municipalRegNo: '',
  certificateIssued: false,
  remarks: ''
};

const blankDeath = {
  pmrn: '',
  ipid: '',
  deathDateTime: '',
  placeOfDeath: 'IN_HOSPITAL',
  wardName: '',
  immediateCause: '',
  antecedentCause: '',
  underlyingCause: '',
  otherSignificantConditions: '',
  icdCauseCode: '',
  mannerOfDeath: 'NATURAL',
  mlcCase: false,
  autopsyRequired: false,
  autopsyDone: false,
  certifyingDoctor: '',
  bodyHandedOverTo: '',
  bodyHandedOverRelation: '',
  bodyHandedOverAt: '',
  mccdIssued: false,
  municipalRegNo: '',
  remarks: ''
};

const blankRoi = {
  pmrn: '',
  ipid: '',
  opid: '',
  requestType: 'DUPLICATE_DISCHARGE_SUMMARY',
  requesterName: '',
  requesterType: 'PATIENT',
  requesterContact: '',
  idProofType: '',
  idProofNumber: '',
  purpose: '',
  feeAmount: '0.00',
  receiptRef: '',
  remarks: ''
};

export default function MrdStatutoryScreen() {
  const { hasPermission } = useAuth();
  const canEdit = hasPermission('MRD_STATUTORY');

  const [subTab, setSubTab] = useState('mlc');
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);

  // Patient picker helpers (General + IP On-Bed)
  const [patSearch, setPatSearch] = useState('');
  const [admittedPatients, setAdmittedPatients] = useState([]);
  const [selectedOnBedIpid, setSelectedOnBedIpid] = useState('');

  // MLC
  const [mlcList, setMlcList] = useState([]);
  const [mlcTotal, setMlcTotal] = useState(0);
  const [mlcPage, setMlcPage] = useState(1);
  const [mlcSize, setMlcSize] = useState(10);
  const [mlcQ, setMlcQ] = useState('');
  const [mlcForm, setMlcForm] = useState(blankMlc);
  const [editingMlcId, setEditingMlcId] = useState(null);

  // Birth
  const [birthList, setBirthList] = useState([]);
  const [birthTotal, setBirthTotal] = useState(0);
  const [birthPage, setBirthPage] = useState(1);
  const [birthSize, setBirthSize] = useState(10);
  const [birthQ, setBirthQ] = useState('');
  const [birthForm, setBirthForm] = useState(blankBirth);
  const [editingBirthId, setEditingBirthId] = useState(null);

  // Death
  const [deathList, setDeathList] = useState([]);
  const [deathTotal, setDeathTotal] = useState(0);
  const [deathPage, setDeathPage] = useState(1);
  const [deathSize, setDeathSize] = useState(10);
  const [deathQ, setDeathQ] = useState('');
  const [deathForm, setDeathForm] = useState(blankDeath);
  const [editingDeathId, setEditingDeathId] = useState(null);

  // ROI
  const [roiList, setRoiList] = useState([]);
  const [roiTotal, setRoiTotal] = useState(0);
  const [roiPage, setRoiPage] = useState(1);
  const [roiSize, setRoiSize] = useState(10);
  const [roiQ, setRoiQ] = useState('');
  const [roiForm, setRoiForm] = useState(blankRoi);

  const [busy, setBusy] = useState(false);
  const sectionRef = useRef(null);
  const noticeRef = useRef(null);

  const showMsg = (msg, err = false) => {
    setNotice(msg);
    setIsError(err);
    requestAnimationFrame(() => {
      if (noticeRef.current) scrollElementIntoView(noticeRef.current, 'center');
    });
  };

  const switchSubTab = nextTab => {
    setSubTab(nextTab);
    setTimeout(() => {
      if (sectionRef.current) scrollElementIntoView(sectionRef.current, 'start');
    }, 40);
  };

  const loadAdmittedPatients = async () => {
    try {
      const res = await searchIpAdmissions('', 'ADMITTED');
      setAdmittedPatients(res.data || []);
    } catch {
      // ignore if user lacks IP list access
    }
  };

  const loadMlc = async (p = mlcPage, s = mlcSize) => {
    try {
      const res = await getMrdMlcList({ q: mlcQ || undefined, page: p - 1, size: s });
      setMlcList(res.data?.content || []);
      setMlcTotal(res.data?.totalElements || 0);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to load MLC register.'), true);
    }
  };

  const loadBirths = async (p = birthPage, s = birthSize) => {
    try {
      const res = await getMrdBirthList({ q: birthQ || undefined, page: p - 1, size: s });
      setBirthList(res.data?.content || []);
      setBirthTotal(res.data?.totalElements || 0);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to load birth register.'), true);
    }
  };

  const loadDeaths = async (p = deathPage, s = deathSize) => {
    try {
      const res = await getMrdDeathList({ q: deathQ || undefined, page: p - 1, size: s });
      setDeathList(res.data?.content || []);
      setDeathTotal(res.data?.totalElements || 0);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to load death register.'), true);
    }
  };

  const loadRoi = async (p = roiPage, s = roiSize) => {
    try {
      const res = await getMrdReleaseRequests({ q: roiQ || undefined, page: p - 1, size: s });
      setRoiList(res.data?.content || []);
      setRoiTotal(res.data?.totalElements || 0);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to load ROI requests.'), true);
    }
  };

  useEffect(() => {
    loadAdmittedPatients();
    loadMlc(1, mlcSize);
    loadBirths(1, birthSize);
    loadDeaths(1, deathSize);
    loadRoi(1, roiSize);
  }, []);

  const handlePatientSelected = p => {
    if (!p) return;
    setSelectedOnBedIpid('');
    if (subTab === 'mlc') {
      setMlcForm(f => ({
        ...f,
        pmrn: p.pmrn,
        opid: p.opid || '',
        mlcNumber: p.mlcNumber || f.mlcNumber
      }));
    } else if (subTab === 'birth') {
      if (String(p.gender || '').trim().toLowerCase() !== 'female') {
        showMsg('Birth registration is only allowed when the mother\'s gender is Female.', true);
        return;
      }
      setBirthForm(f => ({
        ...f,
        motherPmrn: p.pmrn,
        motherName: formatPatientName(p),
        motherGender: p.gender || 'Female',
        fatherName: f.fatherName || p.fatherName || ''
      }));
    } else if (subTab === 'death') {
      setDeathForm(f => ({
        ...f,
        pmrn: p.pmrn,
        mlcCase: Boolean(p.mlc)
      }));
    } else if (subTab === 'roi') {
      setRoiForm(f => ({
        ...f,
        pmrn: p.pmrn,
        opid: p.opid || '',
        requesterName: f.requesterName || formatPatientName(p),
        requesterContact: f.requesterContact || sanitizeMobileInput(p.mobileNumber || ''),
        idProofType: p.aadharNumber ? 'Aadhaar' : f.idProofType,
        idProofNumber: p.aadharNumber || f.idProofNumber
      }));
    }
  };

  const handleOnBedIpSelected = adm => {
    if (!adm) {
      setSelectedOnBedIpid('');
      return;
    }
    setSelectedOnBedIpid(adm.ipid || '');
    if (subTab === 'mlc') {
      setMlcForm(f => ({
        ...f,
        pmrn: adm.pmrn || '',
        ipid: adm.ipid || '',
        opid: adm.opid || '',
        mlcNumber: adm.mlcNumber || f.mlcNumber,
        examiningDoctor: f.examiningDoctor || adm.doctor || ''
      }));
    } else if (subTab === 'death') {
      setDeathForm(f => ({
        ...f,
        pmrn: adm.pmrn || '',
        ipid: adm.ipid || '',
        wardName: adm.wardName || f.wardName,
        mlcCase: Boolean(adm.mlc),
        certifyingDoctor: f.certifyingDoctor || adm.doctor || ''
      }));
    } else if (subTab === 'birth') {
      if (String(adm.gender || '').trim().toLowerCase() !== 'female') {
        setSelectedOnBedIpid('');
        showMsg('Birth registration is only allowed when the mother\'s gender is Female.', true);
        return;
      }
      setBirthForm(f => ({
        ...f,
        motherPmrn: adm.pmrn || '',
        motherName: adm.patientName || '',
        motherGender: adm.gender || 'Female',
        motherIpid: adm.ipid || '',
        fatherName: f.fatherName || adm.husbandName || adm.fatherName || '',
        attendingDoctor: f.attendingDoctor || adm.doctor || ''
      }));
    } else if (subTab === 'roi') {
      setRoiForm(f => ({
        ...f,
        pmrn: adm.pmrn || '',
        ipid: adm.ipid || '',
        opid: adm.opid || '',
        requesterName: f.requesterName || adm.patientName || '',
        requesterContact: f.requesterContact || sanitizeMobileInput(adm.mobileNumber || ''),
        idProofType: adm.aadharNumber ? 'Aadhaar' : f.idProofType,
        idProofNumber: adm.aadharNumber || f.idProofNumber
      }));
    }
  };

  const saveMlc = async e => {
    e.preventDefault();
    setBusy(true);
    try {
      const payload = {
        ...mlcForm,
        incidentDateTime: mlcForm.incidentDateTime || null
      };
      if (editingMlcId) {
        await updateMrdMlc(editingMlcId, payload);
        showMsg('MLC register updated.');
      } else {
        await createMrdMlc(payload);
        showMsg('MLC register entry created.');
      }
      setMlcForm(blankMlc);
      setEditingMlcId(null);
      setSelectedOnBedIpid('');
      await loadMlc(1, mlcSize);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to save MLC register entry.'), true);
    } finally {
      setBusy(false);
    }
  };

  const resolveBirthMotherByPmrn = async pmrnVal => {
    const clean = String(pmrnVal || '').trim();
    if (!clean) {
      setBirthForm(f => ({ ...f, motherName: '', motherGender: '' }));
      return;
    }
    try {
      const res = await searchPatients(clean);
      const match = (res.data || []).find(p => String(p.pmrn || '').toLowerCase() === clean.toLowerCase());
      if (!match) return;
      if (String(match.gender || '').trim().toLowerCase() !== 'female') {
        setBirthForm(f => ({ ...f, motherPmrn: '', motherName: '', motherGender: '' }));
        showMsg('Birth registration is only allowed when the mother\'s gender is Female.', true);
        return;
      }
      setBirthForm(f => ({
        ...f,
        motherPmrn: match.pmrn,
        motherName: formatPatientName(match),
        motherGender: match.gender || 'Female',
        fatherName: f.fatherName || match.fatherName || ''
      }));
    } catch {
      // ignore lookup error
    }
  };

  const saveBirth = async e => {
    e.preventDefault();
    if (!birthForm.motherPmrn.trim()) {
      showMsg('Mother UHID is required.', true);
      return;
    }
    if (birthForm.motherGender && birthForm.motherGender.trim().toLowerCase() !== 'female') {
      showMsg('Birth registration is only allowed when the mother\'s gender is Female.', true);
      return;
    }
    if (!birthForm.deliveryType) {
      showMsg('Delivery Type is required.', true);
      return;
    }
    setBusy(true);
    try {
      const { motherName: _ignoredName, motherGender: _ignoredGender, ...birthFields } = birthForm;
      const payload = {
        ...birthFields,
        birthWeightKg: birthForm.birthWeightKg ? Number(birthForm.birthWeightKg) : null,
        apgar1Min: birthForm.apgar1Min !== '' ? Number(birthForm.apgar1Min) : null,
        apgar5Min: birthForm.apgar5Min !== '' ? Number(birthForm.apgar5Min) : null
      };
      if (editingBirthId) {
        await updateMrdBirth(editingBirthId, payload);
        showMsg('Birth record updated.');
      } else {
        await createMrdBirth(payload);
        showMsg('Birth record registered.');
      }
      setBirthForm(blankBirth);
      setEditingBirthId(null);
      setSelectedOnBedIpid('');
      await loadBirths(1, birthSize);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to save birth record.'), true);
    } finally {
      setBusy(false);
    }
  };

  const saveDeath = async e => {
    e.preventDefault();
    setBusy(true);
    try {
      const payload = {
        ...deathForm,
        bodyHandedOverAt: deathForm.bodyHandedOverAt || null
      };
      if (editingDeathId) {
        await updateMrdDeath(editingDeathId, payload);
        showMsg('Death / MCCD record updated.');
      } else {
        await createMrdDeath(payload);
        showMsg('Death / MCCD record created.');
      }
      setDeathForm(blankDeath);
      setEditingDeathId(null);
      setSelectedOnBedIpid('');
      await loadDeaths(1, deathSize);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to save death record.'), true);
    } finally {
      setBusy(false);
    }
  };

  const saveRoi = async e => {
    e.preventDefault();
    const cleanMobile = (roiForm.requesterContact || '').trim();
    if (!isValidIndianMobile(cleanMobile)) {
      showMsg('Mobile Number must be 10 digits starting from 6.', true);
      return;
    }
    if (!roiForm.idProofType) {
      showMsg('ID Proof Type is required.', true);
      return;
    }
    let finalIdProofNumber = (roiForm.idProofNumber || '').trim();
    if (roiForm.idProofType === 'Aadhaar') {
      const cleanAadhaar = finalIdProofNumber.replace(/\D/g, '');
      if (cleanAadhaar.length !== 12) {
        showMsg('Please enter a valid 12-digit Aadhaar number.', true);
        return;
      }
      finalIdProofNumber = cleanAadhaar;
    } else if (!finalIdProofNumber) {
      showMsg('ID Proof Number is required.', true);
      return;
    }

    setBusy(true);
    try {
      await createMrdReleaseRequest({
        ...roiForm,
        requesterContact: cleanMobile,
        idProofNumber: finalIdProofNumber,
        feeAmount: Number(roiForm.feeAmount || 0)
      });
      showMsg('Release of Information (ROI) request logged.');
      setRoiForm(blankRoi);
      setSelectedOnBedIpid('');
      await loadRoi(1, roiSize);
    } catch (err) {
      showMsg(extractErrorMessage(err, 'Failed to create ROI request.'), true);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="tabs" style={{ marginBottom: 12 }}>
        <button type="button" className={subTab === 'mlc' ? 'selected' : ''} onClick={() => switchSubTab('mlc')}>
          <ShieldAlert size={15} /> MLC Register ({mlcTotal})
        </button>
        <button type="button" className={subTab === 'birth' ? 'selected' : ''} onClick={() => switchSubTab('birth')}>
          <Baby size={15} /> Birth Register ({birthTotal})
        </button>
        <button type="button" className={subTab === 'death' ? 'selected' : ''} onClick={() => switchSubTab('death')}>
          <Skull size={15} /> Death &amp; MCCD Form 4 ({deathTotal})
        </button>
        <button type="button" className={subTab === 'roi' ? 'selected' : ''} onClick={() => switchSubTab('roi')}>
          <FileCheck2 size={15} /> ROI &amp; Certificates ({roiTotal})
        </button>
      </div>

      {notice && (
        <div ref={noticeRef} className={`notice ${isError ? 'error' : 'success'}`}>
          <span>{notice}</span>
          <button type="button" className="notice-close" onClick={() => setNotice('')}>×</button>
        </div>
      )}

      {canEdit && (
        <div className="card" style={{ padding: 12 }}>
          <div className="lab-two-col-grid" style={{ gap: 14 }}>
            <div className="field" style={{ marginBottom: 0 }}>
              <label>
                {subTab === 'mlc' || subTab === 'death'
                  ? 'IP On-Bed Patient Search (Department + Name / IPID / Bed)'
                  : subTab === 'birth'
                    ? 'IP Admitted Mother Search (Female Only · Name / IPID / Bed)'
                    : 'IP Admitted Patient Search (Name / IPID / Bed)'}
              </label>
              <IpPatientPicker
                patients={
                  subTab === 'birth'
                    ? admittedPatients.filter(a => String(a.gender || '').trim().toLowerCase() === 'female')
                    : admittedPatients
                }
                selectedIpid={selectedOnBedIpid}
                onSelect={handleOnBedIpSelected}
                placeholder={
                  subTab === 'birth'
                    ? 'Click to browse or search Female IP patient by Name / IPID / Bed...'
                    : 'Click to browse or search on-bed IP patient by Name / IPID / Bed...'
                }
                emptyText={subTab === 'birth' ? 'No matching Female on-bed IP patients.' : 'No matching on-bed IP patients.'}
              />
            </div>
            <div className="field" style={{ marginBottom: 0 }}>
              <label>OP / All Patient Search (UHID / OPID / Name / Mobile)</label>
              <AsyncPatientSearchInput
                value={patSearch}
                onChange={setPatSearch}
                onSelect={handlePatientSelected}
                fetchResults={q => searchPatients(q).then(r => r.data || [])}
                renderPrimary={p => `${formatPatientName(p)} (${p.pmrn})`}
                renderSecondary={p => `OPID: ${p.opid || '-'} · Mobile: ${p.mobileNumber || '-'}${p.mlc ? ' · MLC' : ''}`}
                clearOnSelect
              />
            </div>
          </div>
        </div>
      )}

      {subTab === 'mlc' && (
        <div ref={sectionRef} className="card form-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><ShieldAlert size={18} /></div>
            <div>
              <h2>Medico-Legal Case (MLC) Register &amp; Police Intimation</h2>
              <p>Track RTA, assault, poisoning, and trauma MLC entries, police station intimation, and print Wound Certificates.</p>
            </div>
          </div>

          {canEdit && (
            <form onSubmit={saveMlc} className="four-col-grid" style={{ marginBottom: 16 }}>
              <div className="field">
                <label>UHID / PMRN <b>*</b></label>
                <input value={mlcForm.pmrn} onChange={e => setMlcForm({ ...mlcForm, pmrn: e.target.value })} required disabled={Boolean(editingMlcId)} />
              </div>
              <div className="field">
                <label>IPID (optional)</label>
                <input value={mlcForm.ipid} onChange={e => setMlcForm({ ...mlcForm, ipid: e.target.value })} />
              </div>
              <div className="field">
                <label>MLC Number</label>
                <input value={mlcForm.mlcNumber} onChange={e => setMlcForm({ ...mlcForm, mlcNumber: e.target.value })} />
              </div>
              <div className="field">
                <label>Case Category <b>*</b></label>
                <select value={mlcForm.caseCategory} onChange={e => setMlcForm({ ...mlcForm, caseCategory: e.target.value })}>
                  <option value="RTA">RTA (Road Traffic Accident)</option>
                  <option value="ASSAULT">ASSAULT</option>
                  <option value="POISONING">POISONING</option>
                  <option value="BURNS">BURNS</option>
                  <option value="FALL">FALL</option>
                  <option value="INDUSTRIAL">INDUSTRIAL</option>
                  <option value="BROUGHT_DEAD">BROUGHT_DEAD</option>
                  <option value="OTHER">OTHER</option>
                </select>
              </div>
              <div className="field">
                <label>Incident Date &amp; Time</label>
                <input type="datetime-local" value={mlcForm.incidentDateTime} onChange={e => setMlcForm({ ...mlcForm, incidentDateTime: e.target.value })} />
              </div>
              <div className="field">
                <label>Incident Place</label>
                <input value={mlcForm.incidentPlace} onChange={e => setMlcForm({ ...mlcForm, incidentPlace: e.target.value })} />
              </div>
              <div className="field">
                <label>Police Station</label>
                <input value={mlcForm.policeStation} onChange={e => setMlcForm({ ...mlcForm, policeStation: e.target.value })} />
              </div>
              <div className="field">
                <label>FIR / DD No</label>
                <input value={mlcForm.firNumber} onChange={e => setMlcForm({ ...mlcForm, firNumber: e.target.value })} />
              </div>
              <div className="field">
                <label>Constable Name / Badge</label>
                <input value={mlcForm.constableName} onChange={e => setMlcForm({ ...mlcForm, constableName: e.target.value })} placeholder="Constable name" />
              </div>
              <div className="field">
                <label>Examining Doctor</label>
                <input value={mlcForm.examiningDoctor} onChange={e => setMlcForm({ ...mlcForm, examiningDoctor: e.target.value })} />
              </div>
              <div className="field">
                <label>Brought By</label>
                <input value={mlcForm.broughtBy} onChange={e => setMlcForm({ ...mlcForm, broughtBy: e.target.value })} />
              </div>
              <div className="field">
                <label>Flags</label>
                <div style={{ display: 'flex', gap: 14, alignItems: 'center', minHeight: 40, flexWrap: 'wrap' }}>
                  <label className="check-pill"><input type="checkbox" checked={mlcForm.intimationSent} onChange={e => setMlcForm({ ...mlcForm, intimationSent: e.target.checked })} /> Police Intimated</label>
                  <label className="check-pill"><input type="checkbox" checked={mlcForm.woundCertificateIssued} onChange={e => setMlcForm({ ...mlcForm, woundCertificateIssued: e.target.checked })} /> Wound Cert Issued</label>
                </div>
              </div>
              <div className="field span-2">
                <label>Clinical Injury Summary</label>
                <input value={mlcForm.injurySummary} onChange={e => setMlcForm({ ...mlcForm, injurySummary: e.target.value })} />
              </div>
              <div className="field span-2">
                <label>Medical Opinion (Simple / Grievous / Reserved)</label>
                <input value={mlcForm.opinionGiven} onChange={e => setMlcForm({ ...mlcForm, opinionGiven: e.target.value })} />
              </div>
              <div className="field wide form-actions">
                <button type="submit" className="btn primary btn-sm" disabled={busy}>
                  <Save size={14} /> {editingMlcId ? 'Update MLC Entry' : 'Register MLC'}
                </button>
                {editingMlcId && (
                  <button type="button" className="btn light btn-sm" onClick={() => { setEditingMlcId(null); setMlcForm(blankMlc); }}>Cancel</button>
                )}
              </div>
            </form>
          )}

          <div className="searchbar" style={{ margin: '0 0 16px' }}>
            <input value={mlcQ} onChange={e => setMlcQ(e.target.value)} placeholder="Search MLC Reg #, UHID, Patient, Police Station..." />
            <button type="button" className="btn light" onClick={() => { setMlcPage(1); loadMlc(1, mlcSize); }}><RefreshCw size={14} /> Search</button>
          </div>

          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th style={{ width: '16%' }}>MLC Reg #</th>
                  <th style={{ width: '22%' }}>Patient / UHID</th>
                  <th style={{ width: '12%' }}>Category</th>
                  <th style={{ width: '20%' }}>Police Station / FIR</th>
                  <th style={{ width: '10%' }}>Status</th>
                  <th style={{ width: '20%' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {mlcList.map(m => (
                  <tr key={m.id} className={editingMlcId === m.id ? 'row-selected' : ''}>
                    <td><strong>{m.mlcRegisterNo}</strong>{m.mlcNumber ? ` (${m.mlcNumber})` : ''}</td>
                    <td>{m.patientName} ({m.pmrn})</td>
                    <td>{m.caseCategory}</td>
                    <td>{m.policeStation || '-'} / {m.firNumber || '-'}</td>
                    <td><span className={`badge ${m.woundCertificateIssued ? 'active' : 'inactive'}`}>{m.status}</span></td>
                    <td>
                      <div className="actions" style={{ gap: 6 }}>
                        {canEdit && (
                          <button type="button" className="btn light btn-sm" onClick={() => {
                            setEditingMlcId(m.id);
                            setMlcForm({
                              pmrn: m.pmrn,
                              ipid: m.ipid || '',
                              opid: m.opid || '',
                              mlcNumber: m.mlcNumber || '',
                              caseCategory: m.caseCategory,
                              incidentDateTime: m.incidentDateTime ? m.incidentDateTime.slice(0, 16) : '',
                              incidentPlace: m.incidentPlace || '',
                              broughtBy: m.broughtBy || '',
                              broughtByRelation: m.broughtByRelation || '',
                              policeStation: m.policeStation || '',
                              firNumber: m.firNumber || '',
                              constableName: m.constableName || '',
                              constableBadge: m.constableBadge || '',
                              intimationSent: m.intimationSent,
                              intimationAckBy: m.intimationAckBy || '',
                              injurySummary: m.injurySummary || '',
                              opinionGiven: m.opinionGiven || '',
                              examiningDoctor: m.examiningDoctor || '',
                              woundCertificateIssued: m.woundCertificateIssued,
                              status: m.status,
                              remarks: m.remarks || ''
                            });
                            setTimeout(() => {
                              if (sectionRef.current) scrollElementIntoView(sectionRef.current, 'start');
                            }, 30);
                          }}>Edit</button>
                        )}
                        <button type="button" className="btn outline btn-sm" onClick={() => exportMrdWoundCertificatePdf({ record: m, action: 'print' })}>
                          <Printer size={13} /> Wound Extract
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <PaginationBar
            totalItems={mlcTotal}
            currentPage={mlcPage}
            pageSize={mlcSize}
            onPageChange={p => { setMlcPage(p); loadMlc(p, mlcSize); }}
            onPageSizeChange={s => { setMlcSize(s); setMlcPage(1); loadMlc(1, s); }}
          />
        </div>
      )}

      {subTab === 'birth' && (
        <div ref={sectionRef} className="card form-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><Baby size={18} /></div>
            <div>
              <h2>Hospital Birth Register &amp; Birth Certificates</h2>
              <p>Record deliveries, APGAR scores, municipal filing numbers, and print Birth Record Certificates.</p>
            </div>
          </div>

          {canEdit && (
            <form onSubmit={saveBirth} className="four-col-grid" style={{ marginBottom: 16 }}>
              <div className="field">
                <label>Mother UHID <b>*</b></label>
                <input
                  value={birthForm.motherPmrn}
                  onChange={e => setBirthForm({ ...birthForm, motherPmrn: e.target.value, motherName: '', motherGender: '' })}
                  onBlur={() => { if (!editingBirthId) resolveBirthMotherByPmrn(birthForm.motherPmrn); }}
                  required
                  disabled={Boolean(editingBirthId)}
                />
              </div>
              <div className="field">
                <label>Mother Name</label>
                <input
                  value={birthForm.motherName}
                  readOnly
                  disabled
                  placeholder="Auto-filled from registered name"
                />
              </div>
              <div className="field">
                <label>Mother IPID</label>
                <input value={birthForm.motherIpid} onChange={e => setBirthForm({ ...birthForm, motherIpid: e.target.value })} />
              </div>
              <div className="field">
                <label>Father Name</label>
                <input value={birthForm.fatherName} onChange={e => setBirthForm({ ...birthForm, fatherName: e.target.value })} />
              </div>
              <div className="field">
                <label>Baby Name</label>
                <input value={birthForm.babyName} onChange={e => setBirthForm({ ...birthForm, babyName: e.target.value })} placeholder="Baby of ..." />
              </div>
              <div className="field">
                <label>Gender <b>*</b></label>
                <select value={birthForm.babyGender} onChange={e => setBirthForm({ ...birthForm, babyGender: e.target.value })}>
                  <option value="Male">Male</option>
                  <option value="Female">Female</option>
                  <option value="Other">Other</option>
                </select>
              </div>
              <div className="field">
                <label>Birth Date &amp; Time <b>*</b></label>
                <input type="datetime-local" value={birthForm.birthDateTime} onChange={e => setBirthForm({ ...birthForm, birthDateTime: e.target.value })} required />
              </div>
              <div className="field">
                <label>Birth Weight (kg)</label>
                <input type="number" step="0.001" value={birthForm.birthWeightKg} onChange={e => setBirthForm({ ...birthForm, birthWeightKg: e.target.value })} />
              </div>
              <div className="field">
                <label>Delivery Type <b>*</b></label>
                <select required value={birthForm.deliveryType} onChange={e => setBirthForm({ ...birthForm, deliveryType: e.target.value })}>
                  <option value="">-- Select Delivery Type --</option>
                  <option value="NORMAL">NORMAL</option>
                  <option value="EM LSCS">EM LSCS</option>
                  <option value="EL LSCS">EL LSCS</option>
                  <option value="VACUUM">VACUUM</option>
                  <option value="FORCEPS">FORCEPS</option>
                </select>
              </div>
              <div className="field">
                <label>Attending OBG Doctor</label>
                <input value={birthForm.attendingDoctor} onChange={e => setBirthForm({ ...birthForm, attendingDoctor: e.target.value })} />
              </div>
              <div className="field">
                <label>Pediatrician</label>
                <input value={birthForm.pediatrician} onChange={e => setBirthForm({ ...birthForm, pediatrician: e.target.value })} />
              </div>
              <div className="field">
                <label>Municipal Reg No</label>
                <input value={birthForm.municipalRegNo} onChange={e => setBirthForm({ ...birthForm, municipalRegNo: e.target.value })} />
              </div>
              <div className="field">
                <label>Flags &amp; Govt. Cert</label>
                <div style={{ display: 'flex', gap: 12, alignItems: 'center', minHeight: 40, flexWrap: 'wrap' }}>
                  <label className="check-pill"><input type="checkbox" checked={birthForm.liveBirth} onChange={e => setBirthForm({ ...birthForm, liveBirth: e.target.checked })} /> Live Birth</label>
                  <a
                    href="https://birthmonitoringsystem.telangana.gov.in/"
                    target="_blank"
                    rel="noopener noreferrer"
                    className="id-choice-btn"
                    title="Open Telangana Birth Monitoring System Portal"
                    style={{
                      textDecoration: 'none',
                      display: 'inline-flex',
                      alignItems: 'center',
                      gap: 4,
                      borderColor: '#0d9488',
                      color: '#0d9488'
                    }}
                  >
                    Create Govt. Cert <ExternalLink size={12} />
                  </a>
                </div>
              </div>
              <div className="field wide form-actions">
                <button type="submit" className="btn primary btn-sm" disabled={busy}>
                  <Save size={14} /> {editingBirthId ? 'Update Birth Record' : 'Register Birth'}
                </button>
                {editingBirthId && (
                  <button type="button" className="btn light btn-sm" onClick={() => { setEditingBirthId(null); setBirthForm(blankBirth); }}>Cancel</button>
                )}
              </div>
            </form>
          )}

          <div className="searchbar" style={{ margin: '0 0 16px' }}>
            <input value={birthQ} onChange={e => setBirthQ(e.target.value)} placeholder="Search Birth Reg #, Mother UHID, Mother or Baby Name..." />
            <button type="button" className="btn light" onClick={() => { setBirthPage(1); loadBirths(1, birthSize); }}><RefreshCw size={14} /> Search</button>
          </div>

          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th style={{ width: '14%' }}>Birth Reg #</th>
                  <th style={{ width: '20%' }}>Mother (UHID)</th>
                  <th style={{ width: '18%' }}>Baby / Gender / Wt</th>
                  <th style={{ width: '14%' }}>Birth Time</th>
                  <th style={{ width: '9%' }}>Delivery</th>
                  <th style={{ width: '10%' }}>Municipal #</th>
                  <th style={{ width: '15%' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {birthList.map(b => (
                  <tr key={b.id} className={editingBirthId === b.id ? 'row-selected' : ''}>
                    <td><strong>{b.birthRegNo}</strong></td>
                    <td>{b.motherName} ({b.motherPmrn})</td>
                    <td>{b.babyName || '-'} · {b.babyGender} · {b.birthWeightKg ?? '-'}kg</td>
                    <td>{b.birthDateTime ? new Date(b.birthDateTime).toLocaleString('en-IN') : '-'}</td>
                    <td>{b.deliveryType}</td>
                    <td>{b.municipalRegNo || '-'}</td>
                    <td>
                      <div className="actions" style={{ gap: 6 }}>
                        {canEdit && (
                          <button type="button" className="btn light btn-sm" onClick={() => {
                            setEditingBirthId(b.id);
                            setBirthForm({
                              motherPmrn: b.motherPmrn,
                              motherName: b.motherName || '',
                              motherGender: 'Female',
                              motherIpid: b.motherIpid || '',
                              fatherName: b.fatherName || '',
                              babyName: b.babyName || '',
                              babyGender: b.babyGender,
                              birthDateTime: b.birthDateTime ? b.birthDateTime.slice(0, 16) : '',
                              birthWeightKg: b.birthWeightKg ?? '',
                              apgar1Min: b.apgar1Min ?? '',
                              apgar5Min: b.apgar5Min ?? '',
                              deliveryType: b.deliveryType,
                              attendingDoctor: b.attendingDoctor || '',
                              pediatrician: b.pediatrician || '',
                              liveBirth: b.liveBirth,
                              municipalRegNo: b.municipalRegNo || '',
                              certificateIssued: b.certificateIssued,
                              remarks: b.remarks || ''
                            });
                            setTimeout(() => {
                              if (sectionRef.current) scrollElementIntoView(sectionRef.current, 'start');
                            }, 30);
                          }}>Edit</button>
                        )}
                        <button type="button" className="btn outline btn-sm" onClick={() => exportMrdBirthCertificatePdf({ record: b, action: 'print' })}>
                          <Printer size={13} /> Birth Cert
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <PaginationBar
            totalItems={birthTotal}
            currentPage={birthPage}
            pageSize={birthSize}
            onPageChange={p => { setBirthPage(p); loadBirths(p, birthSize); }}
            onPageSizeChange={s => { setBirthSize(s); setBirthPage(1); loadBirths(1, s); }}
          />
        </div>
      )}

      {subTab === 'death' && (
        <div ref={sectionRef} className="card form-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><Skull size={18} /></div>
            <div>
              <h2>Death Register &amp; MCCD (WHO Form 4)</h2>
              <p>Record immediate, antecedent, and underlying causes of death, body handover, and print Form 4 MCCD.</p>
            </div>
          </div>

          {canEdit && (
            <form onSubmit={saveDeath} className="four-col-grid" style={{ marginBottom: 16 }}>
              <div className="field">
                <label>UHID / PMRN <b>*</b></label>
                <input value={deathForm.pmrn} onChange={e => setDeathForm({ ...deathForm, pmrn: e.target.value })} required disabled={Boolean(editingDeathId)} />
              </div>
              <div className="field">
                <label>IPID (optional)</label>
                <input value={deathForm.ipid} onChange={e => setDeathForm({ ...deathForm, ipid: e.target.value })} />
              </div>
              <div className="field">
                <label>Date &amp; Time of Death <b>*</b></label>
                <input type="datetime-local" value={deathForm.deathDateTime} onChange={e => setDeathForm({ ...deathForm, deathDateTime: e.target.value })} required />
              </div>
              <div className="field">
                <label>Place of Death</label>
                <select value={deathForm.placeOfDeath} onChange={e => setDeathForm({ ...deathForm, placeOfDeath: e.target.value })}>
                  <option value="IN_HOSPITAL">IN_HOSPITAL</option>
                  <option value="ICU">ICU</option>
                  <option value="WARD">WARD</option>
                  <option value="OT">OT</option>
                  <option value="ER_BROUGHT_DEAD">ER_BROUGHT_DEAD</option>
                </select>
              </div>
              <div className="field span-2">
                <label>Part I (a) Immediate Cause of Death <b>*</b></label>
                <input value={deathForm.immediateCause} onChange={e => setDeathForm({ ...deathForm, immediateCause: e.target.value })} required />
              </div>
              <div className="field span-2">
                <label>Part I (b) Antecedent Cause</label>
                <input value={deathForm.antecedentCause} onChange={e => setDeathForm({ ...deathForm, antecedentCause: e.target.value })} />
              </div>
              <div className="field span-2">
                <label>Part I (c) Underlying Cause</label>
                <input value={deathForm.underlyingCause} onChange={e => setDeathForm({ ...deathForm, underlyingCause: e.target.value })} />
              </div>
              <div className="field">
                <label>ICD-10 Cause Code</label>
                <input value={deathForm.icdCauseCode} onChange={e => setDeathForm({ ...deathForm, icdCauseCode: e.target.value })} placeholder="e.g. I21.9" />
              </div>
              <div className="field">
                <label>Manner of Death</label>
                <select value={deathForm.mannerOfDeath} onChange={e => setDeathForm({ ...deathForm, mannerOfDeath: e.target.value })}>
                  <option value="NATURAL">NATURAL</option>
                  <option value="ACCIDENT">ACCIDENT</option>
                  <option value="SUICIDE">SUICIDE</option>
                  <option value="HOMICIDE">HOMICIDE</option>
                  <option value="PENDING_INVESTIGATION">PENDING_INVESTIGATION</option>
                </select>
              </div>
              <div className="field">
                <label>Certifying Doctor</label>
                <input value={deathForm.certifyingDoctor} onChange={e => setDeathForm({ ...deathForm, certifyingDoctor: e.target.value })} />
              </div>
              <div className="field">
                <label>Body Handed Over To</label>
                <input value={deathForm.bodyHandedOverTo} onChange={e => setDeathForm({ ...deathForm, bodyHandedOverTo: e.target.value })} />
              </div>
              <div className="field">
                <label>Municipal Reg No</label>
                <input value={deathForm.municipalRegNo} onChange={e => setDeathForm({ ...deathForm, municipalRegNo: e.target.value })} />
              </div>
              <div className="field">
                <label>Flags</label>
                <div style={{ display: 'flex', gap: 14, alignItems: 'center', minHeight: 40, flexWrap: 'wrap' }}>
                  <label className="check-pill"><input type="checkbox" checked={deathForm.mlcCase} onChange={e => setDeathForm({ ...deathForm, mlcCase: e.target.checked })} /> MLC</label>
                  <label className="check-pill"><input type="checkbox" checked={deathForm.mccdIssued} onChange={e => setDeathForm({ ...deathForm, mccdIssued: e.target.checked })} /> MCCD Issued</label>
                </div>
              </div>
              <div className="field wide form-actions">
                <button type="submit" className="btn primary btn-sm" disabled={busy}>
                  <Save size={14} /> {editingDeathId ? 'Update Death Record' : 'Register Death / MCCD'}
                </button>
                {editingDeathId && (
                  <button type="button" className="btn light btn-sm" onClick={() => { setEditingDeathId(null); setDeathForm(blankDeath); }}>Cancel</button>
                )}
              </div>
            </form>
          )}

          <div className="searchbar" style={{ margin: '0 0 16px' }}>
            <input value={deathQ} onChange={e => setDeathQ(e.target.value)} placeholder="Search Death Reg #, UHID, Patient Name, Immediate Cause..." />
            <button type="button" className="btn light" onClick={() => { setDeathPage(1); loadDeaths(1, deathSize); }}><RefreshCw size={14} /> Search</button>
          </div>

          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th style={{ width: '14%' }}>Death Reg #</th>
                  <th style={{ width: '19%' }}>Deceased (UHID)</th>
                  <th style={{ width: '13%' }}>Death Time</th>
                  <th style={{ width: '20%' }}>Immediate Cause (ICD)</th>
                  <th style={{ width: '9%' }}>Manner</th>
                  <th style={{ width: '8%' }}>MCCD</th>
                  <th style={{ width: '17%' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {deathList.map(d => (
                  <tr key={d.id} className={editingDeathId === d.id ? 'row-selected' : ''}>
                    <td><strong>{d.deathRegNo}</strong></td>
                    <td>{d.patientName} ({d.pmrn})</td>
                    <td>{d.deathDateTime ? new Date(d.deathDateTime).toLocaleString('en-IN') : '-'}</td>
                    <td>{d.immediateCause} {d.icdCauseCode ? `(${d.icdCauseCode})` : ''}</td>
                    <td>{d.mannerOfDeath}</td>
                    <td><span className={`badge ${d.mccdIssued ? 'active' : 'inactive'}`}>{d.mccdIssued ? 'ISSUED' : 'PENDING'}</span></td>
                    <td>
                      <div className="actions" style={{ gap: 6 }}>
                        {canEdit && (
                          <button type="button" className="btn light btn-sm" onClick={() => {
                            setEditingDeathId(d.id);
                            setDeathForm({
                              pmrn: d.pmrn,
                              ipid: d.ipid || '',
                              deathDateTime: d.deathDateTime ? d.deathDateTime.slice(0, 16) : '',
                              placeOfDeath: d.placeOfDeath,
                              wardName: d.wardName || '',
                              immediateCause: d.immediateCause,
                              antecedentCause: d.antecedentCause || '',
                              underlyingCause: d.underlyingCause || '',
                              otherSignificantConditions: d.otherSignificantConditions || '',
                              icdCauseCode: d.icdCauseCode || '',
                              mannerOfDeath: d.mannerOfDeath,
                              mlcCase: d.mlcCase,
                              autopsyRequired: d.autopsyRequired,
                              autopsyDone: d.autopsyDone,
                              certifyingDoctor: d.certifyingDoctor || '',
                              bodyHandedOverTo: d.bodyHandedOverTo || '',
                              bodyHandedOverRelation: d.bodyHandedOverRelation || '',
                              bodyHandedOverAt: d.bodyHandedOverAt ? d.bodyHandedOverAt.slice(0, 16) : '',
                              mccdIssued: d.mccdIssued,
                              municipalRegNo: d.municipalRegNo || '',
                              remarks: d.remarks || ''
                            });
                            setTimeout(() => {
                              if (sectionRef.current) scrollElementIntoView(sectionRef.current, 'start');
                            }, 30);
                          }}>Edit</button>
                        )}
                        <button type="button" className="btn outline btn-sm" onClick={() => exportMrdDeathMccdPdf({ record: d, action: 'print' })}>
                          <Printer size={13} /> MCCD Form 4
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <PaginationBar
            totalItems={deathTotal}
            currentPage={deathPage}
            pageSize={deathSize}
            onPageChange={p => { setDeathPage(p); loadDeaths(p, deathSize); }}
            onPageSizeChange={s => { setDeathSize(s); setDeathPage(1); loadDeaths(1, s); }}
          />
        </div>
      )}

      {subTab === 'roi' && (
        <div ref={sectionRef} className="card form-card">
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><FileText size={18} /></div>
            <div>
              <h2>Release of Information (ROI) &amp; Certificate Requests</h2>
              <p>Process duplicate discharge summaries, case sheet copies, fitness/sickness certificates, and TPA/court record releases.</p>
            </div>
          </div>

          {canEdit && (
            <form onSubmit={saveRoi} className="four-col-grid" style={{ marginBottom: 16 }}>
              <div className="field">
                <label>UHID / PMRN <b>*</b></label>
                <input value={roiForm.pmrn} onChange={e => setRoiForm({ ...roiForm, pmrn: e.target.value })} required />
              </div>
              <div className="field">
                <label>IPID (optional)</label>
                <input value={roiForm.ipid} onChange={e => setRoiForm({ ...roiForm, ipid: e.target.value })} />
              </div>
              <div className="field">
                <label>Request Type <b>*</b></label>
                <select value={roiForm.requestType} onChange={e => setRoiForm({ ...roiForm, requestType: e.target.value })}>
                  <option value="DUPLICATE_DISCHARGE_SUMMARY">DUPLICATE_DISCHARGE_SUMMARY</option>
                  <option value="CASE_SHEET_COPY">CASE_SHEET_COPY</option>
                  <option value="FITNESS_CERTIFICATE">FITNESS_CERTIFICATE</option>
                  <option value="SICKNESS_CERTIFICATE">SICKNESS_CERTIFICATE</option>
                  <option value="WOUND_CERTIFICATE">WOUND_CERTIFICATE</option>
                  <option value="BIRTH_CERTIFICATE">BIRTH_CERTIFICATE</option>
                  <option value="DEATH_MCCD">DEATH_MCCD</option>
                  <option value="INSURANCE_QUERY">INSURANCE_QUERY</option>
                </select>
              </div>
              <div className="field">
                <label>Requester Name <b>*</b></label>
                <input value={roiForm.requesterName} onChange={e => setRoiForm({ ...roiForm, requesterName: e.target.value })} required />
              </div>
              <div className="field">
                <label>Requester Type <b>*</b></label>
                <select value={roiForm.requesterType} onChange={e => setRoiForm({ ...roiForm, requesterType: e.target.value })}>
                  <option value="PATIENT">PATIENT</option>
                  <option value="ATTENDANT">ATTENDANT</option>
                  <option value="INSURANCE_TPA">INSURANCE_TPA</option>
                  <option value="POLICE_COURT">POLICE_COURT</option>
                  <option value="EMPLOYER">EMPLOYER</option>
                </select>
              </div>
              <div className="field">
                <label>Mobile NO <b>*</b></label>
                <input
                  type="tel"
                  required
                  inputMode="numeric"
                  maxLength={10}
                  pattern="[6-9][0-9]{9}"
                  title="Enter 10-digit mobile number starting with 6-9"
                  placeholder="10-digit mobile no"
                  value={roiForm.requesterContact}
                  onChange={e => setRoiForm({ ...roiForm, requesterContact: sanitizeMobileInput(e.target.value) })}
                />
              </div>
              <div className="field">
                <label>ID Proof Type <b>*</b></label>
                <select
                  required
                  value={roiForm.idProofType}
                  onChange={e =>
                    setRoiForm({
                      ...roiForm,
                      idProofType: e.target.value,
                      idProofNumber: ''
                    })
                  }
                >
                  <option value="">-- Select ID Proof Type --</option>
                  {ID_PROOF_TYPES.map(t => (
                    <option key={t} value={t}>{t}</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>ID Proof Number <b>*</b></label>
                {roiForm.idProofType === 'Aadhaar' ? (
                  <input
                    type="text"
                    required
                    inputMode="numeric"
                    maxLength={12}
                    pattern="\d{12}"
                    title="Enter 12-digit Aadhaar number"
                    value={roiForm.idProofNumber}
                    onChange={e =>
                      setRoiForm({
                        ...roiForm,
                        idProofNumber: e.target.value.replace(/\D/g, '').slice(0, 12)
                      })
                    }
                    placeholder="Enter 12-digit Aadhaar number"
                  />
                ) : (
                  <input
                    required
                    value={roiForm.idProofNumber}
                    onChange={e => setRoiForm({ ...roiForm, idProofNumber: e.target.value })}
                    placeholder={roiForm.idProofType ? 'Document number' : 'Select ID Proof Type'}
                  />
                )}
              </div>
              <div className="field">
                <label>Fee (Rs.)</label>
                <input type="number" step="0.01" min="0" value={roiForm.feeAmount} onChange={e => setRoiForm({ ...roiForm, feeAmount: e.target.value })} />
              </div>
              <div className="field">
                <label>Receipt Ref</label>
                <input value={roiForm.receiptRef} onChange={e => setRoiForm({ ...roiForm, receiptRef: e.target.value })} placeholder="Receipt #" />
              </div>
              <div className="field span-2">
                <label>Purpose / Certification Notes</label>
                <input value={roiForm.purpose} onChange={e => setRoiForm({ ...roiForm, purpose: e.target.value })} placeholder="Purpose or certificate notes..." />
              </div>
              <div className="field wide form-actions">
                <button type="submit" className="btn primary btn-sm" disabled={busy}>
                  <Save size={14} /> Log Request
                </button>
              </div>
            </form>
          )}

          <div className="searchbar" style={{ margin: '0 0 16px' }}>
            <input value={roiQ} onChange={e => setRoiQ(e.target.value)} placeholder="Search ROI #, UHID, Patient Name, Requester..." />
            <button type="button" className="btn light" onClick={() => { setRoiPage(1); loadRoi(1, roiSize); }}><RefreshCw size={14} /> Search</button>
          </div>

          <div className="table-wrap">
            <table className="data-table fit-page-table">
              <thead>
                <tr>
                  <th style={{ width: '13%' }}>Request #</th>
                  <th style={{ width: '18%' }}>Patient (UHID)</th>
                  <th style={{ width: '16%' }}>Type</th>
                  <th style={{ width: '18%' }}>Requester / Mobile NO</th>
                  <th style={{ width: '13%' }}>ID Proof</th>
                  <th style={{ width: '8%' }}>Status</th>
                  <th style={{ width: '14%' }}>Actions</th>
                </tr>
              </thead>
              <tbody>
                {roiList.map(r => (
                  <tr key={r.id}>
                    <td><strong>{r.requestNo}</strong></td>
                    <td>{r.patientName} ({r.pmrn})</td>
                    <td>{r.requestType}</td>
                    <td>{r.requesterName} ({r.requesterType}) · {r.requesterContact || '-'}</td>
                    <td>{r.idProofType ? `${r.idProofType}: ${r.idProofNumber || '-'}` : '-'}</td>
                    <td><span className={`badge ${r.status === 'DISPATCHED' ? 'active' : 'inactive'}`}>{r.status}</span></td>
                    <td>
                      <div className="actions" style={{ gap: 6 }}>
                        {canEdit && r.status === 'REQUESTED' && (
                          <button type="button" className="btn light btn-sm" onClick={async () => {
                            try {
                              await updateMrdReleaseRequestStatus(r.id, { status: 'APPROVED' });
                              loadRoi(roiPage, roiSize);
                            } catch (err) {
                              showMsg(extractErrorMessage(err, 'Approval failed.'), true);
                            }
                          }}>Approve</button>
                        )}
                        {canEdit && r.status === 'APPROVED' && (
                          <button type="button" className="btn primary btn-sm" onClick={async () => {
                            try {
                              await updateMrdReleaseRequestStatus(r.id, { status: 'DISPATCHED' });
                              loadRoi(roiPage, roiSize);
                            } catch (err) {
                              showMsg(extractErrorMessage(err, 'Dispatch failed.'), true);
                            }
                          }}>Dispatch</button>
                        )}
                        <button type="button" className="btn outline btn-sm" onClick={() => exportMrdReleaseCertificatePdf({ record: r, action: 'print' })}>
                          <Printer size={13} /> Print Slip
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <PaginationBar
            totalItems={roiTotal}
            currentPage={roiPage}
            pageSize={roiSize}
            onPageChange={p => { setRoiPage(p); loadRoi(p, roiSize); }}
            onPageSizeChange={s => { setRoiSize(s); setRoiPage(1); loadRoi(1, s); }}
          />
        </div>
      )}
    </div>
  );
}
