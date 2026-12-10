import React, { useEffect, useMemo, useState } from 'react';
import { ClipboardList, FlaskConical, Pill, PlusCircle, Scan, Stethoscope, Trash2, Utensils } from 'lucide-react';
import { useAuth } from './AuthContext';
import {
  createIpDietOrder,
  createIpRound,
  createLabOrder,
  createMedicationOrder,
  createRadiologyOrder,
  getDoctorIpChart,
  getIpRounds,
  getLabTests,
  getPharmacyMedicines,
  getRadiologyStudies,
  searchIpAdmissions
} from './api';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar, { usePagination } from './PaginationBar';
import SuggestionSelectInput from './SuggestionSelectInput';
import {
  MEDICATION_FREQUENCIES,
  MEDICATION_ROUTES,
  calculateRxQuantity,
  normalizeFrequencyOption,
  normalizeRouteOption
} from './clinicalOptions';
import { extractErrorMessage, formatMoney } from './opUtils';

const ROUND_TYPES = ['MORNING', 'EVENING', 'NIGHT', 'SPECIALIST', 'EMERGENCY'];
const SEVERITIES = ['STABLE', 'WATCH', 'CRITICAL'];
const DIET_TYPES = ['NORMAL', 'SOFT', 'LIQUID', 'DIABETIC', 'RENAL', 'LOW_SALT', 'HIGH_PROTEIN', 'NPO', 'RT_FEED'];

function unwrapArray(data) {
  if (Array.isArray(data)) return data;
  if (Array.isArray(data?.content)) return data.content;
  if (Array.isArray(data?.items)) return data.items;
  return [];
}

const getTodayIso = () => {
  const d = new Date();
  const pad = n => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
};

const nowLocalInput = () => {
  const d = new Date();
  const pad = n => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
};

