import React, { useEffect, useState } from 'react';
import {
  Activity,
  BarChart3,
  CalendarDays,
  ChevronDown,
  ChevronUp,
  HeartPulse,
  Layers,
  Menu,
  Printer,
  Receipt,
  RotateCcw,
  Save,
  Search,
  Settings,
  UserCheck,
  UserPlus,
  Users
} from 'lucide-react';
import {
  fetchRegistrationReport,
  getAddresses,
  getOpDepartments,
  registerPatient,
  searchPatients
} from './api';
import AdminModule from './AdminModule';
import BillingModule from './BillingModule';
import BulkModule from './BulkModule';
import IpModule from './IpModule';
import LabModule from './LabModule';
import OldRegistration from './OldRegistration';
import Reports from './Reports';
import {
  buildDoctorsMap,
  calculateAgeFromDob,
  calculateNetAmount,
  caseTypes,
  extractErrorMessage,
  feeTypes,
  findOpDepartment,
  formatAgeDisplay,
  formatAgeRange,
  formatDateTime,
  formatLiveDateTime,
  formatMoney,
  formatPatientName,
  getAgeErrorMessage,
  getLatestConsultation,
  getTodayIso,
  patientTypes,
  printOpTicket,
  unitOptions
} from './opUtils';

const blank = {
  title: 'Mr',
  firstName: '',
  lastName: '',
  age: '',
  ageUnit: 'Y',
  gender: 'Male',
  dateOfBirth: '',
  patientType: 'General',
  specialization: '',
  doctor: '',
  unitName: 'Unit 1',
  feeType: 'Cash',
  consultationFee: '',
  charity: '',
  caseType: 'New',
  fatherName: '',
  mobileNumber: '',
  religion: '',
  address: '',
  locality: '',
  village: '',
  mandal: '',
  district: '',
  state: 'Telangana',
  country: 'India',
  pin: '',
  remarks: ''
};

function getDefaultSpecialization(opDepartments = []) {
  if (!opDepartments.length) return '';
  return (
    opDepartments.find(d => d.name === 'General Medicine')?.name || opDepartments[0].name
  );
}

function Field({ label, required, children, wide = false }) {
  return (
    <div className={`field ${wide ? 'wide' : ''}`}>
      <label>
        {label}
        {required && <b> *</b>}
      </label>
      {children}
    </div>
  );
}

const pageMeta = {
  register: {
    crumb: 'New Registration',
    title: 'Patient Registration',
    subtitle: 'Register a new outpatient and generate PMRN & OPID.'
  },
  old: {
    crumb: 'Old Registration',
    title: 'Old Patient Registration',
    subtitle: 'Search an existing patient and register a new OP consultation with PMRN unchanged.'
  },
  search: {
    crumb: 'Search Patient',
    title: 'Search Patient Records',
    subtitle: 'Find existing patients by Name, PMRN, or OPID and review previous OP visits.'
  },
  reports: {
    crumb: 'Reports',
    title: 'OP Registration Reports',
    subtitle: 'View total patient registrations including new and old OP visits.'
  },
  admin: {
    crumb: 'Specializations & IP Management',
    title: 'Hospital Administration',
    subtitle: 'Create OP specializations in OP_department and manage IP departments, wards, and beds.'
  },
  bulk: {
    crumb: 'Bulk OP & IP',
    title: 'Bulk Patient Registration',
    subtitle: 'Generate bulk OP registrations from the DB pool and admit eligible Bulk OP patients into IP wards.'
  },
  ip: {
    crumb: 'Admissions Module',
    title: 'Inpatient Admissions & Bed Management',
    subtitle: 'Admit outpatients to wards, transfer beds, view available/occupied beds, and run IP reports.'
  },
  lab: {
    crumb: 'Central Laboratory',
    title: 'Central Laboratory Master Setup',
    subtitle: 'Manage lab departments, sample types, tests, parameters, reference ranges, and report templates.'
  },
  billing: {
    crumb: 'OP & IP Billing',
    title: 'Hospital Billing & Service Tariffs',
    subtitle: 'Manage OP billing, IP inpatient charges & advances, final discharge bills, and service tariff rates.'
  }
};

