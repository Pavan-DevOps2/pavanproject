import React, { useEffect, useRef, useState } from 'react';
import {
  Activity,
  BarChart3,
  CalendarDays,
  ChevronDown,
  ChevronUp,
  HeartPulse,
  KeyRound,
  Layers,
  LogOut,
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
  changeMyPassword,
  fetchRegistrationReport,
  getAddresses,
  getOpDepartments,
  getOpDoctorSchedules,
  registerPatient,
  searchPatients
} from './api';
import { AuthProvider, useAuth } from './AuthContext';
import AdminModule from './AdminModule';
import BillingModule from './BillingModule';
import BulkModule from './BulkModule';
import IpModule from './IpModule';
import LabModule from './LabModule';
import LoginScreen from './LoginScreen';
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
  formatDobDdMmYy,
  formatDobInputMask,
  formatLiveDateTime,
  formatMoney,
  formatPatientName,
  getAgeErrorMessage,
  getLatestConsultation,
  getScheduleMatchForDoctorOnDay,
  getTodayDayOfWeek,
  getTodayIso,
  parseDobDdMmYyToIso,
  patientTypes,
  printOpTicket,
  resolveDepartmentDayRoster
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
  unitName: '',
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
  remarks: '',
  hasAadhar: false,
  aadharNumber: '',
  hasAbha: false,
  abhaId: ''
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