export default function IpDailyRoundsScreen({ preselectedIpid = '', chart = null, onRoundSaved } = {}) {
  const { hasAnyPermission } = useAuth();
  const canWrite = hasAnyPermission('IP_ROUNDS', 'DOCTOR_WORKBENCH', 'DOCTOR_ORDERS');
  const canOrder = hasAnyPermission('DOCTOR_ORDERS', 'DOCTOR_WORKBENCH', 'IP_ROUNDS');

  const [admitted, setAdmitted] = useState([]);
  const [rounds, setRounds] = useState([]);
  const [fallbackChart, setFallbackChart] = useState(null);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);
  const [busy, setBusy] = useState(false);
  const [historyTab, setHistoryTab] = useState('notes');
  const roundsPag = usePagination(rounds, 10);

  const [medicines, setMedicines] = useState([]);
  const [labTests, setLabTests] = useState([]);
  const [radStudies, setRadStudies] = useState([]);
  const [labSearchQuery, setLabSearchQuery] = useState('');
  const [radSearchQuery, setRadSearchQuery] = useState('');
  const [pendingLabItems, setPendingLabItems] = useState([]);
  const [pendingRadItems, setPendingRadItems] = useState([]);
  const [radClinicalIndication, setRadClinicalIndication] = useState('');
  const [medOrders, setMedOrders] = useState([]);
  const [dietForm, setDietForm] = useState({ dietType: '', npo: false });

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

  const [form, setForm] = useState({
    ipid: preselectedIpid || '',
    roundDateTime: nowLocalInput(),
    roundType: 'MORNING',
    doctorName: '',
    severityFlag: 'STABLE',
    subjectiveFindings: '',
    objectiveFindings: '',
    assessment: '',
    planAndAdvice: '',
    medications: ''
  });

  const activeIpid = preselectedIpid || form.ipid;
  const activeChart = chart || fallbackChart;

  useEffect(() => {
    if (!canOrder) return;
    getPharmacyMedicines({ activeOnly: true }).then(r => setMedicines(unwrapArray(r.data))).catch(() => {});
    getLabTests({ active: true, size: 200 }).then(r => setLabTests(unwrapArray(r.data))).catch(() => {});
    getRadiologyStudies({ activeOnly: true }).then(r => setRadStudies(unwrapArray(r.data))).catch(() => {});
  }, [canOrder]);

  const loadData = async (ipid = activeIpid) => {
    try {
      const admRes = await searchIpAdmissions('', 'ADMITTED');
      const admList = admRes.data || [];
      setAdmitted(admList);

      if (!ipid) {
        setRounds([]);
        setFallbackChart(null);
        return;
      }

      const [rndRes, chartSnapRes] = await Promise.all([
        getIpRounds({ ipid }),
        chart ? Promise.resolve(null) : getDoctorIpChart(ipid).catch(() => null)
      ]);
      setRounds(rndRes.data || []);
      if (!chart && chartSnapRes?.data) {
        setFallbackChart(chartSnapRes.data);
      }

      const match = admList.find(a => a.ipid === ipid);
      if (match?.doctor) {
        setForm(f => ({ ...f, doctorName: f.doctorName || match.doctor }));
      }
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load daily rounds.'));
    }
  };

  useEffect(() => {
    if (preselectedIpid) {
      setForm(f => {
        const match = admitted.find(a => a.ipid === preselectedIpid);
        return {
          ...f,
          ipid: preselectedIpid,
          doctorName: match?.doctor || f.doctorName
        };
      });
    }
    loadData(preselectedIpid || form.ipid || '');
  }, [preselectedIpid]);

  const handleSelectAdmission = ipid => {
    const match = admitted.find(a => a.ipid === ipid);
    setForm(f => ({
      ...f,
      ipid,
      doctorName: match?.doctor || f.doctorName
    }));
    loadData(ipid);
  };

  const handleSubmit = async e => {
    e.preventDefault();
    const activeMedRows = medOrders.filter(
      m => (m.drugName || '').trim() || (m.dose || '').trim() || String(m.durationDays || '').trim()
    );
    for (let i = 0; i < activeMedRows.length; i++) {
      const m = activeMedRows[i];
      if (!(m.drugName || '').trim() || !(m.dose || '').trim()) {
        setIsError(true);
        setNotice(`Medication #${i + 1}: Medicine Name and Dose are required.`);
        return;
      }
      const d = Number(m.durationDays);
      if (!m.durationDays || Number.isNaN(d) || d < 1) {
        setIsError(true);
        setNotice(`Medication #${i + 1} (${m.drugName}): Please enter mandatory Days (>= 1).`);
        return;
      }
    }

    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const adm = admitted.find(a => a.ipid === form.ipid);
      const medSummary = activeMedRows
        .map(
          m =>
            `${m.drugName.trim()} ${m.dose.trim()} · ${normalizeRouteOption(m.route || 'ORAL')} · ${normalizeFrequencyOption(m.frequency || 'BD')} × ${m.durationDays}d`
        )
        .join('; ');

      const { data } = await createIpRound({
        ...form,
        medications: medSummary || form.medications || '',
        roundDateTime: form.roundDateTime || null
      });

      let savedLabCount = 0;
      let savedRadCount = 0;
      let savedMedCount = 0;
      const orderingDoc = form.doctorName || adm?.doctor || '';

      if (adm && pendingLabItems.length > 0) {
        const labByPriority = new Map();
        for (const it of pendingLabItems) {
          const p = it.priority || 'ROUTINE';
          if (!labByPriority.has(p)) labByPriority.set(p, new Set());
          labByPriority.get(p).add(Number(it.labTestId));
        }
        for (const [priority, idSet] of labByPriority.entries()) {
          await createLabOrder({
            encounterType: 'IP',
            patientId: adm.patientId,
            opid: adm.opid,
            ipAdmissionId: adm.id,
            ipid: adm.ipid,
            orderingDoctor: orderingDoc,
            priority,
            billingStatus: 'UNBILLED',
            notes: `Ordered during round ${data.roundCode}`,
            testIds: [...idSet]
          });
        }
        savedLabCount = pendingLabItems.length;
      }

      if (adm && pendingRadItems.length > 0) {
        const radByPriority = new Map();
        for (const it of pendingRadItems) {
          const p = it.priority || 'ROUTINE';
          if (!radByPriority.has(p)) radByPriority.set(p, new Set());
          radByPriority.get(p).add(Number(it.studyId));
        }
        for (const [priority, idSet] of radByPriority.entries()) {
          await createRadiologyOrder({
            encounterType: 'IP',
            patientId: adm.patientId,
            opid: adm.opid,
            ipAdmissionId: adm.id,
            ipid: adm.ipid,
            orderingDoctor: orderingDoc,
            priority,
            billingStatus: 'UNBILLED',
            clinicalIndication: radClinicalIndication || `Ordered during round ${data.roundCode}`,
            notes: `Ordered during round ${data.roundCode}`,
            studyIds: [...idSet]
          });
        }
        savedRadCount = pendingRadItems.length;
      }

      if (activeMedRows.length > 0) {
        const startIso = getTodayIso();
        const pad = n => String(n).padStart(2, '0');
        for (const m of activeMedRows) {
          const days = Number(m.durationDays);
          const endDateObj = new Date(`${startIso}T00:00:00`);
          endDateObj.setDate(endDateObj.getDate() + Math.max(0, days - 1));
          const endIso = `${endDateObj.getFullYear()}-${pad(endDateObj.getMonth() + 1)}-${pad(endDateObj.getDate())}`;
          await createMedicationOrder({
            ipid: form.ipid,
            drugName: m.drugName.trim(),
            dose: m.dose.trim(),
            route: normalizeRouteOption(m.route || 'ORAL'),
            frequency: normalizeFrequencyOption(m.frequency || 'BD'),
            instructions: m.instructions || '',
            startDate: startIso,
            endDate: endIso,
            orderedByDoctor: orderingDoc
          });
          savedMedCount++;
        }
      }

      let savedDietCount = 0;
      const resolvedDietType = dietForm.dietType || (dietForm.npo ? 'NPO' : '');
      if (resolvedDietType) {
        await createIpDietOrder({
          ipid: form.ipid,
          dietType: resolvedDietType,
          npo: Boolean(dietForm.npo || resolvedDietType === 'NPO'),
          orderedByDoctor: orderingDoc
        });
        savedDietCount = 1;
      }

      const extras = [
        savedLabCount > 0 ? `${savedLabCount} Lab` : null,
        savedRadCount > 0 ? `${savedRadCount} Radiology` : null,
        savedMedCount > 0 ? `${savedMedCount} MAR Med(s)` : null,
        savedDietCount > 0 ? '1 Diet Order' : null
      ].filter(Boolean);

      setNotice(
        extras.length > 0
          ? `Recorded round ${data.roundCode} for ${data.ipid} with ${extras.join(', ')} synced to Billing & Pharmacy.`
          : `Recorded round note ${data.roundCode} for ${data.ipid}.`
      );

      setForm(f => ({
        ...f,
        subjectiveFindings: '',
        objectiveFindings: '',
        assessment: '',
        planAndAdvice: '',
        medications: '',
        roundDateTime: nowLocalInput()
      }));
      setPendingLabItems([]);
      setPendingRadItems([]);
      setLabSearchQuery('');
      setRadSearchQuery('');
      setRadClinicalIndication('');
      setMedOrders([]);
      setDietForm({ dietType: '', npo: false });
      await loadData(activeIpid);
      if (onRoundSaved) {
        await onRoundSaved();
      }
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Unable to save round note & orders.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      {notice && <div className={`notice ${isError ? 'error' : 'success'}`}>{notice}</div>}

      {canWrite && (
        <form className="card form-card" onSubmit={handleSubmit}>
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon">
              <Stethoscope size={18} />
            </div>
            <div>
              <h2>Daily Doctor Rounds &amp; Progress Notes</h2>
              <p>Document inpatient round observations, severity status, and clinical advice.</p>
            </div>
          </div>

          {!preselectedIpid && (
            <div className="field" style={{ marginBottom: 14 }}>
              <label>Admitted Patient * (Department Filter + Search by Name / IPID / Bed)</label>
              <IpPatientPicker
                patients={admitted}
                selectedIpid={form.ipid}
                onSelect={p => handleSelectAdmission(p ? p.ipid : '')}
              />
            </div>
          )}

          <div className="four-col-grid">
            <div className="field">
              <label>Round Date &amp; Time</label>
              <input
                type="datetime-local"
                value={form.roundDateTime}
                disabled
                readOnly
              />
            </div>
            <div className="field">
              <label>Round Type</label>
              <select
                value={form.roundType}
                onChange={e => setForm(f => ({ ...f, roundType: e.target.value }))}
              >
                {ROUND_TYPES.map(rt => (
                  <option key={rt} value={rt}>
                    {rt}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Severity Flag</label>
              <select
                value={form.severityFlag}
                onChange={e => setForm(f => ({ ...f, severityFlag: e.target.value }))}
              >
                {SEVERITIES.map(s => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="form-grid" style={{ marginBottom: 14 }}>
            <div className="field">
              <label>Doctor Name</label>
              <input
                value={form.doctorName}
                onChange={e => setForm(f => ({ ...f, doctorName: e.target.value }))}
                placeholder="Visiting / attending consultant"
              />
            </div>
            <div className="field">
              <label>Assessment / Impression</label>
              <input
                value={form.assessment}
                onChange={e => setForm(f => ({ ...f, assessment: e.target.value }))}
                placeholder="Improving / febrile / post-op day 1..."
              />
            </div>
            <div className="field">
              <label>Subjective Findings (Symptoms)</label>
              <textarea
                rows={2}
                value={form.subjectiveFindings}
                onChange={e => setForm(f => ({ ...f, subjectiveFindings: e.target.value }))}
                placeholder="Patient complaints, pain, sleep, appetite..."
              />
            </div>
            <div className="field">
              <label>Objective Findings (Exam / Labs)</label>
              <textarea
                rows={2}
                value={form.objectiveFindings}
                onChange={e => setForm(f => ({ ...f, objectiveFindings: e.target.value }))}
                placeholder="Exam findings, systemic status, review of labs..."
              />
            </div>
            <div className="field span-2">
              <label>Plan &amp; Clinical Orders *</label>
              <textarea
                rows={2}
                required
                value={form.planAndAdvice}
                onChange={e => setForm(f => ({ ...f, planAndAdvice: e.target.value }))}
                placeholder="Continue antibiotics, repeat CBC tomorrow, soft diet, mobilize..."
              />
            </div>
          </div>

          {canOrder && (
            <>
              <div className="form-grid" style={{ gridTemplateColumns: 'repeat(2, minmax(0, 1fr))', marginBottom: 14 }}>
                <div className="form-section" style={{ marginBottom: 0 }}>
                  <div style={{ marginBottom: 10 }}>
                    <strong style={{ fontSize: 13.5, display: 'flex', alignItems: 'center', gap: 6 }}>
                      <FlaskConical size={15} /> IP Lab Orders ({pendingLabItems.length})
                    </strong>
                    <small style={{ display: 'block', color: '#64748b' }}>
                      Search &amp; press Enter or click to stage tests; saved &amp; linked to IP Billing on Save Round Note.
                    </small>
                  </div>

                  <div
                    className="field"
                    style={{ marginBottom: 8 }}
                    onKeyDown={e => {
                      if (e.key === 'Enter') e.preventDefault();
                    }}
                  >
                    <SuggestionSelectInput
                      options={labTests}
                      value={labSearchQuery}
                      minChars={1}
                      clearOnSelect
                      getSearchText={t => `${t.testCode || t.code || ''} ${t.testName || t.name || ''} ${t.departmentName || ''}`}
                      renderPrimary={t => `${t.testCode || t.code} · ${t.testName || t.name}`}
                      renderSecondary={t => `${t.departmentName || 'Lab'} · ₹${formatMoney(t.testPrice || 0)}`}
                      placeholder="Search lab test by code/name & press Enter..."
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
                    <div style={{ display: 'grid', gap: 6 }}>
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
                                <option value="URGENT">URGENT</option>
                                <option value="STAT">STAT</option>
                              </select>
                            </div>
                            <button
                              type="button"
                              className="btn light btn-sm"
                              style={{ minHeight: 32 }}
                              title="Remove test before saving"
                              onClick={() => setPendingLabItems(prev => prev.filter((_, i) => i !== idx))}
                            >
                              <Trash2 size={13} />
                            </button>
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </div>

                <div className="form-section" style={{ marginBottom: 0 }}>
                  <div style={{ marginBottom: 10 }}>
                    <strong style={{ fontSize: 13.5, display: 'flex', alignItems: 'center', gap: 6 }}>
                      <Scan size={15} /> IP Radiology Orders ({pendingRadItems.length})
                    </strong>
                    <small style={{ display: 'block', color: '#64748b' }}>
                      Search &amp; press Enter or click to stage scans; saved &amp; linked to IP Billing on Save Round Note.
                    </small>
                  </div>

                  <div
                    style={{ display: 'grid', gridTemplateColumns: '1.3fr 1fr', gap: 8, marginBottom: 8 }}
                    onKeyDown={e => {
                      if (e.key === 'Enter') e.preventDefault();
                    }}
                  >
                    <div className="field">
                      <SuggestionSelectInput
                        options={radStudies}
                        value={radSearchQuery}
                        minChars={1}
                        clearOnSelect
                        getSearchText={s => `${s.studyCode || ''} ${s.studyName || ''} ${s.modalityType || ''}`}
                        renderPrimary={s => `${s.studyCode} · ${s.studyName} (${s.modalityType})`}
                        renderSecondary={s => `${s.modalityName || s.modalityType || 'Radiology'} · ₹${formatMoney(s.ipGeneralRate || s.opRate || 0)}`}
                        placeholder="Search scan by code/name & press Enter..."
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
                                modalityType: s.modalityType,
                                price: s.ipGeneralRate || s.opRate || 0,
                                priority: 'ROUTINE'
                              }
                            ];
                          });
                        }}
                      />
                    </div>
                    <div className="field">
                      <input
                        value={radClinicalIndication}
                        onChange={e => setRadClinicalIndication(e.target.value)}
                        placeholder="Clinical indication (optional)..."
                      />
                    </div>
                  </div>

                  {pendingRadItems.length > 0 && (
                    <div style={{ display: 'grid', gap: 6 }}>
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
                            <b style={{ fontSize: 12.5 }}>{it.studyCode} · {it.studyName}</b>
                            <small style={{ display: 'block', color: '#64748b' }}>
                              {it.modalityType} · ₹{formatMoney(it.price || 0)}{' '}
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
                                <option value="URGENT">URGENT</option>
                                <option value="STAT">STAT</option>
                              </select>
                            </div>
                            <button
                              type="button"
                              className="btn light btn-sm"
                              style={{ minHeight: 32 }}
                              title="Remove scan before saving"
                              onClick={() => setPendingRadItems(prev => prev.filter((_, i) => i !== idx))}
                            >
                              <Trash2 size={13} />
                            </button>
                          </div>
                        </div>
                      ))}
                    </div>
                  )}
                </div>
              </div>

              <div className="form-section" style={{ marginBottom: 16 }}>
                <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 10, marginBottom: 12 }}>
                  <div>
                    <strong style={{ fontSize: 13.5, display: 'flex', alignItems: 'center', gap: 6 }}>
                      <Pill size={15} /> Medication MAR Orders ({medOrders.length})
                    </strong>
                    <small style={{ display: 'block', color: '#64748b' }}>
                      Pick from live Pharmacy stock or type a custom medicine; auto-syncs to MAR &amp; IP Pharmacy Billing on Save Round Note.
                    </small>
                  </div>
                  <button
                    type="button"
                    className="btn outline btn-sm"
                    onClick={() =>
                      setMedOrders(prev => [
                        ...prev,
                        { medicineId: '', drugName: '', dose: '', route: 'ORAL', frequency: 'BD', durationDays: '', instructions: '' }
                      ])
                    }
                  >
                    <PlusCircle size={14} /> Add Medicine
                  </button>
                </div>

                {medOrders.length === 0 ? (
                  <div className="empty" style={{ padding: 12 }}>
                    No MAR medications staged yet. Click &quot;Add Medicine&quot; to prescribe.
                  </div>
                ) : (
                  medOrders.map((rx, idx) => {
                    const matchedMed = rx.medicineId
                      ? medicines.find(m => String(m.id) === String(rx.medicineId))
                      : medicines.find(m => (m.name || '').trim().toLowerCase() === (rx.drugName || '').trim().toLowerCase());
                    const availQty = matchedMed ? Number(matchedMed.totalAvailableQty || 0) : 0;
                    const autoQty = calculateRxQuantity(rx.frequency, rx.durationDays);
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
                              getSearchText={m => `${m.itemCode || ''} ${m.name || ''} ${m.genericName || ''}`}
                              renderPrimary={m => `${m.name} (${m.itemCode || '-'})`}
                              renderSecondary={m =>
                                `Stock: ${m.totalAvailableQty || 0} ${m.unitName || 'Units'} · MRP/Rate: ₹${formatMoney(m.defaultSaleRate || 0)}`
                              }
                              placeholder="Search stock or write custom..."
                              emptyText="Not in pharmacy stock — continue typing to write custom medicine."
                              onChange={val => {
                                const match = medicines.find(
                                  m => (m.name || '').trim().toLowerCase() === String(val || '').trim().toLowerCase()
                                );
                                setMedOrders(prev =>
                                  prev.map((it, i) => (i === idx ? { ...it, drugName: val, medicineId: match ? match.id : '' } : it))
                                );
                              }}
                              onSelect={med =>
                                setMedOrders(prev =>
                                  prev.map((it, i) => (i === idx ? { ...it, drugName: med.name, medicineId: med.id } : it))
                                )
                              }
                            />
                          </div>
                          <div className="field">
                            <label>Dose *</label>
                            <input
                              placeholder="e.g. 500 mg"
                              value={rx.dose || ''}
                              onChange={e =>
                                setMedOrders(prev => prev.map((it, i) => (i === idx ? { ...it, dose: e.target.value } : it)))
                              }
                            />
                          </div>
                          <div className="field">
                            <label>Route</label>
                            <select
                              value={normalizeRouteOption(rx.route || 'ORAL')}
                              onChange={e =>
                                setMedOrders(prev => prev.map((it, i) => (i === idx ? { ...it, route: e.target.value } : it)))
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
                                setMedOrders(prev => prev.map((it, i) => (i === idx ? { ...it, frequency: e.target.value } : it)))
                              }
                            >
                              {MEDICATION_FREQUENCIES.map(fr => (
                                <option key={fr.value} value={fr.value}>{fr.value}</option>
                              ))}
                            </select>
                          </div>
                          <div className="field">
                            <label>Days <b>*</b></label>
                            <input
                              required
                              type="number"
                              min="1"
                              placeholder="Days"
                              value={rx.durationDays || ''}
                              onChange={e =>
                                setMedOrders(prev => prev.map((it, i) => (i === idx ? { ...it, durationDays: e.target.value } : it)))
                              }
                            />
                          </div>
                          <div className="field">
                            <label>Instructions</label>
                            <input
                              placeholder="After food / slow IV..."
                              value={rx.instructions || ''}
                              onChange={e =>
                                setMedOrders(prev => prev.map((it, i) => (i === idx ? { ...it, instructions: e.target.value } : it)))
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
                              onClick={() => setMedOrders(prev => prev.filter((_, i) => i !== idx))}
                            >
                              <Trash2 size={14} />
                            </button>
                          </div>
                        </div>
                        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 8, marginTop: 5, fontSize: 11.5 }}>
                          <span style={{ color: matchedMed ? (availQty > 0 ? '#0f766e' : '#b45309') : '#64748b' }}>
                            {rx.drugName
                              ? (matchedMed
                                  ? (availQty > 0
                                      ? `Pharmacy Stock: ${availQty} ${matchedMed.unitName || 'Units'} (₹${formatMoney(matchedMed.defaultSaleRate || 0)})`
                                      : `In Pharmacy Master (${matchedMed.itemCode}) · Currently 0 stock`)
                                  : 'Custom written medicine (outside pharmacy stock)')
                              : 'Type to pick from pharmacy stock or enter custom medicine'}
                          </span>
                          <span style={{ color: '#475569', fontWeight: 600 }}>
                            Pharmacy Billing Qty:{' '}
                            {rx.durationDays
                              ? `${autoQty} (${normalizeFrequencyOption(rx.frequency || 'BD')} × ${rx.durationDays}d)`
                              : 'Enter Days *'}
                          </span>
                        </div>
                      </div>
                    );
                  })
                )}
              </div>

              <div className="form-section" style={{ marginBottom: 16 }}>
                <div style={{ marginBottom: 10 }}>
                  <strong style={{ fontSize: 13.5, display: 'flex', alignItems: 'center', gap: 6 }}>
                    <Utensils size={15} /> Diet Order (Optional)
                  </strong>
                  <small style={{ display: 'block', color: '#64748b' }}>
                    Select Diet Type or mark NPO to update the patient&apos;s active diet &amp; safety banner on Save Round Note.
                  </small>
                </div>
                <div style={{ display: 'grid', gridTemplateColumns: 'minmax(220px, 320px) auto', gap: 16, alignItems: 'end' }}>
                  <div className="field">
                    <label>Diet Type *</label>
                    <select
                      value={dietForm.dietType}
                      onChange={e =>
                        setDietForm(f => ({
                          ...f,
                          dietType: e.target.value,
                          npo: e.target.value === 'NPO' ? true : e.target.value === '' ? false : f.npo
                        }))
                      }
                    >
                      <option value="">-- No Diet Change --</option>
                      {DIET_TYPES.map(dt => (
                        <option key={dt} value={dt}>{dt}</option>
                      ))}
                    </select>
                  </div>
                  <div className="field" style={{ justifyContent: 'flex-end' }}>
                    <label className="check-pill" style={{ paddingBottom: 8 }}>
                      <input
                        type="checkbox"
                        checked={dietForm.npo || dietForm.dietType === 'NPO'}
                        onChange={e =>
                          setDietForm(f => ({
                            ...f,
                            npo: e.target.checked,
                            dietType: e.target.checked && !f.dietType ? 'NPO' : f.dietType
                          }))
                        }
                      />
                      <span style={{ color: '#dc2626', fontWeight: 700 }}>
                        NPO (Nil By Mouth Alert)
                      </span>
                    </label>
                  </div>
                </div>
              </div>
            </>
          )}

          <div className="actions">
            <button type="submit" className="btn primary" disabled={busy || !form.ipid}>
              <PlusCircle size={15} /> Save Round Note
            </button>
          </div>
        </form>
      )}

      <div className="card search-card">
        <div className="tabs" style={{ marginBottom: 14 }}>
          <button
            type="button"
            className={historyTab === 'notes' ? 'selected' : ''}
            onClick={() => setHistoryTab('notes')}
          >
            <ClipboardList size={15} /> Progress Notes History ({rounds.length})
          </button>
          <button
            type="button"
            className={historyTab === 'lab' ? 'selected' : ''}
            onClick={() => setHistoryTab('lab')}
          >
            <FlaskConical size={15} /> IP Laboratory Orders &amp; Results ({(activeChart?.labOrders || []).length})
          </button>
          <button
            type="button"
            className={historyTab === 'radiology' ? 'selected' : ''}
            onClick={() => setHistoryTab('radiology')}
          >
            <Scan size={15} /> IP Radiology Orders &amp; Reports ({(activeChart?.radiologyOrders || []).length})
          </button>
          <button
            type="button"
            className={historyTab === 'mar' ? 'selected' : ''}
            onClick={() => setHistoryTab('mar')}
          >
            <Pill size={15} /> Active Medication Orders &amp; Today&apos;s MAR ({(activeChart?.medicationOrders || []).length})
          </button>
        </div>

        {historyTab === 'notes' && (
          <>
            <div className="table-wrap">
              <table className="data-table fit-page-table">
                <thead>
                  <tr>
                    <th style={{ width: '13%' }}>Code / Time</th>
                    <th style={{ width: '14%' }}>Patient / Bed</th>
                    <th style={{ width: '11%' }}>Round &amp; Severity</th>
                    <th style={{ width: '19%' }}>Clinical Findings</th>
                    <th style={{ width: '18%' }}>Plan &amp; Advice</th>
                    <th style={{ width: '13%' }}>Medications</th>
                    <th style={{ width: '12%' }}>Doctor &amp; Ack</th>
                  </tr>
                </thead>
                <tbody>
                  {rounds.length === 0 ? (
                    <tr>
                      <td colSpan={7} className="empty">
                        {activeIpid ? 'No daily round notes recorded yet for this patient.' : 'Select a patient to view progress notes history.'}
                      </td>
                    </tr>
                  ) : (
                    roundsPag.pagedItems.map(r => (
                      <tr key={r.id}>
                        <td>
                          <b>{r.roundCode}</b>
                          <small style={{ display: 'block', color: '#64748b' }}>
                            {new Date(r.roundDateTime).toLocaleString('en-IN')}
                          </small>
                        </td>
                        <td>
                          <b>{r.patientName}</b>
                          <small style={{ display: 'block' }}>
                            {r.ipid} · {r.wardName}/{r.bedNumber}
                          </small>
                        </td>
                        <td>
                          <div>{r.roundType}</div>
                          <span
                            className={`pill ${
                              r.severityFlag === 'CRITICAL'
                                ? 'red'
                                : r.severityFlag === 'WATCH'
                                  ? 'amber'
                                  : 'green'
                            }`}
                          >
                            {r.severityFlag}
                          </span>
                        </td>
                        <td style={{ maxWidth: 260 }}>
                          {r.assessment && (
                            <div>
                              <b>{r.assessment}</b>
                            </div>
                          )}
                          {r.subjectiveFindings && <small>S: {r.subjectiveFindings} </small>}
                          {r.objectiveFindings && <small>O: {r.objectiveFindings}</small>}
                        </td>
                        <td style={{ maxWidth: 260 }}>{r.planAndAdvice}</td>
                        <td style={{ maxWidth: 240 }}>{r.medications || '-'}</td>
                        <td>
                          <div>{r.doctorName}</div>
                          {r.nurseAcknowledged ? (
                            <span className="pill green" style={{ marginTop: 4 }}>
                              Ack: {r.acknowledgedByNurse}
                            </span>
                          ) : (
                            <span className="pill amber" style={{ marginTop: 4 }}>
                              Pending Nurse Ack
                            </span>
                          )}
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
            <PaginationBar {...roundsPag.paginationProps} />
          </>
        )}

        {historyTab === 'lab' && (
          <div>
            {(activeChart?.labOrders || []).length === 0 ? (
              <div className="empty">No lab orders for this admission.</div>
            ) : (
              activeChart.labOrders.map(o => (
                <div key={o.id} style={{ border: '1px solid #e2e8f0', borderRadius: 8, padding: 10, marginBottom: 10 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between', marginBottom: 6 }}>
                    <div><b>{o.labOrderNo}</b> · {o.priority} · <span className="pill">{o.status}</span></div>
                    <small>{o.orderDateTime ? new Date(o.orderDateTime).toLocaleString('en-IN') : ''}</small>
                  </div>
                  {(o.tests || []).map(t => (
                    <div key={t.id} style={{ marginTop: 4, fontSize: 13 }}>
                      <b>{t.testName}</b> — <span className="pill">{t.status}</span>
                      {t.results && t.results.length > 0 && (
                        <div style={{ marginLeft: 12, color: '#334155', fontSize: 12 }}>
                          {t.results.map(rv => (
                            <span key={rv.id} style={{ marginRight: 12 }}>
                              {rv.parameterName}: <b>{rv.resultValue || rv.narrativeValue || '-'}</b> {rv.unit || ''}
                              {rv.abnormalFlag && rv.abnormalFlag !== 'NORMAL' && (
                                <span className="pill red" style={{ marginLeft: 4 }}>{rv.abnormalFlag}</span>
                              )}
                            </span>
                          ))}
                        </div>
                      )}
                    </div>
                  ))}
                </div>
              ))
            )}
          </div>
        )}

        {historyTab === 'radiology' && (
          <div>
            {(activeChart?.radiologyOrders || []).length === 0 ? (
              <div className="empty">No radiology orders for this admission.</div>
            ) : (
              activeChart.radiologyOrders.map(r => (
                <div key={r.id} style={{ border: '1px solid #e2e8f0', borderRadius: 8, padding: 10, marginBottom: 10 }}>
                  <div style={{ display: 'flex', justifyContent: 'space-between' }}>
                    <div><b>{r.radOrderNo}</b> ({r.accessionNo}) · <span className="pill">{r.status}</span></div>
                    <small>{r.orderDateTime ? new Date(r.orderDateTime).toLocaleString('en-IN') : ''}</small>
                  </div>
                  {(r.items || []).map(it => (
                    <div key={it.id} style={{ marginTop: 4, fontSize: 13 }}>
                      <b>{it.studyName}</b> ({it.modalityType}) — <span className="pill">{it.itemStatus || r.status}</span>
                      {it.impression && <div style={{ color: '#0f766e', fontSize: 12, marginTop: 2 }}>Impression: {it.impression}</div>}
                    </div>
                  ))}
                </div>
              ))
            )}
          </div>
        )}

        {historyTab === 'mar' && (
          <div>
            <div className="table-wrap" style={{ marginBottom: 16 }}>
              <table className="data-table fit-page-table">
                <thead>
                  <tr>
                    <th style={{ width: '16%' }}>Code</th>
                    <th style={{ width: '32%' }}>Drug &amp; Dose</th>
                    <th style={{ width: '18%' }}>Route / Freq</th>
                    <th style={{ width: '20%' }}>Schedule</th>
                    <th style={{ width: '14%' }}>Status</th>
                  </tr>
                </thead>
                <tbody>
                  {(activeChart?.medicationOrders || []).length === 0 ? (
                    <tr><td colSpan={5} className="empty">No medication orders prescribed.</td></tr>
                  ) : (
                    activeChart.medicationOrders.map(m => (
                      <tr key={m.id}>
                        <td><b>{m.orderCode}</b></td>
                        <td><b>{m.drugName}</b> ({m.dose})</td>
                        <td>{m.route} · {normalizeFrequencyOption(m.frequency)}</td>
                        <td>{m.scheduleTimes}</td>
                        <td><span className={`pill ${m.status === 'ACTIVE' ? 'green' : ''}`}>{m.status}</span></td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>

            <strong style={{ fontSize: 13 }}>Today&apos;s MAR Administration Log</strong>
            <div className="table-wrap" style={{ marginTop: 8 }}>
              <table className="data-table fit-page-table">
                <thead>
                  <tr>
                    <th style={{ width: '15%' }}>Slot</th>
                    <th style={{ width: '35%' }}>Drug</th>
                    <th style={{ width: '15%' }}>Status</th>
                    <th style={{ width: '35%' }}>Administered By / At</th>
                  </tr>
                </thead>
                <tbody>
                  {(activeChart?.todayMar || []).length === 0 ? (
                    <tr><td colSpan={4} className="empty">No MAR doses scheduled today.</td></tr>
                  ) : (
                    activeChart.todayMar.map(s => (
                      <tr key={s.id}>
                        <td><b>{s.scheduledTimeLabel}</b></td>
                        <td>{s.drugName} ({s.dose})</td>
                        <td><span className={`pill ${s.actionStatus === 'GIVEN' ? 'green' : s.actionStatus === 'DUE' ? 'amber' : 'red'}`}>{s.actionStatus}</span></td>
                        <td>{s.administeredBy ? `${s.administeredBy} (${s.administeredAt ? new Date(s.administeredAt).toLocaleTimeString('en-IN') : ''})` : '-'}</td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