function App() {
  const [form, setForm] = useState(blank);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [registered, setRegistered] = useState(null);
  const [query, setQuery] = useState('');
  const [results, setResults] = useState([]);
  const [totalPatients, setTotalPatients] = useState(0);
  const [totalVisits, setTotalVisits] = useState(0);
  const [tab, setTab] = useState('register');
  const [oldPatient, setOldPatient] = useState(null);
  const [expandedPatientId, setExpandedPatientId] = useState(null);
  const [opDepartments, setOpDepartments] = useState([]);
  const [savedAddresses, setSavedAddresses] = useState([]);
  const [addressQuery, setAddressQuery] = useState('');
  const [showAddressSuggestions, setShowAddressSuggestions] = useState(false);
  const [now, setNow] = useState(() => new Date());

  const loadSavedAddresses = () => {
    getAddresses(false, true)
      .then(({ data }) => setSavedAddresses(data || []))
      .catch(() => {});
  };

  const loadOpDepartments = () => {
    getOpDepartments()
      .then(({ data }) => {
        const list = data || [];
        setOpDepartments(list);
        setForm(prev => {
          if (prev.specialization && list.some(d => d.name === prev.specialization)) {
            return prev;
          }
          return { ...prev, specialization: getDefaultSpecialization(list), doctor: '' };
        });
      })
      .catch(() => {});
  };

  const refreshCounts = () => {
    const todayIso = getTodayIso();
    fetchRegistrationReport({
      type: 'ALL',
      source: 'ALL',
      fromDate: todayIso,
      toDate: todayIso
    })
      .then(({ data }) => {
        setTotalPatients(data?.newCount || 0);
        setTotalVisits(data?.totalCount || 0);
      })
      .catch(() => {});
  };

  useEffect(() => {
    loadOpDepartments();
    loadSavedAddresses();
    refreshCounts();
    const timer = setInterval(() => setNow(new Date()), 1000);
    return () => clearInterval(timer);
  }, []);

  const doctorsMap = buildDoctorsMap(opDepartments);
  const selectedDept = findOpDepartment(opDepartments, form.specialization);
  const configuredDoctors = doctorsMap[form.specialization] || [];
  const availableDoctors = configuredDoctors.length
    ? configuredDoctors
    : form.specialization
      ? ['Dr. On Duty']
      : [];

  const update = e => {
    const { name, value } = e.target;
    if (name === 'feeType' && value === 'Free') {
      setForm(prev => ({ ...prev, feeType: value, consultationFee: '0', charity: '0' }));
      return;
    }
    setForm(prev => ({ ...prev, [name]: value }));
  };

  const handleDobChange = e => {
    const dob = e.target.value;
    if (!dob) {
      setForm(prev => ({ ...prev, dateOfBirth: '' }));
      return;
    }
    const { age, ageUnit } = calculateAgeFromDob(dob);
    setForm(prev => ({
      ...prev,
      dateOfBirth: dob,
      age,
      ageUnit
    }));
  };

  const clear = () => {
    setForm({ ...blank, specialization: getDefaultSpecialization(opDepartments) });
    setAddressQuery('');
    setShowAddressSuggestions(false);
    setRegistered(null);
    setNotice('Form cleared.');
  };

  const filteredAddressSuggestions = savedAddresses.filter(a => {
    const q = addressQuery.trim().toLowerCase();
    if (!q) return true;
    const haystack = [a.locality, a.village, a.mandal, a.district, a.state, a.country, a.pin]
      .filter(Boolean)
      .join(' ')
      .toLowerCase();
    return haystack.includes(q);
  });

  const applySavedAddress = chosen => {
    setForm(prev => ({
      ...prev,
      locality: chosen.locality || '',
      village: chosen.village || '',
      mandal: chosen.mandal || '',
      district: chosen.district || '',
      state: chosen.state || prev.state,
      country: chosen.country || prev.country,
      pin: chosen.pin || ''
    }));
    setAddressQuery(
      [chosen.locality, chosen.village, chosen.mandal, chosen.district, chosen.pin]
        .filter(Boolean)
        .join(', ')
    );
    setShowAddressSuggestions(false);
  };

  const submit = async e => {
    e.preventDefault();
    if (!form.specialization) {
      setRegistered(null);
      setNotice('No active OP specialization found in OP_department.');
      return;
    }
    const ageErr = getAgeErrorMessage(selectedDept, form.age, form.ageUnit);
    if (ageErr) {
      setRegistered(null);
      setNotice(ageErr);
      return;
    }
    const feeNum = Number(form.consultationFee || 0);
    const charityNum = Number(form.charity || 0);
    if (feeNum < 0 || charityNum < 0) {
      setRegistered(null);
      setNotice('Con. Fee and Charity cannot be negative.');
      return;
    }
    if (charityNum > feeNum) {
      setRegistered(null);
      setNotice('Charity cannot exceed Con. Fee.');
      return;
    }
    setBusy(true);
    setNotice('');
    setRegistered(null);
    try {
      const payload = {
        ...form,
        middleName: null,
        motherName: null,
        area: form.locality,
        city: form.district,
        doctor: form.doctor || (configuredDoctors.length === 0 ? 'Dr. On Duty' : ''),
        age: Number(form.age),
        ageUnit: form.ageUnit || 'Y',
        dateOfBirth: form.dateOfBirth || null,
        consultationFee: feeNum,
        charity: charityNum
      };
      const { data } = await registerPatient(payload);
      setRegistered(data);
      refreshCounts();
      setNotice('Patient registered successfully.');
      setForm({ ...blank, specialization: getDefaultSpecialization(opDepartments) });
      setAddressQuery('');
      setShowAddressSuggestions(false);
    } catch (err) {
      setNotice(
        extractErrorMessage(
          err,
          'Unable to register patient. Check that backend and Docker MySQL are running.'
        )
      );
    } finally {
      setBusy(false);
    }
  };

  const search = async e => {
    e.preventDefault();
    setNotice('');
    try {
      const { data } = await searchPatients(query);
      setResults(data);
    } catch {
      setNotice('Search failed. Check backend connection.');
    }
  };

  const openOldRegistration = (patient = null) => {
    setOldPatient(patient);
    setTab('old');
  };

  const control = (name, label, opts) => (
    <Field
      label={label}
      required={[
        'firstName',
        'lastName',
        'age',
        'patientType',
        'specialization',
        'doctor',
        'unitName',
        'address'
      ].includes(name)}
    >
      {opts ? (
        <select
          name={name}
          value={form[name]}
          onChange={e => {
            update(e);
            if (name === 'specialization') {
              setForm(f => ({ ...f, specialization: e.target.value, doctor: '' }));
            }
          }}
        >
          {opts.map(o => (
            <option key={o}>{o}</option>
          ))}
        </select>
      ) : (
        <input name={name} value={form[name]} onChange={update} />
      )}
    </Field>
  );

  const meta = pageMeta[tab];

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-icon">
            <HeartPulse size={23} />
          </div>
          <div>
            <strong>CarePoint</strong>
            <small>HOSPITAL SYSTEM</small>
          </div>
        </div>
        <div className="nav-caption">MAIN MENU</div>
        <button className="nav-item">
          <Activity size={18} /> Dashboard
        </button>
        <button
          className={`nav-item ${tab === 'register' || tab === 'search' ? 'active' : ''}`}
          onClick={() => setTab('register')}
        >
          <UserPlus size={18} /> OP Registration
        </button>
        <button
          className={`nav-item ${tab === 'old' ? 'active' : ''}`}
          onClick={() => openOldRegistration(null)}
        >
          <UserCheck size={18} /> Old Registration
        </button>
        <button
          className={`nav-item ${tab === 'reports' ? 'active' : ''}`}
          onClick={() => setTab('reports')}
        >
          <BarChart3 size={18} /> Reports
        </button>
        <button
          className={`nav-item ${tab === 'ip' ? 'active' : ''}`}
          onClick={() => setTab('ip')}
        >
          <Users size={18} /> IP Registration
        </button>
        <button
          className={`nav-item ${tab === 'bulk' ? 'active' : ''}`}
          onClick={() => setTab('bulk')}
        >
          <Layers size={18} /> Bulk Registration
        </button>
        <button
          className={`nav-item ${tab === 'admin' ? 'active' : ''}`}
          onClick={() => setTab('admin')}
        >
          <Settings size={18} /> Administration
        </button>
        <button className="nav-item">
          <CalendarDays size={18} /> Operation Theatre
        </button>
        <button
          className={`nav-item ${tab === 'lab' ? 'active' : ''}`}
          onClick={() => setTab('lab')}
        >
          <Activity size={18} /> Laboratory
        </button>
        <button
          className={`nav-item ${tab === 'billing' ? 'active' : ''}`}
          onClick={() => setTab('billing')}
        >
          <Receipt size={18} /> Billing
        </button>
        <button className="nav-item">
          <HeartPulse size={18} /> Blood Bank
        </button>
        <div className="sidebar-bottom">
          <div className="avatar">A</div>
          <div>
            <b>Administrator</b>
            <small>Hospital Admin</small>
          </div>
        </div>
      </aside>

      <main className="main">
        <header className="topbar">
          <div>
            <span className="crumb">Hospital Management</span>
            <span className="slash"> / </span>
            <span className="crumb">
              {tab === 'ip'
                ? 'IP Registration'
                : tab === 'bulk'
                  ? 'Bulk Registration'
                  : tab === 'admin'
                    ? 'Administration'
                    : tab === 'lab'
                      ? 'Laboratory'
                      : tab === 'billing'
                        ? 'Billing'
                        : 'OP Registration'}
            </span>
            <span className="slash"> / </span>
            <b>{meta.crumb}</b>
          </div>
          <div className="top-right">
            <span className="online-dot"></span> System Online{' '}
            <span className="date">
              {new Date().toLocaleDateString('en-IN', {
                day: '2-digit',
                month: 'short',
                year: 'numeric'
              })}
            </span>
          </div>
        </header>

        <div className="content">
          <div className="page-heading">
            <div>
              <div className="eyebrow">
                {tab === 'ip'
                  ? 'INPATIENT DEPARTMENT'
                  : tab === 'bulk'
                    ? 'BULK OPERATIONS'
                    : tab === 'admin'
                      ? 'HOSPITAL ADMINISTRATION'
                      : tab === 'lab'
                        ? 'LABORATORY DEPARTMENT'
                        : tab === 'billing'
                          ? 'HOSPITAL BILLING'
                          : 'OUTPATIENT DEPARTMENT'}
              </div>
              <h1>{meta.title}</h1>
              <p>{meta.subtitle}</p>
            </div>
            <div className="heading-icon">
              {tab === 'old' ? (
                <UserCheck size={25} />
              ) : tab === 'search' ? (
                <Search size={25} />
              ) : tab === 'reports' ? (
                <BarChart3 size={25} />
              ) : tab === 'admin' ? (
                <Settings size={25} />
              ) : tab === 'bulk' ? (
                <Layers size={25} />
              ) : tab === 'ip' ? (
                <Users size={25} />
              ) : tab === 'lab' ? (
                <Activity size={25} />
              ) : tab === 'billing' ? (
                <Receipt size={25} />
              ) : (
                <UserPlus size={25} />
              )}
            </div>
          </div>

          {(tab === 'register' || tab === 'old' || tab === 'search' || tab === 'reports') && (
            <>
              <div className="stats">
                <div className="stat">
                  <div className="stat-icon blue">
                    <Users />
                  </div>
                  <div>
                    <small>Registered patients</small>
                    <strong>{totalPatients}</strong>
                  </div>
                </div>
                <div className="stat">
                  <div className="stat-icon green">
                    <UserPlus />
                  </div>
                  <div>
                    <small>Total OP consultations</small>
                    <strong>{totalVisits}</strong>
                  </div>
                </div>
                <div className="stat">
                  <div className="stat-icon purple">
                    <CalendarDays />
                  </div>
                  <div>
                    <small>Registration date & time</small>
                    <strong>{formatLiveDateTime(now)}</strong>
                  </div>
                </div>
              </div>

              <div className="tabs">
                <button className={tab === 'register' ? 'selected' : ''} onClick={() => setTab('register')}>
                  <UserPlus size={16} /> New Registration
                </button>
                <button
                  className={tab === 'old' ? 'selected' : ''}
                  onClick={() => openOldRegistration(null)}
                >
                  <UserCheck size={16} /> Old Registration
                </button>
                <button className={tab === 'search' ? 'selected' : ''} onClick={() => setTab('search')}>
                  <Search size={16} /> Search Patient
                </button>
                <button className={tab === 'reports' ? 'selected' : ''} onClick={() => setTab('reports')}>
                  <BarChart3 size={16} /> Reports
                </button>
              </div>
            </>
          )}

          {(tab === 'register' || tab === 'search') && notice && (
            <div className={`notice ${registered ? 'success' : ''}`}>{notice}</div>
          )}

          {tab === 'register' && (
            <form className="card form-card" onSubmit={submit}>
              <div className="section-title">
                <div className="section-icon">
                  <Users size={18} />
                </div>
                <div>
                  <h2>Patient identification</h2>
                  <p>Unique registration numbers are generated after saving.</p>
                </div>
              </div>
              <div className="id-row">
                <div>
                  <small>PMRN NUMBER</small>
                  <strong>Generated on save</strong>
                </div>
                <div>
                  <small>OPID NUMBER</small>
                  <strong>Generated on save</strong>
                </div>
                <div>
                  <small>REGISTRATION DATE & TIME</small>
                  <strong>{formatLiveDateTime(now)}</strong>
                </div>
              </div>

              <div className="section-title">
                <div className="section-icon">
                  <UserPlus size={18} />
                </div>
                <div>
                  <h2>Personal information</h2>
                  <p>Enter patient details as shown on the identity document.</p>
                </div>
              </div>
              <div className="form-grid">
                {control('title', 'Title', ['Mr', 'Mrs', 'Ms', 'Master', 'Baby', 'Dr'])}
                {control('firstName', 'First name')}
                {control('lastName', 'Last name')}
                <Field label="Date of birth">
                  <input
                    type="date"
                    name="dateOfBirth"
                    max={getTodayIso()}
                    value={form.dateOfBirth}
                    onChange={handleDobChange}
                  />
                </Field>
                <Field
                  label={
                    formatAgeRange(selectedDept)
                      ? `Age · ${formatAgeRange(selectedDept)}`
                      : 'Age'
                  }
                  required
                >
                  <div className="age-input-group">
                    <input
                      type="number"
                      min="0"
                      max={
                        form.ageUnit === 'M'
                          ? selectedDept?.maxAge != null
                            ? selectedDept.maxAge * 12
                            : 1500
                          : form.ageUnit === 'D'
                            ? selectedDept?.maxAge != null
                              ? selectedDept.maxAge * 365
                              : 45000
                            : selectedDept?.maxAge ?? 125
                      }
                      name="age"
                      value={form.age}
                      onChange={update}
                    />
                    <select name="ageUnit" value={form.ageUnit} onChange={update} aria-label="Age unit">
                      <option value="Y">Y</option>
                      <option value="M">M</option>
                      <option value="D">D</option>
                    </select>
                  </div>
                </Field>
                {control('gender', 'Gender', ['Male', 'Female', 'Other'])}
                {control('fatherName', "Father's name / Husband name")}
                {control('mobileNumber', 'Mobile Number')}
                {control('religion', 'Religion', [
                  '',
                  'Hindu',
                  'Muslim',
                  'Christian',
                  'Other',
                  'Prefer not to say'
                ])}
              </div>

              <div className="section-title">
                <div className="section-icon">
                  <Activity size={18} />
                </div>
                <div>
                  <h2>Consultation details</h2>
                  <p>Select the outpatient service and assigned doctor.</p>
                </div>
              </div>
              <div className="form-grid">
                {control('patientType', 'Patient type', patientTypes)}
                <Field label="Specialization" required>
                  <select
                    name="specialization"
                    value={form.specialization}
                    onChange={e =>
                      setForm(f => ({ ...f, specialization: e.target.value, doctor: '' }))
                    }
                  >
                    {opDepartments.length === 0 && <option value="">Loading specializations...</option>}
                    {opDepartments.map(dept => (
                      <option key={dept.id} value={dept.name}>
                        {dept.name}
                      </option>
                    ))}
                  </select>
                </Field>
                <Field label="Doctor" required={configuredDoctors.length > 0}>
                  <select name="doctor" value={form.doctor} onChange={update}>
                    <option value="">
                      {configuredDoctors.length > 0 ? 'Select doctor' : 'Optional (Dr. On Duty)'}
                    </option>
                    {availableDoctors.map(x => (
                      <option key={x}>{x}</option>
                    ))}
                  </select>
                </Field>
                {control('unitName', 'Unit', unitOptions)}
                {control('feeType', 'Fee type', feeTypes)}
                {control('caseType', 'Case type', caseTypes)}
                <Field label="Con. Fee">
                  <input
                    type="number"
                    min="0"
                    step="0.01"
                    name="consultationFee"
                    value={form.consultationFee}
                    onChange={update}
                    placeholder="0.00"
                  />
                </Field>
                <Field label="Charity">
                  <input
                    type="number"
                    min="0"
                    step="0.01"
                    name="charity"
                    value={form.charity}
                    onChange={update}
                    placeholder="0.00"
                  />
                </Field>
                <div className="field readonly-field">
                  <label>Net Amount</label>
                  <input
                    type="text"
                    value={calculateNetAmount(form.consultationFee, form.charity)}
                    readOnly
                    disabled
                  />
                </div>
              </div>

              <div className="section-title">
                <div className="section-icon">
                  <Menu size={18} />
                </div>
                <div>
                  <h2>Contact & address</h2>
                  <p>Patient contact and residential information.</p>
                </div>
              </div>
              <div className="form-grid">
                {savedAddresses.length > 0 && (
                  <Field label="Select saved address (search for suggestions)" wide>
                    <div className="autocomplete-wrap">
                      <input
                        type="text"
                        value={addressQuery}
                        onFocus={() => setShowAddressSuggestions(true)}
                        onBlur={() => setTimeout(() => setShowAddressSuggestions(false), 150)}
                        onChange={e => {
                          setAddressQuery(e.target.value);
                          setShowAddressSuggestions(true);
                        }}
                        placeholder="Search by locality, village, mandal, district, or pin..."
                      />
                      {showAddressSuggestions && (
                        <div className="suggestions-list">
                          {filteredAddressSuggestions.length > 0 ? (
                            filteredAddressSuggestions.slice(0, 12).map(a => (
                              <button
                                key={a.id}
                                type="button"
                                className="suggestion-item"
                                onMouseDown={e => {
                                  e.preventDefault();
                                  applySavedAddress(a);
                                }}
                              >
                                <span>
                                  {[a.locality, a.village, a.mandal, a.district]
                                    .filter(Boolean)
                                    .join(', ') || 'Saved Address'}
                                </span>
                                <small>
                                  {[a.state, a.country, a.pin ? `PIN: ${a.pin}` : '']
                                    .filter(Boolean)
                                    .join(' · ')}
                                </small>
                              </button>
                            ))
                          ) : (
                            <div className="suggestion-empty">
                              No matching saved addresses found.
                            </div>
                          )}
                        </div>
                      )}
                    </div>
                  </Field>
                )}
                <Field label="Address" required wide>
                  <textarea
                    name="address"
                    rows="2"
                    value={form.address}
                    onChange={update}
                    placeholder="House number, street and landmark"
                  />
                </Field>
                {control('locality', 'Locality')}
                {control('village', 'Village')}
                {control('mandal', 'Mandal')}
                {control('district', 'District')}
                {control('state', 'State')}
                {control('country', 'Country')}
                {control('pin', 'Pin')}
                <Field label="Remarks / patient background" wide>
                  <textarea
                    name="remarks"
                    rows="3"
                    value={form.remarks}
                    onChange={update}
                    placeholder="Optional notes"
                  />
                </Field>
              </div>

              <div className="form-actions">
                <button type="button" className="btn light" onClick={clear}>
                  <RotateCcw size={16} /> Clear form
                </button>
                <button disabled={busy} className="btn primary">
                  <Save size={16} />
                  {busy ? 'Saving...' : 'Save registration'}
                </button>
              </div>

              {registered && (
                <div className="saved-ticket">
                  <div>
                    <b>Registration successful</b>
                    <span>
                      {registered.pmrn} · {registered.opid}
                    </span>
                  </div>
                  <button
                    type="button"
                    className="btn outline"
                    onClick={() => printOpTicket(registered, null, setNotice)}
                  >
                    <Printer size={16} /> Print OP ticket
                  </button>
                </div>
              )}
            </form>
          )}

          {tab === 'old' && (
            <OldRegistration
              initialPatient={oldPatient}
              opDepartments={opDepartments}
              onConsultationCreated={() => {
                refreshCounts();
              }}
            />
          )}

          {tab === 'bulk' && (
            <BulkModule opDepartments={opDepartments} onOpGenerated={() => refreshCounts()} />
          )}

          {tab === 'reports' && <Reports opDepartments={opDepartments} />}

          {tab === 'admin' && (
            <AdminModule
              onOpDepartmentsChanged={loadOpDepartments}
              onAddressesChanged={loadSavedAddresses}
            />
          )}

          {tab === 'ip' && <IpModule />}

          {tab === 'lab' && <LabModule />}

          {tab === 'billing' && <BillingModule />}

          {tab === 'search' && (
            <div className="card search-card">
              <h2>Find patient</h2>
              <p>Search using PMRN, OPID, patient name or mobile number.</p>
              <form className="searchbar" onSubmit={search}>
                <input
                  value={query}
                  onChange={e => setQuery(e.target.value)}
                  placeholder="Enter PMRN, OPID, name or mobile number"
                />
                <button className="btn primary">
                  <Search size={16} /> Search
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
                        <th>Doctor</th>
                        <th>OP Visits</th>
                        <th>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {results.map(p => {
                        const latest = getLatestConsultation(p);
                        const visits = p.consultations || [];
                        const isExpanded = expandedPatientId === p.id;
                        return (
                          <React.Fragment key={p.id}>
                            <tr>
                              <td>
                                <b>{p.pmrn}</b>
                                <small>{latest?.opid || p.opid}</small>
                              </td>
                              <td>
                                {formatPatientName(p)}
                                <small>{p.mobileNumber || '—'}</small>
                              </td>
                              <td>
                                {formatAgeDisplay(p.age, p.ageUnit)} / {p.gender}
                              </td>
                              <td>
                                {latest?.doctor || p.doctor}
                                <small>{latest?.specialization || p.specialization}</small>
                              </td>
                              <td>
                                <button
                                  type="button"
                                  className="badge-btn"
                                  onClick={() =>
                                    setExpandedPatientId(isExpanded ? null : p.id)
                                  }
                                >
                                  {visits.length || 1}{' '}
                                  {(visits.length || 1) === 1 ? 'visit' : 'visits'}{' '}
                                  {isExpanded ? <ChevronUp size={13} /> : <ChevronDown size={13} />}
                                </button>
                              </td>
                              <td>
                                <div className="row-actions">
                                  <button
                                    type="button"
                                    className="btn outline btn-sm"
                                    onClick={() => openOldRegistration(p)}
                                  >
                                    <UserCheck size={14} /> Old Reg
                                  </button>
                                  <button
                                    type="button"
                                    className="icon-btn"
                                    onClick={() => printOpTicket(p, latest, setNotice)}
                                    title="Print latest OP ticket"
                                  >
                                    <Printer size={17} />
                                  </button>
                                </div>
                              </td>
                            </tr>
                            {isExpanded && visits.length > 0 && (
                              <tr className="visits-subrow">
                                <td colSpan="6">
                                  <div className="subtable-wrap">
                                    <strong>All OP Visits for {p.pmrn}</strong>
                                    <table>
                                      <thead>
                                        <tr>
                                          <th>OPID</th>
                                          <th>Date</th>
                                          <th>Type</th>
                                          <th>Specialization</th>
                                          <th>Doctor</th>
                                          <th>Unit</th>
                                          <th>Fee / Case</th>
                                          <th></th>
                                        </tr>
                                      </thead>
                                      <tbody>
                                        {visits.map(v => (
                                          <tr key={v.id || v.opid}>
                                            <td><b>{v.opid}</b></td>
                                            <td>{formatDateTime(v.registrationDate, v.createdAt)}</td>
                                            <td>{v.patientType}</td>
                                            <td>{v.specialization}</td>
                                            <td>{v.doctor}</td>
                                            <td>{v.unitName}</td>
                                            <td>
                                              {v.feeType || '—'} · Net ₹{formatMoney(v.netAmount)}
                                              <small>{v.caseType || '—'}</small>
                                            </td>
                                            <td>
                                              <button
                                                type="button"
                                                className="icon-btn"
                                                onClick={() => printOpTicket(p, v, setNotice)}
                                                title="Print OP ticket"
                                              >
                                                <Printer size={15} />
                                              </button>
                                            </td>
                                          </tr>
                                        ))}
                                      </tbody>
                                    </table>
                                  </div>
                                </td>
                              </tr>
                            )}
                          </React.Fragment>
                        );
                      })}
                    </tbody>
                  </table>
                </div>
              ) : (
                <div className="empty">No results yet. Enter a search term above.</div>
              )}
            </div>
          )}

          <footer>
            CarePoint Hospital Management System <span>OP Registration · Development build</span>
          </footer>
        </div>
      </main>
    </div>
  );
}

export default App;
