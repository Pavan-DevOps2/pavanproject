import React, { useEffect, useRef, useState } from 'react';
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
import {
  getOpDepartments,
  getOpDoctorSchedules,
  getPatientById,
  registerOldConsultation,
  searchPatients
} from './api';
import AsyncPatientSearchInput from './AsyncPatientSearchInput';
import PaginationBar, { usePagination } from './PaginationBar';
import {
  buildDoctorsMap,
  caseTypes,
  extractErrorMessage,
  feeTypes,
  findOpDepartment,
  formatAgeDisplay,
  formatAgeRange,
  formatDateTime,
  formatIsoToDdMmYyyy,
  formatLiveDateTime,
  formatPatientName,
  getAgeErrorMessage,
  getGuardianLabel,
  getLatestConsultation,
  getTodayDayOfWeek,
  getUnitForDoctorOnDay,
  isAgeAllowedForDept,
  isFormFieldInteraction,
  patientTypes,
  printOpTicket,
  resolveDepartmentDayRoster,
  scrollElementIntoView
} from './opUtils';

function buildConsultationDefaults(patient, opDepartments = [], schedules = [], dayOfWeek = getTodayDayOfWeek()) {
  const latest = getLatestConsultation(patient);
  const age = patient?.age != null ? Number(patient.age) : null;
  const isAllowed = dept => dept && isAgeAllowedForDept(dept, age, patient?.ageUnit || 'Y');

  const matched = findOpDepartment(opDepartments, latest?.specialization);
  const chosenDept = isAllowed(matched)
    ? matched
    : opDepartments.find(isAllowed) || opDepartments[0] || null;

  const spec = chosenDept?.name || '';
  const doctorsMap = buildDoctorsMap(opDepartments);
  const roster = resolveDepartmentDayRoster({
    schedules,
    specialization: spec,
    dayOfWeek,
    departmentDoctors: doctorsMap[spec] || [],
    preferredDoctor: latest?.doctor || ''
  });

  return {
    patientType: latest?.patientType || 'General',
    specialization: spec,
    doctor: roster.hasDayRoster
      ? roster.autoDoctor
      : roster.availableDoctors.includes(latest?.doctor)
        ? latest.doctor
        : '',
    unitName: roster.hasDayRoster
      ? roster.autoUnit
      : roster.availableUnits.includes(latest?.unitName)
        ? latest.unitName
        : roster.autoUnit,
    feeType: 'Cash',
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

export default function OldRegistration({
  initialPatient = null,
  opDepartments: propDepts = [],
  opDoctorSchedules: propSchedules = [],
  onConsultationCreated
}) {
  const [departments, setDepartments] = useState(propDepts);
  const [schedules, setSchedules] = useState(propSchedules);
  const [query, setQuery] = useState('');
  const [results, setResults] = useState([]);
  const [searching, setSearching] = useState(false);
  const [hasSearched, setHasSearched] = useState(false);

  const [selectedPatient, setSelectedPatient] = useState(null);
  const resultsPag = usePagination(results, 10);
  const visitsPag = usePagination(selectedPatient?.consultations || [], 10);
  const [consultationForm, setConsultationForm] = useState(() =>
    buildConsultationDefaults(null, propDepts, propSchedules, getTodayDayOfWeek())
  );
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [errorField, setErrorField] = useState('');
  const [savedVisit, setSavedVisit] = useState(null);
  const oldFormRef = useRef(null);
  const oldSaveShortcutRef = useRef(null);
  const consultFormRef = useRef(null);
  const specializationSelectRef = useRef(null);

  useEffect(() => {
    if (!selectedPatient?.id) return;
    if (specializationSelectRef.current) {
      scrollElementIntoView(specializationSelectRef.current, 'center');
      requestAnimationFrame(() => {
        specializationSelectRef.current?.focus({ preventScroll: true });
      });
    } else if (consultFormRef.current) {
      scrollElementIntoView(consultFormRef.current, 'start');
    }
  }, [selectedPatient?.id]);

  useEffect(() => {
    if (propDepts.length > 0) {
      setDepartments(propDepts);
    } else {
      getOpDepartments()
        .then(({ data }) => setDepartments(data || []))
        .catch(() => {});
    }
  }, [propDepts]);

  useEffect(() => {
    if (propSchedules.length > 0) {
      setSchedules(propSchedules);
    } else {
      getOpDoctorSchedules()
        .then(({ data }) => setSchedules(data || []))
        .catch(() => {});
    }
  }, [propSchedules]);

  useEffect(() => {
    if (selectedPatient && departments.length > 0 && !consultationForm.specialization) {
      setConsultationForm(
        buildConsultationDefaults(selectedPatient, departments, schedules, getTodayDayOfWeek())
      );
    }
  }, [departments, schedules, selectedPatient]);

  useEffect(() => {
    if (initialPatient) {
      selectPatient(initialPatient);
    }
  }, [initialPatient]);

  const handleSearch = async e => {
    e.preventDefault();
    const trimmed = query.trim();
    if (!trimmed) {
      setResults([]);
      setHasSearched(false);
      setNotice('');
      return;
    }
    setSearching(true);
    setNotice('');
    setSavedVisit(null);
    try {
      const { data } = await searchPatients(trimmed);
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
    const today = getTodayDayOfWeek();
    try {
      const { data } = await getPatientById(patient.id);
      setSelectedPatient(data);
      setConsultationForm(buildConsultationDefaults(data, departments, schedules, today));
    } catch {
      setSelectedPatient(patient);
      setConsultationForm(buildConsultationDefaults(patient, departments, schedules, today));
    }
  };

  const resetConsultation = () => {
    const today = getTodayDayOfWeek();
    setConsultationForm(buildConsultationDefaults(selectedPatient, departments, schedules, today));
    setSavedVisit(null);
    setNotice('Consultation details reset.');
  };

  const applyOldSpec = nextSpec => {
    const docsMap = buildDoctorsMap(departments);
    const nextRoster = resolveDepartmentDayRoster({
      schedules,
      specialization: nextSpec,
      dayOfWeek: getTodayDayOfWeek(),
      departmentDoctors: docsMap[nextSpec] || []
    });
    setConsultationForm(prev => ({
      ...prev,
      specialization: nextSpec,
      doctor: nextRoster.hasDayRoster ? nextRoster.autoDoctor : '',
      unitName: nextRoster.autoUnit
    }));
  };

  const handleChange = e => {
    const { name, value } = e.target;
    if (name === 'specialization') {
      applyOldSpec(value);
    } else if (name === 'doctor') {
      const matchedUnit = getUnitForDoctorOnDay({
        schedules,
        specialization: consultationForm.specialization,
        dayOfWeek: getTodayDayOfWeek(),
        doctor: value
      });
      setConsultationForm(prev => ({
        ...prev,
        doctor: value,
        unitName: matchedUnit || prev.unitName
      }));
    } else {
      setConsultationForm(prev => ({ ...prev, [name]: value }));
    }
  };

  const saveConsultation = async (andPrint = false) => {
    if (!selectedPatient) return;
    const chosenDept = findOpDepartment(departments, consultationForm.specialization);
    const ageErr = getAgeErrorMessage(chosenDept, selectedPatient.age, selectedPatient.ageUnit || 'Y');
    if (ageErr) {
      setErrorField('specialization');
      setNotice(ageErr);
      return;
    }
    const configuredDoctors = doctorsMap[consultationForm.specialization] || [];
    if (configuredDoctors.length > 0 && !consultationForm.doctor) {
      setErrorField('doctor');
      setNotice('Please select a doctor for the new consultation.');
      return;
    }

    setBusy(true);
    setErrorField('');
    setNotice('');
    setSavedVisit(null);
    try {
      const payload = {
        ...consultationForm,
        doctor: consultationForm.doctor || 'Dr. On Duty'
      };
      const { data } = await registerOldConsultation(selectedPatient.id, payload);
      const savedMessage = `New consultation saved. Existing UHID ${data.patient.pmrn} kept unchanged; new OPID ${data.consultation.opid} generated.`;
      if (andPrint) {
        setSelectedPatient(null);
        setQuery('');
        setResults([]);
        setHasSearched(false);
        setSavedVisit(data.consultation);
        setConsultationForm(buildConsultationDefaults(null, departments, schedules));
        setNotice(savedMessage);
        printOpTicket(data.patient, data.consultation, msg => {
          setSavedVisit(null);
          setNotice(msg);
        });
        if (typeof window !== 'undefined' && typeof window.scrollTo === 'function') {
          window.scrollTo({ top: 0, behavior: 'smooth' });
        }
      } else {
        setSelectedPatient(data.patient);
        setSavedVisit(data.consultation);
        setConsultationForm(buildConsultationDefaults(data.patient, departments, schedules));
        setNotice(savedMessage);
      }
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

  const triggerConsultationSave = (andPrint = false) => {
    if (busy || !selectedPatient) return;
    if (oldFormRef.current && !oldFormRef.current.reportValidity()) return;
    saveConsultation(andPrint);
  };

  oldSaveShortcutRef.current = triggerConsultationSave;

  useEffect(() => {
    if (!selectedPatient) return;
    const onKeyDown = e => {
      if (e.altKey && !e.ctrlKey && !e.metaKey) {
        const key = e.key.toLowerCase();
        if (key === 's') {
          e.preventDefault();
          oldSaveShortcutRef.current?.(false);
        } else if (key === 'p') {
          e.preventDefault();
          oldSaveShortcutRef.current?.(true);
        }
      } else if ((e.ctrlKey || e.metaKey) && !e.altKey && e.key.toLowerCase() === 's') {
        e.preventDefault();
        oldSaveShortcutRef.current?.(false);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [selectedPatient]);

  const handleSubmit = e => {
    e.preventDefault();
    triggerConsultationSave(false);
  };

  const clearErrorOnInteract = e => {
    if (notice && !savedVisit && isFormFieldInteraction(e)) {
      setNotice('');
      setErrorField('');
    }
  };

  const changePatient = () => {
    setSelectedPatient(null);
    setSavedVisit(null);
    setNotice('');
    setErrorField('');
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
            <p>Search by patient Name, UHID, or OPID to select an existing patient for a new OP visit.</p>
          </div>
        </div>

        {notice && (
          <div className={`notice ${savedVisit ? 'success' : ''}`}>
            <span>{notice}</span>
            <button
              type="button"
              className="notice-close"
              onClick={() => {
                setNotice('');
                setSavedVisit(null);
              }}
              aria-label="Dismiss message"
            >
              ×
            </button>
          </div>
        )}

        <form
          className="searchbar"
          onSubmit={handleSearch}
          onMouseDownCapture={clearErrorOnInteract}
          onFocusCapture={clearErrorOnInteract}
        >
          <AsyncPatientSearchInput
            value={query}
            onChange={setQuery}
            fetchResults={q => searchPatients(q).then(r => r.data || [])}
            getOptionKey={p => p.id}
            renderPrimary={p => `${formatPatientName(p)} (${p.pmrn})`}
            renderSecondary={p => {
              const latest = getLatestConsultation(p);
              return `OPID: ${latest?.opid || p.opid || '-'} · Dr. ${latest?.doctor || p.doctor || '-'} · ${p.mobileNumber || '-'}`;
            }}
            onSelect={p => selectPatient(p)}
            placeholder="Enter min 3 characters (Patient Name, UHID, OPID, or Mobile)..."
            emptyText="No matching patients found."
          />
          <button className="btn primary" disabled={searching}>
            <Search size={16} /> {searching ? 'Searching...' : 'Search'}
          </button>
        </form>

        {results.length > 0 ? (
          <>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>UHID / Latest OPID</th>
                  <th>Patient name</th>
                  <th>Age / Gender</th>
                  <th>Last consultation</th>
                  <th>OP visits</th>
                  <th></th>
                </tr>
              </thead>
              <tbody>
                {resultsPag.pagedItems.map(p => {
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
                        {formatAgeDisplay(p.age, p.ageUnit)} / {p.gender || '—'}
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
          <PaginationBar {...resultsPag.paginationProps} />
          </>
        ) : (
          <div className="empty">
            {hasSearched
              ? 'No matching patients found. Try searching with another Name, UHID, or OPID.'
              : 'Enter a patient Name, UHID, or OPID above to search.'}
          </div>
        )}
      </div>
    );
  }

  const todayDay = getTodayDayOfWeek();
  const visits = selectedPatient.consultations || [];
  const doctorsMap = buildDoctorsMap(departments);
  const configuredDoctors = doctorsMap[consultationForm.specialization] || [];
  const roster = resolveDepartmentDayRoster({
    schedules,
    specialization: consultationForm.specialization,
    dayOfWeek: todayDay,
    departmentDoctors: configuredDoctors,
    preferredDoctor: consultationForm.doctor
  });
  const availableDoctors = roster.availableDoctors;
  const availableUnits = roster.availableUnits;

  return (
    <div className="old-reg-stack">
      <div ref={consultFormRef} className="card form-card">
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

        {notice && (
          <div className={`notice ${savedVisit ? 'success' : ''}`}>
            <span>{notice}</span>
            <button
              type="button"
              className="notice-close"
              onClick={() => {
                setNotice('');
                setErrorField('');
              }}
              aria-label="Dismiss message"
            >
              ×
            </button>
          </div>
        )}

        {savedVisit && (
          <div className="saved-ticket" style={{ marginTop: 0, marginBottom: 16 }}>
            <div>
              <b>New OP consultation registered</b>
              <span>
                UHID: {selectedPatient.pmrn} (unchanged) · New OPID: {savedVisit.opid}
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

        <div className="form-section">
          <div className="section-title">
            <div className="section-icon">
              <Users size={18} />
            </div>
            <div>
              <h2>Patient identification</h2>
              <p>Existing UHID remains unchanged; a new OPID is generated for every new consultation.</p>
            </div>
          </div>

          <div className="id-row">
            <div>
              <small>UHID (Unchanged)</small>
              <strong>{selectedPatient.pmrn}</strong>
            </div>
            <div>
              <small>New OPID Number</small>
              <strong>{savedVisit ? savedVisit.opid : 'Generated on save'}</strong>
            </div>
            <div>
              <small>Consultation Date &amp; Time</small>
              <strong>{formatLiveDateTime()}</strong>
            </div>
          </div>
        </div>

        <div className="form-section">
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

          <div className="readonly-grid">
            <div className="personal-first-row">
              <ReadOnlyField label="Title" value={selectedPatient.title} />
              <ReadOnlyField label="First name" value={selectedPatient.firstName} />
              <ReadOnlyField label="Last name" value={selectedPatient.lastName} />
              <ReadOnlyField label="Date of birth" value={formatIsoToDdMmYyyy(selectedPatient.dateOfBirth)} />
              <ReadOnlyField label="Age" value={formatAgeDisplay(selectedPatient.age, selectedPatient.ageUnit)} />
              <ReadOnlyField label="Gender" value={selectedPatient.gender} />
            </div>
            <div className="four-col-grid consult-first-row">
              <ReadOnlyField label={getGuardianLabel(selectedPatient.title)} value={selectedPatient.fatherName} />
              <ReadOnlyField label="Patient type" value={selectedPatient.patientType} />
              <ReadOnlyField label="Marital Status" value={selectedPatient.maritalStatus} />
              <ReadOnlyField label="Religion" value={selectedPatient.religion} />
            </div>
            <div className="four-col-grid" style={{ marginBottom: 0 }}>
              <ReadOnlyField label="Mobile Number" value={selectedPatient.mobileNumber} />
              <ReadOnlyField label="Aadhar ID" value={selectedPatient.aadharNumber} />
              <ReadOnlyField label="ABHA ID" value={selectedPatient.abhaId} />
              <ReadOnlyField
                label="Original reg. date & time"
                value={formatDateTime(selectedPatient.registrationDate, selectedPatient.createdAt)}
              />
            </div>
          </div>
        </div>

        <form
          ref={oldFormRef}
          onSubmit={handleSubmit}
          onMouseDownCapture={clearErrorOnInteract}
          onFocusCapture={clearErrorOnInteract}
          onChangeCapture={clearErrorOnInteract}
        >
          <div className="form-section">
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

            <div className={`field ${errorField === 'specialization' ? 'has-error' : ''}`}>
              <label>
                Specialization<b> *</b>
              </label>
              <select
                ref={specializationSelectRef}
                name="specialization"
                value={consultationForm.specialization}
                onChange={handleChange}
                required
              >
                {departments.length === 0 && <option value="">Loading specializations...</option>}
                {departments.map(dept => {
                  const ageBlocked = !isAgeAllowedForDept(
                    dept,
                    selectedPatient.age,
                    selectedPatient.ageUnit || 'Y'
                  );
                  const ageHint = formatAgeRange(dept);
                  return (
                    <option key={dept.id || dept.name} value={dept.name} disabled={ageBlocked}>
                      {ageBlocked && ageHint ? `${dept.name} (${ageHint} only)` : dept.name}
                    </option>
                  );
                })}
              </select>
            </div>

            <div className={`field ${errorField === 'doctor' ? 'has-error' : ''}`}>
              <label>
                Doctor{(configuredDoctors.length > 0 || roster.hasDayRoster) && <b> *</b>}
              </label>
              <select
                name="doctor"
                value={consultationForm.doctor}
                onChange={handleChange}
                required={configuredDoctors.length > 0 || roster.hasDayRoster}
              >
                <option value="">
                  {configuredDoctors.length > 0 || roster.hasDayRoster
                    ? 'Select doctor'
                    : 'Optional (Dr. On Duty)'}
                </option>
                {availableDoctors.map(doc => (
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
                <option value="">
                  {availableUnits.length > 0
                    ? 'Select unit'
                    : 'No units created (add in Administration)'}
                </option>
                {availableUnits.map(u => (
                  <option key={u} value={u}>{u}</option>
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
          </div>

          <div className="form-section">
            <div className="section-title">
              <div className="section-icon">
                <Menu size={18} />
              </div>
              <div>
                <h2>Existing contact &amp; address</h2>
                <p>Locked contact and residential details.</p>
              </div>
            </div>

            <div className="form-grid readonly-grid">
              <div className="field readonly-field wide">
                <label>Address</label>
                <textarea rows="2" value={selectedPatient.address || '—'} readOnly disabled />
              </div>
              <ReadOnlyField label="Locality" value={selectedPatient.locality || selectedPatient.area} />
              <ReadOnlyField label="Village" value={selectedPatient.village} />
              <ReadOnlyField label="Mandal" value={selectedPatient.mandal} />
              <ReadOnlyField label="District" value={selectedPatient.district || selectedPatient.city} />
              <ReadOnlyField label="State" value={selectedPatient.state} />
              <ReadOnlyField label="Country" value={selectedPatient.country} />
              <ReadOnlyField label="Pin" value={selectedPatient.pin} />
              <div className="field readonly-field wide">
                <label>Remarks / patient background</label>
                <textarea rows="2" value={selectedPatient.remarks || '—'} readOnly disabled />
              </div>
            </div>
          </div>

          <div className="sticky-form-actions" role="region" aria-label="Old registration actions">
            <div className="sticky-actions-meta">
              <span>
                Patient: {[selectedPatient.title, selectedPatient.firstName, selectedPatient.lastName].filter(Boolean).join(' ')} ({selectedPatient.pmrn})
                {consultationForm.specialization ? ` · ${consultationForm.specialization}` : ''}
              </span>
            </div>
            <div className="sticky-actions-buttons">
              <button
                type="submit"
                disabled={busy}
                className="btn outline"
                accessKey="s"
                title="Shortcut: Alt + S"
              >
                <Save size={16} />
                <span>
                  {busy ? 'Saving...' : (
                    <>
                      <u style={{ textUnderlineOffset: 3 }}>S</u>ave
                    </>
                  )}
                </span>
              </button>
              <button
                type="button"
                disabled={busy}
                className="btn primary"
                accessKey="p"
                title="Shortcut: Alt + P"
                onClick={() => triggerConsultationSave(true)}
              >
                <Printer size={16} />
                <span>
                  {busy ? 'Saving...' : (
                    <>
                      Save &amp; <u style={{ textUnderlineOffset: 3 }}>P</u>rint
                    </>
                  )}
                </span>
              </button>
            </div>
          </div>
        </form>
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
          <>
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
                {visitsPag.pagedItems.map((v, idx) => (
                  <tr
                    key={v.id || v.opid}
                    className={savedVisit && savedVisit.opid === v.opid ? 'highlight-row' : ''}
                  >
                    <td>
                      <b>{v.opid}</b>
                      {(visitsPag.page - 1) * visitsPag.pageSize + idx === 0 && (
                        <small className="latest-tag">Latest visit</small>
                      )}
                    </td>
                    <td>
                      <span className="inline-date">
                        <CalendarDays size={13} /> {formatDateTime(v.registrationDate, v.createdAt)}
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
          <PaginationBar {...visitsPag.paginationProps} />
          </>
        ) : (
          <div className="empty">No previous OP visits recorded.</div>
        )}
      </div>
    </div>
  );
}
