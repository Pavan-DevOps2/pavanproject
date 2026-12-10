import React, { useEffect, useMemo, useState } from 'react';
import {
  Activity,
  CheckCircle2,
  ClipboardList,
  FilePlus2,
  FlaskConical,
  PauseCircle,
  Pill,
  PlayCircle,
  Plus,
  RotateCcw,
  Save,
  Search,
  Sparkles,
  Stethoscope,
  Trash2,
  UserCheck
} from 'lucide-react';
import {
  assignModelCaseToSystemPatients,
  createModelCaseSheet,
  deleteModelCaseSheet,
  getModelCaseLabTestTemplate,
  getModelCaseSheetOptions,
  getModelCaseSheets,
  getModelCaseSystemPatients,
  previewModelCaseSheetMatch,
  runModelCaseTillDischargeNow,
  toggleModelCaseSheet,
  updateModelCaseSheet
} from './api';
import PaginationBar, { usePagination } from './PaginationBar';
import { extractErrorMessage } from './opUtils';

const DIET_TYPES = ['NORMAL', 'SOFT', 'LIQUID', 'DIABETIC', 'RENAL', 'LOW_SALT', 'HIGH_PROTEIN', 'NPO'];
const ROUND_TYPES = ['MORNING', 'EVENING', 'NIGHT', 'SPECIALIST', 'EMERGENCY'];
const SEVERITIES = ['STABLE', 'WATCH', 'CRITICAL'];
const SHIFTS = ['MORNING', 'EVENING', 'NIGHT'];
const ROUTES = [
  'ORAL',
  'IV',
  'IM',
  'SC',
  'SL',
  'BUCCAL',
  'TOPICAL',
  'TRANSDERMAL',
  'INH',
  'NEBULIZATION',
  'OPHTHALMIC',
  'OTIC',
  'NASAL',
  'PR',
  'PV',
  'INTRADERMAL'
];
const FREQUENCIES = ['OD', 'BD', 'TID', 'QID', 'HS', 'SOS', 'STAT'];
const DISCHARGE_CONDITIONS = ['IMPROVED', 'STABLE', 'RECOVERED'];
const BLOOD_GROUPS = ['AUTO', 'A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'];
const DEFAULT_BLOOD_COMPONENTS = [
  { code: 'WHOLE_BLOOD', name: 'Whole Blood' },
  { code: 'PRBC', name: 'PRBC (Packed Red Blood Cells)' },
  { code: 'WASHED_RBC', name: 'Washed RBC' },
  { code: 'FFP', name: 'FFP (Fresh Frozen Plasma)' },
  { code: 'PRP', name: 'PRP (Platelet Rich Plasma)' },
  { code: 'PLATELET_RDP', name: 'Platelet Concentrate (RDP)' },
  { code: 'PLATELET_SDP', name: 'Single Donor Platelet (SDP)' },
  { code: 'SINGLE_DONOR_PLASMA', name: 'Single Donor Plasma' },
  { code: 'CRYOPRECIPITATE', name: 'Cryoprecipitate' },
  { code: 'CRYO_POOR_PLASMA', name: 'Cryo Poor Plasma' },
  { code: 'OTHERS', name: 'Others' }
];

function parseBoundsFromRefRange(referenceRange) {
  if (!referenceRange) return { low: null, high: null };
  const m = String(referenceRange).match(/(-?\d+(?:\.\d+)?)\s*(?:-|to|–|—)\s*(-?\d+(?:\.\d+)?)/i);
  if (!m) return { low: null, high: null };
  const low = Number.parseFloat(m[1]);
  const high = Number.parseFloat(m[2]);
  if (Number.isNaN(low) || Number.isNaN(high)) return { low: null, high: null };
  return { low, high };
}

function formatSmartNumber(val, span) {
  if (!Number.isFinite(val)) return '';
  const absSpan = Math.abs(span || 0);
  const decimals = absSpan >= 50 || Math.abs(val) >= 100 ? 0 : absSpan >= 5 ? 1 : 2;
  const rounded = Number(val.toFixed(decimals));
  return String(rounded);
}

function generateResultForFlag(flag, tplParam, fallbackRefRange) {
  if (!flag || flag === 'AUTO') return '';

  const allowedList = tplParam?.allowedOptions
    ? String(tplParam.allowedOptions).split(',').map(s => s.trim()).filter(Boolean)
    : [];

  if (allowedList.length > 0) {
    const normalRe = /negative|non-reactive|normal|clear|absent|nil|no growth|false/i;
    const abnormalRe = /positive|reactive|present|abnormal|high|low|detected|trace|1\+|2\+|3\+|true/i;
    if (flag === 'NORMAL') {
      return allowedList.find(o => normalRe.test(o)) || allowedList[0];
    }
    return (
      allowedList.find(o => abnormalRe.test(o) && !normalRe.test(o)) ||
      allowedList.find(o => !normalRe.test(o)) ||
      allowedList[allowedList.length - 1]
    );
  }

  let low = tplParam?.normalLow != null ? Number(tplParam.normalLow) : null;
  let high = tplParam?.normalHigh != null ? Number(tplParam.normalHigh) : null;
  const critLow = tplParam?.criticalLow != null ? Number(tplParam.criticalLow) : null;
  const critHigh = tplParam?.criticalHigh != null ? Number(tplParam.criticalHigh) : null;

  if (low == null && high == null) {
    const parsed = parseBoundsFromRefRange(tplParam?.referenceRange || fallbackRefRange);
    low = parsed.low;
    high = parsed.high;
  }

  if (low != null || high != null) {
    const span = low != null && high != null ? Math.max(1, high - low) : Math.max(1, (high ?? low ?? 10) * 0.4);
    const effLow = low != null ? low : Math.max(0, high - span);
    const effHigh = high != null ? high : low + span;

    if (flag === 'NORMAL') {
      const mid = effLow + span * (0.35 + Math.random() * 0.3);
      return formatSmartNumber(mid, span);
    }
    if (flag === 'LOW') {
      if (critLow != null && critLow < effLow) {
        const val = critLow + (effLow - critLow) * (0.35 + Math.random() * 0.4);
        return formatSmartNumber(val, span);
      }
      const delta = Math.max(span * 0.25, effLow * 0.2);
      const val = effLow > 0 ? Math.max(0.1, effLow - delta) : effLow - delta;
      return formatSmartNumber(val, span);
    }
    if (flag === 'CRITICAL_LOW') {
      if (critLow != null) {
        const val = critLow > 0 ? Math.max(0.1, critLow * 0.72) : critLow - span * 0.3;
        return formatSmartNumber(val, span);
      }
      const val = effLow > 0 ? Math.max(0.1, effLow * 0.45) : effLow - span * 0.6;
      return formatSmartNumber(val, span);
    }
    if (flag === 'HIGH' || flag === 'ABNORMAL') {
      if (critHigh != null && critHigh > effHigh) {
        const val = effHigh + (critHigh - effHigh) * (0.3 + Math.random() * 0.4);
        return formatSmartNumber(val, span);
      }
      const delta = Math.max(span * 0.3, effHigh * 0.25);
      return formatSmartNumber(effHigh + delta, span);
    }
    if (flag === 'CRITICAL_HIGH') {
      if (critHigh != null) {
        return formatSmartNumber(critHigh * 1.25 + (critHigh === 0 ? span * 0.5 : 0), span);
      }
      return formatSmartNumber(effHigh + Math.max(span * 0.85, effHigh * 0.6), span);
    }
  }

  switch (flag) {
    case 'NORMAL': return 'Normal';
    case 'LOW': return 'Decreased';
    case 'HIGH': return 'Elevated';
    case 'CRITICAL_LOW': return 'Critically Low';
    case 'CRITICAL_HIGH': return 'Critically High';
    default: return 'Abnormal';
  }
}

function emptyCaseSheet(defaultDept = 'General Medicine') {
  return {
    caseSheetCode: '',
    diagnosisName: '',
    icdCode: '',
    specialization: defaultDept,
    admissionType: 'NORMAL',
    active: true,
    maleAllowed: true,
    maleMinAge: 15,
    maleMaxAge: 80,
    femaleAllowed: true,
    femaleMinAge: 15,
    femaleMaxAge: 80,
    minStayDays: 3,
    maxStayDays: 5,
    nursingDiagnosis: '',
    nursingExpectedGoal: '',
    nursingInterventions: '',
    defaultDietType: 'NORMAL',
    tempMinF: '97.6',
    tempMaxF: '99.4',
    pulseMin: 70,
    pulseMax: 96,
    bpSysMin: 110,
    bpSysMax: 132,
    bpDiaMin: 70,
    bpDiaMax: 86,
    spo2Min: 96,
    spo2Max: 99,
    respRateMin: 16,
    respRateMax: 20,
    finalDiagnosis: '',
    hospitalCourseTemplate: '',
    proceduresPerformedSummary: '',
    conditionOnDischarge: 'IMPROVED',
    dischargeMedicationsText: '',
    dietAndActivityAdvice: '',
    followUpInstructions: '',
    followUpDays: 7,
    dayNotes: [
      {
        dayNumber: 1,
        roundType: 'MORNING',
        severityFlag: 'STABLE',
        doctorSubjective: 'Patient admitted with presenting complaints; evaluated and started on inpatient care.',
        doctorObjective: 'Conscious, oriented, vitals recorded.',
        doctorAssessment: '',
        doctorPlanAndAdvice: 'Admit to ward, baseline investigations, start prescribed medications and nursing monitoring.',
        doctorMedicationsSummary: '',
        nursingShift: 'MORNING',
        nursingShiftNote: 'Admission assessment done, IV access secured, vitals recorded, ward orientation given.',
        nursingTaskTitle: 'Admission Nursing Assessment & Vitals',
        nursingTaskCategory: 'ASSESSMENT',
        nursingTaskInstructions: 'Check baseline vitals, height/weight, allergy check, orient patient.'
      }
    ],
    investigations: [],
    treatments: []
  };
}

