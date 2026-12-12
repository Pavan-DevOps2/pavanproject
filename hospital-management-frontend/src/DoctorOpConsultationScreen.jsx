import React, { useEffect, useMemo, useRef, useState } from 'react';
import { jsPDF } from 'jspdf';
import autoTable from 'jspdf-autotable';
import {
  CheckCircle2,
  ClipboardCheck,
  Clock,
  Edit3,
  FlaskConical,
  Lock,
  PlusCircle,
  Printer,
  RefreshCw,
  Save,
  Scan,
  Stethoscope,
  Trash2,
  UserPlus,
  Users,
  X
} from 'lucide-react';
import {
  completeOpConsultation,
  createLabOrder,
  createRadiologyOrder,
  getDoctorOpQueue,
  getLabTests,
  getOpConsultationDetail,
  getOpConsultationHistory,
  getOpDepartments,
  getPharmacyMedicines,
  getRadiologyStudies,
  saveOpConsultationDetail
} from './api';
import PaginationBar, { usePagination } from './PaginationBar';
import SuggestionSelectInput from './SuggestionSelectInput';
import {
  calculateRxQuantity,
  MEDICATION_FREQUENCIES,
  MEDICATION_ROUTES,
  normalizeFrequencyOption,
  normalizeRouteOption
} from './clinicalOptions';
import { applyPageFooters, getPrintConfig } from './pdfReportUtils';
import { extractErrorMessage, formatMoney, getTodayIso, scrollElementIntoView } from './opUtils';

function unwrapArray(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.items)) return data.items;
  return [];
}

function findRxMedicine(rx, medList = []) {
  if (!rx) return null;
  if (rx.medicineId) {
    const byId = medList.find(m => String(m.id) === String(rx.medicineId));
    if (byId) return byId;
  }
  const name = String(rx.drugName || '').trim().toLowerCase();
  if (!name) return null;
  return medList.find(m => String(m.name || '').trim().toLowerCase() === name) || null;
}

function isTabletMedicine(rx, medList = []) {
  const med = findRxMedicine(rx, medList);
  return String(med?.category || '').trim().toUpperCase() === 'TABLET';
}

function printOpPrescriptionPdf(consult) {
  if (!consult) return;
  const doc = new jsPDF({ orientation: 'portrait', unit: 'mm', format: 'a4' });
  doc.setFont('helvetica', 'bold');
  doc.setFontSize(13);
  doc.setTextColor(13, 148, 136);
  doc.text('OUTPATIENT CLINICAL CONSULTATION & PRESCRIPTION (Rx)', 14, 16);

  doc.setFont('helvetica', 'normal');
  doc.setFontSize(9);
  doc.setTextColor(30, 41, 59);
  doc.text(
    `Patient: ${consult.patientName}   |   UHID: ${consult.pmrn || '-'}   |   OPID: ${consult.opid}`,
    14,
    24
  );
  doc.text(
    `Age/Sex: ${consult.age || '-'}${consult.ageUnit || 'Y'} / ${consult.gender || '-'}   |   Doctor: ${consult.doctor || '-'} (${consult.specialization || '-'})`,
    14,
    29.5
  );
  doc.text(
    `Vitals: BP ${consult.bpSystolic || '-'}/${consult.bpDiastolic || '-'} | Pulse ${consult.pulseBpm || '-'} | Temp ${consult.tempF || '-'}°F | SpO2 ${consult.spo2Pct || '-'}% | Wt ${consult.weightKg || '-'}kg`,
    14,
    35
  );

  let y = 42;
  const addBlock = (label, val) => {
    if (!val) return;
    doc.setFont('helvetica', 'bold');
    doc.text(`${label}:`, 14, y);
    doc.setFont('helvetica', 'normal');
    const lines = doc.splitTextToSize(String(val), 145);
    doc.text(lines, 52, y);
    y += Math.max(5.5, lines.length * 4.5) + 1.5;
  };
  addBlock('Allergies', consult.allergies);
  addBlock('Chief Complaints', consult.chiefComplaints);
  addBlock('Examination', consult.examinationFindings);
  addBlock('Diagnosis', consult.provisionalDiagnosis || '');

  if ((consult.prescriptions || []).length > 0) {
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(10);
    doc.setTextColor(15, 23, 42);
    doc.text('Prescription (Rx)', 14, y + 2);
    autoTable(doc, {
      startY: y + 4,
      margin: { left: 14, right: 14 },
      head: [['#', 'Medicine', 'Dose', 'Route', 'Frequency', 'Days', 'Qty', 'Instructions']],
      body: consult.prescriptions.map((rx, idx) => [
        idx + 1,
        rx.drugName,
        rx.dose || '-',
        normalizeRouteOption(rx.route || 'ORAL'),
        normalizeFrequencyOption(rx.frequency || 'BD'),
        rx.durationDays || '-',
        rx.quantity || calculateRxQuantity(rx.frequency, rx.durationDays),
        rx.instructions || '-'
      ]),
      styles: { fontSize: 8 }
    });
    y = doc.lastAutoTable.finalY + 6;
  }

  const allLabRows = [
    ...(consult.labOrders || []).map(o => ({
      orderNo: o.labOrderNo || '-',
      tests: (o.tests || []).map(t => t.testName || t.testCode).join(', ') || '-',
      priority: o.priority || 'ROUTINE',
      billing: o.billingStatus || 'UNBILLED',
      status: o.status || 'ORDERED'
    })),
    ...(consult.pendingLabItems || []).map(it => ({
      orderNo: 'PENDING',
      tests: `${it.testCode ? `${it.testCode} · ` : ''}${it.testName}`,
      priority: it.priority || 'ROUTINE',
      billing: 'UNBILLED',
      status: 'DRAFT'
    }))
  ];

  if (allLabRows.length > 0) {
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(10);
    doc.setTextColor(15, 23, 42);
    doc.text('Laboratory Investigations Ordered', 14, y + 2);
    autoTable(doc, {
      startY: y + 4,
      margin: { left: 14, right: 14 },
      head: [['#', 'Order No', 'Tests', 'Priority', 'Billing', 'Status']],
      body: allLabRows.map((o, idx) => [idx + 1, o.orderNo, o.tests, o.priority, o.billing, o.status]),
      styles: { fontSize: 8 }
    });
    y = doc.lastAutoTable.finalY + 6;
  }

  const allRadRows = [
    ...(consult.radiologyOrders || []).map(r => ({
      orderNo: r.radOrderNo || '-',
      studies: (r.items || []).map(i => `${i.studyName || i.studyCode}${i.modalityType ? ` (${i.modalityType})` : ''}`).join(', ') || '-',
      priority: r.priority || 'ROUTINE',
      billing: r.billingStatus || 'UNBILLED',
      status: r.status || 'ORDERED'
    })),
    ...(consult.pendingRadItems || []).map(it => ({
      orderNo: 'PENDING',
      studies: `${it.studyName}${it.modalityType ? ` (${it.modalityType})` : ''}`,
      priority: it.priority || 'ROUTINE',
      billing: 'UNBILLED',
      status: 'DRAFT'
    }))
  ];

  if (allRadRows.length > 0) {
    doc.setFont('helvetica', 'bold');
    doc.setFontSize(10);
    doc.setTextColor(15, 23, 42);
    doc.text('Radiology / Imaging Scans Ordered', 14, y + 2);
    autoTable(doc, {
      startY: y + 4,
      margin: { left: 14, right: 14 },
      head: [['#', 'Order No', 'Study (Investigation)', 'Priority', 'Billing', 'Status']],
      body: allRadRows.map((r, idx) => [idx + 1, r.orderNo, r.studies, r.priority, r.billing, r.status]),
      styles: { fontSize: 8 }
    });
    y = doc.lastAutoTable.finalY + 6;
  }

  doc.setFontSize(9);
  doc.setTextColor(30, 41, 59);
  addBlock('Clinical Advice', consult.clinicalAdvice);
  if (consult.followUpDate) addBlock('Follow-up Date', consult.followUpDate);
  if (consult.admissionAdvised) addBlock('IP Admission Advised', consult.admissionAdviceNotes || 'Yes');

  applyPageFooters(doc, getPrintConfig(), `OP Rx — ${consult.opid}`, { marginX: 14, alwaysShowPageNumber: true });
  doc.save(`OP_Rx_${consult.opid}.pdf`);
}

