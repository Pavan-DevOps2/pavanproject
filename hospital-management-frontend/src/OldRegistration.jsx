import React, { useEffect, useState } from 'react';
import {
  Activity,
  ArrowLeft,
  CalendarDays,
  History,
  Lock,
  Menu,
  Printer,
  RotateCcw,
  Save,
  Search,
  UserCheck,
  UserPlus,
  Users
} from 'lucide-react';
import { getPatientById, registerOldConsultation, searchPatients } from './api';
import {
  caseTypes,
  doctorsBySpecialization,
  extractErrorMessage,
  feeTypes,
  formatPatientName,
  getLatestConsultation,
  patientTypes,
  printOpTicket,
  unitOptions
} from './opUtils';

function buildConsultationDefaults(patient) {
  const latest = getLatestConsultation(patient);
  let spec =
    latest?.specialization && doctorsBySpecialization[latest.specialization]
      ? latest.specialization
      : 'General Medicine';
  if (spec === 'Pediatrics' && Number(patient?.age) > 14) {
    spec = 'General Medicine';
  }
  const availableDoctors = doctorsBySpecialization[spec] || [];
  const doc = availableDoctors.includes(latest?.doctor) ? latest.doctor : '';

  return {
    patientType: latest?.patientType || 'General',
    specialization: spec,
    doctor: doc,
    unitName: latest?.unitName || 'Unit 1',
    feeType: latest?.feeType || 'Cash',
    caseType: 'Follow-up'
  };
}

function ReadOnlyField({ label, value, wide = false }) {
  return (
    <div className={`field readonly-field ${wide ? 'wide' : ''}`}>
      <label>{label}</label>
      <input type="text" value={value ?? '—'} readOnly disabled />
    </div>
  );
}

