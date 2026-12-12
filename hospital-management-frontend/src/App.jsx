import React, { Suspense, lazy, useEffect, useLayoutEffect, useRef, useState } from 'react';
import {
  Activity,
  Archive,
  BarChart3,
  CalendarDays,
  ChevronDown,
  ChevronUp,
  Droplets,
  Edit3,
  ExternalLink,
  HeartPulse,
  KeyRound,
  Layers,
  LayoutDashboard,
  LogOut,
  Menu,
  Pill,
  Printer,
  Receipt,
  RotateCcw,
  Save,
  Scan,
  Scissors,
  Search,
  Settings,
  Stethoscope,
  UserCheck,
  UserPlus,
  Users,
  Warehouse,
  X
} from 'lucide-react';
import {
  changeMyPassword,
  getAddresses,
  getOpDepartments,
  getOpDoctorSchedules,
  registerPatient,
  searchPatients,
  updatePatient
} from './api';
import { AuthProvider, useAuth } from './AuthContext';
import LoginScreen from './LoginScreen';
import AsyncPatientSearchInput from './AsyncPatientSearchInput';
import PaginationBar, { usePagination } from './PaginationBar';
import { usePersistedTab } from './usePersistedTab';
import { measureSuggestionListMaxHeight } from './SuggestionSelectInput';

const moduleLoaders = {
  admin: () => import('./AdminModule'),
  billing: () => import('./BillingModule'),
  bloodbank: () => import('./BloodBankModule'),
  bulk: () => import('./BulkModule'),
  doctor: () => import('./DoctorModule'),
  ip: () => import('./IpModule'),
  lab: () => import('./LabModule'),
  nursing: () => import('./NursingModule'),
  ot: () => import('./OtModule'),
  pharmacy: () => import('./PharmacyModule'),
  radiology: () => import('./RadiologyModule'),
  mrd: () => import('./MrdModule'),
  centralstore: () => import('./CentralStoreModule'),
  old: () => import('./OldRegistration'),
  opDashboard: () => import('./OpDashboardScreen'),
  reports: () => import('./Reports')
};

const prefetchedModules = new Set();
function prefetchModule(key) {
  const loader = moduleLoaders[key];
  if (!loader || prefetchedModules.has(key)) return;
  prefetchedModules.add(key);
  Promise.resolve(loader()).catch(() => {
    prefetchedModules.delete(key);
  });
}

const AdminModule = lazy(moduleLoaders.admin);
const BillingModule = lazy(moduleLoaders.billing);
const BloodBankModule = lazy(moduleLoaders.bloodbank);
const BulkModule = lazy(moduleLoaders.bulk);
const DoctorModule = lazy(moduleLoaders.doctor);
const IpModule = lazy(moduleLoaders.ip);
const LabModule = lazy(moduleLoaders.lab);
const NursingModule = lazy(moduleLoaders.nursing);
const OtModule = lazy(moduleLoaders.ot);
const PharmacyModule = lazy(moduleLoaders.pharmacy);
const RadiologyModule = lazy(moduleLoaders.radiology);
const MrdModule = lazy(moduleLoaders.mrd);
const CentralStoreModule = lazy(moduleLoaders.centralstore);
const OldRegistration = lazy(moduleLoaders.old);
const OpDashboardScreen = lazy(moduleLoaders.opDashboard);
const Reports = lazy(moduleLoaders.reports);
import {
  buildDoctorsMap,
  calculateAgeFromDob,
  calculateNetAmount,
  extractErrorMessage,
  feeTypes,
  findOpDepartment,
  formatAgeDisplay,
  formatAgeRange,
  formatDateInputMask,
  formatDateTime,
  formatIsoToDdMmYyyy,
  formatLiveDateTime,
  formatMoney,
  formatPatientName,
  getAgeErrorMessage,
  getGuardianLabel,
  getLatestConsultation,
  getScheduleMatchForDoctorOnDay,
  getTodayDayOfWeek,
  getTodayIso,
  isFormFieldInteraction,
  isValidIndianMobile,
  parseDdMmYyyyToIso,
  patientTypes,
  printOpTicket,
  resolveDepartmentDayRoster,
  sanitizeMobileInput,
  scrollElementIntoView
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
  fatherName: '',
  mobileNumber: '',
  religion: '',
  maritalStatus: '',
  address: '',
  locality: '',
  village: '',
  mandal: '',
  district: '',
  state: 'Telangana',
  country: 'India',
  pin: '',
  remarks: '',
  aadharNumber: '',
  hasAbha: false,
  abhaId: '',
  mlc: false,
  mlcNumber: ''
};

function LiveClock() {
  const [now, setNow] = useState(() => new Date());
  useEffect(() => {
    const timer = setInterval(() => setNow(new Date()), 1000);
    return () => clearInterval(timer);
  }, []);
  return <strong>{formatLiveDateTime(now)}</strong>;
}

function Field({ label, required, children, wide = false, span2 = false, error = false }) {
  return (
    <div
      className={['field', wide && 'wide', span2 && 'span-2', error && 'has-error']
        .filter(Boolean)
        .join(' ')}
    >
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
    subtitle: 'Register a new outpatient and generate UHID & OPID.'
  },
  old: {
    crumb: 'Old Registration',
    title: 'Old Patient Registration',
    subtitle: 'Search an existing patient and register a new OP consultation with UHID unchanged.'
  },
  search: {
    crumb: 'Search Patient',
    title: 'Search Patient Records',
    subtitle: 'Find existing patients by Name, UHID, or OPID and review previous OP visits.'
  },
  opDashboard: {
    crumb: 'OP Dashboard',
    title: 'OP Registration Dashboard',
    subtitle: 'Monitor New/Old & gender-wise registrations, OP collections, counter reconciliation, and doctor roster load.'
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
    subtitle: 'Generate bulk OP registrations and admit eligible Bulk OP patients into IP wards.'
  },
  ip: {
    crumb: 'Admissions Module',
    title: 'Inpatient Admissions & Bed Management',
    subtitle: 'Admit outpatients to wards, transfer beds, view available/occupied beds, and run IP reports.'
  },
  doctor: {
    crumb: 'Doctor Workbench',
    title: 'Doctor Clinical Workbench',
    subtitle: 'OP clinical consultations, unified IP patient charts, daily SOAP rounds, CPOE orders, and discharge summaries.'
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
  },
  nursing: {
    crumb: 'Nursing Station',
    title: 'Nursing Station & Inpatient Care',
    subtitle: 'Manage ward nurse dashboard, care plans & tasks, medication MAR, vitals monitoring, blood requests, bedside transfusion monitoring, and shift handovers.'
  },
  pharmacy: {
    crumb: 'Central Pharmacy',
    title: 'Central Pharmacy & Inventory Control',
    subtitle: 'Manage medicine & supplier masters, GRN stock batches, OP pharmacy billing, IP MAR issues, and GST/expiry reports.'
  },
  bloodbank: {
    crumb: 'Blood Centre',
    title: 'Blood Centre & Transfusion Management',
    subtitle: 'Manage donors, collections, TTI lab screening, component inventory, crossmatch, issue with IP billing, and returns.'
  },
  radiology: {
    crumb: 'Radiology & Imaging',
    title: 'Radiology & Imaging Management',
    subtitle: 'Manage live imaging dashboard, investigation queues, contrast/safety screening, scan acquisition, reporting, and radiology masters.'
  },
  mrd: {
    crumb: 'Medical Records (MRD)',
    title: 'Medical Records Department (MRD)',
    subtitle: 'Manage post-discharge chart receipt, rack archival, NABH deficiency audits, file check-out/return, ICD-10 coding, MLC/Birth/Death/ROI registers, and NABH analytics.'
  },
  ot: {
    crumb: 'Operation Theater',
    title: 'Operation Theater & Surgical Safety',
    subtitle: 'Manage OT suites, surgery booking, PAC fitness, consents, WHO Surgical Safety Checklist, anesthesia records, PACU recovery, implants, and billing.'
  },
  centralstore: {
    crumb: 'Central Store',
    title: 'Central Store & Ward Inventory Control',
    subtitle: 'Manage vendor POs & GRNs, Total Hospital Stock, Ward/Sub-Store stock & par levels, FEFO indents, transfers, and consumption reports.'
  }
};

const TITLE_OPTIONS = ['Mr', 'Mrs', 'Mis', 'Master', 'Baby', 'Baby of', 'Dr'];
const TITLE_GENDER_MAP = {
  Mr: 'Male',
  Master: 'Male',
  Mrs: 'Female',
  Mis: 'Female'
};

