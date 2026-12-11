import React, { useEffect, useState } from 'react';
import {
  Activity,
  AlertTriangle,
  CheckCircle2,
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
  getOtCaseDetail,
  getOtCases,
  getPharmacyMedicines,
  postOtBilling,
  saveOtAnesthesiaRecord,
  saveOtOperativeNote,
  saveOtPacAssessment,
  saveOtPacuRecovery,
  saveOtPreopClearance,
  saveOtWhoChecklist,
  updateOtCaseStatus
} from './api';
import { useAuth } from './AuthContext';
import { extractErrorMessage, formatMoney } from './opUtils';

function toDtInput(val) {
  if (!val) return '';
  return String(val).slice(0, 16);
}

function nowLocalInput() {
  const d = new Date();
  const pad = n => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
}

export default function OtCaseWorkbenchScreen({ initialCaseId = null }) {
  const { hasAnyPermission, hasPermission } = useAuth();
  const canPac = hasAnyPermission('OT_PREOP_PAC', 'OT_ANESTHESIA');
  const canPreop = hasAnyPermission('OT_PREOP_PAC', 'NURSING_CARE', 'OT_INTRAOP_NURSE');
  const canWho = hasAnyPermission('OT_INTRAOP_NURSE', 'OT_ANESTHESIA', 'OT_SURGEON_NOTES');
  const canAnesth = hasAnyPermission('OT_ANESTHESIA', 'OT_INTRAOP_NURSE');
  const canSurgeon = hasAnyPermission('OT_SURGEON_NOTES', 'DOCTOR_WORKBENCH');
  const canConsumables = hasAnyPermission('OT_INTRAOP_NURSE', 'OT_ANESTHESIA', 'PHARMACY_DISPENSE');
  const canBilling = hasAnyPermission('OT_SCHEDULE', 'OT_INTRAOP_NURSE', 'BILLING_IP', 'BILLING_OP');

  const [caseList, setCaseList] = useState([]);
  const [selectedId, setSelectedId] = useState(initialCaseId ? String(initialCaseId) : '');
  const [detail, setDetail] = useState(null);
  const [subTab, setSubTab] = useState('pac');
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState(null);

  const [overrideCheck, setOverrideCheck] = useState(false);
  const [overrideReason, setOverrideReason] = useState('');

  const [medicines, setMedicines] = useState([]);
  const [labTests, setLabTests] = useState([]);

  const [pacForm, setPacForm] = useState({
    asaGrade: 'ASA_I', mallampatiGrade: 'I', weightKg: '', heightCm: '',
    bpSystolic: '', bpDiastolic: '', pulseBpm: '', spo2Pct: '99',
    airwayNotes: '', comorbidities: '', currentMedications: '',
    allergiesVerified: true, allergyDetails: '', npoHours: '8',
    plannedAnesthesia: 'GA', preMedicationOrders: '', fitnessStatus: 'FIT', highRiskNotes: ''
  });

  const [preopForm, setPreopForm] = useState({
    surgicalConsentSigned: false, anesthesiaConsentSigned: false,
    highRiskConsentSigned: false, bloodConsentSigned: false,
    consentSignatory: '', consentRelation: 'Self', consentWitness: '',
    siteMarked: false, siteMarkedBy: '', npoVerified: false, skinPrepDone: false,
    jewelryDenturesRemoved: false, idBandVerified: false, ivAccessPatent: false,
    preOpAntibioticGiven: false, preOpAntibioticName: '',
    labCleared: false, radiologyCleared: false, bloodReserved: false, billingCleared: false,
    remarks: ''
  });

  const [whoForm, setWhoForm] = useState({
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
  });

  const [anesthForm, setAnesthForm] = useState({
    anesthesiaType: 'GA', anesthetistName: '',
    calledFromWardAt: '', holdingArrivedAt: '', wheelInAt: '', inductionAt: '',
    intubationAt: '', incisionAt: '', closureAt: '', extubationAt: '', wheelOutAt: '', roomCleanedAt: '',
    airwayDevice: 'ETT', ettSize: '7.5', inductionAgents: '', maintenanceAgents: '',
    regionalBlockDetails: '', ivFluidsMl: 500, estimatedBloodLossMl: 50, urineOutputMl: 100,
    bloodUnitsTransfused: 0, intraOpDrugsNotes: '', intraOpComplications: '', signRecord: false
  });
  const [vitalsRows, setVitalsRows] = useState([]);
  const [newVital, setNewVital] = useState({ time: '', hr: '78', bp: '120/80', spo2: '99', etco2: '35', temp: '98.4' });

  const [opNoteForm, setOpNoteForm] = useState({
    preOpDiagnosis: '', postOpDiagnosis: '', procedurePerformed: '',
    surgeonName: '', assistantName: '', scrubNurseName: '', circulatingNurseName: '',
    incisionType: '', intraOpFindings: '', operativeSteps: '', closureDetails: '',
    drainsPlaced: '', specimensSent: '', histopathLabTestId: '',
    intraOpComplications: '', postOpInstructions: '', signNote: false
  });

  const [pacuForm, setPacuForm] = useState({
    pacuBed: 'PACU-1',
    pacuActivityScore: 2, pacuRespirationScore: 2, pacuCirculationScore: 2,
    pacuConsciousnessScore: 2, pacuSpo2Score: 2, pacuPainVas: 2,
    pacuVitalsNotes: '', pacuPonv: false, pacuDischargeStatus: 'IN_PACU',
    pushPostOpOrders: false, npoPostOp: true, postOpDietType: 'NPO',
    postOpAnalgesicDrug: 'Inj Paracetamol', postOpAnalgesicDose: '1 gm',
    postOpAnalgesicRoute: 'IV', postOpAnalgesicFreq: 'TID',
    postOpDrainLineType: '', postOpDrainSite: ''
  });

  const [consForm, setConsForm] = useState({
    itemType: 'CONSUMABLE', medicineId: '', itemCode: '', itemName: '',
    lotSerialNo: '', udiCode: '', manufacturer: '', quantity: 1, unitPrice: '0',
    deductPharmacyStock: false, remarks: ''
  });

  const [billForm, setBillForm] = useState({
    billingMode: 'PACKAGE', overridePackageAmount: '', surgeonFee: '', assistantFee: '',
    anesthetistFee: '', otRoomFee: '', discountAmount: '0', paymentMode: 'CASH'
  });

  useEffect(() => {
    if (initialCaseId) setSelectedId(String(initialCaseId));
  }, [initialCaseId]);

  const loadCasesAndRefs = async () => {
    try {
      const [cRes, mRes, lRes] = await Promise.all([
        getOtCases({ page: 0, size: 100 }),
        getPharmacyMedicines({ activeOnly: true }).catch(() => ({ data: [] })),
        getLabTests({ active: true, size: 100 }).catch(() => ({ data: { content: [] } }))
      ]);
      const list = cRes.data?.content || [];
      setCaseList(list);
      setMedicines(Array.isArray(mRes.data) ? mRes.data : (mRes.data?.content || []));
      setLabTests(lRes.data?.content || (Array.isArray(lRes.data) ? lRes.data : []));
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
      setPacForm(f => ({
        ...f,
        allergyDetails: d.readiness?.drugAllergies || '',
        fitnessStatus: 'PENDING'
      }));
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
    }

    if (d.whoChecklist) {
      setWhoForm({
        ...d.whoChecklist,
        countDiscrepancyNotes: d.whoChecklist.countDiscrepancyNotes || ''
      });
    }

    if (d.anesthesiaRecord) {
      const a = d.anesthesiaRecord;
      setAnesthForm({
        anesthesiaType: a.anesthesiaType || 'GA',
        anesthetistName: a.anesthetistName || s.anesthetist || '',
        calledFromWardAt: toDtInput(a.calledFromWardAt),
        holdingArrivedAt: toDtInput(a.holdingArrivedAt),
        wheelInAt: toDtInput(a.wheelInAt),
        inductionAt: toDtInput(a.inductionAt),
        intubationAt: toDtInput(a.intubationAt),
        incisionAt: toDtInput(a.incisionAt),
        closureAt: toDtInput(a.closureAt),
        extubationAt: toDtInput(a.extubationAt),
        wheelOutAt: toDtInput(a.wheelOutAt),
        roomCleanedAt: toDtInput(a.roomCleanedAt),
        airwayDevice: a.airwayDevice || 'ETT',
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
        pacuRespirationScore: n.pacuRespirationScore ?? 2,
        pacuCirculationScore: n.pacuCirculationScore ?? 2,
        pacuConsciousnessScore: n.pacuConsciousnessScore ?? 2,
        pacuSpo2Score: n.pacuSpo2Score ?? 2,
        pacuPainVas: n.pacuPainVas ?? 2,
        pacuVitalsNotes: n.pacuVitalsNotes || '',
        pacuPonv: Boolean(n.pacuPonv),
        pacuDischargeStatus: n.pacuDischargeStatus || 'IN_PACU'
      }));
    } else {
      setOpNoteForm(f => ({
        ...f,
        preOpDiagnosis: d.preOpDiagnosis || '',
        procedurePerformed: s.procedureName || '',
        surgeonName: s.primarySurgeon || '',
        assistantName: s.assistantSurgeon || '',
        scrubNurseName: s.scrubNurse || '',
        circulatingNurseName: s.circulatingNurse || ''
      }));
    }

    setBillForm(bf => ({
      ...bf,
      billingMode: s.billingMode || 'PACKAGE'
    }));
  };

  const loadDetail = async (id = selectedId) => {
    if (!id) {
      setDetail(null);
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

  const handleStatusTransition = async nextStatus => {
    if (!detail) return;
    setBusy(true);
    setNotice(null);
    try {
      const { data } = await updateOtCaseStatus(detail.summary.id, {
        status: nextStatus,
        emergencyOverride: overrideCheck,
        overrideReason
      });
      hydrateDetail(data);
      setNotice({ type: 'success', text: `Case ${data.summary.otCaseNo} moved to ${data.summary.status}.` });
      loadCasesAndRefs();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Unable to change OT case status.') });
    } finally {
      setBusy(false);
    }
  };

  const printConsentForm = () => {
    if (!detail) return;
    const s = detail.summary;
    const win = window.open('', '_blank', 'width=820,height=900');
    if (!win) return;
    win.document.write(`
      <html><head><title>Informed Surgical &amp; Anesthesia Consent - ${s.otCaseNo}</title>
      <style>body{font-family:Arial,sans-serif;padding:28px;line-height:1.5;color:#111}h2{margin:0 0 4px}table{width:100%;border-collapse:collapse;margin:14px 0}td,th{border:1px solid #ccc;padding:8px;font-size:13px}.sig{display:flex;justify-content:space-between;margin-top:46px}.sig div{width:30%;border-top:1px solid #333;padding-top:6px;font-size:12px}</style></head>
      <body>
        <h2>INFORMED SURGICAL &amp; ANESTHESIA CONSENT</h2>
        <div>OT Case: <b>${s.otCaseNo}</b> · Date: ${s.scheduledDate || '-'}</div>
        <table>
          <tr><td><b>Patient Name</b></td><td>${s.patientName} (${s.age || '-'} ${s.ageUnit || ''} / ${s.gender || '-'})</td><td><b>UHID / IPID</b></td><td>${s.pmrn} / ${s.ipid || s.opid || '-'}</td></tr>
          <tr><td><b>Planned Procedure</b></td><td>${s.procedureName} (Side: ${s.laterality})</td><td><b>Primary Surgeon</b></td><td>${s.primarySurgeon}</td></tr>
          <tr><td><b>Anesthetist</b></td><td>${s.anesthetist || '-'}</td><td><b>Pre-Op Diagnosis</b></td><td>${detail.preOpDiagnosis || '-'}</td></tr>
        </table>
        <p>I, <b>${preopForm.consentSignatory || s.patientName}</b> (${preopForm.consentRelation || 'Self/Guardian'}), confirm that the nature, indications, alternatives, expected benefits, and potential risks (including bleeding, infection, reaction to anesthesia, or unforeseen complications) of the above procedure and anesthesia have been explained to me in a language I understand.</p>
        <p>I hereby give consent for the performance of the procedure, administration of anesthesia, blood/blood product transfusion (if required), and histopathological examination of any removed tissue/specimens.</p>
        <div class="sig">
          <div>Patient / Authorized Signatory</div>
          <div>Witness: ${preopForm.consentWitness || '________________'}</div>
          <div>Surgeon / Anesthetist Signature</div>
        </div>
        <script>window.print();</script>
      </body></html>
    `);
    win.document.close();
  };

  const s = detail?.summary;
  const r = detail?.readiness;
  const aldreteTotal =
    Number(pacuForm.pacuActivityScore || 0) +
    Number(pacuForm.pacuRespirationScore || 0) +
    Number(pacuForm.pacuCirculationScore || 0) +
    Number(pacuForm.pacuConsciousnessScore || 0) +
    Number(pacuForm.pacuSpo2Score || 0);

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-heading-row" style={{ marginBottom: 12 }}>
          <div>
            <h2 style={{ margin: 0 }}>OT Clinical &amp; Intra-Op Workbench</h2>
            <p style={{ margin: 0 }}>Manage PAC, Consents, WHO Safety Checklist, Anesthesia Flowsheet, Operative Notes, PACU &amp; Billing.</p>
          </div>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center' }}>
            <select
              value={selectedId}
              onChange={e => setSelectedId(e.target.value)}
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
          <div className={`notice ${notice.type === 'error' ? 'error' : 'success'}`} style={{ marginBottom: 12 }}>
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
                <strong>{s.ipid || s.opid || 'OP'} · {s.billingStatus}</strong>
              </div>
            </div>

            {r && (
              <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap', padding: '10px 12px', background: '#f8fafc', borderRadius: 8, border: '1px solid #e2e8f0', marginBottom: 12 }}>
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

            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
              <div style={{ display: 'flex', gap: 6, flexWrap: 'wrap' }}>
                {[
                  ['PRE_OP_HOLDING', '1. Move to Pre-Op Holding'],
                  ['IN_OT', '2. Wheel Into OT'],
                  ['SURGERY_STARTED', '3. Incision / Surgery Start'],
                  ['SURGERY_COMPLETED', '4. Surgery Completed'],
                  ['RECOVERY_PACU', '5. Shift to PACU'],
                  ['TRANSFERRED_TO_WARD', '6. Transfer to Ward']
                ].map(([st, label]) => (
                  <button
                    key={st}
                    type="button"
                    disabled={busy || s.status === st || s.status === 'CANCELLED'}
                    className={`btn btn-sm ${s.status === st ? 'primary' : 'outline'}`}
                    onClick={() => handleStatusTransition(st)}
                  >
                    {label}
                  </button>
                ))}
              </div>
              <div style={{ display: 'flex', gap: 6, alignItems: 'center', fontSize: 12 }}>
                <label style={{ display: 'flex', alignItems: 'center', gap: 4 }}>
                  <input type="checkbox" checked={overrideCheck} onChange={e => setOverrideCheck(e.target.checked)} />
                  Emergency Gate Override
                </label>
                {overrideCheck && (
                  <input
                    value={overrideReason}
                    onChange={e => setOverrideReason(e.target.value)}
                    placeholder="Override reason..."
                    style={{ padding: '4px 8px', borderRadius: 6, border: '1px solid #cbd5e1', fontSize: 12 }}
                  />
                )}
              </div>
            </div>
          </>
        )}
      </div>

      {detail && (
        <>
          <div className="tabs">
            <button type="button" className={subTab === 'pac' ? 'selected' : ''} onClick={() => setSubTab('pac')}>
              <Stethoscope size={15} /> 1. PAC Assessment
            </button>
            <button type="button" className={subTab === 'preop' ? 'selected' : ''} onClick={() => setSubTab('preop')}>
              <ClipboardCheck size={15} /> 2. Consents &amp; Ward Prep
            </button>
            <button type="button" className={subTab === 'who' ? 'selected' : ''} onClick={() => setSubTab('who')}>
              <ShieldCheck size={15} /> 3. WHO Safety &amp; Counts
            </button>
            <button type="button" className={subTab === 'anesthesia' ? 'selected' : ''} onClick={() => setSubTab('anesthesia')}>
              <Activity size={15} /> 4. Anesthesia &amp; Vitals
            </button>
            <button type="button" className={subTab === 'opnote' ? 'selected' : ''} onClick={() => setSubTab('opnote')}>
              <FileText size={15} /> 5. Operative Note
            </button>
            <button type="button" className={subTab === 'pacu' ? 'selected' : ''} onClick={() => setSubTab('pacu')}>
              <HeartPulse size={15} /> 6. PACU &amp; Post-Op Orders
            </button>
            <button type="button" className={subTab === 'billing' ? 'selected' : ''} onClick={() => setSubTab('billing')}>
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
                    bpSystolic: pacForm.bpSystolic ? Number(pacForm.bpSystolic) : null,
                    bpDiastolic: pacForm.bpDiastolic ? Number(pacForm.bpDiastolic) : null,
                    pulseBpm: pacForm.pulseBpm ? Number(pacForm.pulseBpm) : null,
                    spo2Pct: pacForm.spo2Pct ? Number(pacForm.spo2Pct) : null,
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
              <h2 style={{ marginTop: 0 }}>Pre-Anesthetic Checkup (PAC)</h2>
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
                  <select value={pacForm.fitnessStatus} onChange={e => setPacForm(f => ({ ...f, fitnessStatus: e.target.value }))}>
                    <option value="PENDING">PENDING</option>
                    <option value="FIT">FIT</option>
                    <option value="FIT_WITH_HIGH_RISK">FIT WITH HIGH RISK</option>
                    <option value="DEFERRED">DEFERRED (Optimize)</option>
                    <option value="UNFIT">UNFIT</option>
                  </select>
                </div>
                <div className="field">
                  <label>BP (Sys / Dia) &amp; Pulse / SpO2</label>
                  <div style={{ display: 'flex', gap: 4 }}>
                    <input type="number" placeholder="Sys" value={pacForm.bpSystolic} onChange={e => setPacForm(f => ({ ...f, bpSystolic: e.target.value }))} />
                    <input type="number" placeholder="Dia" value={pacForm.bpDiastolic} onChange={e => setPacForm(f => ({ ...f, bpDiastolic: e.target.value }))} />
                    <input type="number" placeholder="HR" value={pacForm.pulseBpm} onChange={e => setPacForm(f => ({ ...f, pulseBpm: e.target.value }))} />
                    <input type="number" placeholder="SpO2" value={pacForm.spo2Pct} onChange={e => setPacForm(f => ({ ...f, spo2Pct: e.target.value }))} />
                  </div>
                </div>
                <div className="field">
                  <label>Weight (kg) / NPO Hours</label>
                  <div style={{ display: 'flex', gap: 6 }}>
                    <input placeholder="Weight kg" value={pacForm.weightKg} onChange={e => setPacForm(f => ({ ...f, weightKg: e.target.value }))} />
                    <input type="number" min="0" placeholder="NPO hrs" value={pacForm.npoHours} onChange={e => setPacForm(f => ({ ...f, npoHours: e.target.value }))} />
                  </div>
                </div>
                <div className="field">
                  <label>Airway Assessment Notes</label>
                  <input value={pacForm.airwayNotes} onChange={e => setPacForm(f => ({ ...f, airwayNotes: e.target.value }))} placeholder="Mouth opening > 3 fingers, full neck ROM..." />
                </div>
                <div className="field">
                  <label>Allergies Details</label>
                  <input value={pacForm.allergyDetails} onChange={e => setPacForm(f => ({ ...f, allergyDetails: e.target.value }))} placeholder="NKDA or drug allergies" />
                </div>
                <div className="field span-2">
                  <label>Comorbidities &amp; Current Medications</label>
                  <input value={pacForm.comorbidities} onChange={e => setPacForm(f => ({ ...f, comorbidities: e.target.value }))} placeholder="DM / HTN / CAD / Anticoagulants held..." />
                </div>
                <div className="field span-2">
                  <label>Pre-Medication Orders &amp; High Risk Notes</label>
                  <input value={pacForm.preMedicationOrders} onChange={e => setPacForm(f => ({ ...f, preMedicationOrders: e.target.value }))} placeholder="Tab Pantoprazole 40mg, Inj Ondansetron..." />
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
              <div className="section-heading-row" style={{ marginBottom: 12 }}>
                <h2 style={{ margin: 0 }}>Informed Consents &amp; Pre-Op Ward Preparation Checklist</h2>
                <button type="button" className="btn outline btn-sm" onClick={printConsentForm}>
                  <Printer size={14} /> Print Consent Form
                </button>
              </div>
              <div className="four-col-grid" style={{ marginBottom: 14 }}>
                {[
                  ['surgicalConsentSigned', 'Surgical Consent Signed'],
                  ['anesthesiaConsentSigned', 'Anesthesia Consent Signed'],
                  ['highRiskConsentSigned', 'High-Risk Consent (if applicable)'],
                  ['bloodConsentSigned', 'Blood Transfusion Consent']
                ].map(([k, lbl]) => (
                  <label key={k} style={{ display: 'flex', alignItems: 'center', gap: 8, padding: 10, border: '1px solid #cbd5e1', borderRadius: 8 }}>
                    <input type="checkbox" checked={preopForm[k]} onChange={e => setPreopForm(f => ({ ...f, [k]: e.target.checked }))} />
                    <span style={{ fontSize: 13 }}>{lbl}</span>
                  </label>
                ))}
              </div>
              <div className="four-col-grid" style={{ marginBottom: 14 }}>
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
              <div className="four-col-grid" style={{ marginBottom: 14 }}>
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
                  <label key={k} style={{ display: 'flex', alignItems: 'center', gap: 8, padding: 8, background: '#f8fafc', borderRadius: 6 }}>
                    <input type="checkbox" checked={preopForm[k]} onChange={e => setPreopForm(f => ({ ...f, [k]: e.target.checked }))} />
                    <span style={{ fontSize: 12.5 }}>{lbl}</span>
                  </label>
                ))}
                <div className="field">
                  <label>Pre-Op Antibiotic Name</label>
                  <input value={preopForm.preOpAntibioticName} onChange={e => setPreopForm(f => ({ ...f, preOpAntibioticName: e.target.value }))} placeholder="Inj Cefuroxime 1.5g IV" />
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
                    <label key={k} style={{ display: 'flex', gap: 8, marginBottom: 8, fontSize: 12.5 }}>
                      <input type="checkbox" checked={Boolean(whoForm[k])} onChange={e => setWhoForm(f => ({ ...f, [k]: e.target.checked }))} />
                      {lbl}
                    </label>
                  ))}
                  <label style={{ display: 'flex', gap: 8, marginTop: 10, paddingTop: 8, borderTop: '1px solid #e2e8f0', fontWeight: 700, color: '#0f766e' }}>
                    <input type="checkbox" checked={Boolean(whoForm.signInCompleted)} onChange={e => setWhoForm(f => ({ ...f, signInCompleted: e.target.checked }))} />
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
                    <label key={k} style={{ display: 'flex', gap: 8, marginBottom: 8, fontSize: 12.5 }}>
                      <input type="checkbox" checked={Boolean(whoForm[k])} onChange={e => setWhoForm(f => ({ ...f, [k]: e.target.checked }))} />
                      {lbl}
                    </label>
                  ))}
                  <label style={{ display: 'flex', gap: 8, marginTop: 10, paddingTop: 8, borderTop: '1px solid #e2e8f0', fontWeight: 700, color: '#1d4ed8' }}>
                    <input type="checkbox" checked={Boolean(whoForm.timeOutCompleted)} onChange={e => setWhoForm(f => ({ ...f, timeOutCompleted: e.target.checked }))} />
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
                    <label key={k} style={{ display: 'flex', gap: 8, marginBottom: 8, fontSize: 12.5 }}>
                      <input type="checkbox" checked={Boolean(whoForm[k])} onChange={e => setWhoForm(f => ({ ...f, [k]: e.target.checked }))} />
                      {lbl}
                    </label>
                  ))}
                  <label style={{ display: 'flex', gap: 8, marginTop: 10, paddingTop: 8, borderTop: '1px solid #e2e8f0', fontWeight: 700, color: '#7e22ce' }}>
                    <input type="checkbox" checked={Boolean(whoForm.signOutCompleted)} onChange={e => setWhoForm(f => ({ ...f, signOutCompleted: e.target.checked }))} />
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
                setBusy(true);
                try {
                  const toIsoOrNull = v => (v ? (v.length === 16 ? `${v}:00` : v) : null);
                  const { data } = await saveOtAnesthesiaRecord(s.id, {
                    ...anesthForm,
                    calledFromWardAt: toIsoOrNull(anesthForm.calledFromWardAt),
                    holdingArrivedAt: toIsoOrNull(anesthForm.holdingArrivedAt),
                    wheelInAt: toIsoOrNull(anesthForm.wheelInAt),
                    inductionAt: toIsoOrNull(anesthForm.inductionAt),
                    intubationAt: toIsoOrNull(anesthForm.intubationAt),
                    incisionAt: toIsoOrNull(anesthForm.incisionAt),
                    closureAt: toIsoOrNull(anesthForm.closureAt),
                    extubationAt: toIsoOrNull(anesthForm.extubationAt),
                    wheelOutAt: toIsoOrNull(anesthForm.wheelOutAt),
                    roomCleanedAt: toIsoOrNull(anesthForm.roomCleanedAt),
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
              <h2 style={{ marginTop: 0 }}>Intra-Op Anesthesia Record &amp; OT Timestamps</h2>
              <div className="four-col-grid">
                <div className="field">
                  <label>Anesthesia Technique</label>
                  <select value={anesthForm.anesthesiaType} onChange={e => setAnesthForm(f => ({ ...f, anesthesiaType: e.target.value }))}>
                    {['GA', 'SPINAL', 'EPIDURAL', 'CSE', 'REGIONAL', 'SEDATION', 'LOCAL'].map(a => <option key={a} value={a}>{a}</option>)}
                  </select>
                </div>
                <div className="field">
                  <label>Anesthetist Name</label>
                  <input value={anesthForm.anesthetistName} onChange={e => setAnesthForm(f => ({ ...f, anesthetistName: e.target.value }))} />
                </div>
                <div className="field">
                  <label>Airway Device / ETT Size</label>
                  <div style={{ display: 'flex', gap: 6 }}>
                    <select value={anesthForm.airwayDevice} onChange={e => setAnesthForm(f => ({ ...f, airwayDevice: e.target.value }))}>
                      {['ETT', 'LMA', 'MASK', 'TRACHEOSTOMY', 'NONE_REGIONAL'].map(d => <option key={d} value={d}>{d}</option>)}
                    </select>
                    <input value={anesthForm.ettSize} onChange={e => setAnesthForm(f => ({ ...f, ettSize: e.target.value }))} placeholder="Size" />
                  </div>
                </div>
                <div className="field">
                  <label>IV Fluids / EBL / Urine (mL) / Blood Units</label>
                  <div style={{ display: 'flex', gap: 4 }}>
                    <input type="number" title="IV Fluids mL" value={anesthForm.ivFluidsMl} onChange={e => setAnesthForm(f => ({ ...f, ivFluidsMl: e.target.value }))} />
                    <input type="number" title="Blood Loss mL" value={anesthForm.estimatedBloodLossMl} onChange={e => setAnesthForm(f => ({ ...f, estimatedBloodLossMl: e.target.value }))} />
                    <input type="number" title="Urine Output mL" value={anesthForm.urineOutputMl} onChange={e => setAnesthForm(f => ({ ...f, urineOutputMl: e.target.value }))} />
                    <input type="number" title="PRBC Units" value={anesthForm.bloodUnitsTransfused} onChange={e => setAnesthForm(f => ({ ...f, bloodUnitsTransfused: e.target.value }))} />
                  </div>
                </div>
              </div>

              <div className="four-col-grid">
                {[
                  ['wheelInAt', 'Wheel-In OT'],
                  ['inductionAt', 'Induction Start'],
                  ['incisionAt', 'Incision Time'],
                  ['closureAt', 'Closure End'],
                  ['extubationAt', 'Extubation Time'],
                  ['wheelOutAt', 'Wheel-Out to PACU'],
                  ['roomCleanedAt', 'OT Room Cleaned (Frees Suite)']
                ].map(([k, lbl]) => (
                  <div key={k} className="field">
                    <label>{lbl}</label>
                    <div style={{ display: 'flex', gap: 4 }}>
                      <input type="datetime-local" value={anesthForm[k]} onChange={e => setAnesthForm(f => ({ ...f, [k]: e.target.value }))} />
                      <button type="button" className="btn light btn-sm" onClick={() => setAnesthForm(f => ({ ...f, [k]: nowLocalInput() }))}>Now</button>
                    </div>
                  </div>
                ))}
              </div>

              <div className="four-col-grid">
                <div className="field span-2">
                  <label>Induction / Maintenance / Regional Block Agents</label>
                  <input value={anesthForm.inductionAgents} onChange={e => setAnesthForm(f => ({ ...f, inductionAgents: e.target.value }))} placeholder="Propofol 120mg, Fentanyl 100mcg, Atracurium 30mg, Sevoflurane..." />
                </div>
                <div className="field span-2">
                  <label>Intra-Op Drugs &amp; Complications</label>
                  <input value={anesthForm.intraOpDrugsNotes} onChange={e => setAnesthForm(f => ({ ...f, intraOpDrugsNotes: e.target.value }))} placeholder="IV Paracetamol, Ondansetron, Ephedrine..." />
                </div>
              </div>

              <h3>Intra-Op Vitals Flowsheet</h3>
              <div className="four-col-grid" style={{ marginBottom: 8 }}>
                <input placeholder="Time (e.g. 09:30)" value={newVital.time} onChange={e => setNewVital(v => ({ ...v, time: e.target.value }))} />
                <input placeholder="HR (bpm)" value={newVital.hr} onChange={e => setNewVital(v => ({ ...v, hr: e.target.value }))} />
                <input placeholder="BP (120/80)" value={newVital.bp} onChange={e => setNewVital(v => ({ ...v, bp: e.target.value }))} />
                <div style={{ display: 'flex', gap: 4 }}>
                  <input placeholder="SpO2%" value={newVital.spo2} onChange={e => setNewVital(v => ({ ...v, spo2: e.target.value }))} />
                  <input placeholder="EtCO2" value={newVital.etco2} onChange={e => setNewVital(v => ({ ...v, etco2: e.target.value }))} />
                  <button
                    type="button"
                    className="btn outline btn-sm"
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
              {vitalsRows.length > 0 && (
                <div className="table-wrap" style={{ marginBottom: 12 }}>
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
              <h2 style={{ marginTop: 0 }}>Surgeon Operative Note &amp; Specimen Tracking</h2>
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
              <div className="four-col-grid">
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
              <div className="field" style={{ marginBottom: 12 }}>
                <label>Post-Operative Instructions</label>
                <textarea rows={2} value={opNoteForm.postOpInstructions} onChange={e => setOpNoteForm(f => ({ ...f, postOpInstructions: e.target.value }))} placeholder="NPO 6 hrs, IV fluids RL 100ml/hr, vitals q15m x 2h..." />
              </div>
              <label style={{ display: 'flex', alignItems: 'center', gap: 8, marginBottom: 12 }}>
                <input type="checkbox" checked={opNoteForm.signNote} onChange={e => setOpNoteForm(f => ({ ...f, signNote: e.target.checked }))} />
                Sign Operative Note as Primary Surgeon
              </label>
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
                setBusy(true);
                try {
                  const { data } = await saveOtPacuRecovery(s.id, {
                    ...pacuForm,
                    pacuActivityScore: Number(pacuForm.pacuActivityScore),
                    pacuRespirationScore: Number(pacuForm.pacuRespirationScore),
                    pacuCirculationScore: Number(pacuForm.pacuCirculationScore),
                    pacuConsciousnessScore: Number(pacuForm.pacuConsciousnessScore),
                    pacuSpo2Score: Number(pacuForm.pacuSpo2Score),
                    pacuPainVas: Number(pacuForm.pacuPainVas || 0)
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
              <div className="section-heading-row" style={{ marginBottom: 12 }}>
                <h2 style={{ margin: 0 }}>PACU Recovery &amp; Modified Aldrete Score</h2>
                <span className={`pill ${aldreteTotal >= 8 ? 'green' : 'red'}`} style={{ fontSize: 13 }}>
                  Aldrete Score: {aldreteTotal} / 10 {aldreteTotal >= 8 ? '(Fit for Ward)' : '(Hold in PACU)'}
                </span>
              </div>
              <div className="four-col-grid">
                <div className="field">
                  <label>Activity (0-2)</label>
                  <select value={pacuForm.pacuActivityScore} onChange={e => setPacuForm(f => ({ ...f, pacuActivityScore: Number(e.target.value) }))}>
                    <option value={2}>2 — Moves 4 extremities</option>
                    <option value={1}>1 — Moves 2 extremities</option>
                    <option value={0}>0 — Unable to move</option>
                  </select>
                </div>
                <div className="field">
                  <label>Respiration (0-2)</label>
                  <select value={pacuForm.pacuRespirationScore} onChange={e => setPacuForm(f => ({ ...f, pacuRespirationScore: Number(e.target.value) }))}>
                    <option value={2}>2 — Deep breath &amp; cough</option>
                    <option value={1}>1 — Dyspnea / limited</option>
                    <option value={0}>0 — Apneic</option>
                  </select>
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
                  <select value={pacuForm.pacuConsciousnessScore} onChange={e => setPacuForm(f => ({ ...f, pacuConsciousnessScore: Number(e.target.value) }))}>
                    <option value={2}>2 — Fully awake</option>
                    <option value={1}>1 — Arousable on calling</option>
                    <option value={0}>0 — Not responding</option>
                  </select>
                </div>
                <div className="field">
                  <label>O2 Saturation (0-2)</label>
                  <select value={pacuForm.pacuSpo2Score} onChange={e => setPacuForm(f => ({ ...f, pacuSpo2Score: Number(e.target.value) }))}>
                    <option value={2}>2 — SpO2 &gt; 92% room air</option>
                    <option value={1}>1 — Needs O2 &gt; 90%</option>
                    <option value={0}>0 — SpO2 &lt; 90% even with O2</option>
                  </select>
                </div>
                <div className="field">
                  <label>Pain VAS (0-10) / PACU Bed</label>
                  <div style={{ display: 'flex', gap: 6 }}>
                    <input type="number" min="0" max="10" value={pacuForm.pacuPainVas} onChange={e => setPacuForm(f => ({ ...f, pacuPainVas: e.target.value }))} />
                    <input value={pacuForm.pacuBed} onChange={e => setPacuForm(f => ({ ...f, pacuBed: e.target.value }))} placeholder="PACU-1" />
                  </div>
                </div>
                <div className="field">
                  <label>PACU Disposition</label>
                  <select value={pacuForm.pacuDischargeStatus} onChange={e => setPacuForm(f => ({ ...f, pacuDischargeStatus: e.target.value }))}>
                    <option value="IN_PACU">IN PACU MONITORING</option>
                    <option value="CLEARED_TO_WARD">CLEARED TO WARD</option>
                    <option value="TRANSFERRED_ICU">TRANSFERRED TO ICU</option>
                  </select>
                </div>
                <div className="field">
                  <label>PACU Vitals / Dressing Notes</label>
                  <input value={pacuForm.pacuVitalsNotes} onChange={e => setPacuForm(f => ({ ...f, pacuVitalsNotes: e.target.value }))} placeholder="Dressing dry & intact, vitals stable" />
                </div>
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
                          <input value={pacuForm.postOpAnalgesicDose} onChange={e => setPacuForm(f => ({ ...f, postOpAnalgesicDose: e.target.value }))} />
                          <input value={pacuForm.postOpAnalgesicRoute} onChange={e => setPacuForm(f => ({ ...f, postOpAnalgesicRoute: e.target.value }))} />
                          <input value={pacuForm.postOpAnalgesicFreq} onChange={e => setPacuForm(f => ({ ...f, postOpAnalgesicFreq: e.target.value }))} />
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
                    <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
                      <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                        <input type="checkbox" checked={consForm.deductPharmacyStock} onChange={e => setConsForm(f => ({ ...f, deductPharmacyStock: e.target.checked }))} />
                        Deduct FEFO Pharmacy Stock
                      </label>
                    </div>
                  </div>
                  <div className="form-actions">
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
                      <tr><th>Type</th><th>Item</th><th>Batch / Lot / UDI</th><th>Qty x Rate</th><th>Total</th><th>Billed</th></tr>
                    </thead>
                    <tbody>
                      {(detail.consumables || []).length === 0 ? (
                        <tr><td colSpan={6} className="empty">No consumables or implants logged yet.</td></tr>
                      ) : (
                        detail.consumables.map(c => (
                          <tr key={c.id}>
                            <td><span className="pill blue">{c.itemType}</span></td>
                            <td><b>{c.itemName}</b><small>{c.manufacturer || c.itemCode || '-'}</small></td>
                            <td>{c.batchNo || c.lotSerialNo || '-'}<small>{c.udiCode || '-'}</small></td>
                            <td>{c.quantity} x {formatMoney(c.unitPrice)}</td>
                            <td><b>{formatMoney(c.totalAmount)}</b></td>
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
                          </select>
                        </div>
                        {billForm.billingMode === 'PACKAGE' ? (
                          <div className="field">
                            <label>Package Override (₹, optional)</label>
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
