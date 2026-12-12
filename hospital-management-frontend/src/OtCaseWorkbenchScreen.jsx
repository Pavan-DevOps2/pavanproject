import React, { useEffect, useMemo, useRef, useState } from 'react';
import {
  Activity,
  ClipboardCheck,
  FileText,
  HeartPulse,
  Pill,
  Printer,
  Receipt,
  RefreshCw,
  ShieldCheck,
  Stethoscope
} from 'lucide-react';
import {
  addOtConsumable,
  getLabTests,
  getOpDepartments,
  getOtCaseDetail,
  getOtCases,
  getPharmacyMedicines,
  getPharmacyStoreMedicineOptions,
  postOtBilling,
  saveOtAnesthesiaRecord,
  saveOtOperativeNote,
  saveOtPacAssessment,
  saveOtPacuRecovery,
  saveOtPreopClearance,
  saveOtWhoChecklist
} from './api';
import { useAuth } from './AuthContext';
import SuggestionSelectInput from './SuggestionSelectInput';
import { extractErrorMessage, formatMoney, getTodayIso, scrollElementIntoView } from './opUtils';

const AIRWAY_PRESETS = ['ETT', 'LMA', 'MASK', 'TRACHEOSTOMY', 'NONE_REGIONAL'];

const INITIAL_PAC_FORM = {
  asaGrade: 'ASA_I', mallampatiGrade: 'I', weightKg: '', heightCm: '',
  bpSystolic: '', bpDiastolic: '', pulseBpm: '', spo2Pct: '99', respiratoryRate: '',
  airwayNotes: '', comorbidities: '', currentMedications: '',
  allergiesVerified: true, allergyDetails: '', npoHours: '8',
  plannedAnesthesia: 'GA', preMedicationOrders: '', fitnessStatus: 'PENDING', highRiskNotes: ''
};

const INITIAL_PREOP_FORM = {
  surgicalConsentSigned: false, anesthesiaConsentSigned: false,
  highRiskConsentSigned: false, bloodConsentSigned: false,
  consentSignatory: '', consentRelation: 'Self', consentWitness: '',
  siteMarked: false, siteMarkedBy: '', npoVerified: false, skinPrepDone: false,
  jewelryDenturesRemoved: false, idBandVerified: false, ivAccessPatent: false,
  preOpAntibioticGiven: false, preOpAntibioticName: '',
  labCleared: false, radiologyCleared: false, bloodReserved: false, billingCleared: false,
  remarks: ''
};

const INITIAL_WHO_FORM = {
  signInCompleted: false, signInIdentityConsentConfirmed: false, signInSiteMarkedConfirmed: false,
  signInAnesthesiaMachineChecked: false, signInPulseOximeterOn: false, signInAllergyChecked: false,
  signInAirwayRiskChecked: false, signInBloodLossRiskChecked: false,
  timeOutCompleted: false, timeOutTeamIntroduced: false, timeOutPatientSiteConfirmed: false,
  timeOutCriticalEventsReviewed: false, timeOutAntibioticWithin60Min: false,
  timeOutImagingDisplayed: false, timeOutCssdSterilityVerified: false,
  signOutCompleted: false, signOutProcedureRecorded: false, signOutEquipmentIssuesChecked: false,
  signOutRecoveryConcernsReviewed: false, signOutSpecimensLabeled: false,
  spongeCountInitial: 10, spongeCountAdded: 0, spongeCountFinal: 10,
  instrumentCountInitial: 20, instrumentCountAdded: 0, instrumentCountFinal: 20,
  needleCountInitial: 4, needleCountAdded: 0, needleCountFinal: 4,
  countReconciled: false, countDiscrepancyNotes: ''
};

const INITIAL_ANESTH_FORM = {
  anesthesiaType: 'GA', anesthetistName: '',
  calledFromWardAt: '', holdingArrivedAt: '', wheelInAt: '', inductionAt: '',
  intubationAt: '', incisionAt: '', closureAt: '', extubationAt: '', wheelOutAt: '',
  airwayDevice: 'ETT', airwayDeviceOther: '', ettSize: '7.5',
  inductionAgents: '', maintenanceAgents: '', regionalBlockDetails: '',
  ivFluidsMl: 500, estimatedBloodLossMl: 50, urineOutputMl: 100,
  bloodUnitsTransfused: 0, intraOpDrugsNotes: '', intraOpComplications: '', signRecord: false
};

const INITIAL_OP_NOTE_FORM = {
  preOpDiagnosis: '', postOpDiagnosis: '', procedurePerformed: '',
  surgeonName: '', assistantName: '', scrubNurseName: '', circulatingNurseName: '',
  incisionType: '', intraOpFindings: '', operativeSteps: '', closureDetails: '',
  drainsPlaced: '', specimensSent: '', histopathLabTestId: '',
  intraOpComplications: '', postOpInstructions: '', signNote: false
};

const INITIAL_PACU_FORM = {
  pacuBed: 'PACU-1',
  pacuActivityScore: 2, pacuActivityMode: 'PRESET', pacuActivityOther: '',
  pacuRespirationScore: 2, pacuRespirationMode: 'PRESET', pacuRespirationOther: '',
  pacuCirculationScore: 2,
  pacuConsciousnessScore: 2, pacuConsciousnessMode: 'PRESET', pacuConsciousnessOther: '',
  pacuSpo2Score: 2, pacuPainVas: 2,
  pacuVitalsNotes: '', pacuPonv: false, pacuDischargeStatus: 'IN_PACU',
  pushPostOpOrders: false, npoPostOp: true, postOpDietType: 'NPO',
  postOpAnalgesicDrug: 'Inj Paracetamol', postOpAnalgesicDose: '1 gm',
  postOpAnalgesicRoute: 'IV', postOpAnalgesicFreq: 'TID',
  postOpDrainLineType: '', postOpDrainSite: ''
};

const WHO_SIGN_IN_KEYS = [
  'signInIdentityConsentConfirmed',
  'signInSiteMarkedConfirmed',
  'signInAnesthesiaMachineChecked',
  'signInPulseOximeterOn',
  'signInAllergyChecked',
  'signInAirwayRiskChecked',
  'signInBloodLossRiskChecked'
];

const WHO_TIME_OUT_KEYS = [
  'timeOutTeamIntroduced',
  'timeOutPatientSiteConfirmed',
  'timeOutCriticalEventsReviewed',
  'timeOutAntibioticWithin60Min',
  'timeOutImagingDisplayed',
  'timeOutCssdSterilityVerified'
];

const WHO_SIGN_OUT_KEYS = [
  'signOutProcedureRecorded',
  'signOutSpecimensLabeled',
  'signOutEquipmentIssuesChecked',
  'signOutRecoveryConcernsReviewed'
];

function toDtInput(val) {
  if (!val) return '';
  return String(val).slice(0, 16);
}