export default function OldRegistration({ initialPatient = null, onConsultationCreated }) {
  const [query, setQuery] = useState('');
  const [results, setResults] = useState([]);
  const [searching, setSearching] = useState(false);
  const [hasSearched, setHasSearched] = useState(false);

  const [selectedPatient, setSelectedPatient] = useState(null);
  const [consultationForm, setConsultationForm] = useState(buildConsultationDefaults(null));
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [savedVisit, setSavedVisit] = useState(null);

  useEffect(() => {
    if (initialPatient) {
      selectPatient(initialPatient);
    }
  }, [initialPatient]);

  const handleSearch = async e => {
    e.preventDefault();
    setSearching(true);
    setNotice('');
    try {
      const { data } = await searchPatients(query.trim());
      setResults(data);
      setHasSearched(true);
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Search failed. Check backend connection.'));
    } finally {
      setSearching(false);
    }
  };

  const selectPatient = async patient => {
    setNotice('');
    setSavedVisit(null);
    try {
      const { data } = await getPatientById(patient.id);
      setSelectedPatient(data);
      setConsultationForm(buildConsultationDefaults(data));
    } catch {
      setSelectedPatient(patient);
      setConsultationForm(buildConsultationDefaults(patient));
    }
  };

  const resetConsultation = () => {
    setConsultationForm(buildConsultationDefaults(selectedPatient));
    setSavedVisit(null);
    setNotice('Consultation details reset.');
  };

  const handleChange = e => {
    const { name, value } = e.target;
    if (name === 'specialization') {
      setConsultationForm(prev => ({ ...prev, specialization: value, doctor: '' }));
    } else {
      setConsultationForm(prev => ({ ...prev, [name]: value }));
    }
  };

  const handleSubmit = async e => {
    e.preventDefault();
    if (!selectedPatient) return;
    if (consultationForm.specialization === 'Pediatrics' && Number(selectedPatient.age) > 14) {
      setNotice(
        `Pediatrics consultation accepts patients up to 14 years of age only (patient age is ${selectedPatient.age}).`
      );
      return;
    }
    if (!consultationForm.doctor) {
      setNotice('Please select a doctor for the new consultation.');
      return;
    }

    setBusy(true);
    setNotice('');
    setSavedVisit(null);
    try {
      const { data } = await registerOldConsultation(selectedPatient.id, consultationForm);
      setSelectedPatient(data.patient);
      setSavedVisit(data.consultation);
      setConsultationForm(buildConsultationDefaults(data.patient));
      setNotice(
        `New consultation saved. Existing PMRN ${data.patient.pmrn} kept unchanged; new OPID ${data.consultation.opid} generated.`
      );
      if (onConsultationCreated) onConsultationCreated(data);
    } catch (err) {
      setNotice(
        extractErrorMessage(
          err,
          'Unable to save new consultation. Check that backend and Docker MySQL are running.'
        )
      );
    } finally {
      setBusy(false);
    }
  };

  const changePatient = () => {
    setSelectedPatient(null);
    setSavedVisit(null);
    setNotice('');
  };

  if (!selectedPatient) {
    return (
      <div className="card search-card">
        <div className="section-title">
          <div className="section-icon">
            <UserCheck size={18} />
          </div>
          <div>
            <h2>Old Registration — Search Existing Patient</h2>
            <p>Search by patient Name, PMRN, or OPID to select an existing patient for a new OP visit.</p>
          </div>
        </div>

        {notice && <div className="notice">{notice}</div>}

        <form className="searchbar" onSubmit={handleSearch}>
          <input
            value={query}
            onChange={e => setQuery(e.target.value)}
            placeholder="Enter Patient Name, PMRN, or OPID"
          />
          <button className="btn primary" disabled={searching}>
            <Search size={16} /> {searching ? 'Searching...' : 'Search'}
          </button>
        </form>

        {results.length > 0 ? (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>PMRN / Latest OPID</th>
                  <th>Patient name</th>
                  <th>Age / Gender</th>
                  <th>Last consultation</th>
                  <th>OP visits</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {results.map(p => {
                  const latest = getLatestConsultation(p);
                  const visitCount = p.consultations?.length || 1;
                  return (
                    <tr key={p.id}>
                      <td>
                        <b>{p.pmrn}</b>
                        <small>{latest?.opid || p.opid}</small>
                      </td>
                      <td>
                        <b>{formatPatientName(p)}</b>
                        <small>{p.mobileNumber || 'No mobile'}</small>
                      </td>
                      <td>
                        {p.age} / {p.gender || '—'}
                      </td>
                      <td>
                        {latest?.specialization || p.specialization}
                        <small>{latest?.doctor || p.doctor}</small>
                      </td>
                      <td>
                        <span className="badge">{visitCount} {visitCount === 1 ? 'visit' : 'visits'}</span>
                      </td>
                      <td>
                        <button
                          type="button"
                          className="btn primary btn-sm"
                          onClick={() => selectPatient(p)}
                        >
                          <UserCheck size={14} /> Select patient
                        </button>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="empty">
            {hasSearched
              ? 'No matching patients found. Try searching with another Name, PMRN, or OPID.'
              : 'Enter a patient Name, PMRN, or OPID above (or click Search to list existing patients).'}
          </div>
        )}
      </div>
    );
  }

  const visits = selectedPatient.consultations || [];

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="old-reg-header">
          <div>
            <span className="badge locked-badge">
              <Lock size={12} /> Existing Patient Selected
            </span>
            <h2 className="selected-patient-name">{formatPatientName(selectedPatient)}</h2>
          </div>
          <button type="button" className="btn light" onClick={changePatient}>
            <ArrowLeft size={16} /> Change patient
          </button>
        </div>

        {notice && <div className={`notice ${savedVisit ? 'success' : ''}`}>{notice}</div>}

        <div className="section-title">
          <div className="section-icon">
            <Users size={18} />
          </div>
          <div>
            <h2>Patient identification</h2>
            <p>Existing PMRN remains unchanged; a new OPID is generated for every new consultation.</p>
          </div>
        </div>

        <div className="id-row">
          <div>
            <small>PMRN NUMBER (UNCHANGED)</small>
            <strong>{selectedPatient.pmrn}</strong>
          </div>
          <div>
            <small>NEW OPID NUMBER</small>
            <strong>{savedVisit ? savedVisit.opid : 'Generated on save'}</strong>
          </div>
          <div>
            <small>CONSULTATION DATE</small>
            <strong>{new Date().toLocaleDateString('en-IN')}</strong>
          </div>
        </div>

        <div className="section-title">
          <div className="section-icon">
            <Lock size={18} />
          </div>
          <div className="section-heading-row">
            <div>
              <h2>Existing patient details</h2>
              <p>Read-only patient profile preserved from original registration.</p>
            </div>
            <span className="badge locked-badge">
              <Lock size={12} /> Read-only
            </span>
          </div>
        </div>

        <div className="form-grid readonly-grid">
          <ReadOnlyField label="Title" value={selectedPatient.title} />
          <ReadOnlyField label="First name" value={selectedPatient.firstName} />
          <ReadOnlyField label="Middle name" value={selectedPatient.middleName} />
          <ReadOnlyField label="Last name" value={selectedPatient.lastName} />
          <ReadOnlyField label="Age (years)" value={selectedPatient.age} />
          <ReadOnlyField label="Gender" value={selectedPatient.gender} />
          <ReadOnlyField label="Date of birth" value={selectedPatient.dateOfBirth} />
          <ReadOnlyField label="Father's name" value={selectedPatient.fatherName} />
          <ReadOnlyField label="Mother's name" value={selectedPatient.motherName} />
          <ReadOnlyField label="Mobile number" value={selectedPatient.mobileNumber} />
          <ReadOnlyField label="Religion" value={selectedPatient.religion} />
          <ReadOnlyField label="Original reg. date" value={selectedPatient.registrationDate} />
        </div>

        <div className="section-title">
          <div className="section-icon">
            <Menu size={18} />
          </div>
          <div>
            <h2>Existing contact & address</h2>
            <p>Locked contact and residential details.</p>
          </div>
        </div>

        <div className="form-grid readonly-grid">
          <div className="field readonly-field wide">
            <label>Address</label>
            <textarea rows="2" value={selectedPatient.address || '—'} readOnly disabled />
          </div>
          <ReadOnlyField label="Area / locality" value={selectedPatient.area} />
          <ReadOnlyField label="City" value={selectedPatient.city} />
          <ReadOnlyField label="State" value={selectedPatient.state} />
          <ReadOnlyField label="Country" value={selectedPatient.country} />
          <div className="field readonly-field wide">
            <label>Remarks / patient background</label>
            <textarea rows="2" value={selectedPatient.remarks || '—'} readOnly disabled />
          </div>
        </div>

        <form onSubmit={handleSubmit}>
          <div className="section-title">
            <div className="section-icon">
              <Activity size={18} />
            </div>
            <div className="section-heading-row">
              <div>
                <h2>New consultation details</h2>
                <p>Only consultation fields can be updated for this new OP visit.</p>
              </div>
              <span className="badge editable-badge">
                <UserPlus size={12} /> New OP Visit
              </span>
            </div>
          </div>

          <div className="form-grid">
            <div className="field">
              <label>
                Patient type<b> *</b>
              </label>
              <select
                name="patientType"
                value={consultationForm.patientType}
                onChange={handleChange}
                required
              >
                {patientTypes.map(t => (
                  <option key={t}>{t}</option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>
                Specialization<b> *</b>
              </label>
              <select
                name="specialization"
                value={consultationForm.specialization}
                onChange={handleChange}
                required
              >
                {Object.keys(doctorsBySpecialization).map(spec => {
                  const pedBlocked = spec === 'Pediatrics' && Number(selectedPatient.age) > 14;
                  return (
                    <option key={spec} value={spec} disabled={pedBlocked}>
                      {pedBlocked ? `${spec} (Age up to 14 yrs only)` : spec}
                    </option>
                  );
                })}
              </select>
            </div>

            <div className="field">
              <label>
                Doctor<b> *</b>
              </label>
              <select
                name="doctor"
                value={consultationForm.doctor}
                onChange={handleChange}
                required
              >
                <option value="">Select doctor</option>
                {(doctorsBySpecialization[consultationForm.specialization] || []).map(doc => (
                  <option key={doc}>{doc}</option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>
                Unit<b> *</b>
              </label>
              <select
                name="unitName"
                value={consultationForm.unitName}
                onChange={handleChange}
                required
              >
                {unitOptions.map(u => (
                  <option key={u}>{u}</option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>Fee type</label>
              <select name="feeType" value={consultationForm.feeType} onChange={handleChange}>
                {feeTypes.map(f => (
                  <option key={f}>{f}</option>
                ))}
              </select>
            </div>

            <div className="field">
              <label>Case type</label>
              <select name="caseType" value={consultationForm.caseType} onChange={handleChange}>
                {caseTypes.map(c => (
                  <option key={c}>{c}</option>
                ))}
              </select>
            </div>
          </div>

          <div className="form-actions">
            <button type="button" className="btn light" onClick={resetConsultation}>
              <RotateCcw size={16} /> Reset consultation
            </button>
            <button disabled={busy} className="btn primary">
              <Save size={16} /> {busy ? 'Saving...' : 'Save new consultation'}
            </button>
          </div>
        </form>

        {savedVisit && (
          <div className="saved-ticket">
            <div>
              <b>New OP consultation registered</b>
              <span>
                PMRN: {selectedPatient.pmrn} (unchanged) · New OPID: {savedVisit.opid}
              </span>
            </div>
            <button
              type="button"
              className="btn outline"
              onClick={() => printOpTicket(selectedPatient, savedVisit, setNotice)}
            >
              <Printer size={16} /> Print OP ticket
            </button>
          </div>
        )}
      </div>

      <div className="card search-card">
        <div className="section-title">
          <div className="section-icon">
            <History size={18} />
          </div>
          <div>
            <h2>OP Visit History ({visits.length})</h2>
            <p>All saved OP consultations for {selectedPatient.pmrn}. Previous visits remain available.</p>
          </div>
        </div>

        {visits.length > 0 ? (
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>OPID</th>
                  <th>Visit date</th>
                  <th>Patient type</th>
                  <th>Specialization</th>
                  <th>Doctor</th>
                  <th>Unit</th>
                  <th>Fee / Case</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {visits.map((v, idx) => (
                  <tr
                    key={v.id || v.opid}
                    className={savedVisit && savedVisit.opid === v.opid ? 'highlight-row' : ''}
                  >
                    <td>
                      <b>{v.opid}</b>
                      {idx === 0 && <small className="latest-tag">Latest visit</small>}
                    </td>
                    <td>
                      <span className="inline-date">
                        <CalendarDays size={13} /> {v.registrationDate}
                      </span>
                    </td>
                    <td>{v.patientType}</td>
                    <td>{v.specialization}</td>
                    <td>{v.doctor}</td>
                    <td>{v.unitName}</td>
                    <td>
                      {v.feeType || '—'}
                      <small>{v.caseType || '—'}</small>
                    </td>
                    <td>
                      <button
                        type="button"
                        className="icon-btn"
                        onClick={() => printOpTicket(selectedPatient, v, setNotice)}
                        title="Print OP ticket for this visit"
                      >
                        <Printer size={17} />
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        ) : (
          <div className="empty">No previous OP visits recorded.</div>
        )}
      </div>
    </div>
  );
}