function AppShell() {
  const {
    user,
    checking,
    forbiddenNotice,
    clearForbiddenNotice,
    idleWarningSeconds,
    idleTimeoutMinutes,
    stayLoggedIn,
    logout,
    refreshUser,
    hasPermission,
    hasAnyPermission
  } = useAuth();
  const canOpReg = hasPermission('OP_REG');
  const canOpSearch = hasAnyPermission('OP_REG', 'OP_VIEW');
  const canOpReports = hasPermission('OP_REPORTS');
  const canIp = hasAnyPermission(
    'IP_ADMIT',
    'IP_VIEW',
    'IP_DISCHARGE_SUMMARY',
    'IP_REPORTS'
  );
  const canDoctor = hasAnyPermission(
    'DOCTOR_WORKBENCH',
    'OP_CONSULTATION',
    'DOCTOR_ORDERS',
    'IP_ROUNDS',
    'IP_DISCHARGE_SUMMARY'
  );
  const canNursing = hasAnyPermission('NURSING_VIEW', 'NURSING_CARE', 'NURSING_MAR', 'NURSING_REPORTS');
  const canBulk = hasPermission('BULK_OPERATIONS');
  const canAdmin = hasAnyPermission('ADMIN_MASTER', 'ADMIN_USERS');
  const canLab = hasAnyPermission('LAB_WORKBENCH', 'LAB_VERIFY', 'LAB_MASTERS', 'LAB_REPORTS');
  const canBilling = hasAnyPermission('BILLING_OP', 'BILLING_IP', 'BILLING_TARIFF', 'BILLING_REPORTS');
  const canPharmacy = hasAnyPermission(
    'PHARMACY_MASTER',
    'PHARMACY_STOCK',
    'PHARMACY_DISPENSE',
    'PHARMACY_REPORTS'
  );
  const canBloodBank = hasAnyPermission(
    'BB_VIEW',
    'BB_DONOR_COLLECTION',
    'BB_LAB_COMPONENT',
    'BB_CROSSMATCH_ISSUE',
    'BB_TRANSFUSION_NURSE',
    'BB_REPORTS'
  );
  const canRadiology = hasAnyPermission(
    'RAD_VIEW',
    'RAD_WORKBENCH',
    'RAD_VERIFY',
    'RAD_MASTERS',
    'RAD_REPORTS'
  );
  const canMrd = hasAnyPermission(
    'MRD_VIEW',
    'MRD_FILES',
    'MRD_CODING',
    'MRD_STATUTORY',
    'MRD_MASTERS',
    'MRD_REPORTS'
  );
  const canOt = hasAnyPermission(
    'OT_VIEW',
    'OT_SCHEDULE',
    'OT_PREOP_PAC',
    'OT_INTRAOP_NURSE',
    'OT_SURGEON_NOTES',
    'OT_ANESTHESIA',
    'OT_MASTERS',
    'OT_REPORTS'
  );
  const canCentralStore = hasAnyPermission(
    'STORE_VIEW',
    'STORE_MASTER',
    'STORE_PROCUREMENT',
    'STORE_ISSUE',
    'STORE_INDENT',
    'STORE_REPORTS'
  );

  const [menuOpen, setMenuOpen] = useState(false);
  const [profileOpen, setProfileOpen] = useState(false);
  const profileMenuRef = useRef(null);

  const selectNavTab = nextTab => {
    setTab(nextTab);
    setMenuOpen(false);
  };

  useEffect(() => {
    if (!menuOpen && !profileOpen) return;
    const onKeyDown = e => {
      if (e.key === 'Escape') {
        setMenuOpen(false);
        setProfileOpen(false);
      }
    };
    const onPointerDown = e => {
      if (profileOpen && profileMenuRef.current && !profileMenuRef.current.contains(e.target)) {
        setProfileOpen(false);
      }
    };
    window.addEventListener('keydown', onKeyDown);
    document.addEventListener('mousedown', onPointerDown);
    return () => {
      window.removeEventListener('keydown', onKeyDown);
      document.removeEventListener('mousedown', onPointerDown);
    };
  }, [menuOpen, profileOpen]);

  const [showPwdModal, setShowPwdModal] = useState(false);
  const [pwdForm, setPwdForm] = useState({ currentPassword: '', newPassword: '' });
  const [pwdMsg, setPwdMsg] = useState('');
  const [pwdBusy, setPwdBusy] = useState(false);

  const [form, setForm] = useState(blank);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [noticeType, setNoticeType] = useState('');
  const [errorField, setErrorField] = useState('');
  const [noticeSeq, setNoticeSeq] = useState(0);
  const [registered, setRegistered] = useState(null);
  const noticeRef = useRef(null);
  const editFormRef = useRef(null);
  const opFormRef = useRef(null);
  const opSaveShortcutRef = useRef(null);
  const suppressFocusClearRef = useRef(false);

  const showErrorNotice = (msg, field = '') => {
    setRegistered(null);
    setNoticeType('error');
    setErrorField(field);
    setNotice(msg);
    setNoticeSeq(s => s + 1);
    if (field && opFormRef.current) {
      requestAnimationFrame(() => {
        const el =
          opFormRef.current?.querySelector(`[name="${field}"]`) ||
          (field === 'savedAddress'
            ? opFormRef.current?.querySelector('[aria-autocomplete="list"]')
            : null);
        if (el && typeof el.focus === 'function') {
          suppressFocusClearRef.current = true;
          try {
            el.focus({ preventScroll: true });
          } finally {
            setTimeout(() => {
              suppressFocusClearRef.current = false;
            }, 0);
          }
        }
      });
    }
  };

  const clearNotice = () => {
    setNotice('');
    setNoticeType('');
    setErrorField('');
  };

  const clearErrorOnInteract = e => {
    if (suppressFocusClearRef.current) return;
    if (notice && noticeType !== 'success' && !registered && isFormFieldInteraction(e)) {
      clearNotice();
    }
  };

  useEffect(() => {
    if (noticeType === 'error' && notice && noticeRef.current) {
      noticeRef.current.scrollIntoView({ behavior: 'smooth', block: 'center' });
    }
  }, [noticeType, notice, noticeSeq]);

  useEffect(() => {
    if (typeof MutationObserver === 'undefined' || !document?.body) return undefined;
    const isErrorNoticeElement = el => {
      if (!(el instanceof HTMLElement)) return false;
      if (!el.classList.contains('notice') || el.classList.contains('success')) return false;
      if (el.offsetParent === null) return false;
      const text = (el.textContent || '').trim();
      if (!text || text === 'Form cleared.') return false;
      return true;
    };

    const observer = new MutationObserver(mutations => {
      const candidates = new Set();
      for (const m of mutations) {
        if (m.type === 'childList') {
          for (const node of m.addedNodes) {
            if (node instanceof HTMLElement) {
              if (node.classList.contains('notice')) {
                candidates.add(node);
              }
              node.querySelectorAll?.('.notice').forEach(n => candidates.add(n));
            }
          }
          const parentNotice = m.target instanceof HTMLElement ? m.target.closest('.notice') : null;
          if (parentNotice) candidates.add(parentNotice);
        } else if (m.type === 'characterData') {
          const parentNotice =
            m.target.parentElement instanceof HTMLElement
              ? m.target.parentElement.closest('.notice')
              : null;
          if (parentNotice) candidates.add(parentNotice);
        } else if (m.type === 'attributes' && m.target instanceof HTMLElement) {
          if (m.target.classList.contains('notice')) candidates.add(m.target);
        }
      }
      for (const el of candidates) {
        if (isErrorNoticeElement(el)) {
          scrollElementIntoView(el, 'center');
          break;
        }
      }
    });

    observer.observe(document.body, {
      childList: true,
      subtree: true,
      characterData: true,
      attributes: true,
      attributeFilter: ['class']
    });
    const onEditButtonClick = e => {
      if (!(e.target instanceof HTMLElement)) return;
      const btn = e.target.closest('button');
      if (!btn || !btn.closest('table')) return;
      const title = (btn.getAttribute('title') || '').trim().toLowerCase();
      const label = (btn.textContent || '').trim().toLowerCase();
      const isEditTrigger =
        title.includes('edit') || label === 'edit' || label === 'modify';
      if (!isEditTrigger) return;
      const enclosingFormCard = btn.closest('.form-card');
      const stack = btn.closest('.old-reg-stack') || btn.closest('.content');
      const targetForm = enclosingFormCard || stack?.querySelector('.form-card');
      if (targetForm) {
        scrollElementIntoView(targetForm, 'start');
      }
    };

    const onGlobalClick = e => {
      if (!(e.target instanceof HTMLElement)) return;
      if (e.target.closest('.nav-item, .tabs button')) {
        setNotice('');
        setNoticeType('');
      }
      onEditButtonClick(e);
    };

    document.addEventListener('click', onGlobalClick, true);
    return () => {
      observer.disconnect();
      document.removeEventListener('click', onGlobalClick, true);
    };
  }, []);
  const [query, setQuery] = useState('');
  const [results, setResults] = useState([]);
  const searchResultsPag = usePagination(results, 10);
  const [tab, setTab] = usePersistedTab('hms_active_tab', 'register', Object.keys(pageMeta));
  const [oldPatient, setOldPatient] = useState(null);
  const [reportsFilterPreset, setReportsFilterPreset] = useState(null);

  useEffect(() => {
    setNotice('');
    setNoticeType('');
  }, [tab]);
  const [expandedPatientId, setExpandedPatientId] = useState(null);
  const [editingPatient, setEditingPatient] = useState(null);
  const [editForm, setEditForm] = useState(null);
  const [editBusy, setEditBusy] = useState(false);
  const [editNotice, setEditNotice] = useState('');

  useEffect(() => {
    if (editingPatient && editFormRef.current) {
      scrollElementIntoView(editFormRef.current, 'start');
    }
  }, [editingPatient]);
  const [opDepartments, setOpDepartments] = useState([]);
  const [opDoctorSchedules, setOpDoctorSchedules] = useState([]);
  const [savedAddresses, setSavedAddresses] = useState([]);
  const [addressQuery, setAddressQuery] = useState('');
  const [showAddressSuggestions, setShowAddressSuggestions] = useState(false);
  const [addressActiveIndex, setAddressActiveIndex] = useState(0);
  const [addressListMaxHeight, setAddressListMaxHeight] = useState('min(530px, 75vh)');
  const addressListRef = useRef(null);
  const [selectedSavedAddress, setSelectedSavedAddress] = useState(null);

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
              : '';
          if (!nextSpec) {
            return {
              ...prev,
              specialization: '',
              doctor: '',
              unitName: '',
              consultationFee: prev.feeType === 'Free' ? '0' : ''
            };
          }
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

  useEffect(() => {
    if (!user) return undefined;
    const candidates = [
      canDoctor && 'doctor',
      canOpReg && 'old',
      canOpReports && 'opDashboard',
      canOpReports && 'reports',
      canBilling && 'billing',
      canPharmacy && 'pharmacy',
      canIp && 'ip',
      canNursing && 'nursing',
      canLab && 'lab',
      canRadiology && 'radiology',
      canBloodBank && 'bloodbank',
      canMrd && 'mrd',
      canOt && 'ot',
      canCentralStore && 'centralstore',
      canBulk && 'bulk',
      canAdmin && 'admin'
    ].filter(Boolean);

    let cancelled = false;
    let idx = 0;
    let timerId = null;

    const scheduleNext = () => {
      if (cancelled || idx >= candidates.length) return;
      const runBatch = () => {
        if (cancelled) return;
        const batch = candidates.slice(idx, idx + 3);
        idx += 3;
        batch.forEach(prefetchModule);
        if (idx < candidates.length) {
          timerId = window.setTimeout(scheduleNext, 250);
        }
      };
      if (typeof window.requestIdleCallback === 'function') {
        window.requestIdleCallback(runBatch, { timeout: 600 });
      } else {
        timerId = window.setTimeout(runBatch, 180);
      }
    };

    timerId = window.setTimeout(scheduleNext, 200);
    return () => {
      cancelled = true;
      if (timerId) clearTimeout(timerId);
    };
  }, [user, canOpReg, canOpReports, canIp, canDoctor, canNursing, canBulk, canAdmin, canLab, canBilling, canPharmacy, canCentralStore, canBloodBank, canRadiology, canMrd, canOt]);

  useEffect(() => {
    if (!user) return;
    loadOpDepartments();
    loadSavedAddresses();
    if (user.mustChangePassword) setShowPwdModal(true);

    const allowedTabs = {
      register: canOpReg,
      old: canOpReg,
      search: canOpSearch,
      opDashboard: canOpReports,
      reports: canOpReports,
      ip: canIp,
      doctor: canDoctor,
      bulk: canBulk,
      admin: canAdmin,
      lab: canLab,
      billing: canBilling,
      nursing: canNursing,
      pharmacy: canPharmacy,
      bloodbank: canBloodBank,
      radiology: canRadiology,
      mrd: canMrd,
      ot: canOt,
      centralstore: canCentralStore
    };
    if (!allowedTabs[tab]) {
      const next =
        (canDoctor && 'doctor') ||
        (canOpReg && 'register') ||
        (canOpSearch && 'search') ||
        (canOpReports && 'opDashboard') ||
        (canIp && 'ip') ||
        (canNursing && 'nursing') ||
        (canBilling && 'billing') ||
        (canPharmacy && 'pharmacy') ||
        (canCentralStore && 'centralstore') ||
        (canBloodBank && 'bloodbank') ||
        (canRadiology && 'radiology') ||
        (canMrd && 'mrd') ||
        (canOt && 'ot') ||
        (canLab && 'lab') ||
        (canBulk && 'bulk') ||
        (canAdmin && 'admin') ||
        'register';
      setTab(next);
    }
  }, [user, canOpReg, canOpSearch, canOpReports, canIp, canDoctor, canNursing, canBulk, canAdmin, canLab, canBilling, canPharmacy, canCentralStore, canBloodBank, canRadiology, canMrd, canOt]);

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
    if (!nextSpec) {
      setForm(f => ({
        ...f,
        specialization: '',
        doctor: '',
        unitName: '',
        consultationFee: f.feeType === 'Free' ? '0' : ''
      }));
      return;
    }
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
    if (name === 'title') {
      const mappedGender = TITLE_GENDER_MAP[value];
      setForm(prev => ({ ...prev, title: value, ...(mappedGender ? { gender: mappedGender } : {}) }));
      return;
    }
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
    const dob = formatDateInputMask(e.target.value, form.dateOfBirth, 4);
    if (!dob) {
      setForm(prev => ({ ...prev, dateOfBirth: '' }));
      return;
    }
    const iso = parseDdMmYyyyToIso(dob);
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
      dateOfBirth: formatIsoToDdMmYyyy(iso),
      age,
      ageUnit
    }));
  };

  const clear = () => {
    setForm({
      ...blank
    });
    setAddressQuery('');
    setShowAddressSuggestions(false);
    setSelectedSavedAddress(null);
    setRegistered(null);
    setNoticeType('');
    setErrorField('');
    setNotice('Form cleared.');
  };

  const trimmedAddressQuery = addressQuery.trim().toLowerCase();
  const hasMinAddressQuery = trimmedAddressQuery.length >= 3;
  const filteredAddressSuggestions = hasMinAddressQuery
    ? savedAddresses.filter(a => {
        const haystack = [a.locality, a.village, a.mandal, a.district, a.state, a.country, a.pin]
          .filter(Boolean)
          .join(' ')
          .toLowerCase();
        return haystack.includes(trimmedAddressQuery);
      })
    : [];
  const visibleAddressSuggestions = filteredAddressSuggestions;

  useLayoutEffect(() => {
    if (!showAddressSuggestions || !hasMinAddressQuery || !addressListRef.current) {
      setAddressListMaxHeight('min(530px, 75vh)');
      return;
    }
    addressListRef.current.scrollTop = 0;
    setAddressListMaxHeight(
      measureSuggestionListMaxHeight(addressListRef.current, visibleAddressSuggestions.length)
    );
  }, [showAddressSuggestions, hasMinAddressQuery, visibleAddressSuggestions.length, trimmedAddressQuery]);

  useEffect(() => {
    if (!showAddressSuggestions || !hasMinAddressQuery || !addressListRef.current) return;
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
    if (!(form.firstName || '').trim()) {
      showErrorNotice('First name is required.', 'firstName');
      return;
    }
    if (!(form.lastName || '').trim()) {
      showErrorNotice('Last name is required.', 'lastName');
      return;
    }
    if (form.age === '' || form.age === null || form.age === undefined) {
      showErrorNotice('Age is required.', 'age');
      return;
    }
    if (!(form.gender || '').trim()) {
      showErrorNotice('Gender is required.', 'gender');
      return;
    }
    if (!(form.fatherName || '').trim()) {
      showErrorNotice(`${getGuardianLabel(form.title)} is required.`, 'fatherName');
      return;
    }
    if (!(form.patientType || '').trim()) {
      showErrorNotice('Patient type is required.', 'patientType');
      return;
    }
    if (!form.specialization) {
      showErrorNotice(
        opDepartments.length === 0
          ? 'No active OP specialization found in OP_department.'
          : 'Specialization is required.',
        'specialization'
      );
      return;
    }
    if ((configuredDoctors.length > 0 || roster.hasDayRoster) && !(form.doctor || '').trim()) {
      showErrorNotice('Doctor is required.', 'doctor');
      return;
    }
    if (!(form.unitName || '').trim()) {
      showErrorNotice('Unit is required.', 'unitName');
      return;
    }
    if (!(form.feeType || '').trim()) {
      showErrorNotice('Fee type is required.', 'feeType');
      return;
    }
    if (!selectedSavedAddress) {
      showErrorNotice('Please search and select a saved address.', 'savedAddress');
      return;
    }
    let dobIso = null;
    if (form.dateOfBirth && form.dateOfBirth.trim()) {
      dobIso = parseDdMmYyyyToIso(form.dateOfBirth);
      if (!dobIso) {
        showErrorNotice('Enter Date of birth in dd/mm/yyyy format.', 'dateOfBirth');
        return;
      }
    }
    const cleanMobile = (form.mobileNumber || '').trim();
    if (cleanMobile && !isValidIndianMobile(cleanMobile)) {
      showErrorNotice('Mobile Number must be 10 digits starting from 6.', 'mobileNumber');
      return;
    }
    const cleanAadhar = (form.aadharNumber || '').replace(/\D/g, '');
    if (cleanAadhar && cleanAadhar.length !== 12) {
      showErrorNotice('Please enter a valid 12-digit Aadhar ID.', 'aadharNumber');
      return;
    }
    const cleanAbha = form.hasAbha ? form.abhaId.trim() : '';
    if (form.hasAbha && !/^[a-zA-Z0-9._@-]{4,32}$/.test(cleanAbha)) {
      showErrorNotice('Please enter a valid ABHA ID (4-32 characters).', 'abhaId');
      return;
    }
    const cleanMlcNumber = form.mlc ? form.mlcNumber.trim() : '';
    if (form.mlc && !cleanMlcNumber) {
      showErrorNotice('Please enter MLC number or details.', 'mlcNumber');
      return;
    }
    const ageErr = getAgeErrorMessage(selectedDept, form.age, form.ageUnit);
    if (ageErr) {
      showErrorNotice(ageErr, 'age');
      return;
    }
    const feeNum = Number(form.consultationFee || 0);
    const charityNum = Number(form.charity || 0);
    if (feeNum < 0 || charityNum < 0) {
      showErrorNotice('Fee and Discount cannot be negative.', feeNum < 0 ? 'consultationFee' : 'charity');
      return;
    }
    if (charityNum > feeNum) {
      showErrorNotice('Discount cannot exceed Fee.', 'charity');
      return;
    }
    setBusy(true);
    setNoticeType('');
    setErrorField('');
    setNotice('');
    setRegistered(null);
    try {
      const payload = {
        ...form,
        caseType: null,
        middleName: null,
        motherName: null,
        area: form.locality,
        city: form.district,
        doctor: form.doctor || (configuredDoctors.length === 0 ? 'Dr. On Duty' : ''),
        age: Number(form.age),
        ageUnit: form.ageUnit || 'Y',
        dateOfBirth: dobIso,
        mobileNumber: cleanMobile || null,
        aadharNumber: cleanAadhar || null,
        abhaId: form.hasAbha ? cleanAbha : null,
        maritalStatus: form.maritalStatus || null,
        mlc: !!form.mlc,
        mlcNumber: form.mlc ? cleanMlcNumber : null,
        consultationFee: feeNum,
        charity: charityNum
      };
      const { data } = await registerPatient(payload);
      setRegistered(data);
      setNoticeType('success');
      setNotice('Patient registered successfully.');
      if (andPrint) {
        printOpTicket(data, null, msg => {
          setNoticeType('');
          setNotice(msg);
        });
      }
      setForm({
        ...blank
      });
      setAddressQuery('');
      setShowAddressSuggestions(false);
      setSelectedSavedAddress(null);
    } catch (err) {
      showErrorNotice(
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
    const trimmed = query.trim();
    if (!trimmed) {
      setResults([]);
      setExpandedPatientId(null);
      setEditingPatient(null);
      setEditForm(null);
      setEditNotice('');
      setNoticeType('');
      setNotice('');
      return;
    }
    setNoticeType('');
    setNotice('');
    setEditingPatient(null);
    setEditForm(null);
    setEditNotice('');
    try {
      const { data } = await searchPatients(trimmed);
      setResults(data);
    } catch {
      showErrorNotice('Search failed. Check backend connection.');
    }
  };

  const startEditSearchPatient = p => {
    setEditingPatient(p);
    setEditNotice('');
    setNotice('');
    setEditForm({
      title: p.title || 'Mr',
      firstName: p.firstName || '',
      lastName: p.lastName || '',
      age: p.age ?? '',
      ageUnit: p.ageUnit || 'Y',
      gender: p.gender || 'Male',
      dateOfBirth: p.dateOfBirth ? formatIsoToDdMmYyyy(p.dateOfBirth) : '',
      patientType: p.patientType || 'General',
      fatherName: p.fatherName || '',
      maritalStatus: p.maritalStatus || '',
      religion: p.religion || '',
      mobileNumber: p.mobileNumber || '',
      aadharNumber: p.aadharNumber || '',
      hasAbha: !!p.abhaId,
      abhaId: p.abhaId || '',
      mlc: !!p.mlc,
      mlcNumber: p.mlcNumber || '',
      address: p.address || '',
      locality: p.locality || p.area || '',
      village: p.village || '',
      mandal: p.mandal || '',
      district: p.district || p.city || '',
      state: p.state || '',
      country: p.country || 'India',
      pin: p.pin || '',
      remarks: p.remarks || ''
    });
  };

  const handleEditFieldChange = (name, value) => {
    if (name === 'title') {
      const mappedGender = TITLE_GENDER_MAP[value];
      setEditForm(prev => ({ ...prev, title: value, ...(mappedGender ? { gender: mappedGender } : {}) }));
      return;
    }
    setEditForm(prev => ({ ...prev, [name]: value }));
  };

  const handleEditDobChange = e => {
    const dob = formatDateInputMask(e.target.value, editForm?.dateOfBirth || '', 4);
    if (!dob) {
      setEditForm(prev => ({ ...prev, dateOfBirth: '' }));
      return;
    }
    const iso = parseDdMmYyyyToIso(dob);
    if (iso) {
      const { age, ageUnit } = calculateAgeFromDob(iso);
      setEditForm(prev => ({ ...prev, dateOfBirth: dob, age, ageUnit }));
    } else {
      setEditForm(prev => ({ ...prev, dateOfBirth: dob }));
    }
  };

  const handleEditDobPickerChange = e => {
    const iso = e.target.value;
    if (!iso) {
      setEditForm(prev => ({ ...prev, dateOfBirth: '' }));
      return;
    }
    const { age, ageUnit } = calculateAgeFromDob(iso);
    setEditForm(prev => ({
      ...prev,
      dateOfBirth: formatIsoToDdMmYyyy(iso),
      age,
      ageUnit
    }));
  };

  const handleSaveEditedPatient = async e => {
    e.preventDefault();
    if (!editingPatient || !editForm) return;
    let dobIso = null;
    if (editForm.dateOfBirth && editForm.dateOfBirth.trim()) {
      dobIso = parseDdMmYyyyToIso(editForm.dateOfBirth);
      if (!dobIso) {
        setEditNotice('Enter Date of birth in dd/mm/yyyy format.');
        return;
      }
    }
    const cleanMobile = (editForm.mobileNumber || '').trim();
    if (cleanMobile && !isValidIndianMobile(cleanMobile)) {
      setEditNotice('Mobile Number must be 10 digits starting from 6.');
      return;
    }
    const cleanAadhar = (editForm.aadharNumber || '').replace(/\D/g, '');
    if (cleanAadhar && cleanAadhar.length !== 12) {
      setEditNotice('Please enter a valid 12-digit Aadhar ID.');
      return;
    }
    const cleanAbha = editForm.hasAbha ? editForm.abhaId.trim() : '';
    if (editForm.hasAbha && !/^[a-zA-Z0-9._@-]{4,32}$/.test(cleanAbha)) {
      setEditNotice('Please enter a valid ABHA ID (4-32 characters).');
      return;
    }
    const cleanMlc = editForm.mlc ? editForm.mlcNumber.trim() : '';
    if (editForm.mlc && !cleanMlc) {
      setEditNotice('Please enter MLC number or details.');
      return;
    }
    if (!editForm.address.trim()) {
      setEditNotice('Address is required.');
      return;
    }
    setEditBusy(true);
    setEditNotice('');
    try {
      const payload = {
        title: editForm.title,
        firstName: editForm.firstName.trim(),
        middleName: null,
        lastName: editForm.lastName.trim(),
        age: Number(editForm.age),
        ageUnit: editForm.ageUnit || 'Y',
        gender: editForm.gender,
        dateOfBirth: dobIso,
        patientType: editForm.patientType,
        fatherName: editForm.fatherName.trim() || null,
        motherName: null,
        mobileNumber: cleanMobile || null,
        religion: editForm.religion || null,
        address: editForm.address.trim(),
        area: editForm.locality.trim() || null,
        locality: editForm.locality.trim() || null,
        village: editForm.village.trim() || null,
        mandal: editForm.mandal.trim() || null,
        district: editForm.district.trim() || null,
        city: editForm.district.trim() || null,
        state: editForm.state.trim() || null,
        country: editForm.country.trim() || null,
        pin: editForm.pin.trim() || null,
        remarks: editForm.remarks.trim() || null,
        aadharNumber: cleanAadhar || null,
        abhaId: editForm.hasAbha ? cleanAbha : null,
        maritalStatus: editForm.maritalStatus || null,
        mlc: !!editForm.mlc,
        mlcNumber: editForm.mlc ? cleanMlc : null
      };
      const { data } = await updatePatient(editingPatient.id, payload);
      setResults(prev => prev.map(item => (item.id === data.id ? data : item)));
      setEditingPatient(null);
      setEditForm(null);
      setRegistered(data);
      setNoticeType('success');
      setNotice(`Updated patient ${data.pmrn} (${formatPatientName(data)}).`);
    } catch (err) {
      setEditNotice(extractErrorMessage(err, 'Unable to update patient details.'));
    } finally {
      setEditBusy(false);
    }
  };

  const openOldRegistration = (patient = null) => {
    setOldPatient(patient);
    setTab('old');
  };

  const control = (name, label, opts) => (
    <Field
      label={label}
      error={errorField === name}
      required={[
        'firstName',
        'lastName',
        'age',
        'gender',
        'fatherName',
        'patientType',
        'specialization',
        'doctor',
        'unitName',
        'feeType'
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
          {opts.map(o => {
            const optValue = typeof o === 'object' ? o.value : o;
            const optLabel = typeof o === 'object' ? o.label : o;
            return (
              <option key={optValue} value={optValue}>
                {optLabel}
              </option>
            );
          })}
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
      <div
        className={`sidebar-backdrop ${menuOpen ? 'open' : ''}`}
        onClick={() => setMenuOpen(false)}
        aria-hidden={!menuOpen}
      />

      <aside className={`sidebar-drawer ${menuOpen ? 'open' : ''}`} aria-label="Main Navigation">
        <div className="sidebar-drawer-head">
          <div className="brand">
            <div className="brand-icon">
              <HeartPulse size={21} />
            </div>
            <div>
              <strong>HMIS</strong>
              <small>HEALTH MANAGEMENT SYSTEM</small>
            </div>
          </div>
          <button
            type="button"
            className="sidebar-close-btn"
            aria-label="Close navigation menu"
            onClick={() => setMenuOpen(false)}
          >
            <X size={16} />
          </button>
        </div>

        <div className="nav-caption">Main Menu</div>
        <div className="sidebar-nav-scroll">
          {canOpReg && (
            <button
              className={`nav-item ${tab === 'register' || tab === 'old' || tab === 'search' || tab === 'opDashboard' || tab === 'reports' ? 'active' : ''}`}
              onClick={() => selectNavTab('register')}
            >
              <UserPlus size={18} /> OP Registration
            </button>
          )}
          {!canOpReg && canOpSearch && (
            <button
              className={`nav-item ${tab === 'search' || tab === 'opDashboard' || tab === 'reports' ? 'active' : ''}`}
              onClick={() => selectNavTab('search')}
            >
              <Search size={18} /> Patient Search
            </button>
          )}
          {!canOpReg && !canOpSearch && canOpReports && (
            <button
              className={`nav-item ${tab === 'opDashboard' || tab === 'reports' ? 'active' : ''}`}
              onMouseEnter={() => prefetchModule('opDashboard')}
              onFocus={() => prefetchModule('opDashboard')}
              onClick={() => selectNavTab('opDashboard')}
            >
              <LayoutDashboard size={18} /> OP Dashboard
            </button>
          )}
          {canDoctor && (
            <button
              className={`nav-item ${tab === 'doctor' ? 'active' : ''}`}
              onMouseEnter={() => prefetchModule('doctor')}
              onFocus={() => prefetchModule('doctor')}
              onClick={() => selectNavTab('doctor')}
            >
              <Stethoscope size={18} /> Doctor Workbench
            </button>
          )}
          {canIp && (
            <button
              className={`nav-item ${tab === 'ip' ? 'active' : ''}`}
              onMouseEnter={() => prefetchModule('ip')}
              onFocus={() => prefetchModule('ip')}
              onClick={() => selectNavTab('ip')}
            >
              <Users size={18} /> IP Registration
            </button>
          )}
          {canNursing && (
            <button
              className={`nav-item ${tab === 'nursing' ? 'active' : ''}`}
              onMouseEnter={() => prefetchModule('nursing')}
              onFocus={() => prefetchModule('nursing')}
              onClick={() => selectNavTab('nursing')}
            >
              <Stethoscope size={18} /> Nursing Station
            </button>
          )}
          {canBulk && (
            <button
              className={`nav-item ${tab === 'bulk' ? 'active' : ''}`}
              onMouseEnter={() => prefetchModule('bulk')}
              onFocus={() => prefetchModule('bulk')}
              onClick={() => selectNavTab('bulk')}
            >
              <Layers size={18} /> Bulk Registration
            </button>
          )}
          {canAdmin && (
            <button
              className={`nav-item ${tab === 'admin' ? 'active' : ''}`}
              onMouseEnter={() => prefetchModule('admin')}
              onFocus={() => prefetchModule('admin')}
              onClick={() => selectNavTab('admin')}
            >
              <Settings size={18} /> Administration
            </button>
          )}
          {canLab && (
            <button
              className={`nav-item ${tab === 'lab' ? 'active' : ''}`}
              onMouseEnter={() => prefetchModule('lab')}
              onFocus={() => prefetchModule('lab')}
              onClick={() => selectNavTab('lab')}
            >
              <Activity size={18} /> Laboratory
            </button>
          )}
          {canBilling && (
            <button
              className={`nav-item ${tab === 'billing' ? 'active' : ''}`}
              onMouseEnter={() => prefetchModule('billing')}
              onFocus={() => prefetchModule('billing')}
              onClick={() => selectNavTab('billing')}
            >
              <Receipt size={18} /> Billing
            </button>
          )}
          {canPharmacy && (
            <button
              className={`nav-item ${tab === 'pharmacy' ? 'active' : ''}`}
              onMouseEnter={() => prefetchModule('pharmacy')}
              onFocus={() => prefetchModule('pharmacy')}
              onClick={() => selectNavTab('pharmacy')}
            >
              <Pill size={18} /> Pharmacy
            </button>
          )}
          {canCentralStore && (
            <button
              className={`nav-item ${tab === 'centralstore' ? 'active' : ''}`}
              onMouseEnter={() => prefetchModule('centralstore')}
              onFocus={() => prefetchModule('centralstore')}
              onClick={() => selectNavTab('centralstore')}
            >
              <Warehouse size={18} /> Central Store
            </button>
          )}
          {canBloodBank && (
            <button
              className={`nav-item ${tab === 'bloodbank' ? 'active' : ''}`}
              onMouseEnter={() => prefetchModule('bloodbank')}
              onFocus={() => prefetchModule('bloodbank')}
              onClick={() => selectNavTab('bloodbank')}
            >
              <Droplets size={18} /> Blood Centre
            </button>
          )}
          {canRadiology && (
            <button
              className={`nav-item ${tab === 'radiology' ? 'active' : ''}`}
              onMouseEnter={() => prefetchModule('radiology')}
              onFocus={() => prefetchModule('radiology')}
              onClick={() => selectNavTab('radiology')}
            >
              <Scan size={18} /> Radiology
            </button>
          )}
          {canMrd && (
            <button
              className={`nav-item ${tab === 'mrd' ? 'active' : ''}`}
              onMouseEnter={() => prefetchModule('mrd')}
              onFocus={() => prefetchModule('mrd')}
              onClick={() => selectNavTab('mrd')}
            >
              <Archive size={18} /> Medical Records (MRD)
            </button>
          )}
          {canOt && (
            <button
              className={`nav-item ${tab === 'ot' ? 'active' : ''}`}
              onMouseEnter={() => prefetchModule('ot')}
              onFocus={() => prefetchModule('ot')}
              onClick={() => selectNavTab('ot')}
            >
              <Scissors size={18} /> Operation Theater
            </button>
          )}
        </div>
      </aside>

      <main className="main">
        <header className="topbar">
          <div className="topbar-left">
            <button
              type="button"
              className="menu-toggle-btn"
              aria-label={menuOpen ? 'Close navigation menu' : 'Open navigation menu'}
              aria-expanded={menuOpen}
              onClick={() => setMenuOpen(o => !o)}
            >
              <Menu size={20} />
            </button>
            <button
              type="button"
              className="topbar-brand-btn"
              onClick={() => setMenuOpen(true)}
              title="Open main menu"
            >
              <div className="topbar-brand-icon">
                <HeartPulse size={18} />
              </div>
              <div className="topbar-crumb">
                <strong>HMIS</strong>
                <span className="slash">/</span>
                <span>{meta.crumb}</span>
              </div>
            </button>
          </div>

          <div className="topbar-right">
            <div className="topbar-status">
              <span className="online-dot"></span>
              <span className="online-label">System Online</span>
              <span className="date">
                {new Date().toLocaleDateString('en-IN', {
                  day: '2-digit',
                  month: 'short',
                  year: 'numeric'
                })}
              </span>
            </div>

            <div className="profile-menu-wrap" ref={profileMenuRef}>
              <button
                type="button"
                className="profile-trigger"
                aria-expanded={profileOpen}
                aria-haspopup="menu"
                onClick={() => setProfileOpen(o => !o)}
              >
                <div className="avatar">
                  {(user?.fullName || user?.username || 'U').slice(0, 1).toUpperCase()}
                </div>
                <div className="profile-trigger-meta">
                  <strong>{user?.fullName || user?.username}</strong>
                  <small>{user?.roleName || user?.roleCode}</small>
                </div>
                <ChevronDown size={15} style={{ color: '#64748b', flexShrink: 0 }} />
              </button>

              {profileOpen && (
                <div className="profile-dropdown" role="menu">
                  <div className="profile-dropdown-head">
                    <div className="avatar" style={{ flexShrink: 0 }}>
                      {(user?.fullName || user?.username || 'U').slice(0, 1).toUpperCase()}
                    </div>
                    <div style={{ minWidth: 0 }}>
                      <strong>{user?.fullName || user?.username}</strong>
                      <small>@{user?.username}</small>
                      <span className="profile-role-pill">{user?.roleName || user?.roleCode}</span>
                    </div>
                  </div>
                  <button
                    type="button"
                    role="menuitem"
                    className="profile-menu-item"
                    onClick={() => {
                      setProfileOpen(false);
                      setPwdForm({ currentPassword: '', newPassword: '' });
                      setPwdMsg('');
                      setShowPwdModal(true);
                    }}
                  >
                    <KeyRound size={15} /> Change Password
                  </button>
                  <button
                    type="button"
                    role="menuitem"
                    className="profile-menu-item danger"
                    onClick={() => {
                      setProfileOpen(false);
                      logout();
                    }}
                  >
                    <LogOut size={15} /> Logout
                  </button>
                </div>
              )}
            </div>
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
          {tab !== 'pharmacy' && (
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
                          : tab === 'nursing'
                            ? 'NURSING MANAGEMENT'
                              : tab === 'pharmacy'
                                ? 'CENTRAL PHARMACY'
                                : tab === 'centralstore'
                                  ? 'CENTRAL STORE & INVENTORY'
                                  : tab === 'bloodbank'
                                  ? 'BLOOD CENTRE SERVICES'
                                  : tab === 'radiology'
                                    ? 'RADIOLOGY & IMAGING'
                                    : tab === 'mrd'
                                      ? 'MEDICAL RECORDS DEPARTMENT'
                                      : tab === 'ot'
                                        ? 'OPERATION THEATER'
                                      : 'OUTPATIENT DEPARTMENT'}
              </div>
              <h1>{meta.title}</h1>
              <p>{meta.subtitle}</p>
            </div>
            <div style={{ display: 'flex', flexDirection: 'column', alignItems: 'flex-end', gap: 8, flexShrink: 0 }}>
              <div className="heading-icon">
                {tab === 'old' ? (
                  <UserCheck size={25} />
                ) : tab === 'search' ? (
                  <Search size={25} />
                ) : tab === 'opDashboard' ? (
                  <LayoutDashboard size={25} />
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
                ) : tab === 'doctor' ? (
                  <Stethoscope size={25} />
                ) : tab === 'nursing' ? (
                  <Stethoscope size={25} />
                ) : tab === 'pharmacy' ? (
                  <Pill size={25} />
                ) : tab === 'centralstore' ? (
                  <Warehouse size={25} />
                ) : tab === 'bloodbank' ? (
                  <Droplets size={25} />
                ) : tab === 'radiology' ? (
                  <Scan size={25} />
                ) : tab === 'mrd' ? (
                  <Archive size={25} />
                ) : tab === 'ot' ? (
                  <Scissors size={25} />
                ) : (
                  <UserPlus size={25} />
                )}
              </div>
            </div>
          </div>
          )}

          {(tab === 'register' || tab === 'old' || tab === 'search' || tab === 'opDashboard' || tab === 'reports') && (
            <>
              <div className="tabs">
                {canOpReports && (
                  <button
                    className={tab === 'opDashboard' ? 'selected' : ''}
                    onMouseEnter={() => prefetchModule('opDashboard')}
                    onFocus={() => prefetchModule('opDashboard')}
                    onClick={() => setTab('opDashboard')}
                  >
                    <LayoutDashboard size={16} /> Dashboard
                  </button>
                )}
                {canOpReg && (
                  <>
                    <button className={tab === 'register' ? 'selected' : ''} onClick={() => setTab('register')}>
                      <UserPlus size={16} /> New Registration
                    </button>
                    <button
                      className={tab === 'old' ? 'selected' : ''}
                      onMouseEnter={() => prefetchModule('old')}
                      onFocus={() => prefetchModule('old')}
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
                  <button
                    className={tab === 'reports' ? 'selected' : ''}
                    onMouseEnter={() => prefetchModule('reports')}
                    onFocus={() => prefetchModule('reports')}
                    onClick={() => setTab('reports')}
                  >
                    <BarChart3 size={16} /> Reports
                  </button>
                )}
              </div>
            </>
          )}

          {(tab === 'register' || tab === 'search') && notice && (
            <div ref={noticeRef} className={`notice ${noticeType || (registered ? 'success' : '')}`}>
              <span>{notice}</span>
              <button type="button" className="notice-close" onClick={clearNotice} aria-label="Dismiss message">
                ×
              </button>
            </div>
          )}

          {tab === 'register' && registered && (
            <div className="saved-ticket" style={{ marginTop: 0, marginBottom: 16 }}>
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

          {tab === 'register' && (
            <form
              ref={opFormRef}
              className="card form-card"
              onSubmit={submit}
              onMouseDownCapture={clearErrorOnInteract}
              onFocusCapture={clearErrorOnInteract}
              onChangeCapture={clearErrorOnInteract}
              noValidate
            >
              <div className="form-section">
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
                    <small>UHID</small>
                    <strong>Generated on save</strong>
                  </div>
                  <div>
                    <small>OPID Number</small>
                    <strong>Generated on save</strong>
                  </div>
                  <div>
                    <small>Registration Date &amp; Time</small>
                    <LiveClock />
                  </div>
                </div>
              </div>

              <div className="form-section">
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
                  {control('title', 'Title', TITLE_OPTIONS)}
                  {control('firstName', 'First name')}
                  {control('lastName', 'Last name')}
                  <Field label="Date of birth" error={errorField === 'dateOfBirth'}>
                  <div className="dob-input-wrap">
                    <input
                      type="text"
                      name="dateOfBirth"
                      className="dob-text-input"
                      inputMode="numeric"
                      maxLength={10}
                      placeholder="dd/mm/yyyy"
                      value={form.dateOfBirth}
                      onChange={handleDobChange}
                    />
                    <CalendarDays size={14} className="dob-cal-icon" aria-hidden="true" />
                    <input
                      type="date"
                      tabIndex={-1}
                      max={getTodayIso()}
                      value={parseDdMmYyyyToIso(form.dateOfBirth) || ''}
                      onChange={handleDobPickerChange}
                      onClick={e => {
                        if (typeof e.currentTarget.showPicker === 'function') {
                          try {
                            e.currentTarget.showPicker();
                          } catch {}
                        }
                      }}
                      aria-label="Pick date of birth"
                      title="Pick date from calendar"
                      className="dob-native-overlay"
                    />
                  </div>
                </Field>
                <Field
                  label={
                    formatAgeRange(selectedDept)
                      ? `Age · ${formatAgeRange(selectedDept)}`
                      : 'Age'
                  }
                  error={errorField === 'age'}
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
              <div className="four-col-grid consult-first-row">
                {control('fatherName', getGuardianLabel(form.title))}
                {control('patientType', 'Patient type', patientTypes)}
                {control('maritalStatus', 'Marital Status', [
                  { value: '', label: '-- Select Marital Status --' },
                  'Single',
                  'Married',
                  'Widowed',
                  'Divorced'
                ])}
                {control('religion', 'Religion', [
                  { value: '', label: '-- Select Religion --' },
                  'Hindu',
                  'Muslim',
                  'Christian',
                  'Other',
                  'Prefer not to say'
                ])}
              </div>
              <div className="four-col-grid">
                <Field label="Mobile Number" error={errorField === 'mobileNumber'}>
                  <input
                    type="text"
                    name="mobileNumber"
                    inputMode="numeric"
                    maxLength={10}
                    pattern="[6-9][0-9]{9}"
                    title="10-digit mobile number starting from 6"
                    placeholder="Enter 10-digit Mobile number"
                    value={form.mobileNumber}
                    onChange={e =>
                      setForm(prev => ({
                        ...prev,
                        mobileNumber: sanitizeMobileInput(e.target.value)
                      }))
                    }
                  />
                </Field>
                <Field label="Aadhar ID" error={errorField === 'aadharNumber'}>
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
                </Field>
                <Field label="ABHA ID" error={errorField === 'abhaId'}>
                  <div className="abha-field-wrap">
                    <div className="id-yes-no">
                      {!form.hasAbha && (
                        <button
                          type="button"
                          className="id-choice-btn active"
                          onClick={() => setForm(prev => ({ ...prev, hasAbha: false, abhaId: '' }))}
                        >
                          No
                        </button>
                      )}
                      <button
                        type="button"
                        className={`id-choice-btn ${form.hasAbha ? 'active' : ''}`}
                        title={form.hasAbha ? 'Click to switch back to No' : 'Patient has ABHA ID'}
                        onClick={() =>
                          setForm(prev =>
                            prev.hasAbha ? { ...prev, hasAbha: false, abhaId: '' } : { ...prev, hasAbha: true }
                          )
                        }
                      >
                        Yes
                      </button>
                      {!form.hasAbha && (
                        <a
                          href="https://abha.abdm.gov.in/abha/v3/register"
                          target="_blank"
                          rel="noopener noreferrer"
                          className="id-choice-btn"
                          title="Open ABHA ID Creation Portal"
                          style={{
                            textDecoration: 'none',
                            display: 'inline-flex',
                            alignItems: 'center',
                            gap: 4,
                            borderColor: '#0f766e',
                            color: '#0f766e'
                          }}
                          onClick={() => setForm(prev => ({ ...prev, hasAbha: true }))}
                        >
                          Create <ExternalLink size={11} />
                        </a>
                      )}
                    </div>
                    {form.hasAbha && (
                      <input
                        type="text"
                        name="abhaId"
                        maxLength={32}
                        placeholder="Enter ABHA ID"
                        value={form.abhaId}
                        onChange={update}
                      />
                    )}
                  </div>
                </Field>
                <Field label="MLC" error={errorField === 'mlcNumber'}>
                  <div className="abha-field-wrap">
                    <div className="id-yes-no">
                      <button
                        type="button"
                        className={`id-choice-btn ${!form.mlc ? 'active' : ''}`}
                        onClick={() => setForm(prev => ({ ...prev, mlc: false, mlcNumber: '' }))}
                      >
                        No
                      </button>
                      <button
                        type="button"
                        className={`id-choice-btn ${form.mlc ? 'active' : ''}`}
                        onClick={() => setForm(prev => ({ ...prev, mlc: true }))}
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
                        onChange={update}
                      />
                    )}
                  </div>
                </Field>
              </div>
              </div>

              <div className="form-section">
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
                <Field label="Specialization" required error={errorField === 'specialization'}>
                  <select
                    name="specialization"
                    value={form.specialization}
                    onChange={e => applySpecialization(e.target.value)}
                  >
                    <option value="">
                      {opDepartments.length === 0
                        ? 'Loading specializations...'
                        : '-- Select Specialization --'}
                    </option>
                    {opDepartments.map(dept => (
                      <option key={dept.id} value={dept.name}>
                        {dept.name}
                      </option>
                    ))}
                  </select>
                </Field>
                <Field
                  label="Doctor"
                  required={configuredDoctors.length > 0 || roster.hasDayRoster}
                  error={errorField === 'doctor'}
                >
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
                <Field label="Unit" required error={errorField === 'unitName'}>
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
                <Field label="Fee" error={errorField === 'consultationFee'}>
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
                <Field label="Discount" error={errorField === 'charity'}>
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
              </div>

              <div className="form-section">
              <div className="section-title">
                <div className="section-icon">
                  <Menu size={18} />
                </div>
                <div>
                  <h2>Contact &amp; address</h2>
                  <p>Patient contact and residential information.</p>
                </div>
              </div>
              <div className="form-grid">
                <Field label="Select saved address (search & select)" required wide error={errorField === 'savedAddress'}>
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
                          ? 'Enter min 3 characters to search by locality, village, mandal, district, or pin...'
                          : 'No saved addresses available (create one in Administration -> Address Master)'
                      }
                    />
                    {showAddressSuggestions && hasMinAddressQuery && (
                      <div
                        className="suggestions-list"
                        ref={addressListRef}
                        style={{ maxHeight: addressListMaxHeight, overflowY: 'auto' }}
                      >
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
                <Field label="Remarks / patient background" span2>
                  <textarea
                    name="remarks"
                    rows="2"
                    value={form.remarks}
                    onChange={update}
                    placeholder="Optional notes"
                  />
                </Field>
              </div>
              </div>

              <div className="sticky-form-actions" role="region" aria-label="Registration actions">
                <div className="sticky-actions-meta">
                  <span>
                    {form.firstName || form.lastName
                      ? `Patient: ${[form.title, form.firstName, form.lastName].filter(Boolean).join(' ')}`
                      : 'New OP Registration'}
                    {form.specialization ? ` · ${form.specialization}` : ''}
                  </span>
                </div>
                <div className="sticky-actions-buttons">
                  <button
                    type="button"
                    disabled={busy}
                    className="btn light"
                    onClick={clear}
                  >
                    <RotateCcw size={15} /> Clear
                  </button>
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
              </div>
            </form>
          )}

          <Suspense fallback={<div className="card" style={{ padding: 24 }}>Loading module...</div>}>
            {tab === 'old' && (
              <OldRegistration
                initialPatient={oldPatient}
                opDepartments={opDepartments}
                opDoctorSchedules={opDoctorSchedules}
              />
            )}

            {tab === 'bulk' && <BulkModule opDepartments={opDepartments} />}

            {tab === 'opDashboard' && (
              <OpDashboardScreen
                opDepartments={opDepartments}
                onOpenReports={preset => {
                  setReportsFilterPreset(preset);
                  setTab('reports');
                }}
              />
            )}

            {tab === 'reports' && (
              <Reports
                opDepartments={opDepartments}
                initialFilterPreset={reportsFilterPreset}
                onPresetApplied={() => setReportsFilterPreset(null)}
              />
            )}

            {tab === 'admin' && (
              <AdminModule
                onOpDepartmentsChanged={loadOpDepartments}
                onAddressesChanged={loadSavedAddresses}
              />
            )}

            {tab === 'doctor' && <DoctorModule />}

            {tab === 'ip' && <IpModule />}

            {tab === 'nursing' && <NursingModule />}

            {tab === 'lab' && <LabModule />}

            {tab === 'billing' && <BillingModule />}

            {tab === 'pharmacy' && <PharmacyModule />}

            {tab === 'centralstore' && <CentralStoreModule />}

            {tab === 'bloodbank' && <BloodBankModule />}

            {tab === 'radiology' && <RadiologyModule />}

            {tab === 'mrd' && <MrdModule />}

            {tab === 'ot' && <OtModule />}
          </Suspense>

          {tab === 'search' && (
            <div className="card search-card">
              <h2>Find patient</h2>
              <p>Search using UHID, OPID, patient name or mobile number.</p>
              <form
                className="searchbar"
                onSubmit={search}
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
                  onSelect={p => {
                    setQuery(p.pmrn || formatPatientName(p));
                    setResults([p]);
                    setExpandedPatientId(p.id);
                    setEditingPatient(null);
                    setEditForm(null);
                    setEditNotice('');
                    setNoticeType('');
                    setNotice('');
                  }}
                  placeholder="Enter min 3 characters (UHID, OPID, name, or mobile)..."
                  emptyText="No matching patients found."
                />
                <button className="btn primary">
                  <Search size={16} /> Search
                </button>
              </form>

              {editingPatient && editForm && (
                <form
                  ref={editFormRef}
                  onSubmit={handleSaveEditedPatient}
                  onMouseDownCapture={e => {
                    if (editNotice && isFormFieldInteraction(e)) setEditNotice('');
                  }}
                  onFocusCapture={e => {
                    if (editNotice && isFormFieldInteraction(e)) setEditNotice('');
                  }}
                  onChangeCapture={e => {
                    if (editNotice && isFormFieldInteraction(e)) setEditNotice('');
                  }}
                  className="card"
                  style={{ padding: 20, marginBottom: 18, border: '1.5px solid #0d9488', background: '#f8fafc' }}
                >
                  <div
                    style={{
                      display: 'flex',
                      justifyContent: 'space-between',
                      alignItems: 'center',
                      marginBottom: 14
                    }}
                  >
                    <div>
                      <h3 style={{ margin: 0 }}>
                        Edit Patient Details — UHID: {editingPatient.pmrn}
                      </h3>
                      <small style={{ color: '#64748b' }}>
                        Update demographic, contact, ID, or address information for this patient.
                      </small>
                    </div>
                    <button
                      type="button"
                      className="icon-btn"
                      onClick={() => {
                        setEditingPatient(null);
                        setEditForm(null);
                        setEditNotice('');
                      }}
                      title="Cancel editing"
                    >
                      <X size={16} />
                    </button>
                  </div>

                  {editNotice && (
                    <div className="notice">
                      <span>{editNotice}</span>
                      <button type="button" className="notice-close" onClick={() => setEditNotice('')} aria-label="Dismiss message">
                        ×
                      </button>
                    </div>
                  )}

                  <div className="personal-first-row">
                    <Field label="Title">
                      <select
                        value={editForm.title}
                        onChange={e => handleEditFieldChange('title', e.target.value)}
                      >
                        {TITLE_OPTIONS.map(t => (
                          <option key={t}>{t}</option>
                        ))}
                        {editForm.title && !TITLE_OPTIONS.includes(editForm.title) && (
                          <option key={editForm.title}>{editForm.title}</option>
                        )}
                      </select>
                    </Field>
                    <Field label="First name" required>
                      <input
                        required
                        value={editForm.firstName}
                        onChange={e => handleEditFieldChange('firstName', e.target.value)}
                      />
                    </Field>
                    <Field label="Last name" required>
                      <input
                        required
                        value={editForm.lastName}
                        onChange={e => handleEditFieldChange('lastName', e.target.value)}
                      />
                    </Field>
                    <Field label="Date of birth">
                      <div className="dob-input-wrap">
                        <input
                          type="text"
                          className="dob-text-input"
                          inputMode="numeric"
                          maxLength={10}
                          placeholder="dd/mm/yyyy"
                          value={editForm.dateOfBirth}
                          onChange={handleEditDobChange}
                        />
                        <CalendarDays size={14} className="dob-cal-icon" aria-hidden="true" />
                        <input
                          type="date"
                          tabIndex={-1}
                          max={getTodayIso()}
                          value={parseDdMmYyyyToIso(editForm.dateOfBirth) || ''}
                          onChange={handleEditDobPickerChange}
                          aria-label="Pick date of birth"
                          className="dob-native-overlay"
                        />
                      </div>
                    </Field>
                    <Field label="Age" required>
                      <div className="age-input-group">
                        <input
                          type="number"
                          required
                          min="0"
                          max={editForm.ageUnit === 'M' ? 1500 : editForm.ageUnit === 'D' ? 45000 : 125}
                          value={editForm.age}
                          onChange={e => handleEditFieldChange('age', e.target.value)}
                        />
                        <select
                          value={editForm.ageUnit}
                          onChange={e => handleEditFieldChange('ageUnit', e.target.value)}
                        >
                          <option value="Y">Y</option>
                          <option value="M">M</option>
                          <option value="D">D</option>
                        </select>
                      </div>
                    </Field>
                    <Field label="Gender">
                      <select
                        value={editForm.gender}
                        onChange={e => handleEditFieldChange('gender', e.target.value)}
                      >
                        {['Male', 'Female', 'Other'].map(g => (
                          <option key={g}>{g}</option>
                        ))}
                      </select>
                    </Field>
                  </div>

                  <div className="four-col-grid consult-first-row">
                    <Field label={getGuardianLabel(editForm.title)}>
                      <input
                        value={editForm.fatherName}
                        onChange={e => handleEditFieldChange('fatherName', e.target.value)}
                      />
                    </Field>
                    <Field label="Patient type" required>
                      <select
                        required
                        value={editForm.patientType}
                        onChange={e => handleEditFieldChange('patientType', e.target.value)}
                      >
                        {patientTypes.map(pt => (
                          <option key={pt}>{pt}</option>
                        ))}
                      </select>
                    </Field>
                    <Field label="Marital Status">
                      <select
                        value={editForm.maritalStatus}
                        onChange={e => handleEditFieldChange('maritalStatus', e.target.value)}
                      >
                        {['', 'Single', 'Married', 'Widowed', 'Divorced'].map(m => (
                          <option key={m} value={m}>
                            {m || '-- Select Marital Status --'}
                          </option>
                        ))}
                      </select>
                    </Field>
                    <Field label="Religion">
                      <select
                        value={editForm.religion}
                        onChange={e => handleEditFieldChange('religion', e.target.value)}
                      >
                        {['', 'Hindu', 'Muslim', 'Christian', 'Other', 'Prefer not to say'].map(r => (
                          <option key={r} value={r}>
                            {r || '-- Select Religion --'}
                          </option>
                        ))}
                      </select>
                    </Field>
                  </div>

                  <div className="four-col-grid consult-first-row">
                    <Field label="Mobile Number">
                      <input
                        type="text"
                        inputMode="numeric"
                        maxLength={10}
                        pattern="[6-9][0-9]{9}"
                        title="10-digit mobile number starting from 6"
                        placeholder="Enter 10-digit Mobile number"
                        value={editForm.mobileNumber}
                        onChange={e =>
                          handleEditFieldChange(
                            'mobileNumber',
                            sanitizeMobileInput(e.target.value)
                          )
                        }
                      />
                    </Field>
                    <Field label="Aadhar ID" error={errorField === 'aadharNumber'}>
                      <input
                        type="text"
                        inputMode="numeric"
                        maxLength={12}
                        placeholder="12-digit Aadhar ID"
                        value={editForm.aadharNumber}
                        onChange={e =>
                          handleEditFieldChange(
                            'aadharNumber',
                            e.target.value.replace(/\D/g, '').slice(0, 12)
                          )
                        }
                      />
                    </Field>
                    <Field label="ABHA ID">
                      <div className="abha-field-wrap">
                        <div className="id-yes-no">
                          {!editForm.hasAbha && (
                            <button
                              type="button"
                              className="id-choice-btn active"
                              onClick={() =>
                                setEditForm(prev => ({ ...prev, hasAbha: false, abhaId: '' }))
                              }
                            >
                              No
                            </button>
                          )}
                          <button
                            type="button"
                            className={`id-choice-btn ${editForm.hasAbha ? 'active' : ''}`}
                            title={editForm.hasAbha ? 'Click to switch back to No' : 'Patient has ABHA ID'}
                            onClick={() =>
                              setEditForm(prev =>
                                prev.hasAbha ? { ...prev, hasAbha: false, abhaId: '' } : { ...prev, hasAbha: true }
                              )
                            }
                          >
                            Yes
                          </button>
                          {!editForm.hasAbha && (
                            <a
                              href="https://abha.abdm.gov.in/abha/v3/register"
                              target="_blank"
                              rel="noopener noreferrer"
                              className="id-choice-btn"
                              title="Open ABHA ID Creation Portal"
                              style={{
                                textDecoration: 'none',
                                display: 'inline-flex',
                                alignItems: 'center',
                                gap: 4,
                                borderColor: '#0d9488',
                                color: '#0d9488'
                              }}
                              onClick={() => setEditForm(prev => ({ ...prev, hasAbha: true }))}
                            >
                              Create <ExternalLink size={11} />
                            </a>
                          )}
                        </div>
                        {editForm.hasAbha && (
                          <input
                            type="text"
                            maxLength={32}
                            placeholder="Enter ABHA ID"
                            value={editForm.abhaId}
                            onChange={e => handleEditFieldChange('abhaId', e.target.value)}
                          />
                        )}
                      </div>
                    </Field>
                    <Field label="MLC">
                      <div className="abha-field-wrap">
                        <div className="id-yes-no">
                          <button
                            type="button"
                            className={`id-choice-btn ${!editForm.mlc ? 'active' : ''}`}
                            onClick={() =>
                              setEditForm(prev => ({ ...prev, mlc: false, mlcNumber: '' }))
                            }
                          >
                            No
                          </button>
                          <button
                            type="button"
                            className={`id-choice-btn ${editForm.mlc ? 'active' : ''}`}
                            onClick={() => setEditForm(prev => ({ ...prev, mlc: true }))}
                          >
                            Yes
                          </button>
                        </div>
                        {editForm.mlc && (
                          <input
                            type="text"
                            maxLength={80}
                            placeholder="Enter MLC No."
                            value={editForm.mlcNumber}
                            onChange={e => handleEditFieldChange('mlcNumber', e.target.value)}
                          />
                        )}
                      </div>
                    </Field>
                  </div>

                  <div className="form-grid" style={{ marginBottom: 16 }}>
                    <Field label="Address" required wide>
                      <input
                        required
                        value={editForm.address}
                        onChange={e => handleEditFieldChange('address', e.target.value)}
                      />
                    </Field>
                    <Field label="Locality">
                      <input
                        value={editForm.locality}
                        onChange={e => handleEditFieldChange('locality', e.target.value)}
                      />
                    </Field>
                    <Field label="Village">
                      <input
                        value={editForm.village}
                        onChange={e => handleEditFieldChange('village', e.target.value)}
                      />
                    </Field>
                    <Field label="Mandal">
                      <input
                        value={editForm.mandal}
                        onChange={e => handleEditFieldChange('mandal', e.target.value)}
                      />
                    </Field>
                    <Field label="District">
                      <input
                        value={editForm.district}
                        onChange={e => handleEditFieldChange('district', e.target.value)}
                      />
                    </Field>
                    <Field label="State">
                      <input
                        value={editForm.state}
                        onChange={e => handleEditFieldChange('state', e.target.value)}
                      />
                    </Field>
                    <Field label="Country">
                      <input
                        value={editForm.country}
                        onChange={e => handleEditFieldChange('country', e.target.value)}
                      />
                    </Field>
                    <Field label="Pin">
                      <input
                        value={editForm.pin}
                        onChange={e => handleEditFieldChange('pin', e.target.value)}
                      />
                    </Field>
                    <Field label="Remarks" wide>
                      <input
                        value={editForm.remarks}
                        onChange={e => handleEditFieldChange('remarks', e.target.value)}
                      />
                    </Field>
                  </div>

                  <div className="form-actions">
                    <button
                      type="button"
                      className="btn light"
                      onClick={() => {
                        setEditingPatient(null);
                        setEditForm(null);
                        setEditNotice('');
                      }}
                    >
                      Cancel
                    </button>
                    <button type="submit" className="btn primary" disabled={editBusy}>
                      <Save size={15} /> {editBusy ? 'Saving...' : 'Save Changes'}
                    </button>
                  </div>
                </form>
              )}

              {results.length > 0 ? (
                <>
                <div className="table-wrap">
                  <table>
                    <thead>
                      <tr>
                        <th>UHID / Latest OPID</th>
                        <th>Patient name</th>
                        <th>Age / Gender</th>
                        <th>Doctor</th>
                        <th>OP Visits</th>
                        <th>Actions</th>
                      </tr>
                    </thead>
                    <tbody>
                      {searchResultsPag.pagedItems.map(p => {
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
                                      className="btn light btn-sm"
                                      onClick={() => startEditSearchPatient(p)}
                                    >
                                      <Edit3 size={14} /> Edit
                                    </button>
                                  )}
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
                <PaginationBar {...searchResultsPag.paginationProps} />
                </>
              ) : (
                <div className="empty">No results yet. Enter a search term above.</div>
              )}
            </div>
          )}

          <footer>
            Health Management Information System (HMIS) <span>Logged in as {user.username} ({user.roleCode})</span>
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

      {idleWarningSeconds != null && (
        <div
          style={{
            position: 'fixed',
            inset: 0,
            background: 'rgba(15, 23, 42, 0.6)',
            display: 'grid',
            placeItems: 'center',
            zIndex: 10000,
            padding: 16
          }}
        >
          <div className="card" style={{ width: '100%', maxWidth: 420, padding: 24 }}>
            <h2 style={{ marginTop: 0, marginBottom: 8 }}>Session Timeout Warning</h2>
            <p style={{ fontSize: 14, color: '#475569', marginBottom: 16 }}>
              You have been inactive ({idleTimeoutMinutes} min policy for {user.roleCode}). You will be signed out in{' '}
              <b>{idleWarningSeconds}s</b> to protect patient and billing records.
            </p>
            <div className="form-actions">
              <button type="button" className="btn light" onClick={() => logout('Signed out manually.')}>
                Logout Now
              </button>
              <button type="button" className="btn primary" onClick={stayLoggedIn}>
                Continue Session
              </button>
            </div>
          </div>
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
