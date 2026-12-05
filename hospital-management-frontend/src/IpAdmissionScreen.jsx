import React, { useEffect, useMemo, useState } from 'react';
import {
  Activity,
  BedDouble,
  CheckCircle2,
  ClipboardList,
  Printer,
  RotateCcw,
  Save,
  Search,
  UserPlus,
  Users,
  XCircle
} from 'lucide-react';
import {
  admitIpPatient,
  cancelIpAdmission,
  dischargeIpPatient,
  getIpBedStatus,
  getIpManagementOverview,
  getOpDepartments,
  getOpDoctorSchedules,
  lookupOpForIp,
  searchIpAdmissions
} from './api';
import {
  buildDoctorsMap,
  collectUnitOptions,
  extractErrorMessage,
  getTodayDayOfWeek,
  getUnitForDoctorOnDay,
  resolveDepartmentDayRoster
} from './opUtils';

const ADMISSION_TYPES = ['NORMAL', 'EMERGENCY', 'MLC', 'DAYCARE', 'NEWBORN'];
const IP_FEE_TYPES = ['CASH', 'CREDIT', 'INSURANCE', 'FREE'];
const BED_TYPES = ['GENERAL BED', 'SEMI-PRIVATE', 'PRIVATE', 'ICU', 'NICU'];
const MARITAL_STATUSES = ['', 'Single', 'Married', 'Widowed', 'Divorced'];

const nowLocalInput = () => {
  const d = new Date();
  const pad = n => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
};

const blankAdmission = {
  opid: '',
  pmrn: '',
  admitDateTime: nowLocalInput(),
  unitName: '',
  specialization: 'General Medicine',
  subDepartment: 'General Medicine',
  doctor: '',
  patientType: 'General',
  admissionType: 'NORMAL',
  feeType: 'CASH',
  bedType: 'GENERAL BED',
  wardName: '',
  bedNumber: '',
  title: '',
  firstName: '',
  lastName: '',
  age: '',
  gender: '',
  fatherName: '',
  nationality: 'Indian',
  heightCm: '',
  weightKg: '',
  maritalStatus: '',
  aadharNumber: '',
  hasAbha: false,
  abhaId: '',
  mlc: false,
  mlcNumber: '',
  mobileNumber: '',
  emergencyContact: '',
  address: '',
  area: '',
  city: '',
  state: 'Telangana',
  country: 'India',
  remarks: ''
};