function nowLocalInput() {
  const d = new Date();
  const pad = n => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

function todayMinDatetime() {
  return `${getTodayIso()}T00:00`;
}

function appendMedicineText(existingText, med) {
  if (!med) return existingText || '';
  const name = String(med.name || med.medicineName || '').trim();
  if (!name) return existingText || '';
  const strength = String(med.strength || '').trim();
  const unit = String(med.unitName || '').trim();
  const label = [name, strength, unit && !name.toUpperCase().includes(unit.toUpperCase()) ? `(${unit})` : '']
    .filter(Boolean)
    .join(' ');
  const current = String(existingText || '').trim();
  if (!current) return label;
  if (current.toLowerCase().includes(name.toLowerCase())) return current;
  return `${current}, ${label}`;
}

export default function OtCaseWorkbenchScreen({ initialCaseId = null }) {
  const { hasAnyPermission } = useAuth();
  const canPac = hasAnyPermission('OT_PREOP_PAC', 'OT_ANESTHESIA');
  const canPreop = hasAnyPermission('OT_PREOP_PAC', 'NURSING_CARE', 'OT_INTRAOP_NURSE');
  const canWho = hasAnyPermission('OT_INTRAOP_NURSE', 'OT_ANESTHESIA', 'OT_SURGEON_NOTES');
  const canAnesth = hasAnyPermission('OT_ANESTHESIA', 'OT_INTRAOP_NURSE');
  const canSurgeon = hasAnyPermission('OT_SURGEON_NOTES', 'DOCTOR_WORKBENCH');
  const canConsumables = hasAnyPermission('OT_INTRAOP_NURSE', 'OT_ANESTHESIA', 'PHARMACY_DISPENSE');
  const canBilling = hasAnyPermission('OT_SCHEDULE', 'OT_INTRAOP_NURSE', 'BILLING_IP', 'BILLING_OP');

  const topRef = useRef(null);
  const noticeRef = useRef(null);
  const subTabRef = useRef(null);

  const [caseList, setCaseList] = useState([]);
  const [selectedId, setSelectedId] = useState(initialCaseId ? String(initialCaseId) : '');
  const [detail, setDetail] = useState(null);
  const [subTab, setSubTab] = useState('pac');
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState(null);

  const [medicines, setMedicines] = useState([]);
  const [labTests, setLabTests] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [pacMedSearch, setPacMedSearch] = useState('');
  const [anesthMedSearch, setAnesthMedSearch] = useState('');

  const [pacForm, setPacForm] = useState(INITIAL_PAC_FORM);

  const [preopForm, setPreopForm] = useState(INITIAL_PREOP_FORM);

  const [whoForm, setWhoForm] = useState(INITIAL_WHO_FORM);

  const [anesthForm, setAnesthForm] = useState(INITIAL_ANESTH_FORM);
  const [initialAnesthTimestamps, setInitialAnesthTimestamps] = useState({});
  const [vitalsRows, setVitalsRows] = useState([]);
  const [newVital, setNewVital] = useState({ time: '', hr: '78', bp: '120/80', spo2: '99', etco2: '35', temp: '98.4' });

  const [opNoteForm, setOpNoteForm] = useState(INITIAL_OP_NOTE_FORM);

  const [pacuForm, setPacuForm] = useState(INITIAL_PACU_FORM);

  const [consForm, setConsForm] = useState({
    itemType: 'CONSUMABLE', medicineId: '', itemCode: '', itemName: '',
    lotSerialNo: '', udiCode: '', manufacturer: '', quantity: 1, unitPrice: '0',
    deductPharmacyStock: false, remarks: ''
  });

  const [billForm, setBillForm] = useState({
    billingMode: 'PACKAGE', overridePackageAmount: '', surgeonFee: '', assistantFee: '',
    anesthetistFee: '', otRoomFee: '', discountAmount: '0', paymentMode: 'CASH'
  });

  const sortedMedicines = useMemo(
    () =>
      [...medicines].sort((a, b) => {
        const aQty = Number(a.totalAvailableQty || 0);
        const bQty = Number(b.totalAvailableQty || 0);
        if ((aQty > 0) !== (bQty > 0)) return bQty > 0 ? 1 : -1;
        return String(a.name || '').localeCompare(String(b.name || ''));
      }),
    [medicines]
  );

  const doctorOptions = useMemo(() => {
    const map = new Map();
    (departments || []).forEach(dept => {
      (dept.doctors || []).forEach(doc => {
        const name = String(doc || '').trim();
        if (!name) return;
        const key = name.toLowerCase();
        if (!map.has(key)) {
          map.set(key, { name, department: dept.name || '' });
        } else if (dept.name && !map.get(key).department.includes(dept.name)) {
          map.get(key).department += `, ${dept.name}`;
        }
      });
    });
    return Array.from(map.values()).sort((a, b) => a.name.localeCompare(b.name));
  }, [departments]);

  const selectSubTab = nextTab => {
    setSubTab(nextTab);
    setTimeout(() => scrollElementIntoView(subTabRef.current, 'start'), 40);
  };

  useEffect(() => {
    if (notice) scrollElementIntoView(noticeRef.current, 'center');
  }, [notice]);

  useEffect(() => {
    if (initialCaseId) setSelectedId(String(initialCaseId));
  }, [initialCaseId]);

  const loadCasesAndRefs = async () => {
    try {
      const [cRes, mRes, lRes, dRes] = await Promise.all([
        getOtCases({ page: 0, size: 100 }),
        getPharmacyMedicines({ activeOnly: true }).catch(() =>
          getPharmacyStoreMedicineOptions().catch(() => ({ data: [] }))
        ),
        getLabTests({ active: true, size: 100 }).catch(() => ({ data: { content: [] } })),
        getOpDepartments(false).catch(() => ({ data: [] }))
      ]);
      const list = cRes.data?.content || [];
      setCaseList(list);
      setMedicines(Array.isArray(mRes.data) ? mRes.data : (mRes.data?.content || []));
      setLabTests(lRes.data?.content || (Array.isArray(lRes.data) ? lRes.data : []));
      setDepartments(Array.isArray(dRes.data) ? dRes.data : []);
      if (!selectedId && list.length > 0) {
        setSelectedId(String(list[0].id));
      }
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load OT cases.') });
    }
  };

  useEffect(() => {
    loadCasesAndRefs();
  }, []);

  const hydrateDetail = d => {
    setDetail(d);
    const s = d.summary;
    if (d.pac) {
      setPacForm({
        asaGrade: d.pac.asaGrade || 'ASA_I',
        mallampatiGrade: d.pac.mallampatiGrade || 'I',
        weightKg: d.pac.weightKg || '',
        heightCm: d.pac.heightCm || '',
        bpSystolic: d.pac.bpSystolic ?? '',
        bpDiastolic: d.pac.bpDiastolic ?? '',
        pulseBpm: d.pac.pulseBpm ?? '',
        spo2Pct: d.pac.spo2Pct ?? '99',
        respiratoryRate: d.pac.respiratoryRate ?? '',
        airwayNotes: d.pac.airwayNotes || '',
        comorbidities: d.pac.comorbidities || '',
        currentMedications: d.pac.currentMedications || '',
        allergiesVerified: Boolean(d.pac.allergiesVerified),
        allergyDetails: d.pac.allergyDetails || d.readiness?.drugAllergies || '',
        npoHours: d.pac.npoHours ?? '8',
        plannedAnesthesia: d.pac.plannedAnesthesia || 'GA',
        preMedicationOrders: d.pac.preMedicationOrders || '',
        fitnessStatus: d.pac.fitnessStatus || 'PENDING',
        highRiskNotes: d.pac.highRiskNotes || ''
      });
    } else {
      setPacForm({
        ...INITIAL_PAC_FORM,
        allergyDetails: d.readiness?.drugAllergies || ''
      });
    }

    if (d.preopClearance) {
      setPreopForm({
        surgicalConsentSigned: Boolean(d.preopClearance.surgicalConsentSigned),
        anesthesiaConsentSigned: Boolean(d.preopClearance.anesthesiaConsentSigned),
        highRiskConsentSigned: Boolean(d.preopClearance.highRiskConsentSigned),
        bloodConsentSigned: Boolean(d.preopClearance.bloodConsentSigned),
        consentSignatory: d.preopClearance.consentSignatory || '',
        consentRelation: d.preopClearance.consentRelation || 'Self',
        consentWitness: d.preopClearance.consentWitness || '',
        siteMarked: Boolean(d.preopClearance.siteMarked),
        siteMarkedBy: d.preopClearance.siteMarkedBy || '',
        npoVerified: Boolean(d.preopClearance.npoVerified),
        skinPrepDone: Boolean(d.preopClearance.skinPrepDone),
        jewelryDenturesRemoved: Boolean(d.preopClearance.jewelryDenturesRemoved),
        idBandVerified: Boolean(d.preopClearance.idBandVerified),
        ivAccessPatent: Boolean(d.preopClearance.ivAccessPatent),
        preOpAntibioticGiven: Boolean(d.preopClearance.preOpAntibioticGiven),
        preOpAntibioticName: d.preopClearance.preOpAntibioticName || '',
        labCleared: Boolean(d.preopClearance.labCleared),
        radiologyCleared: Boolean(d.preopClearance.radiologyCleared),
        bloodReserved: Boolean(d.preopClearance.bloodReserved),
        billingCleared: Boolean(d.preopClearance.billingCleared),
        remarks: d.preopClearance.remarks || ''
      });
    } else {
      setPreopForm(INITIAL_PREOP_FORM);
    }

    if (d.whoChecklist) {
      setWhoForm({
        ...INITIAL_WHO_FORM,
        ...d.whoChecklist,
        countDiscrepancyNotes: d.whoChecklist.countDiscrepancyNotes || ''
      });
    } else {
      setWhoForm(INITIAL_WHO_FORM);
    }

    if (d.anesthesiaRecord) {
      const a = d.anesthesiaRecord;
      const rawAirway = String(a.airwayDevice || 'ETT').trim();
      const isPresetAirway = AIRWAY_PRESETS.includes(rawAirway);
      const timestamps = {
        calledFromWardAt: toDtInput(a.calledFromWardAt),
        holdingArrivedAt: toDtInput(a.holdingArrivedAt),
        wheelInAt: toDtInput(a.wheelInAt),
        inductionAt: toDtInput(a.inductionAt),
        intubationAt: toDtInput(a.intubationAt),
        incisionAt: toDtInput(a.incisionAt),
        closureAt: toDtInput(a.closureAt),
        extubationAt: toDtInput(a.extubationAt),
        wheelOutAt: toDtInput(a.wheelOutAt)
      };
      setInitialAnesthTimestamps(timestamps);
      setAnesthForm({
        anesthesiaType: a.anesthesiaType || 'GA',
        anesthetistName: a.anesthetistName || s.anesthetist || '',
        ...timestamps,
        airwayDevice: isPresetAirway ? rawAirway : 'OTHERS',
        airwayDeviceOther: isPresetAirway ? '' : (rawAirway === 'OTHERS' ? '' : rawAirway),
        ettSize: a.ettSize || '7.5',
        inductionAgents: a.inductionAgents || '',
        maintenanceAgents: a.maintenanceAgents || '',
        regionalBlockDetails: a.regionalBlockDetails || '',
        ivFluidsMl: a.ivFluidsMl ?? 0,
        estimatedBloodLossMl: a.estimatedBloodLossMl ?? 0,
        urineOutputMl: a.urineOutputMl ?? 0,
        bloodUnitsTransfused: a.bloodUnitsTransfused ?? 0,
        intraOpDrugsNotes: a.intraOpDrugsNotes || '',
        intraOpComplications: a.intraOpComplications || '',
        signRecord: Boolean(a.anesthetistSignedAt)
      });
      try {
        setVitalsRows(a.vitalsTimelineJson ? JSON.parse(a.vitalsTimelineJson) : []);
      } catch {
        setVitalsRows([]);
      }
    } else {
      setAnesthForm({
        ...INITIAL_ANESTH_FORM,
        anesthetistName: s.anesthetist || ''
      });
      setInitialAnesthTimestamps({});
      setVitalsRows([]);
    }

    if (d.operativeNote) {
      const n = d.operativeNote;
      setOpNoteForm({
        preOpDiagnosis: n.preOpDiagnosis || d.preOpDiagnosis || '',
        postOpDiagnosis: n.postOpDiagnosis || '',
        procedurePerformed: n.procedurePerformed || s.procedureName || '',
        surgeonName: n.surgeonName || s.primarySurgeon || '',
        assistantName: n.assistantName || s.assistantSurgeon || '',
        scrubNurseName: n.scrubNurseName || s.scrubNurse || '',
        circulatingNurseName: n.circulatingNurseName || s.circulatingNurse || '',
        incisionType: n.incisionType || '',
        intraOpFindings: n.intraOpFindings || '',
        operativeSteps: n.operativeSteps || '',
        closureDetails: n.closureDetails || '',
        drainsPlaced: n.drainsPlaced || '',
        specimensSent: n.specimensSent || '',
        histopathLabTestId: '',
        intraOpComplications: n.intraOpComplications || '',
        postOpInstructions: n.postOpInstructions || '',
        signNote: Boolean(n.surgeonSignedAt)
      });
      setPacuForm(pf => ({
        ...pf,
        pacuBed: n.pacuBed || 'PACU-1',
        pacuActivityScore: n.pacuActivityScore ?? 2,
        pacuActivityMode: n.pacuActivityOther ? 'OTHERS' : 'PRESET',
        pacuActivityOther: n.pacuActivityOther || '',
        pacuRespirationScore: n.pacuRespirationScore ?? 2,
        pacuRespirationMode: n.pacuRespirationOther ? 'OTHERS' : 'PRESET',
        pacuRespirationOther: n.pacuRespirationOther || '',
        pacuCirculationScore: n.pacuCirculationScore ?? 2,
        pacuConsciousnessScore: n.pacuConsciousnessScore ?? 2,
        pacuConsciousnessMode: n.pacuConsciousnessOther ? 'OTHERS' : 'PRESET',
        pacuConsciousnessOther: n.pacuConsciousnessOther || '',
        pacuSpo2Score: n.pacuSpo2Score ?? 2,
        pacuPainVas: n.pacuPainVas ?? 2,
        pacuVitalsNotes: n.pacuVitalsNotes || '',
        pacuPonv: Boolean(n.pacuPonv),
        pacuDischargeStatus: n.pacuDischargeStatus || 'IN_PACU'
      }));
    } else {
      setOpNoteForm({
        ...INITIAL_OP_NOTE_FORM,
        preOpDiagnosis: d.preOpDiagnosis || '',
        procedurePerformed: s.procedureName || '',
        surgeonName: s.primarySurgeon || '',
        assistantName: s.assistantSurgeon || '',
        scrubNurseName: s.scrubNurse || '',
        circulatingNurseName: s.circulatingNurse || ''
      });
      setPacuForm(INITIAL_PACU_FORM);
    }

    setBillForm(bf => ({
      ...bf,
      billingMode: s.billingMode || 'PACKAGE'
    }));
  };

  const loadDetail = async (id = selectedId) => {
    if (!id) {
      setDetail(null);
      setPacForm(INITIAL_PAC_FORM);
      setPreopForm(INITIAL_PREOP_FORM);
      setWhoForm(INITIAL_WHO_FORM);
      setAnesthForm(INITIAL_ANESTH_FORM);
      setInitialAnesthTimestamps({});
      setVitalsRows([]);
      setOpNoteForm(INITIAL_OP_NOTE_FORM);
      setPacuForm(INITIAL_PACU_FORM);
      return;
    }
    try {
      const { data } = await getOtCaseDetail(id);
      hydrateDetail(data);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load OT case details.') });
    }
  };

  useEffect(() => {
    loadDetail(selectedId);
  }, [selectedId]);

  const toggleWhoPhase = (phaseCompletedKey, phaseItemKeys, checked) => {
    setWhoForm(prev => {
      const next = { ...prev, [phaseCompletedKey]: checked };
      phaseItemKeys.forEach(k => {
        next[k] = checked;
      });
      return next;
    });
  };

  const toggleWhoItem = (phaseCompletedKey, phaseItemKeys, itemKey, checked) => {
    setWhoForm(prev => {
      const next = { ...prev, [itemKey]: checked };
      next[phaseCompletedKey] = phaseItemKeys.every(k => Boolean(next[k]));
      return next;
    });
  };

  const handlePainVasChange = raw => {
    if (raw === '') {
      setPacuForm(f => ({ ...f, pacuPainVas: '' }));
      return;
    }
    const parsed = Number.parseInt(String(raw), 10);
    if (Number.isNaN(parsed)) return;
    const clamped = Math.max(0, Math.min(10, parsed));
    setPacuForm(f => ({ ...f, pacuPainVas: clamped }));
  };

  const printConsentForm = () => {
    if (!detail) return;
    const s = detail.summary;
    const win = window.open('', '_blank', 'width=820,height=900');
    if (!win) return;
    win.opener = null;
    const doc = win.document;
    doc.title = 'Informed Surgical & Anesthesia Consent';

    const style = doc.createElement('style');
    style.textContent = '@page{size:A4 portrait;margin:14mm}body{font-family:Arial,sans-serif;padding:28px;line-height:1.5;color:#111}h2{margin:0 0 4px}table{width:100%;border-collapse:collapse;margin:14px 0}td,th{border:1px solid #ccc;padding:8px;font-size:13px}.sig{display:flex;justify-content:space-between;margin-top:46px}.sig div{width:30%;border-top:1px solid #333;padding-top:6px;font-size:12px}';
    doc.head.append(style);

    const body = doc.body;
    const text = (tag, value) => {
      const element = doc.createElement(tag);
      element.textContent = String(value ?? '');
      return element;
    };
    const appendLabelValue = (row, label, value) => {
      const labelCell = doc.createElement('td');
      labelCell.append(text('b', label));
      row.append(labelCell, text('td', value));
    };
    const heading = text('h2', 'INFORMED SURGICAL & ANESTHESIA CONSENT');
    const caseLine = doc.createElement('div');
    caseLine.append('OT Case: ', text('b', s.otCaseNo), ` · Date: ${s.scheduledDate || '-'}`);
    const table = doc.createElement('table');
    const rows = [
      [
        ['Patient Name', `${s.patientName} (${s.age || '-'} ${s.ageUnit || ''} / ${s.gender || '-'})`],
        ['UHID / IPID', `${s.pmrn} / ${s.ipid || s.opid || '-'}`]
      ],
      [
        ['Planned Procedure', `${s.procedureName} (Side: ${s.laterality})`],
        ['Primary Surgeon', s.primarySurgeon]
      ],
      [
        ['Anesthetist', s.anesthetist || '-'],
        ['Pre-Op Diagnosis', detail.preOpDiagnosis || '-']
      ]
    ];
    rows.forEach(values => {
      const row = doc.createElement('tr');
      values.forEach(([label, value]) => appendLabelValue(row, label, value));
      table.append(row);
    });

    const consent = doc.createElement('p');
    consent.append(
      'I, ',
      text('b', preopForm.consentSignatory || s.patientName),
      ` (${preopForm.consentRelation || 'Self/Guardian'}), confirm that the nature, indications, alternatives, expected benefits, and potential risks (including bleeding, infection, reaction to anesthesia, or unforeseen complications) of the above procedure and anesthesia have been explained to me in a language I understand.`
    );
    const consentDetails = text(
      'p',
      'I hereby give consent for the performance of the procedure, administration of anesthesia, blood/blood product transfusion (if required), and histopathological examination of any removed tissue/specimens.'
    );
    const signatures = doc.createElement('div');
    signatures.className = 'sig';
    signatures.append(
      text('div', 'Patient / Authorized Signatory'),
      text('div', `Witness: ${preopForm.consentWitness || '________________'}`),
      text('div', 'Surgeon / Anesthetist Signature')
    );
    body.replaceChildren(heading, caseLine, table, consent, consentDetails, signatures);
    win.setTimeout(() => win.print(), 250);
  };

  const s = detail?.summary;
  const r = detail?.readiness;
  const aldreteTotal =
    Number(pacuForm.pacuActivityScore || 0) +
    Number(pacuForm.pacuRespirationScore || 0) +
    Number(pacuForm.pacuCirculationScore || 0) +
    Number(pacuForm.pacuConsciousnessScore || 0) +
    Number(pacuForm.pacuSpo2Score || 0);

  const totalInputMl = Number(anesthForm.ivFluidsMl || 0);
  const totalOutputMl = Number(anesthForm.estimatedBloodLossMl || 0) + Number(anesthForm.urineOutputMl || 0);

  return (
    <div ref={topRef} className="old-reg-stack">
      <div className="card form-card">
        <div className="section-heading-row" style={{ marginBottom: 12 }}>
          <div>
            <h2 style={{ margin: 0 }}>OT Clinical &amp; Intra-Op Workbench</h2>
            <p style={{ margin: 0 }}>Manage PAC, Consents, WHO Safety Checklist, Anesthesia Flowsheet, Operative Notes, PACU &amp; Billing.</p>
          </div>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <select
              value={selectedId}
              onChange={e => {
                setSelectedId(e.target.value);
                scrollElementIntoView(topRef.current, 'start');
              }}
              style={{ minWidth: 320, padding: '8px 10px', borderRadius: 8, border: '1px solid #cbd5e1' }}
            >
              <option value="">-- Select OT Case --</option>
              {caseList.map(c => (
                <option key={c.id} value={c.id}>
                  {c.otCaseNo} · {c.patientName} · {c.procedureName} [{c.status}]
                </option>
              ))}
            </select>
            <button type="button" className="btn outline btn-sm" onClick={() => loadDetail()}>
              <RefreshCw size={14} />
            </button>
          </div>
        </div>

        {notice && (
          <div ref={noticeRef} className={`notice ${notice.type === 'error' ? 'error' : 'success'}`} style={{ marginBottom: 12 }}>
            <span>{notice.text}</span>
            <button type="button" className="notice-close" onClick={() => setNotice(null)}>×</button>
          </div>
        )}

        {s && (
          <>
            <div className="id-row id-row-5" style={{ marginBottom: 12 }}>
              <div>
                <small>OT Case / Status</small>
                <strong>{s.otCaseNo} · {s.status}</strong>
              </div>
              <div>
                <small>Patient</small>
                <strong>{s.patientName} ({s.pmrn})</strong>
              </div>
              <div>
                <small>Procedure &amp; Suite</small>
                <strong>{s.procedureName} ({s.otRoomCode || 'No Suite'})</strong>
              </div>
              <div>
                <small>Surgeon / Anesthetist</small>
                <strong>{s.primarySurgeon} / {s.anesthetist || '-'}</strong>
              </div>
              <div>
                <small>Encounter / Billing</small>
                <strong>{s.ipid || s.opid || 'OP'} · {s.billingMode} ({s.billingStatus})</strong>
              </div>
            </div>

            {r && (
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', padding: '10px 12px', background: '#f8fafc', borderRadius: 8, border: '1px solid #e2e8f0', marginBottom: 4 }}>
                <strong style={{ fontSize: 12 }}>Pre-Op Live Readiness:</strong>
                <span className={`pill ${r.drugAllergies ? 'red' : 'green'}`}>
                  Allergies: {r.drugAllergies || 'NKDA'}
                </span>
                <span className={`pill ${r.npoOrderActive ? 'green' : 'amber'}`}>
                  {r.npoOrderActive ? 'NPO Diet Active' : 'NPO Diet Not Ordered'}
                </span>
                <span className={`pill ${r.labOrdersCount > 0 && r.labVerifiedCount === r.labOrdersCount ? 'green' : 'blue'}`}>
                  Labs Verified: {r.labVerifiedCount}/{r.labOrdersCount}
                </span>
                <span className={`pill ${r.radOrdersCount > 0 && r.radVerifiedCount === r.radOrdersCount ? 'green' : 'blue'}`}>
                  Radiology Ready: {r.radVerifiedCount}/{r.radOrdersCount}
                </span>
                <span className={`pill ${r.bloodRequestsCount === 0 || r.bloodIssuedOrCrossmatchedCount > 0 ? 'green' : 'red'}`}>
                  Blood Bank: {r.bloodIssuedOrCrossmatchedCount}/{r.bloodRequestsCount} Crossmatched
                </span>
                {s.encounterType === 'IP' && (
                  <span className="pill blue">IP Advance: {formatMoney(r.ipAdvancePaid)}</span>
                )}
              </div>
            )}
          </>
        )}
      </div>

      {detail && (
        <>
          <div ref={subTabRef} className="tabs">
            <button type="button" className={subTab === 'pac' ? 'selected' : ''} onClick={() => selectSubTab('pac')}>
              <Stethoscope size={15} /> 1. PAC Assessment
            </button>
            <button type="button" className={subTab === 'preop' ? 'selected' : ''} onClick={() => selectSubTab('preop')}>
              <ClipboardCheck size={15} /> 2. Consents &amp; Ward Prep
            </button>
            <button type="button" className={subTab === 'who' ? 'selected' : ''} onClick={() => selectSubTab('who')}>
              <ShieldCheck size={15} /> 3. WHO Safety &amp; Counts
            </button>
            <button type="button" className={subTab === 'anesthesia' ? 'selected' : ''} onClick={() => selectSubTab('anesthesia')}>
              <Activity size={15} /> 4. Anesthesia &amp; Vitals
            </button>
            <button type="button" className={subTab === 'opnote' ? 'selected' : ''} onClick={() => selectSubTab('opnote')}>
              <FileText size={15} /> 5. Operative Note
            </button>
            <button type="button" className={subTab === 'pacu' ? 'selected' : ''} onClick={() => selectSubTab('pacu')}>
              <HeartPulse size={15} /> 6. PACU &amp; Post-Op Orders
            </button>
            <button type="button" className={subTab === 'billing' ? 'selected' : ''} onClick={() => selectSubTab('billing')}>
              <Receipt size={15} /> 7. Consumables, Implants &amp; Billing
            </button>
          </div>

          {subTab === 'pac' && (
            <form
              className="card form-card"
              onSubmit={async e => {
                e.preventDefault();
                setBusy(true);
                try {
                  const { data } = await saveOtPacAssessment(s.id, {
                    ...pacForm,
                    bpSystolic: pacForm.bpSystolic !== '' ? Number(pacForm.bpSystolic) : null,
                    bpDiastolic: pacForm.bpDiastolic !== '' ? Number(pacForm.bpDiastolic) : null,
                    pulseBpm: pacForm.pulseBpm !== '' ? Number(pacForm.pulseBpm) : null,
                    spo2Pct: pacForm.spo2Pct !== '' ? Number(pacForm.spo2Pct) : null,
                    respiratoryRate: pacForm.respiratoryRate !== '' ? Number(pacForm.respiratoryRate) : null,
                    npoHours: Number(pacForm.npoHours || 8)
                  });
                  hydrateDetail(data);
                  setNotice({ type: 'success', text: `PAC assessment saved (${data.pac?.fitnessStatus}).` });
                } catch (err) {
                  setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save PAC assessment.') });
                } finally {
                  setBusy(false);
                }
              }}
            >
              <h2 style={{ marginTop: 0, marginBottom: 14 }}>Pre-Anesthetic Checkup (PAC)</h2>

              <div className="form-section">
                <div className="four-col-grid">
                  <div className="field">
                    <label>ASA Physical Status *</label>
                    <select value={pacForm.asaGrade} onChange={e => setPacForm(f => ({ ...f, asaGrade: e.target.value }))}>
                      {['ASA_I', 'ASA_II', 'ASA_III', 'ASA_IV', 'ASA_V', 'ASA_I_E', 'ASA_II_E', 'ASA_III_E'].map(g => (
                        <option key={g} value={g}>{g}</option>
                      ))}
                    </select>
                  </div>
                  <div className="field">
                    <label>Mallampati Airway Class *</label>
                    <select value={pacForm.mallampatiGrade} onChange={e => setPacForm(f => ({ ...f, mallampatiGrade: e.target.value }))}>
                      {['I', 'II', 'III', 'IV'].map(m => <option key={m} value={m}>Class {m}</option>)}
                    </select>
                  </div>
                  <div className="field">
                    <label>Planned Anesthesia</label>
                    <select value={pacForm.plannedAnesthesia} onChange={e => setPacForm(f => ({ ...f, plannedAnesthesia: e.target.value }))}>
                      {['GA', 'SPINAL', 'EPIDURAL', 'CSE', 'REGIONAL', 'SEDATION', 'LOCAL'].map(a => <option key={a} value={a}>{a}</option>)}
                    </select>
                  </div>
                  <div className="field">
                    <label>PAC Fitness Decision *</label>
                    <select required value={pacForm.fitnessStatus} onChange={e => setPacForm(f => ({ ...f, fitnessStatus: e.target.value }))}>
                      <option value="PENDING">PENDING</option>
                      <option value="NORMAL">NORMAL</option>
                      <option value="MODERATE">MODERATE RISK</option>
                      <option value="HIGH_RISK">HIGH RISK</option>
                      <option value="FIT">FIT</option>
                      <option value="FIT_WITH_HIGH_RISK">FIT WITH HIGH RISK</option>
                      <option value="DEFERRED">DEFERRED (Optimize)</option>
                      <option value="UNFIT">UNFIT</option>
                    </select>
                  </div>
                </div>

                <div className="five-col-grid">
                  <div className="field">
                    <label>BP Systolic (mmHg)</label>
                    <input type="number" min="0" placeholder="120" value={pacForm.bpSystolic} onChange={e => setPacForm(f => ({ ...f, bpSystolic: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>BP Diastolic (mmHg)</label>
                    <input type="number" min="0" placeholder="80" value={pacForm.bpDiastolic} onChange={e => setPacForm(f => ({ ...f, bpDiastolic: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>Pulse / HR (bpm)</label>
                    <input type="number" min="0" placeholder="76" value={pacForm.pulseBpm} onChange={e => setPacForm(f => ({ ...f, pulseBpm: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>SpO2 (%)</label>
                    <input type="number" min="0" max="100" placeholder="99" value={pacForm.spo2Pct} onChange={e => setPacForm(f => ({ ...f, spo2Pct: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>RR (breaths/min)</label>
                    <input type="number" min="0" max="120" placeholder="16" value={pacForm.respiratoryRate} onChange={e => setPacForm(f => ({ ...f, respiratoryRate: e.target.value }))} />
                  </div>
                </div>

                <div className="four-col-grid" style={{ marginBottom: 0 }}>
                  <div className="field">
                    <label>Weight (kg)</label>
                    <input placeholder="Weight kg" value={pacForm.weightKg} onChange={e => setPacForm(f => ({ ...f, weightKg: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>NPO Hours</label>
                    <input type="number" min="0" placeholder="NPO hrs" value={pacForm.npoHours} onChange={e => setPacForm(f => ({ ...f, npoHours: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>Airway Assessment Notes</label>
                    <input value={pacForm.airwayNotes} onChange={e => setPacForm(f => ({ ...f, airwayNotes: e.target.value }))} placeholder="Mouth opening > 3 fingers, full neck ROM..." />
                  </div>
                  <div className="field">
                    <label>Allergies Details</label>
                    <input value={pacForm.allergyDetails} onChange={e => setPacForm(f => ({ ...f, allergyDetails: e.target.value }))} placeholder="NKDA or drug allergies" />
                  </div>
                </div>
              </div>

              <div className="form-section">
                <div className="four-col-grid">
                  <div className="field span-2">
                    <label>Comorbidities &amp; Current Medications</label>
                    <input value={pacForm.comorbidities} onChange={e => setPacForm(f => ({ ...f, comorbidities: e.target.value }))} placeholder="DM / HTN / CAD / Anticoagulants held..." />
                  </div>
                  <div className="field span-2">
                    <label>Link Pharmacy Drug to Pre-Medication Orders</label>
                    <SuggestionSelectInput
                      options={sortedMedicines}
                      value={pacMedSearch}
                      minChars={1}
                      clearOnSelect={true}
                      getSearchText={m => `${m.itemCode || ''} ${m.name || ''} ${m.genericName || ''}`}
                      renderPrimary={m => `${m.name} (${m.itemCode || '-'})`}
                      renderSecondary={m => `Stock: ${m.totalAvailableQty || 0} ${m.unitName || 'Units'} · ₹${formatMoney(m.defaultSaleRate || 0)}`}
                      placeholder="Search Pharmacy medicine to add to Pre-Medication Orders..."
                      emptyText="No matching medicine found in Pharmacy."
                      onChange={setPacMedSearch}
                      onSelect={med => {
                        setPacForm(f => ({ ...f, preMedicationOrders: appendMedicineText(f.preMedicationOrders, med) }));
                        setPacMedSearch('');
                      }}
                    />
                  </div>
                </div>

                <div className="four-col-grid" style={{ marginBottom: 0 }}>
                  <div className="field span-2">
                    <label>Pre-Medication Orders</label>
                    <textarea
                      rows={2}
                      value={pacForm.preMedicationOrders}
                      onChange={e => setPacForm(f => ({ ...f, preMedicationOrders: e.target.value }))}
                      placeholder="Select from Pharmacy above or type orders (e.g., Tab Pantoprazole 40mg, Inj Ondansetron 4mg IV)..."
                    />
                  </div>
                  <div className="field span-2">
                    <label>High Risk Notes</label>
                    <textarea
                      rows={2}
                      value={pacForm.highRiskNotes}
                      onChange={e => setPacForm(f => ({ ...f, highRiskNotes: e.target.value }))}
                      placeholder="Cardiac risk, difficult airway plan, ICU bed standby, blood reserve notes..."
                    />
                  </div>
                </div>
              </div>

              {canPac && (
                <div className="form-actions">
                  <button type="submit" className="btn primary" disabled={busy}>Save PAC Assessment</button>
                </div>
              )}
            </form>
          )}

          {subTab === 'preop' && (
            <form
              className="card form-card"
              onSubmit={async e => {
                e.preventDefault();
                if (
                  !preopForm.surgicalConsentSigned ||
                  !preopForm.anesthesiaConsentSigned ||
                  !preopForm.highRiskConsentSigned ||
                  !preopForm.bloodConsentSigned
                ) {
                  setNotice({
                    type: 'error',
                    text: 'All Informed Consent checkboxes (Surgical, Anesthesia, High-Risk, Blood Transfusion) are mandatory before saving.'
                  });
                  return;
                }
                setBusy(true);
                try {
                  const { data } = await saveOtPreopClearance(s.id, { ...preopForm, markWardCleared: true });
                  hydrateDetail(data);
                  setNotice({ type: 'success', text: 'Pre-Op Consents & Ward Clearance saved.' });
                } catch (err) {
                  setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save Pre-Op clearance.') });
                } finally {
                  setBusy(false);
                }
              }}
            >
              <div className="section-heading-row" style={{ marginBottom: 14 }}>
                <h2 style={{ margin: 0 }}>Informed Consents &amp; Pre-Op Ward Preparation Checklist</h2>
                <button type="button" className="btn outline btn-sm" onClick={printConsentForm}>
                  <Printer size={14} /> Print Consent Form
                </button>
              </div>

              <div className="form-section">
                <div style={{ fontSize: 12.5, fontWeight: 700, color: '#0f172a', marginBottom: 10 }}>
                  Mandatory Informed Consents (All 4 checkboxes must be ticked *)
                </div>
                <div className="four-col-grid">
                  {[
                    ['surgicalConsentSigned', 'Surgical Consent Signed *'],
                    ['anesthesiaConsentSigned', 'Anesthesia Consent Signed *'],
                    ['highRiskConsentSigned', 'High-Risk Consent Signed *'],
                    ['bloodConsentSigned', 'Blood Transfusion Consent Signed *']
                  ].map(([k, lbl]) => (
                    <label
                      key={k}
                      style={{
                        display: 'flex',
                        alignItems: 'center',
                        gap: 8,
                        padding: 10,
                        border: `1.5px solid ${preopForm[k] ? '#0f766e' : '#fca5a5'}`,
                        background: preopForm[k] ? '#f0fdfa' : '#fef2f2',
                        borderRadius: 8,
                        cursor: 'pointer'
                      }}
                    >
                      <input
                        type="checkbox"
                        checked={Boolean(preopForm[k])}
                        onChange={e => setPreopForm(f => ({ ...f, [k]: e.target.checked }))}
                        style={{ width: 16, height: 16, accentColor: '#0f766e', flexShrink: 0, cursor: 'pointer' }}
                      />
                      <span style={{ fontSize: 13, fontWeight: 600 }}>{lbl}</span>
                    </label>
                  ))}
                </div>

                <div className="four-col-grid" style={{ marginBottom: 0 }}>
                  <div className="field">
                    <label>Consent Signatory Name</label>
                    <input value={preopForm.consentSignatory} onChange={e => setPreopForm(f => ({ ...f, consentSignatory: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>Relation to Patient</label>
                    <input value={preopForm.consentRelation} onChange={e => setPreopForm(f => ({ ...f, consentRelation: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>Witness Name</label>
                    <input value={preopForm.consentWitness} onChange={e => setPreopForm(f => ({ ...f, consentWitness: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>Site Marked By</label>
                    <input value={preopForm.siteMarkedBy} onChange={e => setPreopForm(f => ({ ...f, siteMarkedBy: e.target.value }))} placeholder="Surgeon name" />
                  </div>
                </div>
              </div>

              <div className="form-section">
                <div style={{ fontSize: 12.5, fontWeight: 700, color: '#0f172a', marginBottom: 10 }}>
                  Pre-Op Ward Preparation Checklist
                </div>
                <div className="four-col-grid">
                  {[
                    ['siteMarked', 'Surgical Site Marked'],
                    ['npoVerified', 'NPO Status Verified'],
                    ['skinPrepDone', 'Skin Prep / Shave Done'],
                    ['jewelryDenturesRemoved', 'Jewelry / Dentures Removed'],
                    ['idBandVerified', 'ID & Allergy Band Checked'],
                    ['ivAccessPatent', 'Patent IV Cannula Verified'],
                    ['preOpAntibioticGiven', 'Pre-Op Prophylaxis Antibiotic'],
                    ['labCleared', 'Pre-Op Lab Investigations OK'],
                    ['radiologyCleared', 'Imaging / ECG / CXR Attached'],
                    ['bloodReserved', 'Blood Crossmatch / Reserve OK'],
                    ['billingCleared', 'Billing / Package Deposit OK']
                  ].map(([k, lbl]) => (
                    <label key={k} style={{ display: 'flex', alignItems: 'center', gap: 8, padding: 8, background: '#f8fafc', border: '1px solid #e2e8f0', borderRadius: 6, cursor: 'pointer' }}>
                      <input
                        type="checkbox"
                        checked={Boolean(preopForm[k])}
                        onChange={e => setPreopForm(f => ({ ...f, [k]: e.target.checked }))}
                        style={{ width: 16, height: 16, accentColor: '#0f766e', flexShrink: 0, cursor: 'pointer' }}
                      />
                      <span style={{ fontSize: 12.5 }}>{lbl}</span>
                    </label>
                  ))}
                  <div className="field">
                    <label>Pre-Op Antibiotic Name</label>
                    <input value={preopForm.preOpAntibioticName} onChange={e => setPreopForm(f => ({ ...f, preOpAntibioticName: e.target.value }))} placeholder="Inj Cefuroxime 1.5g IV" />
                  </div>
                </div>
                <div className="field" style={{ marginBottom: 0 }}>
                  <label>Ward Preparation Remarks</label>
                  <input value={preopForm.remarks} onChange={e => setPreopForm(f => ({ ...f, remarks: e.target.value }))} placeholder="Pre-op ward notes or remarks..." />
                </div>
              </div>

              {canPreop && (
                <div className="form-actions">
                  <button type="submit" className="btn primary" disabled={busy}>Save &amp; Mark Ward Cleared</button>
                </div>
              )}
            </form>
          )}

          {subTab === 'who' && (
            <form
              className="card form-card"
              onSubmit={async e => {
                e.preventDefault();
                setBusy(true);
                try {
                  const { data } = await saveOtWhoChecklist(s.id, {
                    ...whoForm,
                    spongeCountInitial: Number(whoForm.spongeCountInitial || 0),
                    spongeCountAdded: Number(whoForm.spongeCountAdded || 0),
                    spongeCountFinal: Number(whoForm.spongeCountFinal || 0),
                    instrumentCountInitial: Number(whoForm.instrumentCountInitial || 0),
                    instrumentCountAdded: Number(whoForm.instrumentCountAdded || 0),
                    instrumentCountFinal: Number(whoForm.instrumentCountFinal || 0),
                    needleCountInitial: Number(whoForm.needleCountInitial || 0),
                    needleCountAdded: Number(whoForm.needleCountAdded || 0),
                    needleCountFinal: Number(whoForm.needleCountFinal || 0)
                  });
                  hydrateDetail(data);
                  setNotice({ type: 'success', text: 'WHO Surgical Safety Checklist & Counts saved.' });
                } catch (err) {
                  setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save WHO checklist.') });
                } finally {
                  setBusy(false);
                }
              }}
            >
              <h2 style={{ marginTop: 0 }}>WHO Surgical Safety Checklist (Sign In / Time Out / Sign Out)</h2>
              <div className="stats" style={{ gridTemplateColumns: 'repeat(3, 1fr)' }}>
                <div className="card" style={{ padding: 14 }}>
                  <h3 style={{ marginTop: 0, color: '#0f766e' }}>Phase 1: SIGN IN (Before Induction)</h3>
                  {[
                    ['signInIdentityConsentConfirmed', 'Patient identity, site, procedure & consent confirmed'],
                    ['signInSiteMarkedConfirmed', 'Site marked / Not applicable'],
                    ['signInAnesthesiaMachineChecked', 'Anesthesia machine & medication safety check done'],
                    ['signInPulseOximeterOn', 'Pulse oximeter on patient and functioning'],
                    ['signInAllergyChecked', 'Known allergies checked'],
                    ['signInAirwayRiskChecked', 'Difficult airway / aspiration risk assessed'],
                    ['signInBloodLossRiskChecked', 'Risk of >500 ml blood loss & IV/blood ready']
                  ].map(([k, lbl]) => (
                    <label key={k} style={{ display: 'flex', gap: 8, marginBottom: 8, fontSize: 12.5, cursor: 'pointer' }}>
                      <input
                        type="checkbox"
                        checked={Boolean(whoForm[k])}
                        onChange={e => toggleWhoItem('signInCompleted', WHO_SIGN_IN_KEYS, k, e.target.checked)}
                      />
                      {lbl}
                    </label>
                  ))}
                  <label style={{ display: 'flex', gap: 8, marginTop: 10, paddingTop: 8, borderTop: '1px solid #e2e8f0', fontWeight: 700, color: '#0f766e', cursor: 'pointer' }}>
                    <input
                      type="checkbox"
                      checked={Boolean(whoForm.signInCompleted)}
                      onChange={e => toggleWhoPhase('signInCompleted', WHO_SIGN_IN_KEYS, e.target.checked)}
                    />
                    Sign In Complete
                  </label>
                </div>

                <div className="card" style={{ padding: 14 }}>
                  <h3 style={{ marginTop: 0, color: '#1d4ed8' }}>Phase 2: TIME OUT (Before Incision)</h3>
                  {[
                    ['timeOutTeamIntroduced', 'All team members introduced by name & role'],
                    ['timeOutPatientSiteConfirmed', 'Surgeon, Anesthetist & Nurse confirm patient, site & procedure'],
                    ['timeOutCriticalEventsReviewed', 'Anticipated critical events & blood loss reviewed'],
                    ['timeOutAntibioticWithin60Min', 'Antibiotic prophylaxis given within last 60 minutes'],
                    ['timeOutImagingDisplayed', 'Essential imaging displayed'],
                    ['timeOutCssdSterilityVerified', 'CSSD sterility indicators verified']
                  ].map(([k, lbl]) => (
                    <label key={k} style={{ display: 'flex', gap: 8, marginBottom: 8, fontSize: 12.5, cursor: 'pointer' }}>
                      <input
                        type="checkbox"
                        checked={Boolean(whoForm[k])}
                        onChange={e => toggleWhoItem('timeOutCompleted', WHO_TIME_OUT_KEYS, k, e.target.checked)}
                      />
                      {lbl}
                    </label>
                  ))}
                  <label style={{ display: 'flex', gap: 8, marginTop: 10, paddingTop: 8, borderTop: '1px solid #e2e8f0', fontWeight: 700, color: '#1d4ed8', cursor: 'pointer' }}>
                    <input
                      type="checkbox"
                      checked={Boolean(whoForm.timeOutCompleted)}
                      onChange={e => toggleWhoPhase('timeOutCompleted', WHO_TIME_OUT_KEYS, e.target.checked)}
                    />
                    Time Out Complete
                  </label>
                </div>

                <div className="card" style={{ padding: 14 }}>
                  <h3 style={{ marginTop: 0, color: '#7e22ce' }}>Phase 3: SIGN OUT (Before Leaving OT)</h3>
                  {[
                    ['signOutProcedureRecorded', 'Name of procedure recorded accurately'],
                    ['signOutSpecimensLabeled', 'Specimens labeled (read aloud patient name)'],
                    ['signOutEquipmentIssuesChecked', 'Equipment problems addressed'],
                    ['signOutRecoveryConcernsReviewed', 'Key concerns for recovery & management reviewed']
                  ].map(([k, lbl]) => (
                    <label key={k} style={{ display: 'flex', gap: 8, marginBottom: 8, fontSize: 12.5, cursor: 'pointer' }}>
                      <input
                        type="checkbox"
                        checked={Boolean(whoForm[k])}
                        onChange={e => toggleWhoItem('signOutCompleted', WHO_SIGN_OUT_KEYS, k, e.target.checked)}
                      />
                      {lbl}
                    </label>
                  ))}
                  <label style={{ display: 'flex', gap: 8, marginTop: 10, paddingTop: 8, borderTop: '1px solid #e2e8f0', fontWeight: 700, color: '#7e22ce', cursor: 'pointer' }}>
                    <input
                      type="checkbox"
                      checked={Boolean(whoForm.signOutCompleted)}
                      onChange={e => toggleWhoPhase('signOutCompleted', WHO_SIGN_OUT_KEYS, e.target.checked)}
                    />
                    Sign Out Complete
                  </label>
                </div>
              </div>

              <h3>Sponge, Instrument &amp; Needle Count Reconciliation</h3>
              <div className="table-wrap" style={{ marginBottom: 12 }}>
                <table className="data-table fit-page-table">
                  <thead>
                    <tr>
                      <th>Item Category</th>
                      <th>Initial Count</th>
                      <th>Added Intra-Op</th>
                      <th>Expected Total</th>
                      <th>Final Count</th>
                      <th>Match</th>
                    </tr>
                  </thead>
                  <tbody>
                    {[
                      ['Sponges / Swabs / Gauze', 'spongeCountInitial', 'spongeCountAdded', 'spongeCountFinal'],
                      ['Surgical Instruments', 'instrumentCountInitial', 'instrumentCountAdded', 'instrumentCountFinal'],
                      ['Needles / Sharps / Blades', 'needleCountInitial', 'needleCountAdded', 'needleCountFinal']
                    ].map(([label, initK, addK, finK]) => {
                      const expected = Number(whoForm[initK] || 0) + Number(whoForm[addK] || 0);
                      const finalVal = Number(whoForm[finK] || 0);
                      const ok = expected === finalVal;
                      return (
                        <tr key={label}>
                          <td><b>{label}</b></td>
                          <td><input type="number" min="0" value={whoForm[initK]} onChange={e => setWhoForm(f => ({ ...f, [initK]: e.target.value }))} style={{ width: 80 }} /></td>
                          <td><input type="number" min="0" value={whoForm[addK]} onChange={e => setWhoForm(f => ({ ...f, [addK]: e.target.value }))} style={{ width: 80 }} /></td>
                          <td><b>{expected}</b></td>
                          <td><input type="number" min="0" value={whoForm[finK]} onChange={e => setWhoForm(f => ({ ...f, [finK]: e.target.value }))} style={{ width: 80 }} /></td>
                          <td><span className={`pill ${ok ? 'green' : 'red'}`}>{ok ? 'MATCH' : 'DISCREPANCY'}</span></td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
              <div className="four-col-grid">
                <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 700 }}>
                  <input type="checkbox" checked={Boolean(whoForm.countReconciled)} onChange={e => setWhoForm(f => ({ ...f, countReconciled: e.target.checked }))} />
                  Counts Verified &amp; Reconciled
                </label>
                <div className="field span-2">
                  <label>Count Discrepancy / C-Arm Check Notes</label>
                  <input value={whoForm.countDiscrepancyNotes} onChange={e => setWhoForm(f => ({ ...f, countDiscrepancyNotes: e.target.value }))} />
                </div>
              </div>
              {canWho && (
                <div className="form-actions">
                  <button type="submit" className="btn primary" disabled={busy}>Save WHO Checklist &amp; Counts</button>
                </div>
              )}
            </form>
          )}

          {subTab === 'anesthesia' && (
            <form
              className="card form-card"
              onSubmit={async e => {
                e.preventDefault();
                const today = getTodayIso();
                const timestampKeys = ['wheelInAt', 'inductionAt', 'incisionAt', 'closureAt', 'extubationAt', 'wheelOutAt'];
                for (const key of timestampKeys) {
                  const val = anesthForm[key];
                  if (val && val !== initialAnesthTimestamps[key] && val.slice(0, 10) < today) {
                    setNotice({ type: 'error', text: 'Backdates are not allowed for OT Timestamps.' });
                    return;
                  }
                }
                setBusy(true);
                try {
                  const toIsoOrNull = v => (v ? (v.length === 16 ? `${v}:00` : v) : null);
                  const resolvedAirway =
                    anesthForm.airwayDevice === 'OTHERS'
                      ? (anesthForm.airwayDeviceOther.trim() || 'OTHERS')
                      : anesthForm.airwayDevice;
                  const { data } = await saveOtAnesthesiaRecord(s.id, {
                    ...anesthForm,
                    airwayDevice: resolvedAirway,
                    calledFromWardAt: toIsoOrNull(anesthForm.calledFromWardAt),
                    holdingArrivedAt: toIsoOrNull(anesthForm.holdingArrivedAt),
                    wheelInAt: toIsoOrNull(anesthForm.wheelInAt),
                    inductionAt: toIsoOrNull(anesthForm.inductionAt),
                    intubationAt: toIsoOrNull(anesthForm.intubationAt),
                    incisionAt: toIsoOrNull(anesthForm.incisionAt),
                    closureAt: toIsoOrNull(anesthForm.closureAt),
                    extubationAt: toIsoOrNull(anesthForm.extubationAt),
                    wheelOutAt: toIsoOrNull(anesthForm.wheelOutAt),
                    ivFluidsMl: Number(anesthForm.ivFluidsMl || 0),
                    estimatedBloodLossMl: Number(anesthForm.estimatedBloodLossMl || 0),
                    urineOutputMl: Number(anesthForm.urineOutputMl || 0),
                    bloodUnitsTransfused: Number(anesthForm.bloodUnitsTransfused || 0),
                    vitalsTimelineJson: JSON.stringify(vitalsRows)
                  });
                  hydrateDetail(data);
                  setNotice({ type: 'success', text: 'Intra-Op Anesthesia Record saved.' });
                } catch (err) {
                  setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save anesthesia record.') });
                } finally {
                  setBusy(false);
                }
              }}
            >
              <h2 style={{ marginTop: 0, marginBottom: 14 }}>Intra-Op Anesthesia Record &amp; OT Timestamps</h2>

              <div className="form-section">
                <div className="four-col-grid" style={{ marginBottom: 0 }}>
                  <div className="field">
                    <label>Anesthesia Technique</label>
                    <select value={anesthForm.anesthesiaType} onChange={e => setAnesthForm(f => ({ ...f, anesthesiaType: e.target.value }))}>
                      {['GA', 'SPINAL', 'EPIDURAL', 'CSE', 'REGIONAL', 'SEDATION', 'LOCAL'].map(a => <option key={a} value={a}>{a}</option>)}
                    </select>
                  </div>
                  <div className="field">
                    <label>Anesthetist Name</label>
                    <SuggestionSelectInput
                      options={doctorOptions}
                      value={anesthForm.anesthetistName}
                      minChars={0}
                      clearOnSelect={false}
                      getOptionKey={d => d.name}
                      getSearchText={d => `${d.name} ${d.department}`}
                      renderPrimary={d => d.name}
                      renderSecondary={d => d.department || 'Doctor'}
                      placeholder="Select or type anesthetist..."
                      emptyText="No matching doctor — continue typing name"
                      onChange={val => setAnesthForm(f => ({ ...f, anesthetistName: val }))}
                      onSelect={d => setAnesthForm(f => ({ ...f, anesthetistName: d.name }))}
                    />
                  </div>
                  <div className="field">
                    <label>Airway Device</label>
                    <select value={anesthForm.airwayDevice} onChange={e => setAnesthForm(f => ({ ...f, airwayDevice: e.target.value }))}>
                      <option value="ETT">ETT</option>
                      <option value="LMA">LMA</option>
                      <option value="MASK">MASK</option>
                      <option value="TRACHEOSTOMY">TRACHEOSTOMY</option>
                      <option value="NONE_REGIONAL">NONE_REGIONAL</option>
                      <option value="OTHERS">OTHERS</option>
                    </select>
                  </div>
                  <div className="field">
                    <label>{anesthForm.airwayDevice === 'OTHERS' ? 'Other Airway Device & Size' : 'ETT / Airway Size'}</label>
                    <div style={{ display: 'flex', gap: 6 }}>
                      {anesthForm.airwayDevice === 'OTHERS' && (
                        <input
                          value={anesthForm.airwayDeviceOther}
                          onChange={e => setAnesthForm(f => ({ ...f, airwayDeviceOther: e.target.value }))}
                          placeholder="Specify device..."
                        />
                      )}
                      <input value={anesthForm.ettSize} onChange={e => setAnesthForm(f => ({ ...f, ettSize: e.target.value }))} placeholder="Size (e.g. 7.5)" />
                    </div>
                  </div>
                </div>
              </div>

              <div className="form-section">
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 12, flexWrap: 'wrap', gap: 8 }}>
                  <strong style={{ fontSize: 13.5, color: '#0f172a' }}>Intra-Op Input &amp; Output Balance</strong>
                  <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                    <span className="pill blue">Total Input: {totalInputMl} mL ({anesthForm.bloodUnitsTransfused || 0} PRBC)</span>
                    <span className="pill amber">Total Output: {totalOutputMl} mL</span>
                  </div>
                </div>
                <div className="lab-two-col-grid">
                  <div style={{ padding: 12, borderRadius: 10, border: '1px solid #bfdbfe', background: '#eff6ff' }}>
                    <div style={{ fontSize: 12, fontWeight: 700, color: '#1d4ed8', marginBottom: 10 }}>INPUT (INTAKE)</div>
                    <div className="form-grid" style={{ gridTemplateColumns: 'repeat(2, minmax(0, 1fr))', marginBottom: 0 }}>
                      <div className="field">
                        <label>IV Fluids (mL)</label>
                        <input type="number" min="0" value={anesthForm.ivFluidsMl} onChange={e => setAnesthForm(f => ({ ...f, ivFluidsMl: e.target.value }))} />
                      </div>
                      <div className="field">
                        <label>Blood Units (PRBC)</label>
                        <input type="number" min="0" value={anesthForm.bloodUnitsTransfused} onChange={e => setAnesthForm(f => ({ ...f, bloodUnitsTransfused: e.target.value }))} />
                      </div>
                    </div>
                  </div>
                  <div style={{ padding: 12, borderRadius: 10, border: '1px solid #fde68a', background: '#fffbeb' }}>
                    <div style={{ fontSize: 12, fontWeight: 700, color: '#b45309', marginBottom: 10 }}>OUTPUT</div>
                    <div className="form-grid" style={{ gridTemplateColumns: 'repeat(2, minmax(0, 1fr))', marginBottom: 0 }}>
                      <div className="field">
                        <label>EBL / Blood Loss (mL)</label>
                        <input type="number" min="0" value={anesthForm.estimatedBloodLossMl} onChange={e => setAnesthForm(f => ({ ...f, estimatedBloodLossMl: e.target.value }))} />
                      </div>
                      <div className="field">
                        <label>Urine Output (mL)</label>
                        <input type="number" min="0" value={anesthForm.urineOutputMl} onChange={e => setAnesthForm(f => ({ ...f, urineOutputMl: e.target.value }))} />
                      </div>
                    </div>
                  </div>
                </div>
              </div>

              <div className="form-section">
                <div style={{ fontSize: 13.5, fontWeight: 700, color: '#0f172a', marginBottom: 12 }}>OT Timestamps (No Backdates)</div>
                <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(250px, 1fr))', gap: 14 }}>
                  {[
                    ['wheelInAt', 'Wheel-In OT'],
                    ['inductionAt', 'Induction Start'],
                    ['incisionAt', 'Incision Time'],
                    ['closureAt', 'Closure End'],
                    ['extubationAt', 'Extubation Time'],
                    ['wheelOutAt', 'Wheel-Out to PACU']
                  ].map(([k, lbl]) => (
                    <div key={k} className="field">
                      <label>{lbl}</label>
                      <div style={{ display: 'flex', gap: 6 }}>
                        <input
                          type="datetime-local"
                          min={todayMinDatetime()}
                          value={anesthForm[k]}
                          onChange={e => setAnesthForm(f => ({ ...f, [k]: e.target.value }))}
                        />
                        <button type="button" className="btn light btn-sm" style={{ flexShrink: 0 }} onClick={() => setAnesthForm(f => ({ ...f, [k]: nowLocalInput() }))}>
                          Now
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              </div>

              <div className="form-section">
                <div className="four-col-grid">
                  <div className="field span-2">
                    <label>Link Pharmacy Drug to Induction / Maintenance / Regional Agents</label>
                    <SuggestionSelectInput
                      options={sortedMedicines}
                      value={anesthMedSearch}
                      minChars={1}
                      clearOnSelect={true}
                      getSearchText={m => `${m.itemCode || ''} ${m.name || ''} ${m.genericName || ''}`}
                      renderPrimary={m => `${m.name} (${m.itemCode || '-'})`}
                      renderSecondary={m => `Stock: ${m.totalAvailableQty || 0} ${m.unitName || 'Units'} · ₹${formatMoney(m.defaultSaleRate || 0)}`}
                      placeholder="Search Pharmacy medicine (Propofol, Fentanyl, Bupivacaine...)"
                      emptyText="No matching medicine found in Pharmacy."
                      onChange={setAnesthMedSearch}
                      onSelect={med => {
                        setAnesthForm(f => ({ ...f, inductionAgents: appendMedicineText(f.inductionAgents, med) }));
                        setAnesthMedSearch('');
                      }}
                    />
                  </div>
                  <div className="field span-2">
                    <label>Regional Block Details</label>
                    <input value={anesthForm.regionalBlockDetails} onChange={e => setAnesthForm(f => ({ ...f, regionalBlockDetails: e.target.value }))} placeholder="Spinal L3-L4 0.5% Heavy Bupivacaine 3mL..." />
                  </div>
                </div>
                <div className="four-col-grid" style={{ marginBottom: 0 }}>
                  <div className="field span-2">
                    <label>Induction / Maintenance / Regional Block Agents</label>
                    <textarea
                      rows={2}
                      value={anesthForm.inductionAgents}
                      onChange={e => setAnesthForm(f => ({ ...f, inductionAgents: e.target.value }))}
                      placeholder="Propofol 120mg, Fentanyl 100mcg, Atracurium 30mg, Sevoflurane..."
                    />
                  </div>
                  <div className="field span-2">
                    <label>Intra-Op Drugs &amp; Complications</label>
                    <textarea
                      rows={2}
                      value={anesthForm.intraOpDrugsNotes}
                      onChange={e => setAnesthForm(f => ({ ...f, intraOpDrugsNotes: e.target.value }))}
                      placeholder="IV Paracetamol, Ondansetron, Ephedrine..."
                    />
                  </div>
                </div>
              </div>

              <div className="form-section">
                <h3 style={{ marginTop: 0, marginBottom: 10 }}>Intra-Op Vitals Flowsheet</h3>
                <div className="five-col-grid" style={{ marginBottom: 10 }}>
                  <div className="field">
                    <label>Time</label>
                    <input placeholder="e.g. 09:30" value={newVital.time} onChange={e => setNewVital(v => ({ ...v, time: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>HR (bpm)</label>
                    <input placeholder="78" value={newVital.hr} onChange={e => setNewVital(v => ({ ...v, hr: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>BP (mmHg)</label>
                    <input placeholder="120/80" value={newVital.bp} onChange={e => setNewVital(v => ({ ...v, bp: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>SpO2 (%)</label>
                    <input placeholder="99" value={newVital.spo2} onChange={e => setNewVital(v => ({ ...v, spo2: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>EtCO2 / Temp</label>
                    <div style={{ display: 'flex', gap: 6 }}>
                      <input placeholder="35" value={newVital.etco2} onChange={e => setNewVital(v => ({ ...v, etco2: e.target.value }))} />
                      <input placeholder="98.4" value={newVital.temp} onChange={e => setNewVital(v => ({ ...v, temp: e.target.value }))} />
                      <button
                        type="button"
                        className="btn outline btn-sm"
                        style={{ flexShrink: 0 }}
                        onClick={() => {
                          const t = newVital.time || new Date().toTimeString().slice(0, 5);
                          setVitalsRows(prev => [...prev, { ...newVital, time: t }]);
                          setNewVital(v => ({ ...v, time: '' }));
                        }}
                      >
                        + Add
                      </button>
                    </div>
                  </div>
                </div>
                {vitalsRows.length > 0 && (
                  <div className="table-wrap">
                    <table className="data-table fit-page-table">
                      <thead><tr><th>Time</th><th>HR</th><th>BP</th><th>SpO2</th><th>EtCO2</th><th>Temp</th></tr></thead>
                      <tbody>
                        {vitalsRows.map((vr, idx) => (
                          <tr key={idx}><td>{vr.time}</td><td>{vr.hr}</td><td>{vr.bp}</td><td>{vr.spo2}%</td><td>{vr.etco2}</td><td>{vr.temp}</td></tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>

              <label style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 12 }}>
                <input type="checkbox" checked={anesthForm.signRecord} onChange={e => setAnesthForm(f => ({ ...f, signRecord: e.target.checked }))} />
                Sign Anesthesia Record as Anesthetist
              </label>

              {canAnesth && (
                <div className="form-actions">
                  <button type="submit" className="btn primary" disabled={busy}>Save Anesthesia Record</button>
                </div>
              )}
            </form>
          )}

          {subTab === 'opnote' && (
            <form
              className="card form-card"
              onSubmit={async e => {
                e.preventDefault();
                setBusy(true);
                try {
                  const { data } = await saveOtOperativeNote(s.id, {
                    ...opNoteForm,
                    histopathLabTestId: opNoteForm.histopathLabTestId ? Number(opNoteForm.histopathLabTestId) : null
                  });
                  hydrateDetail(data);
                  setNotice({ type: 'success', text: 'Operative Note saved.' });
                } catch (err) {
                  setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save operative note.') });
                } finally {
                  setBusy(false);
                }
              }}
            >
              <h2 style={{ marginTop: 0, marginBottom: 14 }}>Surgeon Operative Note &amp; Specimen Tracking</h2>

              <div className="form-section">
                <div className="four-col-grid">
                  <div className="field">
                    <label>Pre-Op Diagnosis</label>
                    <input value={opNoteForm.preOpDiagnosis} onChange={e => setOpNoteForm(f => ({ ...f, preOpDiagnosis: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>Post-Op Diagnosis</label>
                    <input value={opNoteForm.postOpDiagnosis} onChange={e => setOpNoteForm(f => ({ ...f, postOpDiagnosis: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>Procedure Performed</label>
                    <input value={opNoteForm.procedurePerformed} onChange={e => setOpNoteForm(f => ({ ...f, procedurePerformed: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>Incision Type / Approach</label>
                    <input value={opNoteForm.incisionType} onChange={e => setOpNoteForm(f => ({ ...f, incisionType: e.target.value }))} placeholder="4-port laparoscopic / Midline..." />
                  </div>
                </div>
                <div className="field" style={{ marginBottom: 12 }}>
                  <label>Intra-Op Findings</label>
                  <textarea rows={2} value={opNoteForm.intraOpFindings} onChange={e => setOpNoteForm(f => ({ ...f, intraOpFindings: e.target.value }))} />
                </div>
                <div className="field" style={{ marginBottom: 12 }}>
                  <label>Operative Steps &amp; Procedure Details</label>
                  <textarea rows={4} value={opNoteForm.operativeSteps} onChange={e => setOpNoteForm(f => ({ ...f, operativeSteps: e.target.value }))} />
                </div>
                <div className="four-col-grid" style={{ marginBottom: 0 }}>
                  <div className="field">
                    <label>Closure Details</label>
                    <input value={opNoteForm.closureDetails} onChange={e => setOpNoteForm(f => ({ ...f, closureDetails: e.target.value }))} placeholder="Vicryl 1-0, Skin staples..." />
                  </div>
                  <div className="field">
                    <label>Drains / Catheters Placed</label>
                    <input value={opNoteForm.drainsPlaced} onChange={e => setOpNoteForm(f => ({ ...f, drainsPlaced: e.target.value }))} placeholder="ADK drain 24Fr, Foley 16Fr" />
                  </div>
                  <div className="field">
                    <label>Specimens Sent (Histopath / Culture)</label>
                    <input value={opNoteForm.specimensSent} onChange={e => setOpNoteForm(f => ({ ...f, specimensSent: e.target.value }))} placeholder="Gall bladder specimen in 10% formalin" />
                  </div>
                  <div className="field">
                    <label>Auto-Create Histopath Lab Order</label>
                    {detail.operativeNote?.histopathLabOrderNo ? (
                      <span className="pill green">Ordered: {detail.operativeNote.histopathLabOrderNo}</span>
                    ) : (
                      <select value={opNoteForm.histopathLabTestId} onChange={e => setOpNoteForm(f => ({ ...f, histopathLabTestId: e.target.value }))}>
                        <option value="">-- Optional Lab Test --</option>
                        {labTests.map(t => <option key={t.id} value={t.id}>{t.testCode} — {t.testName}</option>)}
                      </select>
                    )}
                  </div>
                </div>
              </div>

              <div className="form-section">
                <div style={{ fontSize: 13, fontWeight: 700, color: '#0f172a', marginBottom: 10 }}>
                  Operating Doctor &amp; Surgical Team
                </div>
                <div className="four-col-grid">
                  <div className="field">
                    <label>Primary Surgeon (Doctor)</label>
                    <SuggestionSelectInput
                      options={doctorOptions}
                      value={opNoteForm.surgeonName}
                      minChars={0}
                      clearOnSelect={false}
                      getOptionKey={d => d.name}
                      getSearchText={d => `${d.name} ${d.department}`}
                      renderPrimary={d => d.name}
                      renderSecondary={d => d.department || 'Doctor'}
                      placeholder="Select or type surgeon..."
                      emptyText="No matching doctor — continue typing name"
                      onChange={val => setOpNoteForm(f => ({ ...f, surgeonName: val }))}
                      onSelect={d => setOpNoteForm(f => ({ ...f, surgeonName: d.name }))}
                    />
                  </div>
                  <div className="field">
                    <label>Assistant Surgeon (Doctor)</label>
                    <SuggestionSelectInput
                      options={doctorOptions}
                      value={opNoteForm.assistantName}
                      minChars={0}
                      clearOnSelect={false}
                      getOptionKey={d => d.name}
                      getSearchText={d => `${d.name} ${d.department}`}
                      renderPrimary={d => d.name}
                      renderSecondary={d => d.department || 'Doctor'}
                      placeholder="Select or type assistant..."
                      emptyText="No matching doctor — continue typing name"
                      onChange={val => setOpNoteForm(f => ({ ...f, assistantName: val }))}
                      onSelect={d => setOpNoteForm(f => ({ ...f, assistantName: d.name }))}
                    />
                  </div>
                  <div className="field">
                    <label>Scrub Nurse</label>
                    <input value={opNoteForm.scrubNurseName} onChange={e => setOpNoteForm(f => ({ ...f, scrubNurseName: e.target.value }))} />
                  </div>
                  <div className="field">
                    <label>Circulating Nurse</label>
                    <input value={opNoteForm.circulatingNurseName} onChange={e => setOpNoteForm(f => ({ ...f, circulatingNurseName: e.target.value }))} />
                  </div>
                </div>

                <label style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 14, fontWeight: 600 }}>
                  <input type="checkbox" checked={opNoteForm.signNote} onChange={e => setOpNoteForm(f => ({ ...f, signNote: e.target.checked }))} />
                  Sign Operative Note as Primary Surgeon
                </label>

                <div className="field" style={{ marginBottom: 0 }}>
                  <label>Post-Operative Instructions</label>
                  <textarea
                    rows={3}
                    value={opNoteForm.postOpInstructions}
                    onChange={e => setOpNoteForm(f => ({ ...f, postOpInstructions: e.target.value }))}
                    placeholder="NPO 6 hrs, IV fluids RL 100ml/hr, vitals q15m x 2h..."
                  />
                </div>
              </div>

              {canSurgeon && (
                <div className="form-actions">
                  <button type="submit" className="btn primary" disabled={busy}>Save Operative Note</button>
                </div>
              )}
            </form>
          )}

          {subTab === 'pacu' && (
            <form
              className="card form-card"
              onSubmit={async e => {
                e.preventDefault();
                const vasVal = pacuForm.pacuPainVas === '' ? 0 : Number(pacuForm.pacuPainVas);
                if (!Number.isInteger(vasVal) || vasVal < 0 || vasVal > 10) {
                  setNotice({ type: 'error', text: 'Pain VAS must be a whole number between 0 and 10.' });
                  return;
                }
                setBusy(true);
                try {
                  const { data } = await saveOtPacuRecovery(s.id, {
                    ...pacuForm,
                    pacuActivityScore: Number(pacuForm.pacuActivityScore),
                    pacuActivityOther: pacuForm.pacuActivityMode === 'OTHERS' ? pacuForm.pacuActivityOther : '',
                    pacuRespirationScore: Number(pacuForm.pacuRespirationScore),
                    pacuRespirationOther: pacuForm.pacuRespirationMode === 'OTHERS' ? pacuForm.pacuRespirationOther : '',
                    pacuCirculationScore: Number(pacuForm.pacuCirculationScore),
                    pacuConsciousnessScore: Number(pacuForm.pacuConsciousnessScore),
                    pacuConsciousnessOther: pacuForm.pacuConsciousnessMode === 'OTHERS' ? pacuForm.pacuConsciousnessOther : '',
                    pacuSpo2Score: Number(pacuForm.pacuSpo2Score),
                    pacuPainVas: vasVal
                  });
                  hydrateDetail(data);
                  setNotice({ type: 'success', text: `PACU recovery saved (Aldrete ${data.operativeNote?.pacuAldreteTotal}/10).` });
                } catch (err) {
                  setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save PACU recovery.') });
                } finally {
                  setBusy(false);
                }
              }}
            >
              <div className="section-heading-row" style={{ marginBottom: 14 }}>
                <h2 style={{ margin: 0 }}>PACU Recovery &amp; Modified Aldrete Score</h2>
                <span className={`pill ${aldreteTotal >= 8 ? 'green' : 'red'}`} style={{ fontSize: 13 }}>
                  Aldrete Score: {aldreteTotal} / 10 {aldreteTotal >= 8 ? '(Fit for Ward)' : '(Hold in PACU)'}
                </span>
              </div>

              <div className="form-section">
                <div className="four-col-grid">
                  <div className="field">
                    <label>Activity (0-2)</label>
                    <select
                      value={pacuForm.pacuActivityMode === 'OTHERS' ? 'OTHERS' : String(pacuForm.pacuActivityScore)}
                      onChange={e => {
                        if (e.target.value === 'OTHERS') {
                          setPacuForm(f => ({ ...f, pacuActivityMode: 'OTHERS' }));
                        } else {
                          setPacuForm(f => ({ ...f, pacuActivityMode: 'PRESET', pacuActivityScore: Number(e.target.value), pacuActivityOther: '' }));
                        }
                      }}
                    >
                      <option value="2">2 — Moves 4 extremities</option>
                      <option value="1">1 — Moves 2 extremities</option>
                      <option value="0">0 — Unable to move</option>
                      <option value="OTHERS">Others (Specify)</option>
                    </select>
                    {pacuForm.pacuActivityMode === 'OTHERS' && (
                      <div style={{ display: 'flex', gap: 6, marginTop: 6 }}>
                        <select
                          style={{ width: 80, flexShrink: 0 }}
                          value={pacuForm.pacuActivityScore}
                          onChange={e => setPacuForm(f => ({ ...f, pacuActivityScore: Number(e.target.value) }))}
                        >
                          <option value={2}>2</option>
                          <option value={1}>1</option>
                          <option value={0}>0</option>
                        </select>
                        <input
                          value={pacuForm.pacuActivityOther}
                          onChange={e => setPacuForm(f => ({ ...f, pacuActivityOther: e.target.value }))}
                          placeholder="Specify activity..."
                        />
                      </div>
                    )}
                  </div>

                  <div className="field">
                    <label>Respiration (0-2)</label>
                    <select
                      value={pacuForm.pacuRespirationMode === 'OTHERS' ? 'OTHERS' : String(pacuForm.pacuRespirationScore)}
                      onChange={e => {
                        if (e.target.value === 'OTHERS') {
                          setPacuForm(f => ({ ...f, pacuRespirationMode: 'OTHERS' }));
                        } else {
                          setPacuForm(f => ({ ...f, pacuRespirationMode: 'PRESET', pacuRespirationScore: Number(e.target.value), pacuRespirationOther: '' }));
                        }
                      }}
                    >
                      <option value="2">2 — Deep breath &amp; cough</option>
                      <option value="1">1 — Dyspnea / limited</option>
                      <option value="0">0 — Apneic</option>
                      <option value="OTHERS">Others (Specify)</option>
                    </select>
                    {pacuForm.pacuRespirationMode === 'OTHERS' && (
                      <div style={{ display: 'flex', gap: 6, marginTop: 6 }}>
                        <select
                          style={{ width: 80, flexShrink: 0 }}
                          value={pacuForm.pacuRespirationScore}
                          onChange={e => setPacuForm(f => ({ ...f, pacuRespirationScore: Number(e.target.value) }))}
                        >
                          <option value={2}>2</option>
                          <option value={1}>1</option>
                          <option value={0}>0</option>
                        </select>
                        <input
                          value={pacuForm.pacuRespirationOther}
                          onChange={e => setPacuForm(f => ({ ...f, pacuRespirationOther: e.target.value }))}
                          placeholder="Specify respiration..."
                        />
                      </div>
                    )}
                  </div>

                  <div className="field">
                    <label>Circulation / BP (0-2)</label>
                    <select value={pacuForm.pacuCirculationScore} onChange={e => setPacuForm(f => ({ ...f, pacuCirculationScore: Number(e.target.value) }))}>
                      <option value={2}>2 — BP &plusmn;20% pre-op</option>
                      <option value={1}>1 — BP &plusmn;20–50% pre-op</option>
                      <option value={0}>0 — BP &plusmn;50% pre-op</option>
                    </select>
                  </div>

                  <div className="field">
                    <label>Consciousness (0-2)</label>
                    <select
                      value={pacuForm.pacuConsciousnessMode === 'OTHERS' ? 'OTHERS' : String(pacuForm.pacuConsciousnessScore)}
                      onChange={e => {
                        if (e.target.value === 'OTHERS') {
                          setPacuForm(f => ({ ...f, pacuConsciousnessMode: 'OTHERS' }));
                        } else {
                          setPacuForm(f => ({ ...f, pacuConsciousnessMode: 'PRESET', pacuConsciousnessScore: Number(e.target.value), pacuConsciousnessOther: '' }));
                        }
                      }}
                    >
                      <option value="2">2 — Fully awake</option>
                      <option value="1">1 — Arousable on calling</option>
                      <option value="0">0 — Not responding</option>
                      <option value="OTHERS">Others (Specify)</option>
                    </select>
                    {pacuForm.pacuConsciousnessMode === 'OTHERS' && (
                      <div style={{ display: 'flex', gap: 6, marginTop: 6 }}>
                        <select
                          style={{ width: 80, flexShrink: 0 }}
                          value={pacuForm.pacuConsciousnessScore}
                          onChange={e => setPacuForm(f => ({ ...f, pacuConsciousnessScore: Number(e.target.value) }))}
                        >
                          <option value={2}>2</option>
                          <option value={1}>1</option>
                          <option value={0}>0</option>
                        </select>
                        <input
                          value={pacuForm.pacuConsciousnessOther}
                          onChange={e => setPacuForm(f => ({ ...f, pacuConsciousnessOther: e.target.value }))}
                          placeholder="Specify consciousness..."
                        />
                      </div>
                    )}
                  </div>
                </div>

                <div className="four-col-grid" style={{ marginBottom: 0 }}>
                  <div className="field">
                    <label>O2 Saturation (0-2)</label>
                    <select value={pacuForm.pacuSpo2Score} onChange={e => setPacuForm(f => ({ ...f, pacuSpo2Score: Number(e.target.value) }))}>
                      <option value={2}>2 — SpO2 &gt; 92% room air</option>
                      <option value={1}>1 — Needs O2 &gt; 90%</option>
                      <option value={0}>0 — SpO2 &lt; 90% even with O2</option>
                    </select>
                  </div>
                  <div className="field">
                    <label>Pain VAS (0–10 only)</label>
                    <input
                      type="number"
                      min={0}
                      max={10}
                      step={1}
                      value={pacuForm.pacuPainVas}
                      onKeyDown={e => {
                        if (['-', '+', 'e', 'E', '.'].includes(e.key)) e.preventDefault();
                      }}
                      onChange={e => handlePainVasChange(e.target.value)}
                      placeholder="0 - 10"
                    />
                  </div>
                  <div className="field">
                    <label>PACU Bed</label>
                    <input value={pacuForm.pacuBed} onChange={e => setPacuForm(f => ({ ...f, pacuBed: e.target.value }))} placeholder="PACU-1" />
                  </div>
                  <div className="field">
                    <label>PACU Disposition</label>
                    <select value={pacuForm.pacuDischargeStatus} onChange={e => setPacuForm(f => ({ ...f, pacuDischargeStatus: e.target.value }))}>
                      <option value="IN_PACU">IN PACU MONITORING</option>
                      <option value="CLEARED_TO_WARD">CLEARED TO WARD</option>
                      <option value="TRANSFERRED_ICU">TRANSFERRED TO ICU</option>
                    </select>
                  </div>
                </div>
              </div>

              <div className="field" style={{ marginBottom: 14 }}>
                <label>PACU Vitals / Dressing Notes</label>
                <input value={pacuForm.pacuVitalsNotes} onChange={e => setPacuForm(f => ({ ...f, pacuVitalsNotes: e.target.value }))} placeholder="Dressing dry & intact, vitals stable" />
              </div>

              {s.encounterType === 'IP' && !detail.operativeNote?.postOpOrdersPushed && (
                <div style={{ padding: 12, background: '#f8fafc', borderRadius: 8, border: '1px solid #cbd5e1', marginBottom: 14 }}>
                  <label style={{ display: 'flex', alignItems: 'center', gap: 8, fontWeight: 700, marginBottom: 10 }}>
                    <input type="checkbox" checked={pacuForm.pushPostOpOrders} onChange={e => setPacuForm(f => ({ ...f, pushPostOpOrders: e.target.checked }))} />
                    Push Post-Op Orders directly to Ward Nursing MAR, Diet &amp; Line Tracker
                  </label>
                  {pacuForm.pushPostOpOrders && (
                    <div className="four-col-grid" style={{ marginBottom: 0 }}>
                      <div className="field">
                        <label>Post-Op Diet / NPO</label>
                        <select value={pacuForm.npoPostOp ? 'NPO' : 'CLEAR'} onChange={e => setPacuForm(f => ({ ...f, npoPostOp: e.target.value === 'NPO' }))}>
                          <option value="NPO">NPO Post-Op</option>
                          <option value="CLEAR">No NPO Order</option>
                        </select>
                      </div>
                      <div className="field">
                        <label>Post-Op Analgesic / Antibiotic</label>
                        <input value={pacuForm.postOpAnalgesicDrug} onChange={e => setPacuForm(f => ({ ...f, postOpAnalgesicDrug: e.target.value }))} />
                      </div>
                      <div className="field">
                        <label>Dose / Route / Freq</label>
                        <div style={{ display: 'flex', gap: 4 }}>
                          <input value={pacuForm.postOpAnalgesicDose} onChange={e => setPacuForm(f => ({ ...f, postOpAnalgesicDose: e.target.value }))} placeholder="Dose" />
                          <input value={pacuForm.postOpAnalgesicRoute} onChange={e => setPacuForm(f => ({ ...f, postOpAnalgesicRoute: e.target.value }))} placeholder="Route" />
                          <input value={pacuForm.postOpAnalgesicFreq} onChange={e => setPacuForm(f => ({ ...f, postOpAnalgesicFreq: e.target.value }))} placeholder="Freq" />
                        </div>
                      </div>
                      <div className="field">
                        <label>Surgical Drain / Line (Optional)</label>
                        <input value={pacuForm.postOpDrainLineType} onChange={e => setPacuForm(f => ({ ...f, postOpDrainLineType: e.target.value }))} placeholder="SURGICAL_DRAIN / FOLEY" />
                      </div>
                    </div>
                  )}
                </div>
              )}

              {(canAnesth || canSurgeon || canWho) && (
                <div className="form-actions">
                  <button type="submit" className="btn primary" disabled={busy}>Save PACU Recovery</button>
                </div>
              )}
            </form>
          )}

          {subTab === 'billing' && (
            <div className="old-reg-stack">
              {canConsumables && (
                <form
                  className="card form-card"
                  onSubmit={async e => {
                    e.preventDefault();
                    setBusy(true);
                    try {
                      const { data } = await addOtConsumable(s.id, {
                        ...consForm,
                        medicineId: consForm.medicineId ? Number(consForm.medicineId) : null,
                        quantity: Number(consForm.quantity || 1),
                        unitPrice: Number(consForm.unitPrice || 0)
                      });
                      hydrateDetail(data);
                      setConsForm({
                        itemType: 'CONSUMABLE', medicineId: '', itemCode: '', itemName: '',
                        lotSerialNo: '', udiCode: '', manufacturer: '', quantity: 1, unitPrice: '0',
                        deductPharmacyStock: false, remarks: ''
                      });
                      setNotice({ type: 'success', text: 'OT consumable / implant added.' });
                    } catch (err) {
                      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to add OT consumable.') });
                    } finally {
                      setBusy(false);
                    }
                  }}
                >
                  <h2 style={{ marginTop: 0 }}>OT Pharmacy Issue, Consumables &amp; Implant Traceability</h2>
                  <div className="four-col-grid">
                    <div className="field">
                      <label>Item Type</label>
                      <select value={consForm.itemType} onChange={e => setConsForm(f => ({ ...f, itemType: e.target.value }))}>
                        <option value="CONSUMABLE">Surgical Consumable / Suture</option>
                        <option value="MEDICINE">Anesthetic / OT Medicine</option>
                        <option value="IMPLANT">Prosthesis / Implant (UDI)</option>
                        <option value="EQUIPMENT">Equipment Usage</option>
                      </select>
                    </div>
                    <div className="field">
                      <label>Link Pharmacy Item (Optional)</label>
                      <select
                        value={consForm.medicineId}
                        onChange={e => {
                          const m = medicines.find(x => String(x.id) === String(e.target.value));
                          setConsForm(f => ({
                            ...f,
                            medicineId: e.target.value,
                            itemCode: m ? m.itemCode : f.itemCode,
                            itemName: m ? m.name : f.itemName,
                            unitPrice: m ? String(m.defaultSaleRate || m.mrp || 0) : f.unitPrice,
                            deductPharmacyStock: Boolean(m)
                          }));
                        }}
                      >
                        <option value="">-- Custom / Non-Pharmacy --</option>
                        {medicines.map(m => <option key={m.id} value={m.id}>{m.itemCode} — {m.name}</option>)}
                      </select>
                    </div>
                    <div className="field">
                      <label>Item Name *</label>
                      <input required value={consForm.itemName} onChange={e => setConsForm(f => ({ ...f, itemName: e.target.value }))} placeholder="Mesh / Knee Implant / Propofol" />
                    </div>
                    <div className="field">
                      <label>Qty &amp; Unit Price (₹)</label>
                      <div style={{ display: 'flex', gap: 6 }}>
                        <input type="number" min="1" required value={consForm.quantity} onChange={e => setConsForm(f => ({ ...f, quantity: e.target.value }))} />
                        <input type="number" min="0" step="0.01" required value={consForm.unitPrice} onChange={e => setConsForm(f => ({ ...f, unitPrice: e.target.value }))} />
                      </div>
                    </div>
                    <div className="field">
                      <label>Lot / Serial No (Implants)</label>
                      <input value={consForm.lotSerialNo} onChange={e => setConsForm(f => ({ ...f, lotSerialNo: e.target.value }))} />
                    </div>
                    <div className="field">
                      <label>UDI Code</label>
                      <input value={consForm.udiCode} onChange={e => setConsForm(f => ({ ...f, udiCode: e.target.value }))} />
                    </div>
                    <div className="field">
                      <label>Manufacturer</label>
                      <input value={consForm.manufacturer} onChange={e => setConsForm(f => ({ ...f, manufacturer: e.target.value }))} />
                    </div>
                    <div className="field">
                      <label>Remarks</label>
                      <input value={consForm.remarks} onChange={e => setConsForm(f => ({ ...f, remarks: e.target.value }))} placeholder="Optional remarks..." />
                    </div>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10 }}>
                    <label style={{ display: 'flex', alignItems: 'center', gap: 6, fontSize: 13 }}>
                      <input type="checkbox" checked={consForm.deductPharmacyStock} onChange={e => setConsForm(f => ({ ...f, deductPharmacyStock: e.target.checked }))} />
                      Deduct FEFO Pharmacy Stock
                    </label>
                    <button type="submit" className="btn primary btn-sm" disabled={busy}>
                      <Pill size={14} /> Add Consumable / Implant
                    </button>
                  </div>
                </form>
              )}

              <div className="card search-card">
                <h2 style={{ marginTop: 0 }}>Logged Consumables &amp; Implants ({(detail.consumables || []).length})</h2>
                <div className="table-wrap" style={{ marginBottom: 14 }}>
                  <table className="data-table fit-page-table">
                    <thead>
                      <tr><th>Type</th><th>Item</th><th>Batch / Lot / UDI</th><th>Qty x Rate</th><th>Total</th><th>Remarks</th><th>Billed</th></tr>
                    </thead>
                    <tbody>
                      {(detail.consumables || []).length === 0 ? (
                        <tr><td colSpan={7} className="empty">No consumables or implants logged yet.</td></tr>
                      ) : (
                        detail.consumables.map(c => (
                          <tr key={c.id}>
                            <td><span className="pill blue">{c.itemType}</span></td>
                            <td><b>{c.itemName}</b><small>{c.manufacturer || c.itemCode || '-'}</small></td>
                            <td>{c.batchNo || c.lotSerialNo || '-'}<small>{c.udiCode || '-'}</small></td>
                            <td>{c.quantity} x {formatMoney(c.unitPrice)}</td>
                            <td><b>{formatMoney(c.totalAmount)}</b></td>
                            <td><small>{c.remarks || '-'}</small></td>
                            <td>{c.billedChargeId ? <span className="pill green">Posted #{c.billedChargeId}</span> : <span className="pill amber">Unbilled</span>}</td>
                          </tr>
                        ))
                      )}
                    </tbody>
                  </table>
                </div>

                <div style={{ padding: 14, background: '#f8fafc', borderRadius: 10, border: '1px solid #cbd5e1' }}>
                  <div className="section-heading-row" style={{ marginBottom: 10 }}>
                    <div>
                      <h3 style={{ margin: 0 }}>Post OT Charges to {s.encounterType === 'IP' ? 'IP Billing Ledger' : 'OP Day-Care Bill'}</h3>
                      <small>Status: <b>{s.billingStatus}</b> {s.billRefNo ? `· Ref: ${s.billRefNo} · Posted: ${formatMoney(s.billedAmount)}` : ''}</small>
                    </div>
                  </div>
                  {canBilling && s.billingStatus !== 'BILLED' && (
                    <form
                      onSubmit={async e => {
                        e.preventDefault();
                        setBusy(true);
                        try {
                          const { data } = await postOtBilling(s.id, {
                            billingMode: billForm.billingMode,
                            overridePackageAmount: billForm.overridePackageAmount ? Number(billForm.overridePackageAmount) : null,
                            surgeonFee: billForm.surgeonFee ? Number(billForm.surgeonFee) : null,
                            assistantFee: billForm.assistantFee ? Number(billForm.assistantFee) : null,
                            anesthetistFee: billForm.anesthetistFee ? Number(billForm.anesthetistFee) : null,
                            otRoomFee: billForm.otRoomFee ? Number(billForm.otRoomFee) : null,
                            discountAmount: Number(billForm.discountAmount || 0),
                            paymentMode: billForm.paymentMode
                          });
                          setNotice({ type: 'success', text: `Posted ${data.chargesPostedCount} charge(s) totaling ${formatMoney(data.totalPostedAmount)} (${data.billRefNo}).` });
                          await loadDetail(s.id);
                        } catch (err) {
                          setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to post OT billing.') });
                        } finally {
                          setBusy(false);
                        }
                      }}
                    >
                      <div className="four-col-grid" style={{ marginBottom: 10 }}>
                        <div className="field">
                          <label>Billing Mode</label>
                          <select value={billForm.billingMode} onChange={e => setBillForm(f => ({ ...f, billingMode: e.target.value }))}>
                            <option value="PACKAGE">PACKAGE</option>
                            <option value="ITEMIZED">ITEMIZED (Split Fees)</option>
                            <option value="AAROGYASRI">Aarogyasri</option>
                            <option value="EHS">EHS</option>
                            <option value="INSURANCE">Insurance</option>
                          </select>
                        </div>
                        {billForm.billingMode !== 'ITEMIZED' ? (
                          <div className="field">
                            <label>Package / Scheme Override (₹, optional)</label>
                            <input type="number" min="0" step="0.01" value={billForm.overridePackageAmount} onChange={e => setBillForm(f => ({ ...f, overridePackageAmount: e.target.value }))} placeholder="Uses procedure tariff" />
                          </div>
                        ) : (
                          <>
                            <div className="field">
                              <label>Surgeon Fee / Asst Fee (₹)</label>
                              <div style={{ display: 'flex', gap: 4 }}>
                                <input type="number" min="0" placeholder="Surgeon" value={billForm.surgeonFee} onChange={e => setBillForm(f => ({ ...f, surgeonFee: e.target.value }))} />
                                <input type="number" min="0" placeholder="Asst" value={billForm.assistantFee} onChange={e => setBillForm(f => ({ ...f, assistantFee: e.target.value }))} />
                              </div>
                            </div>
                            <div className="field">
                              <label>Anesthetist / OT Room Fee (₹)</label>
                              <div style={{ display: 'flex', gap: 4 }}>
                                <input type="number" min="0" placeholder="Anesth" value={billForm.anesthetistFee} onChange={e => setBillForm(f => ({ ...f, anesthetistFee: e.target.value }))} />
                                <input type="number" min="0" placeholder="OT Room" value={billForm.otRoomFee} onChange={e => setBillForm(f => ({ ...f, otRoomFee: e.target.value }))} />
                              </div>
                            </div>
                          </>
                        )}
                        <div className="field">
                          <label>Discount (₹)</label>
                          <input type="number" min="0" step="0.01" value={billForm.discountAmount} onChange={e => setBillForm(f => ({ ...f, discountAmount: e.target.value }))} />
                        </div>
                      </div>
                      <button type="submit" className="btn primary btn-sm" disabled={busy}>
                        <Receipt size={14} /> Post OT Charges to Billing
                      </button>
                    </form>
                  )}
                </div>
              </div>
            </div>
          )}
        </>
      )}
    </div>
  );
}