export default function ModelCaseSheetsScreen({ opDepartments = [] }) {
  const [sheets, setSheets] = useState([]);
  const [options, setOptions] = useState({
    departments: [],
    labTests: [],
    radiologyStudies: [],
    bloodComponents: [],
    wardServices: [],
    medicines: []
  });
  const [searchText, setSearchText] = useState('');
  const [deptFilter, setDeptFilter] = useState('');
  const [editorTab, setEditorTab] = useState('rules');
  const [editingId, setEditingId] = useState(null);
  const [form, setForm] = useState(() => emptyCaseSheet(opDepartments[0]?.name || 'General Medicine'));

  const [matchTest, setMatchTest] = useState({ specialization: '', gender: 'Male', age: 35 });
  const [matchResult, setMatchResult] = useState(null);

  const [labTemplateCache, setLabTemplateCache] = useState({});
  const [activeLabResultIdx, setActiveLabResultIdx] = useState(null);
  const [loadingLabTemplate, setLoadingLabTemplate] = useState(false);

  const [loading, setLoading] = useState(false);
  const [saving, setSaving] = useState(false);
  const [notice, setNotice] = useState({ type: '', text: '' });

  const [systemPatients, setSystemPatients] = useState([]);
  const [loadingSystemPatients, setLoadingSystemPatients] = useState(false);
  const [patientSearch, setPatientSearch] = useState('');
  const [onlyEligiblePatients, setOnlyEligiblePatients] = useState(true);
  const [selectedIpids, setSelectedIpids] = useState([]);
  const [assigningPatients, setAssigningPatients] = useState(false);

  const departments = useMemo(() => {
    if (options.departments.length > 0) return options.departments;
    return opDepartments.map(d => d.name);
  }, [options.departments, opDepartments]);

  const loadData = async () => {
    setLoading(true);
    try {
      const [sheetsRes, optsRes] = await Promise.all([
        getModelCaseSheets(),
        getModelCaseSheetOptions()
      ]);
      setSheets(sheetsRes.data || []);
      if (optsRes.data) {
        setOptions(optsRes.data);
      }
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load model case sheets.') });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, []);

  const filteredSheets = useMemo(() => {
    const q = searchText.trim().toLowerCase();
    return sheets.filter(s => {
      if (deptFilter && s.specialization !== deptFilter) return false;
      if (!q) return true;
      return (
        String(s.diagnosisName || '').toLowerCase().includes(q) ||
        String(s.caseSheetCode || '').toLowerCase().includes(q) ||
        String(s.specialization || '').toLowerCase().includes(q) ||
        String(s.icdCode || '').toLowerCase().includes(q)
      );
    });
  }, [sheets, searchText, deptFilter]);

  const sheetsPag = usePagination(filteredSheets, 10);

  const loadSystemPatients = async caseSheetId => {
    if (!caseSheetId) {
      setSystemPatients([]);
      setSelectedIpids([]);
      return;
    }
    setLoadingSystemPatients(true);
    try {
      const { data } = await getModelCaseSystemPatients(caseSheetId);
      setSystemPatients(data || []);
      setSelectedIpids([]);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load SYSTEM IP patients.') });
    } finally {
      setLoadingSystemPatients(false);
    }
  };

  useEffect(() => {
    if (editorTab === 'assign' && editingId) {
      loadSystemPatients(editingId);
    }
  }, [editorTab, editingId]);

  const filteredSystemPatients = useMemo(() => {
    const q = patientSearch.trim().toLowerCase();
    return systemPatients.filter(p => {
      if (onlyEligiblePatients && !p.eligible) return false;
      if (!q) return true;
      return (
        String(p.ipid || '').toLowerCase().includes(q) ||
        String(p.pmrn || '').toLowerCase().includes(q) ||
        String(p.patientName || '').toLowerCase().includes(q) ||
        String(p.wardName || '').toLowerCase().includes(q) ||
        String(p.specialization || '').toLowerCase().includes(q)
      );
    });
  }, [systemPatients, patientSearch, onlyEligiblePatients]);

  const togglePatientSelection = ipid => {
    setSelectedIpids(prev => (prev.includes(ipid) ? prev.filter(x => x !== ipid) : [...prev, ipid]));
  };

  const selectAllFilteredPatients = () => {
    const next = filteredSystemPatients.map(p => p.ipid);
    setSelectedIpids(next);
  };

  const handleAssignToSystemPatients = async (runTillDischargeNow = false) => {
    if (!editingId) {
      setNotice({ type: 'error', text: 'Save or select a Model Case Sheet first.' });
      return;
    }
    if (selectedIpids.length === 0) {
      setNotice({ type: 'error', text: 'Select at least one SYSTEM IP patient to apply this case sheet.' });
      return;
    }
    setAssigningPatients(true);
    setNotice({ type: '', text: '' });
    try {
      const { data } = await assignModelCaseToSystemPatients(editingId, {
        ipids: selectedIpids,
        runTillDischargeNow
      });
      setNotice({
        type: 'success',
        text: runTillDischargeNow
          ? `Applied "${data.diagnosisName}" (${data.caseSheetCode}) and completed full treatment till discharge for ${data.dischargedCount} SYSTEM patient(s): ${data.dischargedIpids.join(', ')}.`
          : `Applied "${data.diagnosisName}" (${data.caseSheetCode}) to ${data.assignedCount} SYSTEM patient(s). Treatment will run day-by-day automatically till discharge${data.dischargedCount > 0 ? ` (${data.dischargedCount} already due & discharged)` : ''}.`
      });
      await loadSystemPatients(editingId);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to apply case sheet to SYSTEM patients.') });
    } finally {
      setAssigningPatients(false);
    }
  };

  const handleRunSingleTillDischarge = async ipid => {
    setAssigningPatients(true);
    setNotice({ type: '', text: '' });
    try {
      const { data } = await runModelCaseTillDischargeNow(ipid);
      setNotice({
        type: 'success',
        text: `Completed all remaining hospital days and finalized discharge for ${ipid} (${data.caseSheetCode}).`
      });
      if (editingId) {
        await loadSystemPatients(editingId);
      }
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to run case sheet till discharge.') });
    } finally {
      setAssigningPatients(false);
    }
  };

  const selectForEdit = sheet => {
    setActiveLabResultIdx(null);
    setEditingId(sheet.id);
    setForm({
      ...emptyCaseSheet(sheet.specialization),
      ...sheet,
      tempMinF: sheet.tempMinF ?? '97.6',
      tempMaxF: sheet.tempMaxF ?? '99.4',
      dayNotes: Array.isArray(sheet.dayNotes) ? sheet.dayNotes : [],
      investigations: Array.isArray(sheet.investigations) ? sheet.investigations : [],
      treatments: Array.isArray(sheet.treatments) ? sheet.treatments : []
    });
    setNotice({ type: '', text: '' });
  };

  const resetForm = () => {
    setActiveLabResultIdx(null);
    setEditingId(null);
    setSystemPatients([]);
    setSelectedIpids([]);
    setForm(emptyCaseSheet(departments[0] || 'General Medicine'));
    setEditorTab('rules');
    setNotice({ type: '', text: '' });
  };

  const updateField = (field, value) => {
    setForm(prev => ({ ...prev, [field]: value }));
  };

  const addDayNote = () => {
    const nextDay = form.dayNotes.length > 0
      ? Math.max(...form.dayNotes.map(d => Number(d.dayNumber || 1))) + 1
      : 1;
    setForm(prev => ({
      ...prev,
      dayNotes: [
        ...prev.dayNotes,
        {
          dayNumber: nextDay,
          roundType: 'MORNING',
          severityFlag: 'STABLE',
          doctorSubjective: `Day ${nextDay} review: symptoms improving, tolerating oral diet.`,
          doctorObjective: 'Vitals stable, systemic examination satisfactory.',
          doctorAssessment: prev.diagnosisName ? `${prev.diagnosisName} - clinically improving.` : '',
          doctorPlanAndAdvice: 'Continue inpatient treatment plan and nursing care.',
          doctorMedicationsSummary: '',
          nursingShift: 'MORNING',
          nursingShiftNote: `Day ${nextDay} nursing care, vitals, and medications administered as ordered.`,
          nursingTaskTitle: `Day ${nextDay} Ward Monitoring & Care`,
          nursingTaskCategory: 'CARE',
          nursingTaskInstructions: 'Routine shift monitoring and MAR charting.'
        }
      ]
    }));
  };

  const addThreeShiftDayNotes = () => {
    const nextDay = form.dayNotes.length > 0
      ? Math.max(...form.dayNotes.map(d => Number(d.dayNumber || 1))) + 1
      : 1;
    const dx = form.diagnosisName ? `${form.diagnosisName} - ` : '';
    const shifts = [
      { key: 'MORNING', label: 'Morning', time: '08:00' },
      { key: 'EVENING', label: 'Afternoon', time: '14:00' },
      { key: 'NIGHT', label: 'Night', time: '20:00' }
    ];
    setForm(prev => ({
      ...prev,
      dayNotes: [
        ...prev.dayNotes,
        ...shifts.map(sh => ({
          dayNumber: nextDay,
          roundType: sh.key,
          severityFlag: 'STABLE',
          doctorSubjective: `${sh.label} Round (Day ${nextDay}): patient comfortable, symptoms monitored.`,
          doctorObjective: `${sh.label} Exam: vitals stable, systemic examination satisfactory.`,
          doctorAssessment: `${dx}Day ${nextDay} ${sh.label.toLowerCase()} clinical evaluation.`,
          doctorPlanAndAdvice: `Continue inpatient therapy and ${sh.label.toLowerCase()} monitoring.`,
          doctorMedicationsSummary: '',
          nursingShift: sh.key,
          nursingShiftNote: `Day ${nextDay} ${sh.label.toLowerCase()} shift: vitals recorded, ${sh.time} MAR doses administered.`,
          nursingTaskTitle: `Day ${nextDay} ${sh.label} - Nursing Monitoring & MAR`,
          nursingTaskCategory: 'CARE',
          nursingTaskInstructions: `Record ${sh.label.toLowerCase()} vitals and administer ${sh.time} medications.`
        }))
      ]
    }));
  };

  const updateDayNote = (idx, field, value) => {
    setForm(prev => ({
      ...prev,
      dayNotes: prev.dayNotes.map((row, i) => (i === idx ? { ...row, [field]: value } : row))
    }));
  };

  const removeDayNote = idx => {
    setForm(prev => ({
      ...prev,
      dayNotes: prev.dayNotes.filter((_, i) => i !== idx)
    }));
  };

  const addInvestigation = category => {
    const defaultLab = options.labTests[0];
    const defaultRad = options.radiologyStudies[0];
    const bloodOpts = options.bloodComponents?.length ? options.bloodComponents : DEFAULT_BLOOD_COMPONENTS;
    const defaultBlood = bloodOpts[0];
    setForm(prev => ({
      ...prev,
      investigations: [
        ...prev.investigations,
        {
          category,
          labTestId: category === 'LAB' && defaultLab ? defaultLab.id : null,
          radiologyStudyId: category === 'RADIOLOGY' && defaultRad ? defaultRad.id : null,
          bloodComponentType: category === 'BLOOD_CENTER' ? (defaultBlood?.code || 'PRBC') : '',
          bloodGroup: category === 'BLOOD_CENTER' ? 'AUTO' : '',
          bloodUnits: category === 'BLOOD_CENTER' ? 1 : null,
          dayNumber: 1,
          priority: 'ROUTINE',
          clinicalIndication: prev.diagnosisName || 'Diagnostic workup',
          mandatory: true,
          resultValues: [],
          descriptiveFindings: '',
          descriptiveImpression: '',
          cultureOrganism: '',
          cultureColonyCount: '',
          pathologistNote: ''
        }
      ]
    }));
  };

  const updateInvestigation = (idx, patch) => {
    setForm(prev => ({
      ...prev,
      investigations: prev.investigations.map((row, i) => (i === idx ? { ...row, ...patch } : row))
    }));
  };

  const removeInvestigation = idx => {
    if (activeLabResultIdx === idx) setActiveLabResultIdx(null);
    setForm(prev => ({
      ...prev,
      investigations: prev.investigations.filter((_, i) => i !== idx)
    }));
  };

  const hasSavedLabResult = inv => {
    if (!inv || inv.category !== 'LAB') return false;
    const hasParam = Array.isArray(inv.resultValues) && inv.resultValues.some(v => String(v.resultValue || '').trim() !== '');
    return Boolean(
      hasParam ||
      String(inv.descriptiveFindings || '').trim() ||
      String(inv.descriptiveImpression || '').trim() ||
      String(inv.cultureOrganism || '').trim() ||
      String(inv.cultureColonyCount || '').trim() ||
      String(inv.pathologistNote || '').trim()
    );
  };

  const toggleLabResultEditor = async idx => {
    if (activeLabResultIdx === idx) {
      setActiveLabResultIdx(null);
      return;
    }
    const inv = form.investigations[idx];
    if (!inv || inv.category !== 'LAB' || !inv.labTestId) {
      setNotice({ type: 'error', text: 'Select a Lab Test first before entering results.' });
      return;
    }
    setActiveLabResultIdx(idx);
    const testId = Number(inv.labTestId);
    let tpl = labTemplateCache[testId];
    if (!tpl) {
      setLoadingLabTemplate(true);
      try {
        const { data } = await getModelCaseLabTestTemplate(testId);
        tpl = data;
        setLabTemplateCache(prev => ({ ...prev, [testId]: data }));
      } catch (err) {
        setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load lab test parameters.') });
        setLoadingLabTemplate(false);
        return;
      } finally {
        setLoadingLabTemplate(false);
      }
    }
    if (tpl && Array.isArray(tpl.parameters) && tpl.parameters.length > 0) {
      const existingById = new Map((inv.resultValues || []).map(v => [Number(v.parameterId), v]));
      const merged = tpl.parameters.map(p => {
        const prevVal = existingById.get(Number(p.parameterId));
        return {
          parameterId: p.parameterId,
          parameterCode: p.parameterCode,
          parameterName: p.parameterName,
          unit: p.unit || '',
          referenceRange: p.referenceRange || '',
          resultValue: prevVal?.resultValue || '',
          abnormalFlag: prevVal?.abnormalFlag || 'AUTO',
          remarks: prevVal?.remarks || ''
        };
      });
      updateInvestigation(idx, { resultValues: merged });
    }
  };

  const updateLabResultParam = (invIdx, paramId, field, value, tplParam = null) => {
    setForm(prev => ({
      ...prev,
      investigations: prev.investigations.map((row, i) => {
        if (i !== invIdx) return row;
        const nextVals = (row.resultValues || []).map(p => {
          if (Number(p.parameterId) !== Number(paramId)) return p;
          if (field === 'abnormalFlag') {
            const generatedVal = generateResultForFlag(value, tplParam, p.referenceRange);
            return {
              ...p,
              abnormalFlag: value,
              resultValue: generatedVal
            };
          }
          return { ...p, [field]: value };
        });
        return { ...row, resultValues: nextVals };
      })
    }));
  };

  const addTreatment = treatmentType => {
    const defaultMed = options.medicines[0];
    const defaultSvc = options.wardServices[0];
    setForm(prev => ({
      ...prev,
      treatments: [
        ...prev.treatments,
        treatmentType === 'MEDICATION'
          ? {
              treatmentType: 'MEDICATION',
              drugName: defaultMed ? defaultMed.name : '',
              dose: '1 Tab',
              route: 'ORAL',
              frequency: 'BD',
              scheduleTimes: '08:00,20:00',
              durationDays: Number(prev.minStayDays || 3),
              serviceId: null,
              serviceNameSnapshot: '',
              startDay: 1,
              dailyRepeat: false,
              quantity: 1,
              instructions: 'After food'
            }
          : {
              treatmentType: 'SERVICE_PROCEDURE',
              drugName: '',
              dose: '',
              route: '',
              frequency: '',
              scheduleTimes: '',
              durationDays: 1,
              serviceId: defaultSvc ? defaultSvc.id : null,
              serviceNameSnapshot: defaultSvc ? defaultSvc.name : '',
              startDay: 1,
              dailyRepeat: false,
              quantity: 1,
              instructions: 'Perform as per ward protocol'
            }
      ]
    }));
  };

  const updateTreatment = (idx, patch) => {
    setForm(prev => ({
      ...prev,
      treatments: prev.treatments.map((row, i) => (i === idx ? { ...row, ...patch } : row))
    }));
  };

  const removeTreatment = idx => {
    setForm(prev => ({
      ...prev,
      treatments: prev.treatments.filter((_, i) => i !== idx)
    }));
  };

  const handleSave = async e => {
    e.preventDefault();
    if (!form.diagnosisName.trim() || !form.specialization.trim()) {
      setNotice({ type: 'error', text: 'Diagnosis name and department are required.' });
      return;
    }
    setSaving(true);
    setNotice({ type: '', text: '' });
    try {
      const payload = {
        ...form,
        maleMinAge: Number(form.maleMinAge),
        maleMaxAge: Number(form.maleMaxAge),
        femaleMinAge: Number(form.femaleMinAge),
        femaleMaxAge: Number(form.femaleMaxAge),
        minStayDays: Number(form.minStayDays),
        maxStayDays: Number(form.maxStayDays),
        tempMinF: Number(form.tempMinF),
        tempMaxF: Number(form.tempMaxF),
        pulseMin: Number(form.pulseMin),
        pulseMax: Number(form.pulseMax),
        bpSysMin: Number(form.bpSysMin),
        bpSysMax: Number(form.bpSysMax),
        bpDiaMin: Number(form.bpDiaMin),
        bpDiaMax: Number(form.bpDiaMax),
        spo2Min: Number(form.spo2Min),
        spo2Max: Number(form.spo2Max),
        respRateMin: Number(form.respRateMin),
        respRateMax: Number(form.respRateMax),
        followUpDays: Number(form.followUpDays || 7),
        dayNotes: form.dayNotes.map(d => ({ ...d, dayNumber: Number(d.dayNumber || 1) })),
        investigations: form.investigations.map(inv => ({
          ...inv,
          labTestId: inv.category === 'LAB' && inv.labTestId ? Number(inv.labTestId) : null,
          radiologyStudyId: inv.category === 'RADIOLOGY' && inv.radiologyStudyId ? Number(inv.radiologyStudyId) : null,
          bloodComponentType: inv.category === 'BLOOD_CENTER' ? (inv.bloodComponentType || 'PRBC') : null,
          bloodGroup: inv.category === 'BLOOD_CENTER' ? (inv.bloodGroup || 'AUTO') : null,
          bloodUnits: inv.category === 'BLOOD_CENTER' ? Number(inv.bloodUnits || 1) : null,
          dayNumber: Number(inv.dayNumber || 1),
          resultValues: Array.isArray(inv.resultValues)
            ? inv.resultValues.filter(v => String(v.resultValue || '').trim() !== '')
            : []
        })),
        treatments: form.treatments.map(tr => ({
          ...tr,
          serviceId: tr.treatmentType === 'SERVICE_PROCEDURE' && tr.serviceId ? Number(tr.serviceId) : null,
          startDay: Number(tr.startDay || 1),
          durationDays: Number(tr.durationDays || 1),
          quantity: Number(tr.quantity || 1)
        }))
      };

      const res = editingId
        ? await updateModelCaseSheet(editingId, payload)
        : await createModelCaseSheet(payload);
      setNotice({
        type: 'success',
        text: `Model Case Sheet "${res.data.diagnosisName}" (${res.data.caseSheetCode}) ${editingId ? 'updated' : 'created'}.`
      });
      await loadData();
      selectForEdit(res.data);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save model case sheet.') });
    } finally {
      setSaving(false);
    }
  };

  const handleToggle = async sheet => {
    try {
      await toggleModelCaseSheet(sheet.id);
      await loadData();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to toggle status.') });
    }
  };

  const handleDelete = async sheet => {
    if (!window.confirm(`Delete model case sheet "${sheet.diagnosisName}" (${sheet.caseSheetCode})?`)) return;
    try {
      await deleteModelCaseSheet(sheet.id);
      if (editingId === sheet.id) resetForm();
      await loadData();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to delete model case sheet.') });
    }
  };

  const runMatchPreview = async () => {
    try {
      const { data } = await previewModelCaseSheetMatch({
        specialization: matchTest.specialization || undefined,
        gender: matchTest.gender,
        age: Number(matchTest.age || 0)
      });
      setMatchResult(data);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Match preview failed.') });
    }
  };

  return (
    <div style={{ display: 'grid', gap: 16 }}>
      <div className="card">
        <div className="card-header" style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
          <div>
            <h2 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: 8 }}>
              <ClipboardList size={20} color="#0d9488" />
              Model Case Sheets (SYSTEM IP Patients Only)
            </h2>
            <p className="muted" style={{ margin: '4px 0 0' }}>
              Define diagnosis protocols with Male/Female age restrictions, stay duration range, day-wise Doctor &amp; Nursing notes,
              required Lab/Radiology investigations, and FREE (0.00) hospital treatments for SYSTEM-generated IP admissions.
            </p>
          </div>
          <div style={{ display: 'flex', gap: 8 }}>
            <button type="button" className="btn light btn-sm" onClick={resetForm}>
              <FilePlus2 size={14} /> New Case Sheet
            </button>
          </div>
        </div>

        {notice.text && (
          <div className={`notice ${notice.type === 'success' ? 'success' : ''}`} style={{ marginBottom: 14 }}>
            {notice.text}
          </div>
        )}

        <div style={{ display: 'grid', gridTemplateColumns: 'minmax(260px, 340px) 1fr', gap: 16, alignItems: 'start' }}>
          {/* Left: Case Sheet List + Match Tester */}
          <div style={{ display: 'grid', gap: 12 }}>
            <div style={{ border: '1px solid #e2e8f0', borderRadius: 10, padding: 12, background: '#f8fafc' }}>
              <div style={{ display: 'grid', gap: 8, marginBottom: 10 }}>
                <div style={{ position: 'relative' }}>
                  <Search size={14} style={{ position: 'absolute', left: 10, top: 10, color: '#64748b' }} />
                  <input
                    type="text"
                    placeholder="Search diagnosis or code..."
                    value={searchText}
                    onChange={e => setSearchText(e.target.value)}
                    style={{ paddingLeft: 30, width: '100%' }}
                  />
                </div>
                <select value={deptFilter} onChange={e => setDeptFilter(e.target.value)}>
                  <option value="">All Departments ({sheets.length})</option>
                  {departments.map(d => (
                    <option key={d} value={d}>{d}</option>
                  ))}
                </select>
              </div>

              {loading ? (
                <div className="muted" style={{ padding: 12 }}>Loading case sheets...</div>
              ) : filteredSheets.length === 0 ? (
                <div className="empty" style={{ padding: 14 }}>No Model Case Sheets created yet.</div>
              ) : (
                <>
                <div style={{ display: 'grid', gap: 8 }}>
                  {sheetsPag.pagedItems.map(s => (
                    <div
                      key={s.id}
                      onClick={() => selectForEdit(s)}
                      style={{
                        padding: 10,
                        borderRadius: 8,
                        cursor: 'pointer',
                        border: editingId === s.id ? '1.5px solid #0d9488' : '1px solid #cbd5e1',
                        background: editingId === s.id ? '#f0fdfa' : '#fff'
                      }}
                    >
                      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 6 }}>
                        <strong style={{ fontSize: 13 }}>{s.diagnosisName}</strong>
                        <span className={`pill ${s.active ? 'ok' : 'warn'}`} style={{ fontSize: 10 }}>
                          {s.active ? 'ACTIVE' : 'PAUSED'}
                        </span>
                      </div>
                      <div className="muted" style={{ fontSize: 11.5, marginTop: 3 }}>
                        {s.caseSheetCode} · {s.specialization} · {s.minStayDays}–{s.maxStayDays} days
                      </div>
                      <div style={{ fontSize: 11, color: '#475569', marginTop: 3 }}>
                        {s.maleAllowed ? `M: ${s.maleMinAge}–${s.maleMaxAge}y` : 'M: No'} |{' '}
                        {s.femaleAllowed ? `F: ${s.femaleMinAge}–${s.femaleMaxAge}y` : 'F: No'} ·{' '}
                        {s.investigations?.length || 0} Inv · {s.treatments?.length || 0} Rx/Proc
                      </div>
                      <div style={{ display: 'flex', gap: 6, marginTop: 6 }} onClick={e => e.stopPropagation()}>
                        <button type="button" className="badge-btn" onClick={() => handleToggle(s)}>
                          {s.active ? <PauseCircle size={12} /> : <PlayCircle size={12} />} {s.active ? 'Pause' : 'Enable'}
                        </button>
                        <button type="button" className="badge-btn danger" onClick={() => handleDelete(s)}>
                          <Trash2 size={12} /> Delete
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
                <PaginationBar {...sheetsPag.paginationProps} />
                </>
              )}
            </div>

            {/* Admission Rule Tester */}
            <div style={{ border: '1px solid #cbd5e1', borderRadius: 10, padding: 12, background: '#fff' }}>
              <h4 style={{ margin: '0 0 8px', display: 'flex', alignItems: 'center', gap: 6, fontSize: 13 }}>
                <Sparkles size={14} color="#0d9488" /> Admission Eligibility Match Tester
              </h4>
              <div style={{ display: 'grid', gap: 8 }}>
                <select
                  value={matchTest.specialization}
                  onChange={e => setMatchTest(p => ({ ...p, specialization: e.target.value }))}
                >
                  <option value="">Any Department</option>
                  {departments.map(d => (
                    <option key={d} value={d}>{d}</option>
                  ))}
                </select>
                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 8 }}>
                  <select
                    value={matchTest.gender}
                    onChange={e => setMatchTest(p => ({ ...p, gender: e.target.value }))}
                  >
                    <option value="Male">Male</option>
                    <option value="Female">Female</option>
                  </select>
                  <input
                    type="number"
                    min={0}
                    max={125}
                    value={matchTest.age}
                    onChange={e => setMatchTest(p => ({ ...p, age: e.target.value }))}
                    placeholder="Age"
                  />
                </div>
                <button type="button" className="btn outline btn-sm" onClick={runMatchPreview}>
                  Test Matching Case Sheets
                </button>
                {matchResult && (
                  <div style={{ fontSize: 12, background: '#f8fafc', padding: 8, borderRadius: 6 }}>
                    <b>{matchResult.matchCount}</b> matching sheet(s):{' '}
                    {matchResult.matches.map(m => m.diagnosisName).join(', ') || 'None'}
                  </div>
                )}
              </div>
            </div>
          </div>

          {/* Right: Tabbed Form Editor */}
          <form onSubmit={handleSave} style={{ border: '1px solid #cbd5e1', borderRadius: 10, padding: 16, background: '#fff' }}>
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12, flexWrap: 'wrap', gap: 8 }}>
              <h3 style={{ margin: 0 }}>
                {editingId ? `Editing: ${form.diagnosisName || form.caseSheetCode}` : 'Create New Model Case Sheet'}
              </h3>
              <div style={{ display: 'flex', gap: 8 }}>
                <button type="button" className="btn light btn-sm" onClick={resetForm}>
                  <RotateCcw size={13} /> Clear
                </button>
                <button type="submit" className="btn primary btn-sm" disabled={saving}>
                  <Save size={14} /> {saving ? 'Saving...' : editingId ? 'Update Case Sheet' : 'Save Case Sheet'}
                </button>
              </div>
            </div>

            <div className="tabs" style={{ marginBottom: 14 }}>
              <button type="button" className={editorTab === 'rules' ? 'selected' : ''} onClick={() => setEditorTab('rules')}>
                <Activity size={14} /> 1. Diagnosis, Age &amp; Stay
              </button>
              <button type="button" className={editorTab === 'notes' ? 'selected' : ''} onClick={() => setEditorTab('notes')}>
                <Stethoscope size={14} /> 2. Doctor &amp; Nursing Notes ({form.dayNotes.length})
              </button>
              <button type="button" className={editorTab === 'investigations' ? 'selected' : ''} onClick={() => setEditorTab('investigations')}>
                <FlaskConical size={14} /> 3. Investigations ({form.investigations.length})
              </button>
              <button type="button" className={editorTab === 'treatments' ? 'selected' : ''} onClick={() => setEditorTab('treatments')}>
                <Pill size={14} /> 4. Treatments &amp; Discharge ({form.treatments.length})
              </button>
              <button
                type="button"
                className={editorTab === 'assign' ? 'selected' : ''}
                disabled={!editingId}
                title={editingId ? 'Apply this case sheet to active SYSTEM IP patients' : 'Save or select a case sheet first'}
                onClick={() => setEditorTab('assign')}
              >
                <UserCheck size={14} /> 5. Apply to SYSTEM IP Patients
              </button>
            </div>

            {editorTab === 'rules' && (
              <div style={{ display: 'grid', gap: 14 }}>
                <div className="grid-3">
                  <div className="field">
                    <label>Department / Specialization *</label>
                    <select value={form.specialization} onChange={e => updateField('specialization', e.target.value)} required>
                      {departments.map(d => (
                        <option key={d} value={d}>{d}</option>
                      ))}
                    </select>
                  </div>
                  <div className="field">
                    <label>Diagnosis Name *</label>
                    <input
                      type="text"
                      value={form.diagnosisName}
                      onChange={e => updateField('diagnosisName', e.target.value)}
                      placeholder="e.g. Acute Febrile Illness / Dengue"
                      required
                    />
                  </div>
                  <div className="field">
                    <label>Case Sheet Code (auto if blank)</label>
                    <input
                      type="text"
                      value={form.caseSheetCode}
                      onChange={e => updateField('caseSheetCode', e.target.value)}
                      placeholder="e.g. CS-MED-001"
                    />
                  </div>
                </div>

                <div className="grid-4">
                  <div className="field">
                    <label>ICD Code</label>
                    <input type="text" value={form.icdCode || ''} onChange={e => updateField('icdCode', e.target.value)} placeholder="e.g. A90" />
                  </div>
                  <div className="field">
                    <label>Admission Type</label>
                    <select value={form.admissionType} onChange={e => updateField('admissionType', e.target.value)}>
                      <option value="NORMAL">NORMAL</option>
                      <option value="EMERGENCY">EMERGENCY</option>
                    </select>
                  </div>
                  <div className="field">
                    <label>Min Hospitalization (Days) *</label>
                    <input type="number" min={1} max={60} value={form.minStayDays} onChange={e => updateField('minStayDays', e.target.value)} required />
                  </div>
                  <div className="field">
                    <label>Max Hospitalization (Days) *</label>
                    <input type="number" min={1} max={60} value={form.maxStayDays} onChange={e => updateField('maxStayDays', e.target.value)} required />
                  </div>
                </div>

                {/* Gender & Age Restriction Box */}
                <div style={{ display: 'grid', gridTemplateColumns: '1fr 1fr', gap: 12 }}>
                  <div style={{ border: '1px solid #cbd5e1', borderRadius: 8, padding: 12, background: '#f8fafc' }}>
                    <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 600, marginBottom: 8 }}>
                      <input type="checkbox" checked={Boolean(form.maleAllowed)} onChange={e => updateField('maleAllowed', e.target.checked)} />
                      Male Admission Allowed
                    </label>
                    <div className="grid-2">
                      <div className="field">
                        <label>Male Min Age</label>
                        <input type="number" min={0} max={125} disabled={!form.maleAllowed} value={form.maleMinAge} onChange={e => updateField('maleMinAge', e.target.value)} />
                      </div>
                      <div className="field">
                        <label>Male Max Age</label>
                        <input type="number" min={0} max={125} disabled={!form.maleAllowed} value={form.maleMaxAge} onChange={e => updateField('maleMaxAge', e.target.value)} />
                      </div>
                    </div>
                  </div>
                  <div style={{ border: '1px solid #cbd5e1', borderRadius: 8, padding: 12, background: '#f8fafc' }}>
                    <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 600, marginBottom: 8 }}>
                      <input type="checkbox" checked={Boolean(form.femaleAllowed)} onChange={e => updateField('femaleAllowed', e.target.checked)} />
                      Female Admission Allowed
                    </label>
                    <div className="grid-2">
                      <div className="field">
                        <label>Female Min Age</label>
                        <input type="number" min={0} max={125} disabled={!form.femaleAllowed} value={form.femaleMinAge} onChange={e => updateField('femaleMinAge', e.target.value)} />
                      </div>
                      <div className="field">
                        <label>Female Max Age</label>
                        <input type="number" min={0} max={125} disabled={!form.femaleAllowed} value={form.femaleMaxAge} onChange={e => updateField('femaleMaxAge', e.target.value)} />
                      </div>
                    </div>
                  </div>
                </div>

                {/* Nursing Care Plan & Vitals */}
                <div className="grid-2">
                  <div className="field">
                    <label>Nursing Care Plan Diagnosis</label>
                    <input type="text" value={form.nursingDiagnosis || ''} onChange={e => updateField('nursingDiagnosis', e.target.value)} placeholder="e.g. Hyperthermia / Fluid volume deficit" />
                  </div>
                  <div className="field">
                    <label>Default Diet Order</label>
                    <select value={form.defaultDietType} onChange={e => updateField('defaultDietType', e.target.value)}>
                      {DIET_TYPES.map(dt => (
                        <option key={dt} value={dt}>{dt}</option>
                      ))}
                    </select>
                  </div>
                </div>

                <div className="grid-2">
                  <div className="field">
                    <label>Nursing Expected Goal</label>
                    <textarea rows={2} value={form.nursingExpectedGoal || ''} onChange={e => updateField('nursingExpectedGoal', e.target.value)} />
                  </div>
                  <div className="field">
                    <label>Nursing Interventions</label>
                    <textarea rows={2} value={form.nursingInterventions || ''} onChange={e => updateField('nursingInterventions', e.target.value)} />
                  </div>
                </div>

                <div style={{ border: '1px solid #e2e8f0', borderRadius: 8, padding: 12 }}>
                  <strong style={{ display: 'block', marginBottom: 8, fontSize: 13 }}>Baseline Vitals Recording Range</strong>
                  <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(120px, 1fr))', gap: 8 }}>
                    <div className="field"><label>Temp Min (°F)</label><input type="number" step="0.1" value={form.tempMinF} onChange={e => updateField('tempMinF', e.target.value)} /></div>
                    <div className="field"><label>Temp Max (°F)</label><input type="number" step="0.1" value={form.tempMaxF} onChange={e => updateField('tempMaxF', e.target.value)} /></div>
                    <div className="field"><label>Pulse Min</label><input type="number" value={form.pulseMin} onChange={e => updateField('pulseMin', e.target.value)} /></div>
                    <div className="field"><label>Pulse Max</label><input type="number" value={form.pulseMax} onChange={e => updateField('pulseMax', e.target.value)} /></div>
                    <div className="field"><label>BP Sys Min</label><input type="number" value={form.bpSysMin} onChange={e => updateField('bpSysMin', e.target.value)} /></div>
                    <div className="field"><label>BP Sys Max</label><input type="number" value={form.bpSysMax} onChange={e => updateField('bpSysMax', e.target.value)} /></div>
                    <div className="field"><label>SpO2 Min %</label><input type="number" value={form.spo2Min} onChange={e => updateField('spo2Min', e.target.value)} /></div>
                    <div className="field"><label>SpO2 Max %</label><input type="number" value={form.spo2Max} onChange={e => updateField('spo2Max', e.target.value)} /></div>
                  </div>
                </div>
              </div>
            )}

            {editorTab === 'notes' && (
              <div style={{ display: 'grid', gap: 12 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
                  <p className="muted" style={{ margin: 0 }}>
                    Define day-by-day Morning, Afternoon (Evening), and Night Doctor SOAP Notes and Nursing Shift Notes &amp; Tasks.
                  </p>
                  <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                    <button type="button" className="btn outline btn-sm" onClick={addThreeShiftDayNotes}>
                      <Plus size={14} /> Add Morning + Afternoon + Night Day
                    </button>
                    <button type="button" className="btn outline btn-sm" onClick={addDayNote}>
                      <Plus size={14} /> Add Single Shift Note
                    </button>
                  </div>
                </div>

                {form.dayNotes.map((dn, idx) => (
                  <div key={idx} style={{ border: '1px solid #cbd5e1', borderRadius: 8, padding: 12, background: '#f8fafc', display: 'grid', gap: 10 }}>
                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
                      <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
                        <label style={{ fontSize: 12, fontWeight: 600 }}>Day #</label>
                        <input
                          type="number"
                          min={1}
                          max={60}
                          style={{ width: 70 }}
                          value={dn.dayNumber}
                          onChange={e => updateDayNote(idx, 'dayNumber', e.target.value)}
                        />
                        <select value={dn.roundType} onChange={e => updateDayNote(idx, 'roundType', e.target.value)}>
                          {ROUND_TYPES.map(rt => (
                            <option key={rt} value={rt}>{rt === 'EVENING' ? 'EVENING (Afternoon)' : rt}</option>
                          ))}
                        </select>
                        <select value={dn.severityFlag} onChange={e => updateDayNote(idx, 'severityFlag', e.target.value)}>
                          {SEVERITIES.map(sv => <option key={sv} value={sv}>{sv}</option>)}
                        </select>
                      </div>
                      <button type="button" className="badge-btn danger" onClick={() => removeDayNote(idx)}>
                        <Trash2 size={12} /> Remove
                      </button>
                    </div>

                    <div className="grid-2">
                      <div className="field">
                        <label>Doctor Subjective</label>
                        <textarea rows={2} value={dn.doctorSubjective || ''} onChange={e => updateDayNote(idx, 'doctorSubjective', e.target.value)} />
                      </div>
                      <div className="field">
                        <label>Doctor Objective</label>
                        <textarea rows={2} value={dn.doctorObjective || ''} onChange={e => updateDayNote(idx, 'doctorObjective', e.target.value)} />
                      </div>
                      <div className="field">
                        <label>Doctor Assessment</label>
                        <textarea rows={2} value={dn.doctorAssessment || ''} onChange={e => updateDayNote(idx, 'doctorAssessment', e.target.value)} />
                      </div>
                      <div className="field">
                        <label>Doctor Plan &amp; Advice</label>
                        <textarea rows={2} value={dn.doctorPlanAndAdvice || ''} onChange={e => updateDayNote(idx, 'doctorPlanAndAdvice', e.target.value)} />
                      </div>
                    </div>

                    <div className="grid-3">
                      <div className="field">
                        <label>Nursing Shift</label>
                        <select value={dn.nursingShift || 'MORNING'} onChange={e => updateDayNote(idx, 'nursingShift', e.target.value)}>
                          {SHIFTS.map(sh => (
                            <option key={sh} value={sh}>{sh === 'EVENING' ? 'EVENING (Afternoon)' : sh}</option>
                          ))}
                        </select>
                      </div>
                      <div className="field">
                        <label>Nursing Task Title</label>
                        <input type="text" value={dn.nursingTaskTitle || ''} onChange={e => updateDayNote(idx, 'nursingTaskTitle', e.target.value)} />
                      </div>
                      <div className="field">
                        <label>Nursing Shift Note</label>
                        <input type="text" value={dn.nursingShiftNote || ''} onChange={e => updateDayNote(idx, 'nursingShiftNote', e.target.value)} />
                      </div>
                    </div>
                  </div>
                ))}
              </div>
            )}

            {editorTab === 'investigations' && (
              <div style={{ display: 'grid', gap: 12 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
                  <p className="muted" style={{ margin: 0 }}>
                    Required Lab &amp; Radiology investigations recorded automatically as FREE (0.00) verified orders on the configured day.
                  </p>
                  <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                    <button type="button" className="btn outline btn-sm" onClick={() => addInvestigation('LAB')}>
                      <Plus size={14} /> Add Lab Investigation
                    </button>
                    <button type="button" className="btn outline btn-sm" onClick={() => addInvestigation('RADIOLOGY')}>
                      <Plus size={14} /> Add Radiology Study
                    </button>
                    <button type="button" className="btn outline btn-sm" onClick={() => addInvestigation('BLOOD_CENTER')}>
                      <Plus size={14} /> Add Blood Centre
                    </button>
                  </div>
                </div>

                {form.investigations.length === 0 ? (
                  <div className="empty">No investigations configured yet. Add Lab, Radiology, or Blood Centre items above.</div>
                ) : (
                  <table className="table">
                    <thead>
                      <tr>
                        <th>Category</th>
                        <th>Test / Study / Blood Component</th>
                        <th style={{ width: 70 }}>Day #</th>
                        <th style={{ width: 105 }}>Priority</th>
                        <th>Indication</th>
                        <th style={{ width: 165 }}>Result / Units</th>
                        <th style={{ width: 65 }}>Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {form.investigations.map((inv, idx) => {
                        const tpl = inv.category === 'LAB' && inv.labTestId ? labTemplateCache[Number(inv.labTestId)] : null;
                        const isEditingResult = activeLabResultIdx === idx;
                        const customSaved = hasSavedLabResult(inv);
                        const bloodOpts = options.bloodComponents?.length ? options.bloodComponents : DEFAULT_BLOOD_COMPONENTS;
                        return (
                          <React.Fragment key={idx}>
                            <tr>
                              <td><span className="pill">{inv.category === 'BLOOD_CENTER' ? 'BLOOD CENTRE' : inv.category}</span></td>
                              <td>
                                {inv.category === 'LAB' ? (
                                  <select
                                    value={inv.labTestId || ''}
                                    onChange={e => {
                                      if (activeLabResultIdx === idx) setActiveLabResultIdx(null);
                                      updateInvestigation(idx, {
                                        labTestId: e.target.value,
                                        resultValues: [],
                                        descriptiveFindings: '',
                                        descriptiveImpression: '',
                                        cultureOrganism: '',
                                        cultureColonyCount: '',
                                        pathologistNote: ''
                                      });
                                    }}
                                  >
                                    <option value="">Select Lab Test...</option>
                                    {options.labTests.map(t => (
                                      <option key={t.id} value={t.id}>{t.name} ({t.code})</option>
                                    ))}
                                  </select>
                                ) : inv.category === 'RADIOLOGY' ? (
                                  <select
                                    value={inv.radiologyStudyId || ''}
                                    onChange={e => updateInvestigation(idx, { radiologyStudyId: e.target.value })}
                                  >
                                    <option value="">Select Radiology Study...</option>
                                    {options.radiologyStudies.map(st => (
                                      <option key={st.id} value={st.id}>{st.name} ({st.code})</option>
                                    ))}
                                  </select>
                                ) : (
                                  <select
                                    value={inv.bloodComponentType || 'PRBC'}
                                    onChange={e => updateInvestigation(idx, { bloodComponentType: e.target.value })}
                                  >
                                    {bloodOpts.map(bc => (
                                      <option key={bc.code} value={bc.code}>{bc.name}</option>
                                    ))}
                                  </select>
                                )}
                              </td>
                              <td>
                                <input
                                  type="number"
                                  min={1}
                                  max={60}
                                  value={inv.dayNumber}
                                  onChange={e => updateInvestigation(idx, { dayNumber: e.target.value })}
                                />
                              </td>
                              <td>
                                <select value={inv.priority} onChange={e => updateInvestigation(idx, { priority: e.target.value })}>
                                  <option value="ROUTINE">ROUTINE</option>
                                  <option value="STAT">STAT</option>
                                </select>
                              </td>
                              <td>
                                <input
                                  type="text"
                                  value={inv.clinicalIndication || ''}
                                  onChange={e => updateInvestigation(idx, { clinicalIndication: e.target.value })}
                                />
                              </td>
                              <td>
                                {inv.category === 'LAB' ? (
                                  <button
                                    type="button"
                                    className={`badge-btn ${customSaved ? 'ok' : ''}`}
                                    onClick={() => toggleLabResultEditor(idx)}
                                    title="Enter diagnosis-based lab result values"
                                  >
                                    {isEditingResult
                                      ? 'Close Editor'
                                      : customSaved
                                        ? 'Edit Result (Saved)'
                                        : 'Enter Result'}
                                  </button>
                                ) : inv.category === 'BLOOD_CENTER' ? (
                                  <div style={{ display: 'flex', gap: 4, alignItems: 'center' }}>
                                    <input
                                      type="number"
                                      min={1}
                                      max={10}
                                      style={{ width: 52 }}
                                      title="Units"
                                      value={inv.bloodUnits || 1}
                                      onChange={e => updateInvestigation(idx, { bloodUnits: e.target.value })}
                                    />
                                    <select
                                      style={{ width: 78 }}
                                      title="Blood Group"
                                      value={inv.bloodGroup || 'AUTO'}
                                      onChange={e => updateInvestigation(idx, { bloodGroup: e.target.value })}
                                    >
                                      {BLOOD_GROUPS.map(bg => (
                                        <option key={bg} value={bg}>{bg}</option>
                                      ))}
                                    </select>
                                  </div>
                                ) : (
                                  <span className="muted" style={{ fontSize: 11.5 }}>Auto Normal</span>
                                )}
                              </td>
                              <td>
                                <button type="button" className="badge-btn danger" onClick={() => removeInvestigation(idx)}>
                                  <Trash2 size={12} />
                                </button>
                              </td>
                            </tr>
                            {isEditingResult && inv.category === 'LAB' && (
                              <tr>
                                <td colSpan={7} style={{ background: '#f8fafc', padding: 12 }}>
                                  <div style={{ display: 'grid', gap: 10 }}>
                                    <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center' }}>
                                      <strong style={{ fontSize: 13 }}>
                                        Enter Diagnosis Lab Result{tpl ? `: ${tpl.testName} (${tpl.testType})` : ''}
                                      </strong>
                                      <span className="muted" style={{ fontSize: 11.5 }}>
                                        Blank parameters auto-fill with normal values; click &ldquo;Save Case Sheet&rdquo; above to persist.
                                      </span>
                                    </div>
                                    {loadingLabTemplate && !tpl ? (
                                      <div className="muted">Loading test parameters...</div>
                                    ) : tpl?.testType === 'CULTURE' ? (
                                      <div className="grid-3">
                                        <div className="field">
                                          <label>Isolated Organism</label>
                                          <input
                                            type="text"
                                            value={inv.cultureOrganism || ''}
                                            onChange={e => updateInvestigation(idx, { cultureOrganism: e.target.value })}
                                            placeholder="e.g. Escherichia coli"
                                          />
                                        </div>
                                        <div className="field">
                                          <label>Colony Count</label>
                                          <input
                                            type="text"
                                            value={inv.cultureColonyCount || ''}
                                            onChange={e => updateInvestigation(idx, { cultureColonyCount: e.target.value })}
                                            placeholder="e.g. > 100,000 CFU/mL"
                                          />
                                        </div>
                                        <div className="field">
                                          <label>Pathologist Note</label>
                                          <input
                                            type="text"
                                            value={inv.pathologistNote || ''}
                                            onChange={e => updateInvestigation(idx, { pathologistNote: e.target.value })}
                                          />
                                        </div>
                                      </div>
                                    ) : tpl?.testType === 'DESCRIPTIVE' ? (
                                      <div style={{ display: 'grid', gap: 8 }}>
                                        <div className="grid-2">
                                          <div className="field">
                                            <label>Descriptive Findings</label>
                                            <textarea
                                              rows={2}
                                              value={inv.descriptiveFindings || ''}
                                              onChange={e => updateInvestigation(idx, { descriptiveFindings: e.target.value })}
                                            />
                                          </div>
                                          <div className="field">
                                            <label>Impression</label>
                                            <textarea
                                              rows={2}
                                              value={inv.descriptiveImpression || ''}
                                              onChange={e => updateInvestigation(idx, { descriptiveImpression: e.target.value })}
                                            />
                                          </div>
                                        </div>
                                        <div className="field">
                                          <label>Pathologist Note</label>
                                          <input
                                            type="text"
                                            value={inv.pathologistNote || ''}
                                            onChange={e => updateInvestigation(idx, { pathologistNote: e.target.value })}
                                          />
                                        </div>
                                      </div>
                                    ) : (
                                      <div style={{ display: 'grid', gap: 8 }}>
                                        {Array.isArray(inv.resultValues) && inv.resultValues.length > 0 ? (
                                          <table className="table" style={{ background: '#fff' }}>
                                            <thead>
                                              <tr>
                                                <th>Parameter</th>
                                                <th>Unit</th>
                                                <th>Ref Range</th>
                                                <th>Result Value</th>
                                                <th style={{ width: 130 }}>Flag</th>
                                                <th>Remarks</th>
                                              </tr>
                                            </thead>
                                            <tbody>
                                              {inv.resultValues.map(pv => {
                                                const tplParam = (tpl?.parameters || []).find(
                                                  tp => Number(tp.parameterId) === Number(pv.parameterId)
                                                );
                                                const allowedList = tplParam?.allowedOptions
                                                  ? tplParam.allowedOptions.split(',').map(s => s.trim()).filter(Boolean)
                                                  : [];
                                                return (
                                                  <tr key={pv.parameterId}>
                                                    <td><strong>{pv.parameterName}</strong></td>
                                                    <td>{pv.unit || '—'}</td>
                                                    <td>{pv.referenceRange || '—'}</td>
                                                    <td>
                                                      {allowedList.length > 0 ? (
                                                        <select
                                                          value={pv.resultValue || ''}
                                                          onChange={e => updateLabResultParam(idx, pv.parameterId, 'resultValue', e.target.value)}
                                                        >
                                                          <option value="">(Auto Normal)</option>
                                                          {allowedList.map(opt => (
                                                            <option key={opt} value={opt}>{opt}</option>
                                                          ))}
                                                        </select>
                                                      ) : (
                                                        <input
                                                          type="text"
                                                          value={pv.resultValue || ''}
                                                          onChange={e => updateLabResultParam(idx, pv.parameterId, 'resultValue', e.target.value)}
                                                          placeholder="Auto Normal"
                                                        />
                                                      )}
                                                    </td>
                                                    <td>
                                                      <select
                                                        value={pv.abnormalFlag || 'AUTO'}
                                                        onChange={e => updateLabResultParam(idx, pv.parameterId, 'abnormalFlag', e.target.value, tplParam)}
                                                      >
                                                        <option value="AUTO">AUTO</option>
                                                        <option value="NORMAL">NORMAL</option>
                                                        <option value="LOW">LOW</option>
                                                        <option value="HIGH">HIGH</option>
                                                        <option value="CRITICAL_LOW">CRITICAL_LOW</option>
                                                        <option value="CRITICAL_HIGH">CRITICAL_HIGH</option>
                                                        <option value="ABNORMAL">ABNORMAL</option>
                                                      </select>
                                                    </td>
                                                    <td>
                                                      <input
                                                        type="text"
                                                        value={pv.remarks || ''}
                                                        onChange={e => updateLabResultParam(idx, pv.parameterId, 'remarks', e.target.value)}
                                                        placeholder="Optional note"
                                                      />
                                                    </td>
                                                  </tr>
                                                );
                                              })}
                                            </tbody>
                                          </table>
                                        ) : (
                                          <div className="muted">No active parameters mapped for this lab test.</div>
                                        )}
                                        <div className="field">
                                          <label>Pathologist Note</label>
                                          <input
                                            type="text"
                                            value={inv.pathologistNote || ''}
                                            onChange={e => updateInvestigation(idx, { pathologistNote: e.target.value })}
                                            placeholder="e.g. Correlate with acute febrile profile"
                                          />
                                        </div>
                                      </div>
                                    )}
                                  </div>
                                </td>
                              </tr>
                            )}
                          </React.Fragment>
                        );
                      })}
                    </tbody>
                  </table>
                )}
              </div>
            )}

            {editorTab === 'treatments' && (
              <div style={{ display: 'grid', gap: 16 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
                  <p className="muted" style={{ margin: 0 }}>
                    Medications create MAR orders &amp; daily GIVEN logs; Procedures create Ward Service Orders (all FREE 0.00).
                  </p>
                  <div style={{ display: 'flex', gap: 8 }}>
                    <button type="button" className="btn outline btn-sm" onClick={() => addTreatment('MEDICATION')}>
                      <Plus size={14} /> Add Medication
                    </button>
                    <button type="button" className="btn outline btn-sm" onClick={() => addTreatment('SERVICE_PROCEDURE')}>
                      <Plus size={14} /> Add Procedure / Treatment
                    </button>
                  </div>
                </div>

                {form.treatments.length > 0 && (
                  <div style={{ display: 'grid', gap: 8 }}>
                    {form.treatments.map((tr, idx) => (
                      <div key={idx} style={{ border: '1px solid #cbd5e1', borderRadius: 8, padding: 10, background: '#f8fafc' }}>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 8 }}>
                          <span className="pill ok">{tr.treatmentType}</span>
                          <button type="button" className="badge-btn danger" onClick={() => removeTreatment(idx)}>
                            <Trash2 size={12} /> Remove
                          </button>
                        </div>

                        {tr.treatmentType === 'MEDICATION' ? (
                          <div style={{ display: 'grid', gridTemplateColumns: '2fr 1fr 1fr 1fr 1fr 1fr', gap: 8 }}>
                            <div className="field">
                              <label>Drug Name *</label>
                              <input
                                type="text"
                                list="cmcs-med-list"
                                value={tr.drugName || ''}
                                onChange={e => updateTreatment(idx, { drugName: e.target.value })}
                                placeholder="e.g. Paracetamol 500mg"
                              />
                            </div>
                            <div className="field">
                              <label>Dose</label>
                              <input type="text" value={tr.dose || ''} onChange={e => updateTreatment(idx, { dose: e.target.value })} />
                            </div>
                            <div className="field">
                              <label>Route</label>
                              <select value={tr.route || 'ORAL'} onChange={e => updateTreatment(idx, { route: e.target.value })}>
                                {ROUTES.map(rt => <option key={rt} value={rt}>{rt}</option>)}
                              </select>
                            </div>
                            <div className="field">
                              <label>Freq</label>
                              <select value={tr.frequency || 'BD'} onChange={e => updateTreatment(idx, { frequency: e.target.value })}>
                                {FREQUENCIES.map(fr => <option key={fr} value={fr}>{fr}</option>)}
                              </select>
                            </div>
                            <div className="field">
                              <label>Start Day</label>
                              <input type="number" min={1} max={60} value={tr.startDay} onChange={e => updateTreatment(idx, { startDay: e.target.value })} />
                            </div>
                            <div className="field">
                              <label>Days</label>
                              <input type="number" min={1} max={60} value={tr.durationDays} onChange={e => updateTreatment(idx, { durationDays: e.target.value })} />
                            </div>
                          </div>
                        ) : (
                          <div style={{ display: 'grid', gridTemplateColumns: '2fr 1fr 1fr 1fr 2fr', gap: 8, alignItems: 'end' }}>
                            <div className="field">
                              <label>Ward Service / Procedure</label>
                              <select
                                value={tr.serviceId || ''}
                                onChange={e => {
                                  const match = options.wardServices.find(s => String(s.id) === e.target.value);
                                  updateTreatment(idx, {
                                    serviceId: e.target.value || null,
                                    serviceNameSnapshot: match ? match.name : tr.serviceNameSnapshot
                                  });
                                }}
                              >
                                <option value="">Custom Procedure Name...</option>
                                {options.wardServices.map(s => (
                                  <option key={s.id} value={s.id}>{s.name} ({s.code})</option>
                                ))}
                              </select>
                            </div>
                            <div className="field">
                              <label>Day #</label>
                              <input type="number" min={1} max={60} value={tr.startDay} onChange={e => updateTreatment(idx, { startDay: e.target.value })} />
                            </div>
                            <div className="field">
                              <label>Qty</label>
                              <input type="number" min={1} max={50} value={tr.quantity} onChange={e => updateTreatment(idx, { quantity: e.target.value })} />
                            </div>
                            <label style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12, paddingBottom: 8 }}>
                              <input
                                type="checkbox"
                                checked={Boolean(tr.dailyRepeat)}
                                onChange={e => updateTreatment(idx, { dailyRepeat: e.target.checked })}
                              />
                              Daily Repeat
                            </label>
                            <div className="field">
                              <label>Notes / Custom Name</label>
                              <input
                                type="text"
                                value={tr.serviceId ? (tr.instructions || '') : (tr.serviceNameSnapshot || '')}
                                onChange={e => updateTreatment(idx, tr.serviceId ? { instructions: e.target.value } : { serviceNameSnapshot: e.target.value })}
                              />
                            </div>
                          </div>
                        )}
                      </div>
                    ))}
                  </div>
                )}

                <datalist id="cmcs-med-list">
                  {options.medicines.map(m => (
                    <option key={m.id} value={m.name} />
                  ))}
                </datalist>

                <div style={{ borderTop: '1px solid #e2e8f0', paddingTop: 14, display: 'grid', gap: 10 }}>
                  <h4 style={{ margin: 0, display: 'flex', alignItems: 'center', gap: 6 }}>
                    <CheckCircle2 size={16} color="#0d9488" /> Discharge Summary Template
                  </h4>
                  <div className="grid-3">
                    <div className="field">
                      <label>Final Diagnosis</label>
                      <input type="text" value={form.finalDiagnosis || ''} onChange={e => updateField('finalDiagnosis', e.target.value)} placeholder="Defaults to Admission Diagnosis" />
                    </div>
                    <div className="field">
                      <label>Condition on Discharge</label>
                      <select value={form.conditionOnDischarge} onChange={e => updateField('conditionOnDischarge', e.target.value)}>
                        {DISCHARGE_CONDITIONS.map(c => <option key={c} value={c}>{c}</option>)}
                      </select>
                    </div>
                    <div className="field">
                      <label>Follow-Up After (Days)</label>
                      <input type="number" min={1} max={90} value={form.followUpDays} onChange={e => updateField('followUpDays', e.target.value)} />
                    </div>
                  </div>
                  <div className="grid-2">
                    <div className="field">
                      <label>Hospital Course Template</label>
                      <textarea rows={3} value={form.hospitalCourseTemplate || ''} onChange={e => updateField('hospitalCourseTemplate', e.target.value)} />
                    </div>
                    <div className="field">
                      <label>Procedures Performed Summary</label>
                      <textarea rows={3} value={form.proceduresPerformedSummary || ''} onChange={e => updateField('proceduresPerformedSummary', e.target.value)} />
                    </div>
                    <div className="field">
                      <label>Discharge Medications Text</label>
                      <textarea rows={2} value={form.dischargeMedicationsText || ''} onChange={e => updateField('dischargeMedicationsText', e.target.value)} />
                    </div>
                    <div className="field">
                      <label>Diet, Activity &amp; Follow-Up Instructions</label>
                      <textarea rows={2} value={form.followUpInstructions || ''} onChange={e => updateField('followUpInstructions', e.target.value)} />
                    </div>
                  </div>
                </div>
              </div>
            )}

            {editorTab === 'assign' && (
              <div style={{ display: 'grid', gap: 12 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
                  <div>
                    <h4 style={{ margin: 0 }}>Apply &ldquo;{form.diagnosisName}&rdquo; ({form.caseSheetCode}) to SYSTEM IP Patients</h4>
                    <p className="muted" style={{ margin: '4px 0 0', fontSize: 12 }}>
                      Once assigned, this protocol runs automatically day-by-day (notes, vitals, investigations, MAR) until expected discharge,
                      or you can complete the full course till discharge immediately.
                    </p>
                  </div>
                  <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                    <button
                      type="button"
                      className="btn outline btn-sm"
                      disabled={assigningPatients || selectedIpids.length === 0}
                      onClick={() => handleAssignToSystemPatients(false)}
                    >
                      <PlayCircle size={14} /> Assign (Run Auto Till Discharge) ({selectedIpids.length})
                    </button>
                    <button
                      type="button"
                      className="btn primary btn-sm"
                      disabled={assigningPatients || selectedIpids.length === 0}
                      onClick={() => handleAssignToSystemPatients(true)}
                    >
                      <CheckCircle2 size={14} /> Assign &amp; Complete Till Discharge Now ({selectedIpids.length})
                    </button>
                  </div>
                </div>

                <div style={{ display: 'flex', gap: 10, alignItems: 'center', flexWrap: 'wrap' }}>
                  <input
                    type="text"
                    placeholder="Search SYSTEM IPID, UHID, name, ward..."
                    value={patientSearch}
                    onChange={e => setPatientSearch(e.target.value)}
                    style={{ maxWidth: 280 }}
                  />
                  <label style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 12.5 }}>
                    <input
                      type="checkbox"
                      checked={onlyEligiblePatients}
                      onChange={e => setOnlyEligiblePatients(e.target.checked)}
                    />
                    Show only eligible ({form.specialization})
                  </label>
                  <button type="button" className="btn light btn-sm" onClick={selectAllFilteredPatients}>
                    Select All ({filteredSystemPatients.length})
                  </button>
                  <button type="button" className="btn light btn-sm" onClick={() => setSelectedIpids([])}>
                    Clear Selection
                  </button>
                  <button type="button" className="btn light btn-sm" onClick={() => editingId && loadSystemPatients(editingId)}>
                    <RotateCcw size={13} /> Refresh
                  </button>
                </div>

                {loadingSystemPatients ? (
                  <div className="muted">Loading active SYSTEM IP admissions...</div>
                ) : filteredSystemPatients.length === 0 ? (
                  <div className="empty">
                    No active SYSTEM IP patients match this filter. Uncheck &ldquo;Show only eligible&rdquo; or admit Bulk/System IP patients first.
                  </div>
                ) : (
                  <table className="table">
                    <thead>
                      <tr>
                        <th style={{ width: 34 }} />
                        <th>IPID / UHID</th>
                        <th>Patient</th>
                        <th>Department / Ward</th>
                        <th>Admitted</th>
                        <th>Current Case Sheet &amp; Progress</th>
                        <th>Eligibility</th>
                        <th>Action</th>
                      </tr>
                    </thead>
                    <tbody>
                      {filteredSystemPatients.map(p => {
                        const checked = selectedIpids.includes(p.ipid);
                        const isThisSheet = Number(p.currentCaseSheetId) === Number(editingId);
                        return (
                          <tr key={p.ipid}>
                            <td>
                              <input
                                type="checkbox"
                                checked={checked}
                                onChange={() => togglePatientSelection(p.ipid)}
                              />
                            </td>
                            <td>
                              <b>{p.ipid}</b>
                              <div className="muted"><small>{p.pmrn}</small></div>
                            </td>
                            <td>
                              {p.patientName}
                              <div className="muted"><small>{p.age ?? '-'}y / {p.gender || '-'}</small></div>
                            </td>
                            <td>
                              {p.specialization}
                              <div className="muted"><small>{p.wardName} / {p.bedNumber}</small></div>
                            </td>
                            <td><small>{p.admitDateTime ? String(p.admitDateTime).replace('T', ' ').slice(0, 16) : '-'}</small></td>
                            <td>
                              {p.currentCaseSheetId ? (
                                <div>
                                  <span className={`pill ${isThisSheet ? 'ok' : ''}`} style={{ fontSize: 10.5 }}>
                                    {p.currentCaseSheetCode || 'ASSIGNED'}
                                  </span>{' '}
                                  <small>{p.currentDiagnosis || ''}</small>
                                  <div className="muted">
                                    <small>
                                      Day {p.lastCaseDayApplied ?? 0}/{p.plannedStayDays ?? '-'}
                                      {p.expectedDischargeAt ? ` · Due ${String(p.expectedDischargeAt).replace('T', ' ').slice(0, 10)}` : ''}
                                    </small>
                                  </div>
                                </div>
                              ) : (
                                <span className="muted"><small>Not Assigned</small></span>
                              )}
                            </td>
                            <td>
                              <span className={`pill ${p.eligible ? 'ok' : 'warn'}`} style={{ fontSize: 10 }}>
                                {p.eligibilityReason}
                              </span>
                            </td>
                            <td>
                              {p.currentCaseSheetId && (
                                <button
                                  type="button"
                                  className="badge-btn"
                                  disabled={assigningPatients}
                                  onClick={() => handleRunSingleTillDischarge(p.ipid)}
                                  title="Execute all remaining days and discharge this patient now"
                                >
                                  Run Till Discharge
                                </button>
                              )}
                            </td>
                          </tr>
                        );
                      })}
                    </tbody>
                  </table>
                )}
              </div>
            )}
          </form>
        </div>
      </div>
    </div>
  );
}