function AppShell() {
  const {
    user,
    checking,
    forbiddenNotice,
    clearForbiddenNotice,
    logout,
    refreshUser,
    hasPermission,
    hasAnyPermission
  } = useAuth();
  const canOpReg = hasPermission('OP_REG');
  const canOpSearch = hasAnyPermission('OP_REG', 'OP_VIEW');
  const canOpReports = hasPermission('OP_REPORTS');
  const canIp = hasAnyPermission('IP_ADMIT', 'IP_VIEW', 'IP_REPORTS');
  const canBulk = hasPermission('BULK_OPERATIONS');
  const canAdmin = hasAnyPermission('ADMIN_MASTER', 'ADMIN_USERS');
  const canLab = hasAnyPermission('LAB_WORKBENCH', 'LAB_VERIFY', 'LAB_MASTERS', 'LAB_REPORTS');
  const canBilling = hasAnyPermission('BILLING_OP', 'BILLING_IP', 'BILLING_TARIFF', 'BILLING_REPORTS');

  const [showPwdModal, setShowPwdModal] = useState(false);
  const [pwdForm, setPwdForm] = useState({ currentPassword: '', newPassword: '' });
  const [pwdMsg, setPwdMsg] = useState('');
  const [pwdBusy, setPwdBusy] = useState(false);

  const [form, setForm] = useState(blank);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [registered, setRegistered] = useState(null);
  const opFormRef = useRef(null);
  const opSaveShortcutRef = useRef(null);
  const [query, setQuery] = useState('');
  const [results, setResults] = useState([]);
  const [totalPatients, setTotalPatients] = useState(0);
  const [totalVisits, setTotalVisits] = useState(0);
  const [tab, setTab] = useState('register');
  const [oldPatient, setOldPatient] = useState(null);
  const [expandedPatientId, setExpandedPatientId] = useState(null);
  const [opDepartments, setOpDepartments] = useState([]);
  const [opDoctorSchedules, setOpDoctorSchedules] = useState([]);
  const [savedAddresses, setSavedAddresses] = useState([]);
  const [addressQuery, setAddressQuery] = useState('');
  const [showAddressSuggestions, setShowAddressSuggestions] = useState(false);
  const [addressActiveIndex, setAddressActiveIndex] = useState(0);
  const addressListRef = useRef(null);
  const [selectedSavedAddress, setSelectedSavedAddress] = useState(null);
  const [now, setNow] = useState(() => new Date());

  const loadSavedAddresses = () => {
    getAddresses(false, true)
      .then(({ data }) => setSavedAddresses(data || []))
      .catch(() => {});
  };

  const loadOpDepartments = () => {
    const today = getTodayDayOfWeek();
    Promise.all([getOpDepartments(), getOpDoctorSchedules()])
      .then(([deptRes, schedRes]) => {
        const list = deptRes?.data || [];
        const scheds = schedRes?.data || [];
        setOpDepartments(list);
        setOpDoctorSchedules(scheds);
        const deptDoctorsMap = buildDoctorsMap(list);
        setForm(prev => {
          const nextSpec =
            prev.specialization && list.some(d => d.name === prev.specialization)
              ? prev.specialization
              : getDefaultSpecialization(list);
          const roster = resolveDepartmentDayRoster({
            schedules: scheds,
            specialization: nextSpec,
            dayOfWeek: today,
            departmentDoctors: deptDoctorsMap[nextSpec] || [],
            preferredDoctor: prev.specialization === nextSpec ? prev.doctor : ''
          });
          const nextUnit = roster.hasDayRoster
            ? roster.autoUnit
            : roster.availableUnits.includes(prev.unitName)
              ? prev.unitName
              : roster.autoUnit;
          const nextFee =
            prev.feeType === 'Free'
              ? '0'
              : prev.consultationFee !== ''
                ? prev.consultationFee
                : roster.autoFee;
          return {
            ...prev,
            specialization: nextSpec,
            doctor: roster.hasDayRoster ? roster.autoDoctor : prev.doctor,
            unitName: nextUnit,
            consultationFee: nextFee
          };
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
    const timer = setInterval(() => setNow(new Date()), 1000);
    return () => clearInterval(timer);
  }, []);

  useEffect(() => {
    if (!user) return;
    loadOpDepartments();
    loadSavedAddresses();
    if (canOpReports) refreshCounts();
    if (user.mustChangePassword) setShowPwdModal(true);

    const allowedTabs = {
      register: canOpReg,
      old: canOpReg,
      search: canOpSearch,
      reports: canOpReports,
      ip: canIp,
      bulk: canBulk,
      admin: canAdmin,
      lab: canLab,
      billing: canBilling
    };
    if (!allowedTabs[tab]) {
      const next =
        (canOpReg && 'register') ||
        (canOpSearch && 'search') ||
        (canOpReports && 'reports') ||
        (canIp && 'ip') ||
        (canBilling && 'billing') ||
        (canLab && 'lab') ||
        (canBulk && 'bulk') ||
        (canAdmin && 'admin') ||
        'register';
      setTab(next);
    }
  }, [user, canOpReg, canOpSearch, canOpReports, canIp, canBulk, canAdmin, canLab, canBilling]);

  const todayDay = getTodayDayOfWeek();
  const doctorsMap = buildDoctorsMap(opDepartments);
  const selectedDept = findOpDepartment(opDepartments, form.specialization);
  const configuredDoctors = doctorsMap[form.specialization] || [];
  const roster = resolveDepartmentDayRoster({
    schedules: opDoctorSchedules,
    specialization: form.specialization,
    dayOfWeek: todayDay,
    departmentDoctors: configuredDoctors,
    preferredDoctor: form.doctor
  });
  const availableDoctors = roster.availableDoctors;
  const availableUnits = roster.availableUnits;

  const applySpecialization = nextSpec => {
    const nextRoster = resolveDepartmentDayRoster({
      schedules: opDoctorSchedules,
      specialization: nextSpec,
      dayOfWeek: getTodayDayOfWeek(),
      departmentDoctors: doctorsMap[nextSpec] || []
    });
    setForm(f => ({
      ...f,
      specialization: nextSpec,
      doctor: nextRoster.hasDayRoster ? nextRoster.autoDoctor : '',
      unitName: nextRoster.autoUnit,
      consultationFee:
        f.feeType === 'Free'
          ? '0'
          : nextRoster.autoFee !== ''
            ? nextRoster.autoFee
            : f.consultationFee
    }));
  };

  const update = e => {
    const { name, value } = e.target;
    if (name === 'feeType' && value === 'Free') {
      setForm(prev => ({ ...prev, feeType: value, consultationFee: '0', charity: '0' }));
      return;
    }
    if (name === 'doctor') {
      const matched = getScheduleMatchForDoctorOnDay({
        schedules: opDoctorSchedules,
        specialization: form.specialization,
        dayOfWeek: getTodayDayOfWeek(),
        doctor: value
      });
      setForm(prev => ({
        ...prev,
        doctor: value,
        unitName: matched?.unitName || prev.unitName,
        consultationFee:
          prev.feeType === 'Free'
            ? '0'
            : matched?.consultationFee != null
              ? String(matched.consultationFee)
              : prev.consultationFee
      }));
      return;
    }
    setForm(prev => ({ ...prev, [name]: value }));
  };

  const handleDobChange = e => {
    const dob = formatDobInputMask(e.target.value, form.dateOfBirth);
    if (!dob) {
      setForm(prev => ({ ...prev, dateOfBirth: '' }));
      return;
    }
    const iso = parseDobDdMmYyToIso(dob);
    if (iso) {
      const { age, ageUnit } = calculateAgeFromDob(iso);
      setForm(prev => ({
        ...prev,
        dateOfBirth: dob,
        age,
        ageUnit
      }));
    } else {
      setForm(prev => ({ ...prev, dateOfBirth: dob }));
    }
  };

  const handleDobPickerChange = e => {
    const iso = e.target.value;
    if (!iso) {
      setForm(prev => ({ ...prev, dateOfBirth: '' }));
      return;
    }
    const { age, ageUnit } = calculateAgeFromDob(iso);
    setForm(prev => ({
      ...prev,
      dateOfBirth: formatDobDdMmYy(iso),
      age,
      ageUnit
    }));
  };

  const clear = () => {
    const today = getTodayDayOfWeek();
    const defaultSpec = getDefaultSpecialization(opDepartments);
    const nextRoster = resolveDepartmentDayRoster({
      schedules: opDoctorSchedules,
      specialization: defaultSpec,
      dayOfWeek: today,
      departmentDoctors: doctorsMap[defaultSpec] || []
    });
    setForm({
      ...blank,
      specialization: defaultSpec,
      doctor: nextRoster.hasDayRoster ? nextRoster.autoDoctor : '',
      unitName: nextRoster.autoUnit,
      consultationFee: nextRoster.autoFee
    });
    setAddressQuery('');
    setShowAddressSuggestions(false);
    setSelectedSavedAddress(null);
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
  const visibleAddressSuggestions = filteredAddressSuggestions.slice(0, 12);

  useEffect(() => {
    if (!showAddressSuggestions || !addressListRef.current) return;
    const el = addressListRef.current.children?.[addressActiveIndex];
    if (el && typeof el.scrollIntoView === 'function') {
      el.scrollIntoView({ block: 'nearest' });
    }
  }, [addressActiveIndex, showAddressSuggestions]);

  const applySavedAddress = chosen => {
    const formattedAddress =
      [
        chosen.locality,
        chosen.village,
        chosen.mandal,
        chosen.district,
        chosen.state,
        chosen.country,
        chosen.pin
      ]
        .filter(Boolean)
        .join(', ') ||
      chosen.addressLine ||
      'Saved Address';
    setForm(prev => ({
      ...prev,
      address: formattedAddress,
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
    setAddressActiveIndex(0);
    setSelectedSavedAddress(chosen);
    setShowAddressSuggestions(false);
  };

  const saveRegistration = async (andPrint = false) => {
    if (!form.specialization) {
      setRegistered(null);
      setNotice('No active OP specialization found in OP_department.');
      return;
    }
    if (!selectedSavedAddress) {
      setRegistered(null);
      setNotice('Please search and select a saved address.');
      return;
    }
    let dobIso = null;
    if (form.dateOfBirth && form.dateOfBirth.trim()) {
      dobIso = parseDobDdMmYyToIso(form.dateOfBirth);
      if (!dobIso) {
        setRegistered(null);
        setNotice('Enter Date of birth in dd/mm/yy format.');
        return;
      }
    }
    const cleanAadhar = form.hasAadhar ? form.aadharNumber.replace(/\D/g, '') : '';
    if (form.hasAadhar && cleanAadhar.length !== 12) {
      setRegistered(null);
      setNotice('Please enter a valid 12-digit Aadhar ID.');
      return;
    }
    const cleanAbha = form.hasAbha ? form.abhaId.trim() : '';
    if (form.hasAbha && !/^[a-zA-Z0-9._@-]{4,32}$/.test(cleanAbha)) {
      setRegistered(null);
      setNotice('Please enter a valid ABHA ID (4-32 characters).');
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
        dateOfBirth: dobIso,
        aadharNumber: form.hasAadhar ? cleanAadhar : null,
        abhaId: form.hasAbha ? cleanAbha : null,
        consultationFee: feeNum,
        charity: charityNum
      };
      const { data } = await registerPatient(payload);
      setRegistered(data);
      refreshCounts();
      setNotice('Patient registered successfully.');
      if (andPrint) {
        printOpTicket(data, null, setNotice);
      }
      const today = getTodayDayOfWeek();
      const defaultSpec = getDefaultSpecialization(opDepartments);
      const nextRoster = resolveDepartmentDayRoster({
        schedules: opDoctorSchedules,
        specialization: defaultSpec,
        dayOfWeek: today,
        departmentDoctors: doctorsMap[defaultSpec] || [],
        preferredFeeType: blank.feeType
      });
      setForm({
        ...blank,
        specialization: defaultSpec,
        doctor: nextRoster.hasDayRoster ? nextRoster.autoDoctor : '',
        unitName: nextRoster.autoUnit,
        consultationFee: nextRoster.autoFee
      });
      setAddressQuery('');
      setShowAddressSuggestions(false);
      setSelectedSavedAddress(null);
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

  const triggerRegistrationSave = (andPrint = false) => {
    if (busy) return;
    if (opFormRef.current && !opFormRef.current.reportValidity()) return;
    saveRegistration(andPrint);
  };

  opSaveShortcutRef.current = triggerRegistrationSave;

  useEffect(() => {
    if (!user || tab !== 'register') return;
    const onKeyDown = e => {
      if (e.altKey && !e.ctrlKey && !e.metaKey) {
        const key = e.key.toLowerCase();
        if (key === 's') {
          e.preventDefault();
          opSaveShortcutRef.current?.(false);
        } else if (key === 'p') {
          e.preventDefault();
          opSaveShortcutRef.current?.(true);
        }
      } else if ((e.ctrlKey || e.metaKey) && !e.altKey && e.key.toLowerCase() === 's') {
        e.preventDefault();
        opSaveShortcutRef.current?.(false);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    return () => window.removeEventListener('keydown', onKeyDown);
  }, [user, tab]);

  const submit = e => {
    e.preventDefault();
    triggerRegistrationSave(false);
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
        'unitName'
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

  const handleChangePassword = async e => {
    e.preventDefault();
    setPwdBusy(true);
    setPwdMsg('');
    try {
      await changeMyPassword(pwdForm);
      setShowPwdModal(false);
      await refreshUser();
      setNotice('Password changed successfully.');
    } catch (err) {
      setPwdMsg(extractErrorMessage(err, 'Failed to change password.'));
    } finally {
      setPwdBusy(false);
    }
  };

  if (checking) {
    return (
      <div style={{ minHeight: '100vh', display: 'grid', placeItems: 'center', color: '#475569' }}>
        Verifying session...
      </div>
    );
  }

  if (!user) {
    return <LoginScreen />;
  }

  const meta = pageMeta[tab] || pageMeta.register;

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <div className="brand">
          <div className="brand-icon">
            <HeartPulse size={23} />
          </div>
          <div>
            <strong>HMS</strong>
            <small>HOSPITAL SYSTEM</small>
          </div>
        </div>
        <div className="nav-caption">MAIN MENU</div>
        {canOpReg && (
          <button
            className={`nav-item ${tab === 'register' || tab === 'old' || tab === 'search' ? 'active' : ''}`}
            onClick={() => setTab('register')}
          >
            <UserPlus size={18} /> OP Registration
          </button>
        )}
        {!canOpReg && canOpSearch && (
          <button
            className={`nav-item ${tab === 'search' ? 'active' : ''}`}
            onClick={() => setTab('search')}
          >
            <Search size={18} /> Patient Search
          </button>
        )}
        {canOpReports && (
          <button
            className={`nav-item ${tab === 'reports' ? 'active' : ''}`}
            onClick={() => setTab('reports')}
          >
            <BarChart3 size={18} /> Reports
          </button>
        )}
        {canIp && (
          <button
            className={`nav-item ${tab === 'ip' ? 'active' : ''}`}
            onClick={() => setTab('ip')}
          >
            <Users size={18} /> IP Registration
          </button>
        )}
        {canBulk && (
          <button
            className={`nav-item ${tab === 'bulk' ? 'active' : ''}`}
            onClick={() => setTab('bulk')}
          >
            <Layers size={18} /> Bulk Registration
          </button>
        )}
        {canAdmin && (
          <button
            className={`nav-item ${tab === 'admin' ? 'active' : ''}`}
            onClick={() => setTab('admin')}
          >
            <Settings size={18} /> Administration
          </button>
        )}
        {canLab && (
          <button
            className={`nav-item ${tab === 'lab' ? 'active' : ''}`}
            onClick={() => setTab('lab')}
          >
            <Activity size={18} /> Laboratory
          </button>
        )}
        {canBilling && (
          <button
            className={`nav-item ${tab === 'billing' ? 'active' : ''}`}
            onClick={() => setTab('billing')}
          >
            <Receipt size={18} /> Billing
          </button>
        )}
        <div className="sidebar-bottom" style={{ flexDirection: 'column', alignItems: 'stretch', gap: 10 }}>
          <div style={{ display: 'flex', alignItems: 'center', gap: 10 }}>
            <div className="avatar">{(user?.fullName || user?.username || 'U').slice(0, 1).toUpperCase()}</div>
            <div style={{ minWidth: 0 }}>
              <b style={{ display: 'block', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                {user?.fullName || user?.username}
              </b>
              <small style={{ display: 'block', overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                {user?.roleName || user?.roleCode}
              </small>
            </div>
          </div>
          <div style={{ display: 'flex', gap: 6 }}>
            <button
              type="button"
              className="btn light btn-sm"
              style={{ flex: 1, justifyContent: 'center' }}
              onClick={() => {
                setPwdForm({ currentPassword: '', newPassword: '' });
                setPwdMsg('');
                setShowPwdModal(true);
              }}
            >
              <KeyRound size={13} /> Password
            </button>
            <button
              type="button"
              className="btn outline btn-sm"
              style={{ flex: 1, justifyContent: 'center' }}
              onClick={logout}
            >
              <LogOut size={13} /> Logout
            </button>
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
          {forbiddenNotice && (
            <div
              className="notice"
              style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}
            >
              <span>{forbiddenNotice}</span>
              <button type="button" className="btn light btn-sm" onClick={clearForbiddenNotice}>
                Dismiss
              </button>
            </div>
          )}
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
                {canOpReg && (
                  <>
                    <button className={tab === 'register' ? 'selected' : ''} onClick={() => setTab('register')}>
                      <UserPlus size={16} /> New Registration
                    </button>
                    <button
                      className={tab === 'old' ? 'selected' : ''}
                      onClick={() => openOldRegistration(null)}
                    >
                      <UserCheck size={16} /> Old Registration
                    </button>
                  </>
                )}
                {canOpSearch && (
                  <button className={tab === 'search' ? 'selected' : ''} onClick={() => setTab('search')}>
                    <Search size={16} /> Search Patient
                  </button>
                )}
                {canOpReports && (
                  <button className={tab === 'reports' ? 'selected' : ''} onClick={() => setTab('reports')}>
                    <BarChart3 size={16} /> Reports
                  </button>
                )}
              </div>
            </>
          )}

          {(tab === 'register' || tab === 'search') && notice && (
            <div className={`notice ${registered ? 'success' : ''}`}>{notice}</div>
          )}

          {tab === 'register' && (
            <form ref={opFormRef} className="card form-card" onSubmit={submit}>
              <div className="section-title">
                <div className="section-icon">
                  <Users size={18} />
                </div>
                <div>
                  <h2>Patient identification</h2>
                  <p>Unique registration numbers are generated after saving.</p>
                </div>
              </div>
              <div className="id-row id-row-5">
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
                <div className="id-toggle-field">
                  <small>AADHAR ID</small>
                  <div className="id-yes-no">
                    <button
                      type="button"
                      className={`id-choice-btn ${!form.hasAadhar ? 'active' : ''}`}
                      onClick={() => setForm(prev => ({ ...prev, hasAadhar: false, aadharNumber: '' }))}
                    >
                      No
                    </button>
                    <button
                      type="button"
                      className={`id-choice-btn ${form.hasAadhar ? 'active' : ''}`}
                      onClick={() => setForm(prev => ({ ...prev, hasAadhar: true }))}
                    >
                      Yes
                    </button>
                  </div>
                  {form.hasAadhar && (
                    <input
                      type="text"
                      name="aadharNumber"
                      className="id-entry-input"
                      inputMode="numeric"
                      maxLength={12}
                      placeholder="12-digit Aadhar ID"
                      value={form.aadharNumber}
                      onChange={e =>
                        setForm(prev => ({
                          ...prev,
                          aadharNumber: e.target.value.replace(/\D/g, '').slice(0, 12)
                        }))
                      }
                    />
                  )}
                </div>
                <div className="id-toggle-field">
                  <small>ABHA ID</small>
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
                      className="id-entry-input"
                      maxLength={32}
                      placeholder="Enter ABHA ID"
                      value={form.abhaId}
                      onChange={update}
                    />
                  )}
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
              <div className="personal-first-row">
                {control('title', 'Title', ['Mr', 'Mrs', 'Ms', 'Master', 'Baby', 'Dr'])}
                {control('firstName', 'First name')}
                {control('lastName', 'Last name')}
                <Field label="Date of birth (dd/mm/yy)">
                  <div className="dob-input-wrap">
                    <input
                      type="text"
                      name="dateOfBirth"
                      inputMode="numeric"
                      maxLength={8}
                      placeholder="dd/mm/yy"
                      value={form.dateOfBirth}
                      onChange={handleDobChange}
                    />
                    <input
                      type="date"
                      max={getTodayIso()}
                      value={parseDobDdMmYyToIso(form.dateOfBirth) || ''}
                      onChange={handleDobPickerChange}
                      aria-label="Pick date of birth"
                      title="Pick date from calendar"
                      className="dob-native-picker"
                    />
                  </div>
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
              </div>
              <div className="four-col-grid">
                {control('fatherName', "Father's name / Husband name")}
                {control('mobileNumber', 'Mobile Number')}
                {control('patientType', 'Patient type', patientTypes)}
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
              <div className="four-col-grid consult-first-row">
                <Field label="Specialization" required>
                  <select
                    name="specialization"
                    value={form.specialization}
                    onChange={e => applySpecialization(e.target.value)}
                  >
                    {opDepartments.length === 0 && <option value="">Loading specializations...</option>}
                    {opDepartments.map(dept => (
                      <option key={dept.id} value={dept.name}>
                        {dept.name}
                      </option>
                    ))}
                  </select>
                </Field>
                <Field label="Doctor" required={configuredDoctors.length > 0 || roster.hasDayRoster}>
                  <select name="doctor" value={form.doctor} onChange={update}>
                    <option value="">
                      {configuredDoctors.length > 0 || roster.hasDayRoster
                        ? 'Select doctor'
                        : 'Optional (Dr. On Duty)'}
                    </option>
                    {availableDoctors.map(x => (
                      <option key={x}>{x}</option>
                    ))}
                  </select>
                </Field>
                <Field label="Unit" required>
                  <select name="unitName" value={form.unitName} onChange={update}>
                    <option value="">
                      {availableUnits.length > 0
                        ? 'Select unit'
                        : 'No units created (add in Administration)'}
                    </option>
                    {availableUnits.map(u => (
                      <option key={u} value={u}>{u}</option>
                    ))}
                  </select>
                </Field>
                {control('feeType', 'Fee type', feeTypes)}
              </div>
              <div className="four-col-grid">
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
                <Field label="Select saved address (search & select)" required wide>
                  <div className="autocomplete-wrap">
                    <input
                      type="text"
                      required
                      role="combobox"
                      aria-expanded={showAddressSuggestions}
                      aria-autocomplete="list"
                      value={addressQuery}
                      onFocus={() => {
                        setAddressActiveIndex(0);
                        setShowAddressSuggestions(true);
                      }}
                      onBlur={() => setTimeout(() => setShowAddressSuggestions(false), 150)}
                      onChange={e => {
                        setAddressQuery(e.target.value);
                        setSelectedSavedAddress(null);
                        setForm(prev => ({ ...prev, address: '' }));
                        setAddressActiveIndex(0);
                        setShowAddressSuggestions(true);
                      }}
                      onKeyDown={e => {
                        if (e.key === 'ArrowDown') {
                          e.preventDefault();
                          if (!showAddressSuggestions) {
                            setShowAddressSuggestions(true);
                            setAddressActiveIndex(0);
                          } else if (visibleAddressSuggestions.length > 0) {
                            setAddressActiveIndex(i => (i + 1) % visibleAddressSuggestions.length);
                          }
                        } else if (e.key === 'ArrowUp') {
                          e.preventDefault();
                          if (!showAddressSuggestions) {
                            setShowAddressSuggestions(true);
                            setAddressActiveIndex(Math.max(0, visibleAddressSuggestions.length - 1));
                          } else if (visibleAddressSuggestions.length > 0) {
                            setAddressActiveIndex(
                              i =>
                                (i - 1 + visibleAddressSuggestions.length) %
                                visibleAddressSuggestions.length
                            );
                          }
                        } else if (
                          e.key === 'Enter' &&
                          showAddressSuggestions &&
                          visibleAddressSuggestions.length > 0
                        ) {
                          e.preventDefault();
                          const chosen =
                            visibleAddressSuggestions[addressActiveIndex] ||
                            visibleAddressSuggestions[0];
                          if (chosen) applySavedAddress(chosen);
                        } else if (e.key === 'Escape' && showAddressSuggestions) {
                          e.preventDefault();
                          setShowAddressSuggestions(false);
                        }
                      }}
                      placeholder={
                        savedAddresses.length > 0
                          ? 'Search & select by locality, village, mandal, district, or pin (↑/↓ & Enter to select)...'
                          : 'No saved addresses available (create one in Administration -> Address Master)'
                      }
                    />
                    {showAddressSuggestions && (
                      <div className="suggestions-list" ref={addressListRef}>
                        {visibleAddressSuggestions.length > 0 ? (
                          visibleAddressSuggestions.map((a, idx) => (
                            <button
                              key={a.id}
                              type="button"
                              className={`suggestion-item ${idx === addressActiveIndex ? 'active' : ''}`}
                              onMouseEnter={() => setAddressActiveIndex(idx)}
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
                            No matching saved addresses found. Add addresses in Administration.
                          </div>
                        )}
                      </div>
                    )}
                  </div>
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
                  onClick={() => triggerRegistrationSave(true)}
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
              opDoctorSchedules={opDoctorSchedules}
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
                                  {canOpReg && (
                                    <button
                                      type="button"
                                      className="btn outline btn-sm"
                                      onClick={() => openOldRegistration(p)}
                                    >
                                      <UserCheck size={14} /> Old Reg
                                    </button>
                                  )}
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
            Hospital Management System <span>Logged in as {user.username} ({user.roleCode})</span>
          </footer>
        </div>
      </main>

      {showPwdModal && (
        <div
          style={{
            position: 'fixed',
            inset: 0,
            background: 'rgba(15, 23, 42, 0.55)',
            display: 'grid',
            placeItems: 'center',
            zIndex: 9999,
            padding: 16
          }}
        >
          <form className="card" style={{ width: '100%', maxWidth: 400, padding: 24 }} onSubmit={handleChangePassword}>
            <h2 style={{ marginTop: 0 }}>Change Password</h2>
            <p style={{ fontSize: 13, color: '#64748b' }}>
              {user.mustChangePassword
                ? 'Your password was reset by an administrator. Please set a new password.'
                : 'Update your staff account password.'}
            </p>
            {pwdMsg && <div className="notice" style={{ marginBottom: 12 }}>{pwdMsg}</div>}
            <div className="field" style={{ marginBottom: 12 }}>
              <label>Current Password</label>
              <input
                type="password"
                required
                value={pwdForm.currentPassword}
                onChange={e => setPwdForm(p => ({ ...p, currentPassword: e.target.value }))}
              />
            </div>
            <div className="field" style={{ marginBottom: 14 }}>
              <label>New Password (min 6 characters)</label>
              <input
                type="password"
                required
                minLength={6}
                value={pwdForm.newPassword}
                onChange={e => setPwdForm(p => ({ ...p, newPassword: e.target.value }))}
              />
            </div>
            {Array.isArray(user.permissions) && user.permissions.length > 0 && (
              <div style={{ marginBottom: 14, fontSize: 12 }}>
                <div style={{ fontWeight: 600, color: '#475569', marginBottom: 6 }}>
                  Role: {user.roleName || user.roleCode} ({user.permissions.length} permissions)
                </div>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 4, maxHeight: 90, overflowY: 'auto' }}>
                  {user.permissions.map(code => (
                    <span key={code} className="badge source-actual" style={{ fontSize: 10 }}>
                      {code}
                    </span>
                  ))}
                </div>
              </div>
            )}
            <div className="form-actions">
              {!user.mustChangePassword && (
                <button type="button" className="btn light" onClick={() => setShowPwdModal(false)}>
                  Cancel
                </button>
              )}
              <button type="submit" className="btn primary" disabled={pwdBusy}>
                {pwdBusy ? 'Updating...' : 'Update Password'}
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}

export default function App() {
  return (
    <AuthProvider>
      <AppShell />
    </AuthProvider>
  );
}