function buildFormFromDetail(data) {
  return {
    chiefComplaints: data?.chiefComplaints || '',
    historyOfPresentIllness: data?.historyOfPresentIllness || '',
    pastHistory: data?.pastHistory || '',
    allergies: data?.allergies || '',
    bpSystolic: data?.bpSystolic ?? '',
    bpDiastolic: data?.bpDiastolic ?? '',
    pulseBpm: data?.pulseBpm ?? '',
    tempF: data?.tempF ?? '',
    spo2Pct: data?.spo2Pct ?? '',
    weightKg: data?.weightKg ?? '',
    heightCm: data?.heightCm ?? '',
    examinationFindings: data?.examinationFindings || '',
    provisionalDiagnosis: data?.provisionalDiagnosis || '',
    clinicalAdvice: data?.clinicalAdvice || '',
    followUpDate: data?.followUpDate || '',
    admissionAdvised: Boolean(data?.admissionAdvised),
    admissionAdviceNotes: data?.admissionAdviceNotes || '',
    prescriptions: (data?.prescriptions || []).map(p => ({
      ...p,
      route: normalizeRouteOption(p.route || 'ORAL'),
      frequency: normalizeFrequencyOption(p.frequency || 'BD')
    }))
  };
}

export default function DoctorOpConsultationScreen({ preselectedOpid = '' }) {
  const [queueDate, setQueueDate] = useState(getTodayIso());
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [deptFilter, setDeptFilter] = useState('');
  const [searchQuery, setSearchQuery] = useState('');
  const [queue, setQueue] = useState([]);
  const [queueLoading, setQueueLoading] = useState(false);

  const [selectedOpid, setSelectedOpid] = useState(preselectedOpid || '');
  const [detail, setDetail] = useState(null);
  const [visitHistory, setVisitHistory] = useState([]);
  const [historyExpanded, setHistoryExpanded] = useState(true);
  const [detailLoading, setDetailLoading] = useState(false);

  const [departments, setDepartments] = useState([]);
  const [medicines, setMedicines] = useState([]);
  const [labTests, setLabTests] = useState([]);
  const [radStudies, setRadStudies] = useState([]);
  const [labSearchQuery, setLabSearchQuery] = useState('');
  const [radSearchQuery, setRadSearchQuery] = useState('');
  const [pendingLabItems, setPendingLabItems] = useState([]);
  const [pendingRadItems, setPendingRadItems] = useState([]);

  const [form, setForm] = useState({
    chiefComplaints: '',
    historyOfPresentIllness: '',
    pastHistory: '',
    allergies: '',
    bpSystolic: '',
    bpDiastolic: '',
    pulseBpm: '',
    tempF: '',
    spo2Pct: '',
    weightKg: '',
    heightCm: '',
    examinationFindings: '',
    provisionalDiagnosis: '',
    clinicalAdvice: '',
    followUpDate: '',
    admissionAdvised: false,
    admissionAdviceNotes: '',
    prescriptions: []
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

  const [busy, setBusy] = useState(false);
  const [isEditUnlocked, setIsEditUnlocked] = useState(false);
  const [editReason, setEditReason] = useState('');
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);
  const consultFormRef = useRef(null);
  const editReasonRef = useRef(null);
  const shouldScrollRef = useRef(Boolean(preselectedOpid));

  const isCompleted = detail?.consultationStatus === 'COMPLETED';
  const isLocked = isCompleted && !isEditUnlocked;

  const loadQueue = async () => {
    setQueueLoading(true);
    try {
      const { data } = await getDoctorOpQueue({
        date: queueDate || undefined,
        specialization: deptFilter || undefined
      });
      setQueue(unwrapArray(data));
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load OP queue.'));
    } finally {
      setQueueLoading(false);
    }
  };

  useEffect(() => {
    loadQueue();
  }, [queueDate, deptFilter]);

  useEffect(() => {
    getOpDepartments(false).then(r => setDepartments(unwrapArray(r.data))).catch(() => {});
    getPharmacyMedicines({ activeOnly: true }).then(r => setMedicines(unwrapArray(r.data))).catch(() => {});
    getLabTests({ active: true, size: 200 }).then(r => setLabTests(unwrapArray(r.data))).catch(() => {});
    getRadiologyStudies({ activeOnly: true }).then(r => setRadStudies(unwrapArray(r.data))).catch(() => {});
  }, []);

  useEffect(() => {
    if (preselectedOpid) {
      shouldScrollRef.current = true;
      setSelectedOpid(preselectedOpid);
    }
  }, [preselectedOpid]);

  const loadConsultation = async opid => {
    if (!opid) {
      setDetail(null);
      setVisitHistory([]);
      return;
    }
    setDetailLoading(true);
    setIsEditUnlocked(false);
    setEditReason('');
    setLabSearchQuery('');
    setRadSearchQuery('');
    setPendingLabItems([]);
    setPendingRadItems([]);
    setNotice('');
    setIsError(false);
    try {
      const [{ data }, histRes] = await Promise.all([
        getOpConsultationDetail(opid),
        getOpConsultationHistory(opid).catch(() => ({ data: [] }))
      ]);
      setDetail(data);
      setVisitHistory(unwrapArray(histRes.data));
      setHistoryExpanded(true);
      setForm(buildFormFromDetail(data));
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load OP consultation details.'));
    } finally {
      setDetailLoading(false);
    }
  };

  useEffect(() => {
    if (selectedOpid) {
      loadConsultation(selectedOpid);
    }
  }, [selectedOpid]);

  useEffect(() => {
    if (!detailLoading && detail && shouldScrollRef.current && consultFormRef.current) {
      shouldScrollRef.current = false;
      requestAnimationFrame(() => {
        if (consultFormRef.current) {
          scrollElementIntoView(consultFormRef.current, 'start');
        }
      });
    }
  }, [detailLoading, detail]);

  const openConsultation = opid => {
    if (!opid) return;
    shouldScrollRef.current = true;
    if (selectedOpid === opid) {
      loadConsultation(opid);
    } else {
      setSelectedOpid(opid);
    }
  };

  const waitingCount = useMemo(() => queue.filter(i => (i.consultationStatus || 'WAITING') === 'WAITING').length, [queue]);
  const inConsultCount = useMemo(() => queue.filter(i => i.consultationStatus === 'IN_CONSULT').length, [queue]);
  const completedCount = useMemo(() => queue.filter(i => i.consultationStatus === 'COMPLETED').length, [queue]);

  const filteredQueue = useMemo(() => {
    const q = searchQuery.trim().toLowerCase();
    return queue.filter(item => {
      const st = item.consultationStatus || 'WAITING';
      if (statusFilter !== 'ALL' && st !== statusFilter) return false;
      if (!q) return true;
      return `${item.patientName || ''} ${item.opid || ''} ${item.pmrn || ''} ${item.doctor || ''} ${item.specialization || ''} ${item.provisionalDiagnosis || ''}`
        .toLowerCase()
        .includes(q);
    });
  }, [queue, statusFilter, searchQuery]);

  const queuePag = usePagination(filteredQueue, 10);

  const bmi = useMemo(() => {
    const w = parseFloat(form.weightKg);
    const hCm = parseFloat(form.heightCm);
    if (!w || !hCm || hCm <= 0) return '';
    const hM = hCm / 100;
    return (w / (hM * hM)).toFixed(1);
  }, [form.weightKg, form.heightCm]);

  const buildPayload = () => ({
    chiefComplaints: form.chiefComplaints,
    historyOfPresentIllness: form.historyOfPresentIllness,
    pastHistory: form.pastHistory,
    allergies: form.allergies,
    bpSystolic: form.bpSystolic !== '' ? Number(form.bpSystolic) : null,
    bpDiastolic: form.bpDiastolic !== '' ? Number(form.bpDiastolic) : null,
    pulseBpm: form.pulseBpm !== '' ? Number(form.pulseBpm) : null,
    tempF: form.tempF !== '' ? Number(form.tempF) : null,
    spo2Pct: form.spo2Pct !== '' ? Number(form.spo2Pct) : null,
    weightKg: form.weightKg !== '' ? Number(form.weightKg) : null,
    heightCm: form.heightCm !== '' ? Number(form.heightCm) : null,
    examinationFindings: form.examinationFindings,
    provisionalDiagnosis: form.provisionalDiagnosis,
    icdCode: null,
    clinicalAdvice: form.clinicalAdvice,
    followUpDate: form.followUpDate || null,
    admissionAdvised: Boolean(form.admissionAdvised),
    admissionAdviceNotes: form.admissionAdviceNotes,
    editReason: isCompleted ? editReason.trim() : null,
    prescriptions: form.prescriptions
      .filter(rx => rx.drugName && rx.drugName.trim())
      .map(rx => {
        const tabletMode = isTabletMedicine(rx, medicines);
        const days = tabletMode ? (rx.durationDays ? Number(rx.durationDays) : 1) : null;
        const qty = tabletMode
          ? calculateRxQuantity(rx.frequency, days)
          : (rx.quantity ? Number(rx.quantity) : 1);
        return {
          ...rx,
          medicineId: rx.medicineId ? Number(rx.medicineId) : null,
          durationDays: days,
          quantity: qty
        };
      })
  });

  const submitPendingOrders = async consultDetail => {
    const validLabs = pendingLabItems.filter(r => r.labTestId);
    const validRads = pendingRadItems.filter(r => r.studyId);

    const labByPriority = new Map();
    for (const r of validLabs) {
      const p = r.priority || 'ROUTINE';
      if (!labByPriority.has(p)) labByPriority.set(p, new Set());
      labByPriority.get(p).add(Number(r.labTestId));
    }
    for (const [priority, idSet] of labByPriority.entries()) {
      await createLabOrder({
        encounterType: 'OP',
        patientId: consultDetail.patientId,
        opid: consultDetail.opid,
        orderingDoctor: consultDetail.doctor,
        priority,
        billingStatus: 'UNBILLED',
        notes: 'Ordered from OP Consultation',
        testIds: [...idSet]
      });
    }

    const radByPriority = new Map();
    for (const r of validRads) {
      const p = r.priority || 'ROUTINE';
      if (!radByPriority.has(p)) radByPriority.set(p, new Set());
      radByPriority.get(p).add(Number(r.studyId));
    }
    for (const [priority, idSet] of radByPriority.entries()) {
      await createRadiologyOrder({
        encounterType: 'OP',
        patientId: consultDetail.patientId,
        opid: consultDetail.opid,
        orderingDoctor: consultDetail.doctor,
        priority,
        billingStatus: 'UNBILLED',
        clinicalIndication: form.provisionalDiagnosis || form.chiefComplaints || 'OP consultation order',
        notes: 'Ordered from OP Consultation',
        studyIds: [...idSet]
      });
    }

    return { labCount: validLabs.length, radCount: validRads.length };
  };

  const validatePrescriptions = () => {
    for (const rx of form.prescriptions) {
      const hasMed = Boolean(rx.drugName && rx.drugName.trim());
      const tabletMode = isTabletMedicine(rx, medicines);
      if (hasMed) {
        if (tabletMode) {
          const days = Number(rx.durationDays);
          if (!rx.durationDays || Number.isNaN(days) || days < 1) {
            setIsError(true);
            setNotice(`Enter mandatory Days (>= 1) for medicine "${rx.drugName.trim()}".`);
            return false;
          }
        } else {
          const qty = Number(rx.quantity);
          if (!rx.quantity || Number.isNaN(qty) || qty < 1) {
            setIsError(true);
            setNotice(`Enter mandatory Qty (>= 1) for medicine "${rx.drugName.trim()}".`);
            return false;
          }
        }
      } else if (rx.durationDays || rx.quantity) {
        setIsError(true);
        setNotice('Enter Medicine Name or remove empty Rx row.');
        return false;
      }
    }
    return true;
  };

  const handleSave = async e => {
    e.preventDefault();
    if (!selectedOpid || !validatePrescriptions()) return;
    if (isLocked) return;
    if (isCompleted && !editReason.trim()) {
      setIsError(true);
      setNotice('Please enter mandatory Reason for Edit before saving changes to a completed consultation.');
      requestAnimationFrame(() => editReasonRef.current?.focus());
      return;
    }
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const { data: saved } = await saveOpConsultationDetail(selectedOpid, buildPayload());
      const { labCount, radCount } = await submitPendingOrders(saved);
      const { data: refreshed } = (labCount > 0 || radCount > 0)
        ? await getOpConsultationDetail(selectedOpid)
        : { data: saved };
      setDetail(refreshed);
      setForm(buildFormFromDetail(refreshed));
      setIsEditUnlocked(false);
      setEditReason('');
      setLabSearchQuery('');
      setRadSearchQuery('');
      setPendingLabItems([]);
      setPendingRadItems([]);
      setNotice(
        `Saved OP clinical notes & Rx for ${refreshed.opid}` +
          (labCount > 0 ? ` · +${labCount} Lab test(s)` : '') +
          (radCount > 0 ? ` · +${radCount} Radiology scan(s)` : '') +
          '.'
      );
      loadQueue();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to save OP consultation.'));
    } finally {
      setBusy(false);
    }
  };

  const handleComplete = async () => {
    if (!selectedOpid || !validatePrescriptions()) return;
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const { data: saved } = await saveOpConsultationDetail(selectedOpid, buildPayload());
      await submitPendingOrders(saved);
      const { data } = await completeOpConsultation(selectedOpid);
      setSelectedOpid('');
      setDetail(null);
      setVisitHistory([]);
      setLabSearchQuery('');
      setRadSearchQuery('');
      setPendingLabItems([]);
      setPendingRadItems([]);
      setNotice(`Marked OP consultation ${data.opid} as COMPLETED.`);
      loadQueue();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to complete OP consultation.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card" style={{ paddingBottom: 18 }}>
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 12,
            flexWrap: 'wrap',
            marginBottom: 14
          }}
        >
          <div className="section-title" style={{ margin: 0 }}>
            <div className="section-icon">
              <Stethoscope size={18} />
            </div>
            <div>
              <h2>OP Clinical Consultation Workbench (OPD EMR)</h2>
              <p>
                Review outpatient visits in a dashboard worklist, click any patient to record
                vitals, SOAP notes, Rx, lab/scan orders, or IP admission referral.
              </p>
            </div>
          </div>

          <button
            type="button"
            className="btn outline btn-sm"
            onClick={loadQueue}
            disabled={queueLoading}
          >
            <RefreshCw size={14} /> Refresh Queue
          </button>
        </div>

        <div className="four-col-grid" style={{ marginBottom: 14 }}>
          <div className="field">
            <label>Visit Date</label>
            <input
              type="date"
              value={queueDate}
              onChange={e => setQueueDate(e.target.value)}
            />
          </div>
          <div className="field">
            <label>Department</label>
            <select value={deptFilter} onChange={e => setDeptFilter(e.target.value)}>
              <option value="">All Departments</option>
              {departments.map(d => (
                <option key={d.id || d.name} value={d.name}>
                  {d.name}
                </option>
              ))}
            </select>
          </div>
          <div className="field">
            <label>Consultation Status</label>
            <select value={statusFilter} onChange={e => setStatusFilter(e.target.value)}>
              <option value="ALL">All Statuses ({queue.length})</option>
              <option value="WAITING">Waiting ({waitingCount})</option>
              <option value="IN_CONSULT">In Consult ({inConsultCount})</option>
              <option value="COMPLETED">Completed ({completedCount})</option>
            </select>
          </div>
          <div className="field">
            <label>Search Patient / OPID / Doctor</label>
            <input
              value={searchQuery}
              onChange={e => setSearchQuery(e.target.value)}
              placeholder="Name, OPID, UHID, or Doctor..."
            />
          </div>
        </div>

        <div className="four-col-grid" style={{ marginBottom: 0 }}>
          <button
            type="button"
            className={`stat stat-clickable ${statusFilter === 'ALL' ? 'active' : ''}`}
            onClick={() => setStatusFilter('ALL')}
          >
            <div className="stat-icon blue"><Users /></div>
            <div>
              <small>Total OP Queue</small>
              <strong>{queue.length}</strong>
            </div>
          </button>
          <button
            type="button"
            className={`stat stat-clickable ${statusFilter === 'WAITING' ? 'active' : ''}`}
            onClick={() => setStatusFilter('WAITING')}
          >
            <div className="stat-icon" style={{ background: '#fef3c7', color: '#b45309' }}><Clock /></div>
            <div>
              <small>Waiting</small>
              <strong>{waitingCount}</strong>
            </div>
          </button>
          <button
            type="button"
            className={`stat stat-clickable ${statusFilter === 'IN_CONSULT' ? 'active' : ''}`}
            onClick={() => setStatusFilter('IN_CONSULT')}
          >
            <div className="stat-icon purple"><Stethoscope /></div>
            <div>
              <small>In Consultation</small>
              <strong>{inConsultCount}</strong>
            </div>
          </button>
          <button
            type="button"
            className={`stat stat-clickable ${statusFilter === 'COMPLETED' ? 'active' : ''}`}
            onClick={() => setStatusFilter('COMPLETED')}
          >
            <div className="stat-icon green"><ClipboardCheck /></div>
            <div>
              <small>Completed</small>
              <strong>{completedCount}</strong>
            </div>
          </button>
        </div>
      </div>

      <div className="card search-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, flexWrap: 'wrap', marginBottom: 12 }}>
          <h2 style={{ margin: 0 }}>
            Outpatient Consultation List ({filteredQueue.length} / {queue.length})
          </h2>
          {queueLoading && <small className="muted">Loading OP queue...</small>}
        </div>

        <div className="table-wrap">
          <table className="data-table fit-page-table">
            <thead>
              <tr>
                <th style={{ width: '15%' }}>OPID / Time</th>
                <th style={{ width: '19%' }}>Patient / UHID</th>
                <th style={{ width: '11%' }}>Age / Sex</th>
                <th style={{ width: '18%' }}>Doctor &amp; Dept</th>
                <th style={{ width: '15%' }}>Diagnosis / Advice</th>
                <th style={{ width: '10%' }}>Status</th>
                <th style={{ width: '12%' }}>Action</th>
              </tr>
            </thead>
            <tbody>
              {filteredQueue.length === 0 ? (
                <tr>
                  <td colSpan={7} className="empty">
                    No outpatient consultations match the selected date/filters.
                  </td>
                </tr>
              ) : (
                queuePag.pagedItems.map(item => {
                  const isSelected = selectedOpid === item.opid;
                  const st = item.consultationStatus || 'WAITING';
                  return (
                    <tr
                      key={item.opid}
                      className={`clickable-row ${isSelected ? 'row-selected' : ''}`}
                      onClick={() => openConsultation(item.opid)}
                    >
                      <td>
                        <b>{item.opid}</b>
                        <small>
                          {item.createdAt
                            ? new Date(item.createdAt).toLocaleTimeString('en-IN', { hour: '2-digit', minute: '2-digit' })
                            : item.registrationDate}
                        </small>
                      </td>
                      <td>
                        <b>{item.patientName}</b>
                        <small>{item.pmrn || '-'} · {item.mobileNumber || '-'}</small>
                      </td>
                      <td>{item.age || '-'}{item.ageUnit || 'Y'} / {item.gender || '-'}</td>
                      <td>
                        <div>{item.doctor}</div>
                        <small>{item.specialization} · {item.unitName || '-'}</small>
                      </td>
                      <td>
                        {item.provisionalDiagnosis || <span className="muted">Pending consult</span>}
                        {item.admissionAdvised && (
                          <div><span className="pill red" style={{ marginTop: 3 }}>IP Advised</span></div>
                        )}
                      </td>
                      <td>
                        <span className={`pill ${st === 'COMPLETED' ? 'green' : st === 'IN_CONSULT' ? 'amber' : ''}`}>
                          {st}
                        </span>
                      </td>
                      <td onClick={e => e.stopPropagation()} style={{ whiteSpace: 'nowrap' }}>
                        <button
                          type="button"
                          className={`btn btn-sm ${isSelected ? 'primary' : 'outline'}`}
                          style={{ whiteSpace: 'nowrap', display: 'inline-flex', alignItems: 'center', gap: 5 }}
                          onClick={() => openConsultation(item.opid)}
                        >
                          <Stethoscope size={13} /> {isSelected ? 'Active' : 'Consult'}
                        </button>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar {...queuePag.paginationProps} />
      </div>

      {notice && (
        <div className={`notice ${isError ? 'error' : 'success'}`}>
          <span>{notice}</span>
          <button type="button" className="notice-close" onClick={() => setNotice('')}>×</button>
        </div>
      )}

      {detailLoading && (
        <div className="card form-card">
          <div className="empty">Loading OP consultation record...</div>
        </div>
      )}

      {!detailLoading && detail && (
        <form ref={consultFormRef} className="card form-card" onSubmit={handleSave}>
          <div className="saved-ticket" style={{ marginTop: 0, marginBottom: 16 }}>
            <div>
              <strong>{detail.patientName} · {detail.opid}</strong>
              <span>
                UHID: {detail.pmrn} · {detail.age || '-'}{detail.ageUnit || 'Y'} / {detail.gender || '-'} ·{' '}
                {detail.doctor} ({detail.specialization}) · Status: <b>{detail.consultationStatus}</b>
              </span>
            </div>
            <div className="row-actions" style={{ gap: 8 }}>
              <button
                type="button"
                className="btn outline btn-sm"
                onClick={() => printOpPrescriptionPdf({ ...detail, ...form, pendingLabItems, pendingRadItems })}
              >
                <Printer size={14} /> Print OP Rx PDF
              </button>
              {isLocked && (
                <button
                  type="button"
                  className="btn primary btn-sm"
                  onClick={() => {
                    setIsEditUnlocked(true);
                    setNotice('');
                    setIsError(false);
                    requestAnimationFrame(() => editReasonRef.current?.focus());
                  }}
                >
                  <Edit3 size={14} /> Edit Consult
                </button>
              )}
              {isCompleted && isEditUnlocked && (
                <button
                  type="button"
                  className="btn outline btn-sm"
                  onClick={() => {
                    setForm(buildFormFromDetail(detail));
                    setPendingLabItems([]);
                    setPendingRadItems([]);
                    setEditReason('');
                    setIsEditUnlocked(false);
                  }}
                >
                  Cancel Edit
                </button>
              )}
              <button
                type="button"
                className="btn light btn-sm"
                onClick={() => {
                  setSelectedOpid('');
                  setDetail(null);
                  setVisitHistory([]);
                  setIsEditUnlocked(false);
                  setEditReason('');
                }}
              >
                <X size={14} /> Close
              </button>
            </div>
          </div>

          {isCompleted && (
            <div
              style={{
                border: `1px solid ${isLocked ? '#cbd5e1' : '#fcd34d'}`,
                background: isLocked ? '#f8fafc' : '#fffbeb',
                borderRadius: 9,
                padding: '10px 14px',
                marginBottom: 16
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8, fontSize: 12.5 }}>
                <span style={{ color: isLocked ? '#334155' : '#92400e', fontWeight: 600 }}>
                  {isLocked ? (
                    <>
                      <Lock size={14} style={{ verticalAlign: 'middle', marginRight: 5 }} />
                      Completed Consultation (Read-Only){detail.completedBy ? ` · Completed by ${detail.completedBy}` : ''}
                      {detail.completedAt ? ` on ${new Date(detail.completedAt).toLocaleString('en-IN')}` : ''}
                    </>
                  ) : (
                    <>
                      <Edit3 size={14} style={{ verticalAlign: 'middle', marginRight: 5 }} />
                      Editing Completed Consultation — Reason for Edit is mandatory to save changes.
                    </>
                  )}
                </span>
                {detail.lastEditReason && (
                  <small style={{ color: '#475569' }}>
                    Last Edit: <b>{detail.lastEditReason}</b>
                    {detail.lastEditedBy ? ` (${detail.lastEditedBy})` : ''}
                  </small>
                )}
              </div>
              {isEditUnlocked && (
                <div className="field" style={{ marginTop: 10 }}>
                  <label>Reason for Edit <b>*</b></label>
                  <input
                    ref={editReasonRef}
                    required
                    value={editReason}
                    onChange={e => setEditReason(e.target.value)}
                    placeholder="Enter mandatory reason for modifying completed consultation..."
                  />
                </div>
              )}
            </div>
          )}

          {visitHistory.length > 0 && (
            <div
              className="form-section"
              style={{
                background: '#f8fafc',
                borderColor: '#cbd5e1',
                marginBottom: 16
              }}
            >
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
                <div>
                  <strong style={{ fontSize: 14, color: '#0f172a' }}>
                    <Clock size={15} style={{ verticalAlign: 'middle', marginRight: 6 }} />
                    Previous Consultation History ({visitHistory.length} prior {visitHistory.length === 1 ? 'visit' : 'visits'})
                  </strong>
                  <small style={{ display: 'block', color: '#64748b' }}>
                    Prior OP visits, diagnosis, vitals, prescribed Rx, and lab/radiology orders for {detail.patientName}.
                  </small>
                </div>
                <button
                  type="button"
                  className="btn outline btn-sm"
                  onClick={() => setHistoryExpanded(v => !v)}
                >
                  {historyExpanded ? 'Hide History' : `Show History (${visitHistory.length})`}
                </button>
              </div>

              {historyExpanded && (
                <div style={{ display: 'grid', gap: 10, marginTop: 12, maxHeight: 360, overflowY: 'auto', paddingRight: 4 }}>
                  {visitHistory.map(past => {
                    const pastStatus = past.consultationStatus || 'WAITING';
                    return (
                      <div
                        key={past.opid}
                        style={{
                          background: '#fff',
                          border: '1px solid #dbe4ee',
                          borderRadius: 9,
                          padding: '10px 12px'
                        }}
                      >
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8, marginBottom: 6 }}>
                          <div style={{ fontSize: 13 }}>
                            <b>{past.registrationDate || '-'}</b> · <span className="pill">{past.opid}</span> ·{' '}
                            <b>{past.doctor || '-'}</b> ({past.specialization || 'OPD'}){' '}
                            <span className={`pill ${pastStatus === 'COMPLETED' ? 'green' : pastStatus === 'IN_CONSULT' ? 'amber' : ''}`}>
                              {pastStatus}
                            </span>
                          </div>
                          <button
                            type="button"
                            className="btn light btn-sm"
                            onClick={() => printOpPrescriptionPdf(past)}
                          >
                            <Printer size={12} /> Print Past Rx
                          </button>
                        </div>

                        <div style={{ display: 'grid', gap: 4, fontSize: 12.5, color: '#334155' }}>
                          {(past.bpSystolic || past.pulseBpm || past.tempF || past.spo2Pct || past.weightKg || past.allergies) && (
                            <div>
                              <b>Vitals:</b> BP {past.bpSystolic || '-'}/{past.bpDiastolic || '-'} · Pulse {past.pulseBpm || '-'} · Temp {past.tempF || '-'}°F · SpO2 {past.spo2Pct || '-'}% · Wt {past.weightKg || '-'}kg
                              {past.allergies && <> · <span style={{ color: '#b91c1c' }}><b>Allergies:</b> {past.allergies}</span></>}
                            </div>
                          )}
                          {past.chiefComplaints && <div><b>Complaints:</b> {past.chiefComplaints}</div>}
                          {past.examinationFindings && <div><b>Examination:</b> {past.examinationFindings}</div>}
                          {past.provisionalDiagnosis && <div><b>Diagnosis:</b> {past.provisionalDiagnosis}</div>}
                          {past.clinicalAdvice && <div><b>Advice:</b> {past.clinicalAdvice}</div>}
                          {(past.prescriptions || []).length > 0 && (
                            <div>
                              <b>Rx:</b>{' '}
                              {past.prescriptions.map((rx, rIdx) => (
                                <span key={rx.id || rIdx}>
                                  {rIdx > 0 ? '; ' : ''}
                                  <b>{rx.drugName}</b>
                                  {rx.dose ? ` ${rx.dose}` : ''} · {normalizeRouteOption(rx.route || 'ORAL')} · {normalizeFrequencyOption(rx.frequency || 'BD')}
                                  {rx.durationDays ? ` × ${rx.durationDays}d` : rx.quantity ? ` · Qty ${rx.quantity}` : ''}
                                </span>
                              ))}
                            </div>
                          )}
                          {(past.labOrders || []).length > 0 && (
                            <div>
                              <b>Lab Orders:</b>{' '}
                              {past.labOrders.map(o => `${o.labOrderNo} (${(o.tests || []).map(t => t.testName || t.testCode).join(', ')}) [${o.status}]`).join(' | ')}
                            </div>
                          )}
                          {(past.radiologyOrders || []).length > 0 && (
                            <div>
                              <b>Radiology:</b>{' '}
                              {past.radiologyOrders.map(r => `${r.radOrderNo} (${(r.items || []).map(i => i.studyName || i.studyCode).join(', ')}) [${r.status}]`).join(' | ')}
                            </div>
                          )}
                        </div>
                      </div>
                    );
                  })}
                </div>
              )}
            </div>
          )}

          <fieldset disabled={isLocked} style={{ border: 0, padding: 0, margin: 0, minWidth: 0 }}>

          <div className="form-section">
            <div className="section-title">
              <div className="section-icon"><Stethoscope size={16} /></div>
              <div>
                <h2>OP Vitals, BMI &amp; Allergies</h2>
                <p>{bmi ? `Calculated BMI: ${bmi} kg/m²` : 'Enter height & weight to auto-calculate BMI.'}</p>
              </div>
            </div>

            <div className="four-col-grid">
              <div className="field">
                <label>BP Systolic (mmHg)</label>
                <input type="number" placeholder="120" value={form.bpSystolic} onChange={e => setForm(f => ({ ...f, bpSystolic: e.target.value }))} />
              </div>
              <div className="field">
                <label>BP Diastolic (mmHg)</label>
                <input type="number" placeholder="80" value={form.bpDiastolic} onChange={e => setForm(f => ({ ...f, bpDiastolic: e.target.value }))} />
              </div>
              <div className="field">
                <label>Pulse (bpm)</label>
                <input type="number" placeholder="76" value={form.pulseBpm} onChange={e => setForm(f => ({ ...f, pulseBpm: e.target.value }))} />
              </div>
              <div className="field">
                <label>SpO2 (%)</label>
                <input type="number" placeholder="98" value={form.spo2Pct} onChange={e => setForm(f => ({ ...f, spo2Pct: e.target.value }))} />
              </div>
            </div>

            <div className="four-col-grid" style={{ marginBottom: 0 }}>
              <div className="field">
                <label>Temperature (°F)</label>
                <input type="number" step="0.1" placeholder="98.6" value={form.tempF} onChange={e => setForm(f => ({ ...f, tempF: e.target.value }))} />
              </div>
              <div className="field">
                <label>Weight (kg)</label>
                <input type="number" step="0.1" placeholder="68" value={form.weightKg} onChange={e => setForm(f => ({ ...f, weightKg: e.target.value }))} />
              </div>
              <div className="field">
                <label>Height (cm)</label>
                <input type="number" step="0.1" placeholder="170" value={form.heightCm} onChange={e => setForm(f => ({ ...f, heightCm: e.target.value }))} />
              </div>
              <div className="field">
                <label>Known Allergies</label>
                <input value={form.allergies} onChange={e => setForm(f => ({ ...f, allergies: e.target.value }))} placeholder="Penicillin, sulfa, NKDA..." />
              </div>
            </div>
          </div>

          <div className="form-section">
            <div className="section-title">
              <div className="section-icon"><ClipboardCheck size={16} /></div>
              <div>
                <h2>Clinical Notes &amp; Diagnosis</h2>
                <p>Document complaints, HPI, physical examination, provisional diagnosis, and advice.</p>
              </div>
            </div>

            <div className="form-grid">
              <div className="field">
                <label>Chief Complaints</label>
                <textarea rows={2} value={form.chiefComplaints} onChange={e => setForm(f => ({ ...f, chiefComplaints: e.target.value }))} />
              </div>
              <div className="field">
                <label>History of Present Illness</label>
                <textarea rows={2} value={form.historyOfPresentIllness} onChange={e => setForm(f => ({ ...f, historyOfPresentIllness: e.target.value }))} />
              </div>
              <div className="field">
                <label>Past History / Comorbidities</label>
                <textarea rows={2} value={form.pastHistory} onChange={e => setForm(f => ({ ...f, pastHistory: e.target.value }))} />
              </div>
              <div className="field">
                <label>Examination Findings</label>
                <textarea rows={2} value={form.examinationFindings} onChange={e => setForm(f => ({ ...f, examinationFindings: e.target.value }))} />
              </div>
              <div className="field">
                <label>Provisional Diagnosis</label>
                <input value={form.provisionalDiagnosis} onChange={e => setForm(f => ({ ...f, provisionalDiagnosis: e.target.value }))} />
              </div>
              <div className="field">
                <label>Clinical Advice</label>
                <input value={form.clinicalAdvice} onChange={e => setForm(f => ({ ...f, clinicalAdvice: e.target.value }))} placeholder="Rest, hydration, warning signs..." />
              </div>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: 'minmax(200px, 280px)', gap: 12, marginBottom: 0 }}>
              <div className="field">
                <label>Follow-Up Date</label>
                <input type="date" value={form.followUpDate} onChange={e => setForm(f => ({ ...f, followUpDate: e.target.value }))} />
              </div>
            </div>
          </div>

          <div className="lab-two-col-grid" style={{ marginBottom: 16 }}>
            <div className="form-section" style={{ marginBottom: 0 }}>
              <div style={{ marginBottom: 10 }}>
                <strong style={{ fontSize: 13.5 }}>
                  <FlaskConical size={15} /> OP Lab Orders ({(detail.labOrders || []).length + pendingLabItems.length})
                </strong>
                <small style={{ display: 'block', color: '#64748b' }}>
                  Search a lab test &amp; press Enter or click to add immediately; persists on Save / Complete Consult.
                </small>
              </div>

              <div
                className="field"
                style={{ marginBottom: 10 }}
                onKeyDown={e => {
                  if (e.key === 'Enter') e.preventDefault();
                }}
              >
                <SuggestionSelectInput
                  options={labTests}
                  value={labSearchQuery}
                  minChars={1}
                  clearOnSelect
                  disabled={isLocked}
                  getSearchText={t => `${t.testCode || t.code || ''} ${t.testName || t.name || ''} ${t.departmentName || ''}`}
                  renderPrimary={t => `${t.testCode || t.code} · ${t.testName || t.name}`}
                  renderSecondary={t => `${t.departmentName || 'Lab'} · ₹${formatMoney(t.testPrice || 0)}`}
                  placeholder="Search lab test by code/name & press Enter to add..."
                  emptyText="No matching lab test found."
                  onChange={setLabSearchQuery}
                  onSelect={t => {
                    setPendingLabItems(prev => {
                      if (prev.some(x => Number(x.labTestId) === Number(t.id))) return prev;
                      return [
                        ...prev,
                        {
                          labTestId: t.id,
                          testCode: t.testCode || t.code,
                          testName: t.testName || t.name,
                          departmentName: t.departmentName || 'Lab',
                          testPrice: t.testPrice || 0,
                          priority: 'ROUTINE'
                        }
                      ];
                    });
                  }}
                />
              </div>

              {pendingLabItems.length > 0 && (
                <div style={{ display: 'grid', gap: 6, marginBottom: 10 }}>
                  {pendingLabItems.map((it, idx) => (
                    <div
                      key={it.labTestId}
                      style={{
                        display: 'flex',
                        justifyContent: 'space-between',
                        alignItems: 'center',
                        gap: 8,
                        background: '#fff',
                        padding: '7px 10px',
                        borderRadius: 8,
                        border: '1px solid #cbd5e1'
                      }}
                    >
                      <div style={{ minWidth: 0, flex: 1 }}>
                        <b style={{ fontSize: 12.5 }}>{it.testCode} · {it.testName}</b>
                        <small style={{ display: 'block', color: '#64748b' }}>
                          {it.departmentName} · ₹{formatMoney(it.testPrice || 0)}{' '}
                          <span className="pill amber" style={{ marginLeft: 4 }}>Unsaved</span>
                        </small>
                      </div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                        <div className="field" style={{ width: 96 }}>
                          <select
                            style={{ minHeight: 32, padding: '4px 6px', fontSize: 12 }}
                            value={it.priority}
                            onChange={e =>
                              setPendingLabItems(prev =>
                                prev.map((r, i) => (i === idx ? { ...r, priority: e.target.value } : r))
                              )
                            }
                          >
                            <option value="ROUTINE">ROUTINE</option>
                            <option value="STAT">STAT</option>
                          </select>
                        </div>
                        <button
                          type="button"
                          className="btn light btn-sm"
                          style={{ minHeight: 32 }}
                          title="Delete item before saving"
                          onClick={() => setPendingLabItems(prev => prev.filter((_, i) => i !== idx))}
                        >
                          <Trash2 size={13} />
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}

              {(detail.labOrders || []).length > 0 && (
                <div style={{ marginTop: 8, paddingTop: 8, borderTop: '1px solid #e2e8f0', display: 'grid', gap: 5 }}>
                  <strong style={{ fontSize: 12, color: '#334155' }}>Saved Lab Orders:</strong>
                  {detail.labOrders.map(o => (
                    <small key={o.id} style={{ background: '#fff', padding: '5px 8px', borderRadius: 6, border: '1px solid #e2e8f0' }}>
                      <b>{o.labOrderNo}</b> (<span className="pill">{o.status} · {o.billingStatus || 'UNBILLED'}</span>) — {(o.tests || []).map(t => t.testName || t.testCode).join(', ')}
                    </small>
                  ))}
                </div>
              )}
            </div>

            <div className="form-section" style={{ marginBottom: 0 }}>
              <div style={{ marginBottom: 10 }}>
                <strong style={{ fontSize: 13.5 }}>
                  <Scan size={15} /> OP Radiology Orders ({(detail.radiologyOrders || []).length + pendingRadItems.length})
                </strong>
                <small style={{ display: 'block', color: '#64748b' }}>
                  Search a radiology scan &amp; press Enter or click to add immediately; persists on Save / Complete Consult.
                </small>
              </div>

              <div
                className="field"
                style={{ marginBottom: 10 }}
                onKeyDown={e => {
                  if (e.key === 'Enter') e.preventDefault();
                }}
              >
                <SuggestionSelectInput
                  options={radStudies}
                  value={radSearchQuery}
                  minChars={1}
                  clearOnSelect
                  disabled={isLocked}
                  getSearchText={s => `${s.studyCode || ''} ${s.studyName || ''} ${s.modalityType || ''}`}
                  renderPrimary={s => `${s.studyCode} · ${s.studyName} (${s.modalityType})`}
                  renderSecondary={s => `${s.modalityName || s.modalityType || 'Radiology'} · ₹${formatMoney(s.opRate || 0)}`}
                  placeholder="Search scan by code, name, or investigation & press Enter to add..."
                  emptyText="No matching radiology scan found."
                  onChange={setRadSearchQuery}
                  onSelect={s => {
                    setPendingRadItems(prev => {
                      if (prev.some(x => Number(x.studyId) === Number(s.id))) return prev;
                      return [
                        ...prev,
                        {
                          studyId: s.id,
                          studyCode: s.studyCode,
                          studyName: s.studyName,
                          modalityType: s.modalityType || 'XRAY',
                          opRate: s.opRate || 0,
                          priority: 'ROUTINE'
                        }
                      ];
                    });
                  }}
                />
              </div>

              {pendingRadItems.length > 0 && (
                <div style={{ display: 'grid', gap: 6, marginBottom: 10 }}>
                  {pendingRadItems.map((it, idx) => (
                    <div
                      key={it.studyId}
                      style={{
                        display: 'flex',
                        justifyContent: 'space-between',
                        alignItems: 'center',
                        gap: 8,
                        background: '#fff',
                        padding: '7px 10px',
                        borderRadius: 8,
                        border: '1px solid #cbd5e1'
                      }}
                    >
                      <div style={{ minWidth: 0, flex: 1 }}>
                        <b style={{ fontSize: 12.5 }}>{it.studyCode} · {it.studyName} ({it.modalityType})</b>
                        <small style={{ display: 'block', color: '#64748b' }}>
                          ₹{formatMoney(it.opRate || 0)}{' '}
                          <span className="pill amber" style={{ marginLeft: 4 }}>Unsaved</span>
                        </small>
                      </div>
                      <div style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                        <div className="field" style={{ width: 96 }}>
                          <select
                            style={{ minHeight: 32, padding: '4px 6px', fontSize: 12 }}
                            value={it.priority}
                            onChange={e =>
                              setPendingRadItems(prev =>
                                prev.map((r, i) => (i === idx ? { ...r, priority: e.target.value } : r))
                              )
                            }
                          >
                            <option value="ROUTINE">ROUTINE</option>
                            <option value="STAT">STAT</option>
                          </select>
                        </div>
                        <button
                          type="button"
                          className="btn light btn-sm"
                          style={{ minHeight: 32 }}
                          title="Delete item before saving"
                          onClick={() => setPendingRadItems(prev => prev.filter((_, i) => i !== idx))}
                        >
                          <Trash2 size={13} />
                        </button>
                      </div>
                    </div>
                  ))}
                </div>
              )}

              {(detail.radiologyOrders || []).length > 0 && (
                <div style={{ marginTop: 8, paddingTop: 8, borderTop: '1px solid #e2e8f0', display: 'grid', gap: 5 }}>
                  <strong style={{ fontSize: 12, color: '#334155' }}>Saved Radiology Orders:</strong>
                  {detail.radiologyOrders.map(r => (
                    <small key={r.id} style={{ background: '#fff', padding: '5px 8px', borderRadius: 6, border: '1px solid #e2e8f0' }}>
                      <b>{r.radOrderNo}</b> (<span className="pill">{r.status} · {r.billingStatus || 'UNBILLED'}</span>) — {(r.items || []).map(i => i.studyName).join(', ')}
                    </small>
                  ))}
                </div>
              )}
            </div>
          </div>

          <div className="form-section">
            <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10, marginBottom: 12 }}>
              <div>
                <strong style={{ fontSize: 14 }}>Outpatient Prescription (Rx) ({form.prescriptions.length})</strong>
                <small style={{ display: 'block', color: '#64748b' }}>
                  Pick directly from live Pharmacy stock (automatically synced to OP Pharmacy Billing) or type any custom medicine if unavailable.
                </small>
              </div>
              <button
                type="button"
                className="btn outline btn-sm"
                onClick={() =>
                  setForm(f => ({
                    ...f,
                    prescriptions: [
                      ...f.prescriptions,
                      { medicineId: '', drugName: '', dose: '', route: 'ORAL', frequency: 'BD', durationDays: '', quantity: '', instructions: '' }
                    ]
                  }))
                }
              >
                <PlusCircle size={14} /> Add Medicine
              </button>
            </div>

            {form.prescriptions.length === 0 ? (
              <div className="empty" style={{ padding: 14 }}>
                No medicines added yet. Click &quot;Add Medicine&quot; to build the Rx.
              </div>
            ) : (
              form.prescriptions.map((rx, idx) => {
                const matchedMed = findRxMedicine(rx, medicines);
                const tabletMode = String(matchedMed?.category || '').trim().toUpperCase() === 'TABLET';
                const availQty = matchedMed ? Number(matchedMed.totalAvailableQty || 0) : 0;
                const autoQty = calculateRxQuantity(rx.frequency, rx.durationDays);
                const resolvedDisplayQty = tabletMode ? autoQty : Math.max(0, Number(rx.quantity || 0));
                return (
                <div
                  key={idx}
                  style={{
                    border: '1px solid #e2e8f0',
                    borderRadius: 9,
                    padding: 10,
                    marginBottom: 8,
                    background: '#fff'
                  }}
                >
                  <div
                    style={{
                      display: 'grid',
                      gridTemplateColumns: 'minmax(180px, 1.8fr) minmax(85px, 0.85fr) minmax(110px, 1fr) minmax(82px, 0.75fr) minmax(68px, 0.6fr) minmax(130px, 1.3fr) auto',
                      gap: 8,
                      alignItems: 'start'
                    }}
                  >
                    <div className="field">
                      <label>Medicine Name *</label>
                      <SuggestionSelectInput
                        options={sortedMedicines}
                        value={rx.drugName || ''}
                        minChars={1}
                        clearOnSelect={false}
                        disabled={isLocked}
                        getSearchText={m => `${m.itemCode || ''} ${m.name || ''} ${m.genericName || ''}`}
                        renderPrimary={m => `${m.name} (${m.itemCode || '-'})`}
                        renderSecondary={m =>
                          `${m.category || '-'} · Stock: ${m.totalAvailableQty || 0} ${m.unitName || 'Units'} · MRP/Rate: ₹${formatMoney(m.defaultSaleRate || 0)}`
                        }
                        placeholder="Search stock or write custom..."
                        emptyText="Not in pharmacy stock — continue typing to write custom medicine."
                        onChange={val => {
                          const match = medicines.find(
                            m => (m.name || '').trim().toLowerCase() === String(val || '').trim().toLowerCase()
                          );
                          const nextIsTablet = String(match?.category || '').trim().toUpperCase() === 'TABLET';
                          setForm(f => ({
                            ...f,
                            prescriptions: f.prescriptions.map((it, i) =>
                              i === idx
                                ? {
                                    ...it,
                                    drugName: val,
                                    medicineId: match ? match.id : '',
                                    durationDays: nextIsTablet ? (it.durationDays || '') : '',
                                    quantity: nextIsTablet ? '' : (it.quantity || '')
                                  }
                                : it
                            )
                          }));
                        }}
                        onSelect={med => {
                          const nextIsTablet = String(med?.category || '').trim().toUpperCase() === 'TABLET';
                          setForm(f => ({
                            ...f,
                            prescriptions: f.prescriptions.map((it, i) =>
                              i === idx
                                ? {
                                    ...it,
                                    drugName: med.name,
                                    medicineId: med.id,
                                    durationDays: nextIsTablet ? (it.durationDays || '') : '',
                                    quantity: nextIsTablet ? '' : (it.quantity || '')
                                  }
                                : it
                            )
                          }));
                        }}
                      />
                    </div>
                    <div className="field">
                      <label>Dose</label>
                      <input
                        placeholder="e.g. 500 mg"
                        value={rx.dose || ''}
                        onChange={e =>
                          setForm(f => ({
                            ...f,
                            prescriptions: f.prescriptions.map((it, i) => (i === idx ? { ...it, dose: e.target.value } : it))
                          }))
                        }
                      />
                    </div>
                    <div className="field">
                      <label>Route</label>
                      <select
                        value={normalizeRouteOption(rx.route || 'ORAL')}
                        onChange={e =>
                          setForm(f => ({
                            ...f,
                            prescriptions: f.prescriptions.map((it, i) => (i === idx ? { ...it, route: e.target.value } : it))
                          }))
                        }
                      >
                        {MEDICATION_ROUTES.map(rt => (
                          <option key={rt.value} value={rt.value}>{rt.label}</option>
                        ))}
                      </select>
                    </div>
                    <div className="field">
                      <label>Frequency</label>
                      <select
                        value={normalizeFrequencyOption(rx.frequency || 'BD')}
                        onChange={e =>
                          setForm(f => ({
                            ...f,
                            prescriptions: f.prescriptions.map((it, i) => (i === idx ? { ...it, frequency: e.target.value } : it))
                          }))
                        }
                      >
                        {MEDICATION_FREQUENCIES.map(fr => (
                          <option key={fr.value} value={fr.value}>{fr.value}</option>
                        ))}
                      </select>
                    </div>
                    <div className="field">
                      <label>{tabletMode ? 'Days' : 'Qty'} <b>*</b></label>
                      {tabletMode ? (
                        <input
                          required
                          type="number"
                          min="1"
                          placeholder="Days"
                          value={rx.durationDays || ''}
                          onChange={e =>
                            setForm(f => ({
                              ...f,
                              prescriptions: f.prescriptions.map((it, i) =>
                                i === idx ? { ...it, durationDays: e.target.value, quantity: '' } : it
                              )
                            }))
                          }
                        />
                      ) : (
                        <input
                          required
                          type="number"
                          min="1"
                          placeholder="Qty"
                          value={rx.quantity || ''}
                          onChange={e =>
                            setForm(f => ({
                              ...f,
                              prescriptions: f.prescriptions.map((it, i) =>
                                i === idx ? { ...it, quantity: e.target.value, durationDays: '' } : it
                              )
                            }))
                          }
                        />
                      )}
                    </div>
                    <div className="field">
                      <label>Instructions</label>
                      <input
                        placeholder="After food / SOS..."
                        value={rx.instructions || ''}
                        onChange={e =>
                          setForm(f => ({
                            ...f,
                            prescriptions: f.prescriptions.map((it, i) => (i === idx ? { ...it, instructions: e.target.value } : it))
                          }))
                        }
                      />
                    </div>
                    <div className="field">
                      <label>&nbsp;</label>
                      <button
                        type="button"
                        className="btn light btn-sm"
                        style={{ minHeight: 40 }}
                        title="Remove Medicine"
                        onClick={() =>
                          setForm(f => ({
                            ...f,
                            prescriptions: f.prescriptions.filter((_, i) => i !== idx)
                          }))
                        }
                      >
                        <Trash2 size={14} />
                      </button>
                    </div>
                  </div>
                  <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, marginTop: 5, fontSize: 11.5 }}>
                    <span style={{ color: matchedMed ? '#b45309' : '#64748b' }}>
                      {rx.drugName
                        ? (matchedMed
                            ? (availQty > 0
                                ? null
                                : `In Pharmacy Master (${matchedMed.itemCode}) · Currently 0 stock`)
                            : 'Custom written medicine (outside pharmacy stock)')
                        : 'Type to pick from pharmacy stock or enter custom medicine'}
                    </span>
                    <span style={{ color: '#475569', fontWeight: 600 }}>
                      Pharmacy Billing Qty:{' '}
                      {tabletMode
                        ? (rx.durationDays
                            ? `${autoQty} (${normalizeFrequencyOption(rx.frequency || 'BD')} × ${rx.durationDays}d)`
                            : 'Enter Days *')
                        : (resolvedDisplayQty >= 1
                            ? `${resolvedDisplayQty} ${matchedMed?.unitName || 'Units'}`
                            : 'Enter Qty *')}
                    </span>
                  </div>
                </div>
                );
              })
            )}
          </div>

          <div className="form-section" style={{ background: '#fef2f2', borderColor: '#fecaca' }}>
            <label className="check-pill">
              <input
                type="checkbox"
                checked={form.admissionAdvised}
                onChange={e => setForm(f => ({ ...f, admissionAdvised: e.target.checked }))}
              />
              <strong style={{ color: '#b91c1c' }}><UserPlus size={14} style={{ verticalAlign: 'middle', marginRight: 4 }} />Refer / Advise for IP Admission</strong>
            </label>
            {form.admissionAdvised && (
              <div className="field" style={{ marginTop: 10 }}>
                <label>Admission Advice Notes (Visible on IP Admissions Desk)</label>
                <input
                  placeholder="Reason / Ward preference / Urgent ICU or General bed..."
                  value={form.admissionAdviceNotes}
                  onChange={e => setForm(f => ({ ...f, admissionAdviceNotes: e.target.value }))}
                />
              </div>
            )}
          </div>

          </fieldset>

          <div className="form-actions" style={{ gap: 10, flexWrap: 'wrap' }}>
            {!isCompleted ? (
              <>
                <button type="submit" className="btn primary" disabled={busy}>
                  <Save size={15} /> Save Consultation &amp; Rx
                </button>
                <button type="button" className="btn outline" onClick={handleComplete} disabled={busy}>
                  <CheckCircle2 size={15} /> Complete Consult
                </button>
              </>
            ) : isEditUnlocked ? (
              <button type="submit" className="btn primary" disabled={busy || !editReason.trim()}>
                <Save size={15} /> Save Edited Consult
              </button>
            ) : (
              <button
                type="button"
                className="btn outline"
                onClick={() => {
                  setIsEditUnlocked(true);
                  setNotice('');
                  setIsError(false);
                  requestAnimationFrame(() => editReasonRef.current?.focus());
                }}
              >
                <Edit3 size={15} /> Edit Consult (Reason Required)
              </button>
            )}
          </div>
        </form>
      )}
    </div>
  );
}