export default function IpAdmissionScreen({ preselectedBed = null, onAdmitted }) {
  const [form, setForm] = useState(blankAdmission);
  const [subTab, setSubTab] = useState('personal');
  const [opQuery, setOpQuery] = useState('');
  const [opMatches, setOpMatches] = useState([]);
  const [bedData, setBedData] = useState({ wards: [], beds: [] });
  const [departments, setDepartments] = useState([]);
  const [opDepartments, setOpDepartments] = useState([]);
  const [doctorSchedules, setDoctorSchedules] = useState([]);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [admittedRecord, setAdmittedRecord] = useState(null);

  const [showSearchModal, setShowSearchModal] = useState(false);
  const [ipSearchQuery, setIpSearchQuery] = useState('');
  const [ipResults, setIpResults] = useState([]);

  const loadBeds = () => {
    getIpBedStatus({ status: 'AVAILABLE' })
      .then(({ data }) => setBedData(data))
      .catch(() => {});
    getIpManagementOverview()
      .then(({ data }) =>
        setDepartments((data.departments || []).filter(d => d.active).map(d => d.name))
      )
      .catch(() => {});
    getOpDepartments()
      .then(({ data }) => setOpDepartments(data || []))
      .catch(() => {});
    getOpDoctorSchedules()
      .then(({ data }) => setDoctorSchedules(data || []))
      .catch(() => {});
  };

  useEffect(() => {
    loadBeds();
  }, []);

  useEffect(() => {
    if (preselectedBed) {
      setForm(prev => ({
        ...prev,
        bedType: preselectedBed.bedType || prev.bedType,
        wardName: preselectedBed.wardName || '',
        bedNumber: preselectedBed.bedNumber || ''
      }));
    }
  }, [preselectedBed]);

  const wardNames = useMemo(() => (bedData.wards || []).map(w => w.wardName), [bedData.wards]);
  const doctorsMap = useMemo(() => buildDoctorsMap(opDepartments), [opDepartments]);

  const specializationOptions = useMemo(() => {
    const merged = new Set([...opDepartments.map(d => d.name), ...departments]);
    return Array.from(merged);
  }, [opDepartments, departments]);

  const todayDay = getTodayDayOfWeek();
  const ipRoster = useMemo(
    () =>
      resolveDepartmentDayRoster({
        schedules: doctorSchedules,
        specialization: form.specialization,
        dayOfWeek: todayDay,
        departmentDoctors: doctorsMap[form.specialization] || [],
        preferredDoctor: form.doctor
      }),
    [doctorSchedules, form.specialization, todayDay, doctorsMap, form.doctor]
  );

  const doctorOptions = useMemo(() => {
    if (ipRoster.hasDayRoster) return ipRoster.availableDoctors;
    if (doctorsMap[form.specialization]?.length) {
      return doctorsMap[form.specialization];
    }
    return ['Dr. On Duty', ...Array.from(new Set(Object.values(doctorsMap).flat()))];
  }, [ipRoster, form.specialization, doctorsMap]);

  const ipUnitOptions = useMemo(
    () => collectUnitOptions(doctorSchedules, form.specialization),
    [doctorSchedules, form.specialization]
  );

  const availableBedsForWard = useMemo(() => {
    const inWard = (bedData.beds || []).filter(
      b => !form.wardName || b.wardName === form.wardName
    );
    const matchingType = inWard.filter(b => !form.bedType || b.bedType === form.bedType);
    return matchingType.length > 0 ? matchingType : inWard;
  }, [bedData.beds, form.wardName, form.bedType]);

  const handleOpSearch = async e => {
    e.preventDefault();
    const trimmed = opQuery.trim();
    if (!trimmed) {
      setOpMatches([]);
      setNotice('');
      return;
    }
    setNotice('');
    try {
      const { data } = await lookupOpForIp(trimmed);
      if (data.length === 0) {
        setOpMatches([]);
        setNotice('No Outpatient record found for that OPID, PMRN, or Name.');
      } else if (data.length === 1) {
        applyOpRecord(data[0]);
        setOpMatches([]);
      } else {
        setOpMatches(data);
      }
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Unable to lookup OP patient.'));
    }
  };

  const applyOpRecord = op => {
    setAdmittedRecord(null);
    setForm(prev => ({
      ...prev,
      opid: op.opid || '',
      pmrn: op.pmrn || '',
      unitName: op.unitName || '',
      specialization: op.specialization || 'General Medicine',
      subDepartment: op.specialization || 'General Medicine',
      doctor: op.doctor || '',
      patientType: op.patientType || 'General',
      admissionType: op.mlc ? 'MLC' : 'NORMAL',
      feeType: 'CASH',
      title: op.title || '',
      firstName: op.firstName || '',
      lastName: op.lastName || '',
      age: op.age ?? '',
      gender: op.gender || '',
      fatherName: op.fatherName || '',
      maritalStatus: op.maritalStatus || '',
      aadharNumber: op.aadharNumber || '',
      hasAbha: !!op.abhaId,
      abhaId: op.abhaId || '',
      mlc: !!op.mlc,
      mlcNumber: op.mlcNumber || '',
      mobileNumber: op.mobileNumber || '',
      address: op.address || '',
      area: op.area || '',
      city: op.city || '',
      state: op.state || 'Telangana',
      country: op.country || 'India'
    }));
    setNotice(`Loaded Outpatient ${op.opid} (${op.pmrn}). Select Ward and Bed Number to admit.`);
  };

  const updateField = e => {
    const { name, value } = e.target;
    setForm(prev => {
      const next = { ...prev, [name]: value };
      if (name === 'wardName') {
        next.bedNumber = '';
      } else if (name === 'bedType') {
        next.bedNumber = '';
      } else if (name === 'specialization') {
        next.subDepartment = value;
        const nextRoster = resolveDepartmentDayRoster({
          schedules: doctorSchedules,
          specialization: value,
          dayOfWeek: getTodayDayOfWeek(),
          departmentDoctors: doctorsMap[value] || []
        });
        if (nextRoster.hasDayRoster) {
          next.doctor = nextRoster.autoDoctor;
          next.unitName = nextRoster.autoUnit;
        } else {
          const docs = doctorsMap[value] || [];
          if (docs.length && !docs.includes(next.doctor)) {
            next.doctor = '';
          }
          next.unitName = nextRoster.autoUnit;
        }
      } else if (name === 'doctor') {
        const matchedUnit = getUnitForDoctorOnDay({
          schedules: doctorSchedules,
          specialization: next.specialization,
          dayOfWeek: getTodayDayOfWeek(),
          doctor: value
        });
        if (matchedUnit) next.unitName = matchedUnit;
      }
      return next;
    });
  };

  const handleClear = () => {
    setForm({ ...blankAdmission, admitDateTime: nowLocalInput() });
    setOpQuery('');
    setOpMatches([]);
    setAdmittedRecord(null);
    setNotice('Form cleared.');
  };

  const handleAdmit = async e => {
    e.preventDefault();
    if (!form.opid || !form.pmrn) {
      setNotice('Please fetch and select an Outpatient (OPID / PMRN) first.');
      return;
    }
    if (!form.wardName || !form.bedNumber) {
      setNotice('Select Ward and Bed Number are mandatory.');
      return;
    }
    if (!form.doctor) {
      setSubTab('doctor');
      setNotice('Please select an admitting doctor.');
      return;
    }
    const cleanMobile = (form.mobileNumber || '').trim();
    if (!cleanMobile) {
      setSubTab('personal');
      setNotice('Mobile Number is mandatory.');
      return;
    }
    if (!/^[0-9+() -]{7,20}$/.test(cleanMobile)) {
      setSubTab('personal');
      setNotice('Enter a valid Mobile Number (7-20 characters).');
      return;
    }
    const cleanAadhar = (form.aadharNumber || '').replace(/\D/g, '');
    if (cleanAadhar && cleanAadhar.length !== 12) {
      setSubTab('personal');
      setNotice('Please enter a valid 12-digit Aadhar ID.');
      return;
    }
    const cleanAbha = form.hasAbha ? (form.abhaId || '').trim() : '';
    if (form.hasAbha && !/^[a-zA-Z0-9._@-]{4,32}$/.test(cleanAbha)) {
      setSubTab('personal');
      setNotice('Please enter a valid ABHA ID (4-32 characters).');
      return;
    }
    const cleanMlcNumber = form.mlc ? (form.mlcNumber || '').trim() : '';
    if (form.mlc && !cleanMlcNumber) {
      setNotice('Please enter MLC number or details.');
      return;
    }

    setBusy(true);
    setNotice('');
    try {
      const payload = {
        opid: form.opid,
        pmrn: form.pmrn,
        admitDateTime: form.admitDateTime ? `${form.admitDateTime}:00`.slice(0, 19) : null,
        unitName: form.unitName,
        specialization: form.specialization,
        subDepartment: form.subDepartment || form.specialization,
        doctor: form.doctor,
        patientType: form.patientType,
        admissionType: form.admissionType,
        feeType: form.feeType,
        bedType: form.bedType,
        wardName: form.wardName,
        bedNumber: form.bedNumber,
        husbandName: null,
        fatherName: form.fatherName,
        nextOfKin: null,
        nationality: form.nationality,
        heightCm: form.heightCm,
        weightKg: form.weightKg,
        maritalStatus: form.maritalStatus,
        mobileNumber: cleanMobile,
        emergencyContact: form.emergencyContact,
        address: form.address,
        area: form.area,
        city: form.city,
        state: form.state,
        country: form.country,
        remarks: form.remarks,
        aadharNumber: cleanAadhar || null,
        abhaId: form.hasAbha ? cleanAbha : null,
        mlc: !!form.mlc,
        mlcNumber: form.mlc ? cleanMlcNumber : null
      };
      const { data } = await admitIpPatient(payload);
      setAdmittedRecord(data);
      setNotice(`Patient admitted successfully. IPID: ${data.ipid} · Ward: ${data.wardName} · Bed: ${data.bedNumber}`);
      loadBeds();
      if (onAdmitted) onAdmitted(data);
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Unable to admit patient.'));
    } finally {
      setBusy(false);
    }
  };

  const runIpSearch = async e => {
    if (e) e.preventDefault();
    try {
      const { data } = await searchIpAdmissions(ipSearchQuery, 'ALL');
      setIpResults(data);
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Failed to search IP admissions.'));
    }
  };

  const handleCancelAdmission = async ipid => {
    try {
      const { data } = await cancelIpAdmission(ipid);
      setNotice(`Admission ${data.ipid} cancelled and bed ${data.bedNumber} released.`);
      if (admittedRecord?.ipid === ipid) setAdmittedRecord(data);
      loadBeds();
      runIpSearch();
      if (onAdmitted) onAdmitted(data);
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Unable to cancel admission.'));
    }
  };

  const handleDischarge = async ipid => {
    try {
      const { data } = await dischargeIpPatient(ipid, false);
      setNotice(`Patient ${data.ipid} discharged and bed ${data.bedNumber} is now available.`);
      if (admittedRecord?.ipid === ipid) setAdmittedRecord(data);
      loadBeds();
      runIpSearch();
      if (onAdmitted) onAdmitted(data);
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Unable to discharge patient.'));
    }
  };

  const printSlip = rec => {
    const target = rec || admittedRecord;
    if (!target) {
      setNotice('Admit or select an inpatient record first to print.');
      return;
    }
    const w = window.open('', '_blank', 'width=820,height=720');
    if (!w) {
      setNotice('Allow pop-ups to print the IP admission slip.');
      return;
    }
    const rows = [
      ['IPID', target.ipid],
      ['OPID', target.opid],
      ['PMRN', target.pmrn],
      ['Status', target.status],
      ['Admit Date & Time', target.admitDateTime?.replace('T', ' ')],
      ['Patient Name', target.patientName],
      ['Age / Sex', `${target.age} / ${target.gender}`],
      ['Admission Type', target.admissionType],
      ['Specialization / Doctor', `${target.specialization} · ${target.doctor}`],
      ['Ward / Bed', `${target.wardName} / ${target.bedNumber} (${target.bedType})`],
      ['Fee Type', target.feeType],
      ['Mobile / Address', `${target.mobileNumber || '—'} · ${target.address || ''}`]
    ];
    w.document.write(
      `<html><head><title>IP Admission Slip</title><style>body{font:14px Arial;padding:32px;color:#111}h2{text-align:center}table{width:100%;border-collapse:collapse}td{padding:9px;border:1px solid #ccc}</style></head><body><h2>HOSPITAL — INPATIENT ADMISSION SLIP</h2><table>${rows
        .map(r => `<tr><td><b>${r[0]}</b></td><td>${r[1] ?? ''}</td></tr>`)
        .join('')}</table><p style="margin-top:24px">Admitting Officer Signature: __________________</p><script>window.onload=()=>window.print()<\/script></body></html>`
    );
    w.document.close();
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <UserPlus size={18} />
          </div>
          <div className="section-heading-row">
            <div>
              <h2>In Patient Admission</h2>
              <p>Enter OPID or PMRN to fetch Outpatient details, then assign Ward and Bed Number.</p>
            </div>
            <button
              type="button"
              className="btn outline btn-sm"
              onClick={() => {
                setShowSearchModal(v => !v);
                if (!showSearchModal) runIpSearch();
              }}
            >
              <Search size={14} /> {showSearchModal ? 'Hide IP Search' : 'Search Admissions'}
            </button>
          </div>
        </div>

        <form className="searchbar" onSubmit={handleOpSearch}>
          <input
            value={opQuery}
            onChange={e => setOpQuery(e.target.value)}
            placeholder="Enter OPID, PMRN, or Outpatient Name to fetch patient..."
          />
          <button type="submit" className="btn primary">
            <Search size={16} /> Fetch OP Patient
          </button>
        </form>

        {opMatches.length > 0 && (
          <div className="table-wrap" style={{ marginBottom: 18 }}>
            <table>
              <thead>
                <tr>
                  <th>OPID / PMRN</th>
                  <th>Patient name</th>
                  <th>Age / Sex</th>
                  <th>Specialization / Doctor</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {opMatches.map(op => (
                  <tr key={op.opid}>
                    <td>
                      <b>{op.opid}</b>
                      <small>{op.pmrn}</small>
                    </td>
                    <td>{[op.title, op.firstName, op.lastName].filter(Boolean).join(' ')}</td>
                    <td>
                      {op.age} / {op.gender}
                    </td>
                    <td>
                      {op.specialization}
                      <small>{op.doctor}</small>
                    </td>
                    <td>
                      <button
                        type="button"
                        className="btn primary btn-sm"
                        onClick={() => {
                          applyOpRecord(op);
                          setOpMatches([]);
                        }}
                      >
                        Select
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {notice && (
          <div className={`notice ${admittedRecord?.status === 'ADMITTED' ? 'success' : ''}`}>
            {notice}
          </div>
        )}

        <form onSubmit={handleAdmit}>
          <div className="id-row">
            <div>
              <small>OPID</small>
              <strong>{form.opid || 'Fetch OP patient'}</strong>
            </div>
            <div>
              <small>PMRN</small>
              <strong>{form.pmrn || '—'}</strong>
            </div>
            <div>
              <small>IP NO. (IPID)</small>
              <strong>{admittedRecord ? admittedRecord.ipid : 'Generated on Admit'}</strong>
            </div>
          </div>

          <div className="form-grid readonly-grid">
            <div className="field readonly-field">
              <label>Title</label>
              <input value={form.title || '—'} readOnly disabled />
            </div>
            <div className="field readonly-field">
              <label>First name</label>
              <input value={form.firstName || '—'} readOnly disabled />
            </div>
            <div className="field readonly-field">
              <label>Last name</label>
              <input value={form.lastName || '—'} readOnly disabled />
            </div>
            <div className="field readonly-field">
              <label>Age / Sex</label>
              <input
                value={form.age !== '' ? `${form.age} / ${form.gender}` : '—'}
                readOnly
                disabled
              />
            </div>
            <div className="field readonly-field">
              <label>Pat type</label>
              <input value={form.patientType || '—'} readOnly disabled />
            </div>
            <div className="field">
              <label>MLC</label>
              <div className="abha-field-wrap">
                <div className="id-yes-no">
                  <button
                    type="button"
                    className={`id-choice-btn ${!form.mlc ? 'active' : ''}`}
                    onClick={() =>
                      setForm(prev => ({
                        ...prev,
                        mlc: false,
                        mlcNumber: '',
                        admissionType: prev.admissionType === 'MLC' ? 'NORMAL' : prev.admissionType
                      }))
                    }
                  >
                    No
                  </button>
                  <button
                    type="button"
                    className={`id-choice-btn ${form.mlc ? 'active' : ''}`}
                    onClick={() =>
                      setForm(prev => ({
                        ...prev,
                        mlc: true,
                        admissionType: 'MLC'
                      }))
                    }
                  >
                    Yes
                  </button>
                </div>
                {form.mlc && (
                  <input
                    type="text"
                    name="mlcNumber"
                    maxLength={80}
                    placeholder="Enter MLC No."
                    value={form.mlcNumber}
                    onChange={updateField}
                  />
                )}
              </div>
            </div>
          </div>

          <div className="section-title" style={{ marginTop: 18 }}>
            <div className="section-icon">
              <BedDouble size={18} />
            </div>
            <div>
              <h2>Ward & Bed Allotment</h2>
              <p>Select Ward and Bed Number (mandatory) along with admission and fee details.</p>
            </div>
          </div>

          <div className="form-grid">
            <div className="field">
              <label>Admit Date & Time</label>
              <input
                type="datetime-local"
                name="admitDateTime"
                value={form.admitDateTime}
                onChange={updateField}
              />
            </div>
            <div className="field">
              <label>Adm. Type<b> *</b></label>
              <select name="admissionType" value={form.admissionType} onChange={updateField}>
                {ADMISSION_TYPES.map(t => (
                  <option key={t}>{t}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Fee Type</label>
              <select name="feeType" value={form.feeType} onChange={updateField}>
                {IP_FEE_TYPES.map(f => (
                  <option key={f}>{f}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Bed Type<b> *</b></label>
              <select name="bedType" value={form.bedType} onChange={updateField}>
                {BED_TYPES.map(b => (
                  <option key={b}>{b}</option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Select Ward<b> *</b></label>
              <select name="wardName" value={form.wardName} onChange={updateField} required>
                <option value="">Select Ward</option>
                {wardNames.map(w => (
                  <option key={w} value={w}>
                    {w}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Bed Number<b> *</b></label>
              <select name="bedNumber" value={form.bedNumber} onChange={updateField} required>
                <option value="">Select Bed Number</option>
                {availableBedsForWard.map(b => (
                  <option key={b.id} value={b.bedNumber}>
                    {b.bedNumber} ({b.bedType})
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="tabs" style={{ marginTop: 6 }}>
            <button
              type="button"
              className={subTab === 'personal' ? 'selected' : ''}
              onClick={() => setSubTab('personal')}
            >
              <Users size={15} /> Patient Personal/Contact Details
            </button>
            <button
              type="button"
              className={subTab === 'doctor' ? 'selected' : ''}
              onClick={() => setSubTab('doctor')}
            >
              <Activity size={15} /> Patient Doctor Allotment
            </button>
          </div>

          {subTab === 'personal' && (
            <div className="form-grid">
              <div className="field">
                <label>Father's name / Husband name</label>
                <input name="fatherName" value={form.fatherName} onChange={updateField} />
              </div>
              <div className="field">
                <label>Mobile Number<b> *</b></label>
                <input
                  name="mobileNumber"
                  placeholder="Enter 10-digit Mobile number"
                  value={form.mobileNumber}
                  onChange={updateField}
                  required
                />
              </div>
              <div className="field">
                <label>Emergency Contact</label>
                <input
                  name="emergencyContact"
                  value={form.emergencyContact}
                  onChange={updateField}
                />
              </div>
              <div className="field">
                <label>Aadhar ID</label>
                <input
                  type="text"
                  name="aadharNumber"
                  inputMode="numeric"
                  maxLength={12}
                  placeholder="Enter 12-digit Aadhar ID"
                  value={form.aadharNumber}
                  onChange={e =>
                    setForm(prev => ({
                      ...prev,
                      aadharNumber: e.target.value.replace(/\D/g, '').slice(0, 12)
                    }))
                  }
                />
              </div>
              <div className="field">
                <label>ABHA ID</label>
                <div className="abha-field-wrap">
                  <div className="id-yes-no">
                    <button
                      type="button"
                      className={`id-choice-btn ${!form.hasAbha ? 'active' : ''}`}
                      onClick={() => setForm(prev => ({ ...prev, hasAbha: false, abhaId: '' }))}
                    >
                      No
                    </button>
                    <button
                      type="button"
                      className={`id-choice-btn ${form.hasAbha ? 'active' : ''}`}
                      onClick={() => setForm(prev => ({ ...prev, hasAbha: true }))}
                    >
                      Yes
                    </button>
                  </div>
                  {form.hasAbha && (
                    <input
                      type="text"
                      name="abhaId"
                      maxLength={32}
                      placeholder="Enter ABHA ID"
                      value={form.abhaId}
                      onChange={updateField}
                    />
                  )}
                </div>
              </div>
              <div className="field">
                <label>Marital Status</label>
                <select name="maritalStatus" value={form.maritalStatus} onChange={updateField}>
                  {MARITAL_STATUSES.map(m => (
                    <option key={m} value={m}>
                      {m || 'Select status'}
                    </option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Height (cms)</label>
                <input name="heightCm" value={form.heightCm} onChange={updateField} />
              </div>
              <div className="field">
                <label>Weight (Kgs)</label>
                <input name="weightKg" value={form.weightKg} onChange={updateField} />
              </div>
              <div className="field">
                <label>Locality</label>
                <input name="area" value={form.area} onChange={updateField} />
              </div>
              <div className="field" style={{ gridColumn: 'span 2' }}>
                <label>Address</label>
                <input name="address" value={form.address} onChange={updateField} />
              </div>
            </div>
          )}

          {subTab === 'doctor' && (
            <div className="form-grid">
              <div className="field">
                <label>Unit</label>
                <select name="unitName" value={form.unitName} onChange={updateField}>
                  <option value="">
                    {ipUnitOptions.length > 0 ? 'Select unit' : 'No units created (add in Administration)'}
                  </option>
                  {ipUnitOptions.map(u => (
                    <option key={u} value={u}>{u}</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Specialization<b> *</b></label>
                <select name="specialization" value={form.specialization} onChange={updateField}>
                  {specializationOptions.map(s => (
                    <option key={s}>{s}</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Doctor<b> *</b></label>
                <select name="doctor" value={form.doctor} onChange={updateField} required>
                  <option value="">Select doctor</option>
                  {doctorOptions.map(d => (
                    <option key={d}>{d}</option>
                  ))}
                </select>
              </div>
              <div className="field wide">
                <label>Remarks</label>
                <input name="remarks" value={form.remarks} onChange={updateField} />
              </div>
            </div>
          )}

          <div className="form-actions">
            <button type="button" className="btn light" onClick={handleClear}>
              <RotateCcw size={16} /> Clear
            </button>
            {admittedRecord && admittedRecord.status === 'ADMITTED' && (
              <>
                <button
                  type="button"
                  className="btn outline"
                  onClick={() => handleCancelAdmission(admittedRecord.ipid)}
                >
                  <XCircle size={16} /> Cancel Admission
                </button>
                <button
                  type="button"
                  className="btn outline"
                  onClick={() => printSlip(admittedRecord)}
                >
                  <Printer size={16} /> Print
                </button>
              </>
            )}
            <button type="submit" className="btn primary" disabled={busy}>
              <Save size={16} /> {busy ? 'Admitting...' : 'Admit'}
            </button>
          </div>
        </form>
      </div>

      {showSearchModal && (
        <div className="card search-card">
          <div className="section-title">
            <div className="section-icon">
              <ClipboardList size={18} />
            </div>
            <div>
              <h2>Inpatient Admissions List</h2>
              <p>Search admitted, discharged, or cancelled IP records.</p>
            </div>
          </div>

          <form className="searchbar" onSubmit={runIpSearch}>
            <input
              value={ipSearchQuery}
              onChange={e => setIpSearchQuery(e.target.value)}
              placeholder="Search by IPID, PMRN, OPID, or Patient Name"
            />
            <button type="submit" className="btn primary">
              <Search size={16} /> Search
            </button>
          </form>

          {ipResults.length > 0 ? (
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>IPID / PMRN</th>
                    <th>Patient name</th>
                    <th>Ward / Bed</th>
                    <th>Doctor</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {ipResults.map(r => (
                    <tr key={r.id}>
                      <td>
                        <b>{r.ipid}</b>
                        <small>{r.pmrn}</small>
                      </td>
                      <td>
                        <b>{r.patientName}</b>
                        <small>
                          {r.age} / {r.gender}
                        </small>
                      </td>
                      <td>
                        {r.wardName}
                        <small>
                          {r.bedNumber} ({r.bedType})
                        </small>
                      </td>
                      <td>
                        {r.doctor}
                        <small>{r.specialization}</small>
                      </td>
                      <td>
                        <span
                          className={`badge ${
                            r.status === 'ADMITTED'
                              ? 'reg-new'
                              : r.status === 'DISCHARGED'
                                ? 'reg-old'
                                : 'locked-badge'
                          }`}
                        >
                          {r.status}
                        </span>
                      </td>
                      <td>
                        <div className="row-actions">
                          <button
                            type="button"
                            className="icon-btn"
                            onClick={() => printSlip(r)}
                            title="Print IP Slip"
                          >
                            <Printer size={16} />
                          </button>
                          {r.status === 'ADMITTED' && (
                            <>
                              <button
                                type="button"
                                className="btn outline btn-sm"
                                onClick={() => handleDischarge(r.ipid)}
                              >
                                <CheckCircle2 size={14} /> Discharge
                              </button>
                              <button
                                type="button"
                                className="btn light btn-sm"
                                onClick={() => handleCancelAdmission(r.ipid)}
                              >
                                <XCircle size={14} /> Cancel
                              </button>
                            </>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          ) : (
            <div className="empty">No IP admissions found.</div>
          )}
        </div>
      )}
    </div>
  );
}
