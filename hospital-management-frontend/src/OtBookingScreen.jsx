import React, { useEffect, useMemo, useRef, useState } from 'react';
import { CalendarDays, PlusCircle, RefreshCw, Scissors, XCircle } from 'lucide-react';
import {
  cancelOrPostponeOtCase,
  createOtCase,
  getOpDepartments,
  getOtCases,
  getOtEquipment,
  getOtProcedures,
  getOtRooms,
  scheduleOtCase,
  searchIpAdmissions,
  searchPatients
} from './api';
import { useAuth } from './AuthContext';
import AsyncPatientSearchInput from './AsyncPatientSearchInput';
import DateInput from './DateInput';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar, { usePagination } from './PaginationBar';
import SuggestionSelectInput from './SuggestionSelectInput';
import { extractErrorMessage, getTodayIso, scrollElementIntoView } from './opUtils';

export default function OtBookingScreen({ onOpenCase }) {
  const { hasPermission } = useAuth();
  const canSchedule = hasPermission('OT_SCHEDULE');

  const [admitted, setAdmitted] = useState([]);
  const [rooms, setRooms] = useState([]);
  const [procedures, setProcedures] = useState([]);
  const [equipment, setEquipment] = useState([]);
  const [departments, setDepartments] = useState([]);
  const [cases, setCases] = useState([]);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState(null);

  const noticeRef = useRef(null);
  const reschedRef = useRef(null);
  const cancelRef = useRef(null);

  useEffect(() => {
    if (notice) scrollElementIntoView(noticeRef.current, 'center');
  }, [notice]);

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

  const [encounterType, setEncounterType] = useState('IP');
  const [selectedIpid, setSelectedIpid] = useState('');
  const [opQuery, setOpQuery] = useState('');
  const [selectedOpPatient, setSelectedOpPatient] = useState(null);

  const [form, setForm] = useState({
    procedureId: '',
    procedureName: '',
    secondaryProcedures: '',
    specialty: 'General Surgery',
    laterality: 'NA',
    lateralityOther: '',
    priority: 'ELECTIVE',
    otRoomId: '',
    scheduledDate: getTodayIso(),
    scheduledTime: '09:00',
    assignSlotNow: true,
    estimatedDurationMinutes: '90',
    primarySurgeon: '',
    assistantSurgeon: '',
    anesthetist: '',
    scrubNurse: '',
    circulatingNurse: '',
    requiredEquipment: '',
    requiredEquipmentOther: '',
    bloodRequirementNotes: '',
    preOpDiagnosis: '',
    npoInstruction: 'NPO 6 hours prior to surgery',
    billingMode: 'PACKAGE',
    remarks: ''
  });

  const [filterQ, setFilterQ] = useState('');
  const [filterStatus, setFilterStatus] = useState('');
  const [filterFrom, setFilterFrom] = useState('');
  const [filterTo, setFilterTo] = useState('');

  const [reschedTarget, setReschedTarget] = useState(null);
  const [reschedForm, setReschedForm] = useState({
    otRoomId: '',
    scheduledDate: getTodayIso(),
    scheduledTime: '09:00',
    estimatedDurationMinutes: '90',
    primarySurgeon: '',
    anesthetist: '',
    emergencyOverride: false
  });

  const [cancelTarget, setCancelTarget] = useState(null);
  const [cancelAction, setCancelAction] = useState('POSTPONED');
  const [cancelReason, setCancelReason] = useState('');

  const casesPag = usePagination(cases, 10);

  const loadAll = async () => {
    try {
      const [admRes, rRes, pRes, eRes, deptRes, cRes] = await Promise.all([
        searchIpAdmissions('', 'ADMITTED').catch(() => ({ data: [] })),
        getOtRooms({ activeOnly: true }),
        getOtProcedures({ activeOnly: true }),
        getOtEquipment({ activeOnly: true }),
        getOpDepartments(false).catch(() => ({ data: [] })),
        getOtCases({
          q: filterQ || undefined,
          status: filterStatus || undefined,
          fromDate: filterFrom || undefined,
          toDate: filterTo || undefined,
          page: 0,
          size: 100
        })
      ]);
      setAdmitted(admRes.data || []);
      setRooms(rRes.data || []);
      setProcedures(pRes.data || []);
      setEquipment(eRes.data || []);
      setDepartments(Array.isArray(deptRes.data) ? deptRes.data : []);
      setCases(cRes.data?.content || []);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load OT booking data.') });
    }
  };

  useEffect(() => {
    loadAll();
  }, []);

  const handleIpSelect = adm => {
    setSelectedIpid(adm ? adm.ipid : '');
    if (adm) {
      setForm(f => ({
        ...f,
        primarySurgeon: f.primarySurgeon || adm.doctor || '',
        specialty: adm.specialization || f.specialty,
        preOpDiagnosis: adm.provisionalDiagnosis || f.preOpDiagnosis
      }));
    }
  };

  const handleProcedureChange = procId => {
    const proc = procedures.find(p => String(p.id) === String(procId));
    if (!proc) {
      setForm(f => ({ ...f, procedureId: procId }));
      return;
    }
    setForm(f => ({
      ...f,
      procedureId: procId,
      procedureName: proc.name,
      specialty: proc.specialty || f.specialty,
      estimatedDurationMinutes: String(proc.defaultDurationMinutes || 90),
      billingMode: proc.billingMode || 'PACKAGE',
      npoInstruction: proc.prepInstructions || f.npoInstruction,
      bloodRequirementNotes: proc.requiresBlood
        ? `Crossmatch ${proc.defaultBloodUnits || 1} PRBC unit(s) required`
        : ''
    }));
  };

  const handleCreate = async e => {
    e.preventDefault();
    if (encounterType === 'IP' && !selectedIpid) {
      setNotice({ type: 'error', text: 'Please select an admitted IP patient.' });
      return;
    }
    if (encounterType === 'OP' && !selectedOpPatient) {
      setNotice({ type: 'error', text: 'Please search and select an OP patient.' });
      return;
    }
    const today = getTodayIso();
    if (form.scheduledDate && form.scheduledDate < today) {
      setNotice({ type: 'error', text: 'Backdates are not allowed for OT Scheduled Date.' });
      return;
    }
    if (!String(form.primarySurgeon || '').trim()) {
      setNotice({ type: 'error', text: 'Primary Surgeon is required.' });
      return;
    }
    const resolvedLaterality =
      form.laterality === 'OTHERS' ? String(form.lateralityOther || '').trim() : form.laterality;
    if (form.laterality === 'OTHERS' && !resolvedLaterality) {
      setNotice({ type: 'error', text: 'Please specify the Laterality / Side.' });
      return;
    }
    const resolvedEquipment =
      form.requiredEquipment === 'OTHERS'
        ? String(form.requiredEquipmentOther || '').trim()
        : form.requiredEquipment;
    if (form.requiredEquipment === 'OTHERS' && !resolvedEquipment) {
      setNotice({ type: 'error', text: 'Please specify Required Equipment / CSSD Tray.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      const scheduledStart =
        form.assignSlotNow && form.otRoomId && form.scheduledDate && form.scheduledTime
          ? `${form.scheduledDate}T${form.scheduledTime}:00`
          : null;
      const payload = {
        encounterType,
        ipid: encounterType === 'IP' ? selectedIpid : null,
        patientId: encounterType === 'OP' ? selectedOpPatient.id : null,
        opid: encounterType === 'OP' ? selectedOpPatient.opid : null,
        procedureId: form.procedureId ? Number(form.procedureId) : null,
        procedureName: form.procedureName,
        secondaryProcedures: form.secondaryProcedures,
        specialty: form.specialty,
        laterality: resolvedLaterality || 'NA',
        priority: form.priority,
        otRoomId: form.assignSlotNow && form.otRoomId ? Number(form.otRoomId) : null,
        scheduledDate: form.scheduledDate || null,
        scheduledStart,
        estimatedDurationMinutes: Number(form.estimatedDurationMinutes || 90),
        primarySurgeon: form.primarySurgeon,
        assistantSurgeon: form.assistantSurgeon,
        anesthetist: form.anesthetist,
        scrubNurse: form.scrubNurse,
        circulatingNurse: form.circulatingNurse,
        requiredEquipment: resolvedEquipment,
        bloodRequirementNotes: form.bloodRequirementNotes,
        preOpDiagnosis: form.preOpDiagnosis,
        npoInstruction: form.npoInstruction,
        billingMode: form.billingMode,
        remarks: form.remarks,
        postToBilling: true
      };
      const { data } = await createOtCase(payload);
      setNotice({
        type: 'success',
        text: `Booked OT Case ${data?.summary?.otCaseNo} (${data?.summary?.status}).`
      });
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to create OT booking.') });
    } finally {
      setBusy(false);
    }
  };

  const handleRescheduleSubmit = async e => {
    e.preventDefault();
    if (!reschedTarget) return;
    if (reschedForm.scheduledDate && reschedForm.scheduledDate < getTodayIso()) {
      setNotice({ type: 'error', text: 'Backdates are not allowed when scheduling an OT slot.' });
      return;
    }
    setBusy(true);
    setNotice(null);
    try {
      await scheduleOtCase(reschedTarget.id, {
        otRoomId: Number(reschedForm.otRoomId),
        scheduledStart: `${reschedForm.scheduledDate}T${reschedForm.scheduledTime}:00`,
        estimatedDurationMinutes: Number(reschedForm.estimatedDurationMinutes || 90),
        primarySurgeon: reschedForm.primarySurgeon,
        anesthetist: reschedForm.anesthetist,
        emergencyOverride: reschedForm.emergencyOverride
      });
      setNotice({ type: 'success', text: `Scheduled ${reschedTarget.otCaseNo}.` });
      setReschedTarget(null);
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to schedule OT slot.') });
    } finally {
      setBusy(false);
    }
  };

  const handleCancelSubmit = async e => {
    e.preventDefault();
    if (!cancelTarget) return;
    setBusy(true);
    setNotice(null);
    try {
      await cancelOrPostponeOtCase(cancelTarget.id, {
        action: cancelAction,
        reason: cancelReason
      });
      setNotice({ type: 'success', text: `${cancelTarget.otCaseNo} marked ${cancelAction}.` });
      setCancelTarget(null);
      setCancelReason('');
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to update OT booking.') });
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      {canSchedule && (
        <form className="card form-card" onSubmit={handleCreate}>
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon"><Scissors size={18} /></div>
            <div>
              <h2>New Surgery Requisition &amp; OT Slot Booking</h2>
              <p>Book IP or OP Day-Care surgeries with automated room &amp; surgeon conflict detection.</p>
            </div>
          </div>

          {notice && (
            <div ref={noticeRef} className={`notice ${notice.type === 'error' ? 'error' : 'success'}`} style={{ marginBottom: 14 }}>
              <span>{notice.text}</span>
              <button type="button" className="notice-close" onClick={() => setNotice(null)}>×</button>
            </div>
          )}

          <div className="form-section">
            <div className="view-mode-row" style={{ marginBottom: 14 }}>
              <label className="radio-pill">
                <input type="radio" checked={encounterType === 'IP'} onChange={() => setEncounterType('IP')} />
                IP Admitted Patient
              </label>
              <label className="radio-pill">
                <input type="radio" checked={encounterType === 'OP'} onChange={() => setEncounterType('OP')} />
                OP Day-Care / Minor OT
              </label>
            </div>

            <div className="four-col-grid">
              <div className="field span-2">
                <label>{encounterType === 'IP' ? 'Select Admitted IP Patient *' : 'Search OP Patient (Name / UHID / Mobile) *'}</label>
                {encounterType === 'IP' ? (
                  <IpPatientPicker patients={admitted} selectedIpid={selectedIpid} onSelect={handleIpSelect} />
                ) : (
                  <AsyncPatientSearchInput
                    value={opQuery}
                    onChange={v => { setOpQuery(v); if (!v) setSelectedOpPatient(null); }}
                    onSelect={p => {
                      setSelectedOpPatient(p);
                      setOpQuery(`${p.firstName || ''} ${p.lastName || ''} (${p.pmrn})`.trim());
                      setForm(f => ({ ...f, primarySurgeon: f.primarySurgeon || p.doctor || '' }));
                    }}
                    fetchResults={async q => (await searchPatients(q)).data || []}
                    renderPrimary={p => `${p.firstName || ''} ${p.lastName || ''} · ${p.pmrn}`}
                    renderSecondary={p => `${p.opid || '-'} · ${p.mobileNumber || '-'}`}
                  />
                )}
              </div>
              <div className="field">
                <label>Surgery Catalog Procedure</label>
                <select value={form.procedureId} onChange={e => handleProcedureChange(e.target.value)}>
                  <option value="">-- Select or type custom --</option>
                  {procedures.map(p => (
                    <option key={p.id} value={p.id}>{p.procedureCode} — {p.name} ({p.defaultDurationMinutes}m)</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Procedure Name *</label>
                <input required value={form.procedureName} onChange={e => setForm(f => ({ ...f, procedureName: e.target.value }))} placeholder="Surgery / procedure name" />
              </div>
            </div>

            <div className="four-col-grid">
              <div className="field">
                <label>Specialty *</label>
                <input required value={form.specialty} onChange={e => setForm(f => ({ ...f, specialty: e.target.value }))} />
              </div>
              <div className="field">
                <label>Laterality / Side</label>
                <select
                  value={form.laterality}
                  onChange={e =>
                    setForm(f => ({
                      ...f,
                      laterality: e.target.value,
                      lateralityOther: e.target.value === 'OTHERS' ? f.lateralityOther : ''
                    }))
                  }
                >
                  <option value="NA">Not Applicable</option>
                  <option value="LEFT">Left</option>
                  <option value="RIGHT">Right</option>
                  <option value="BILATERAL">Bilateral</option>
                  <option value="OTHERS">Others (Specify)</option>
                </select>
                {form.laterality === 'OTHERS' && (
                  <input
                    style={{ marginTop: 6 }}
                    required
                    value={form.lateralityOther}
                    onChange={e => setForm(f => ({ ...f, lateralityOther: e.target.value }))}
                    placeholder="Specify side / anatomical site..."
                  />
                )}
              </div>
              <div className="field">
                <label>Priority</label>
                <select value={form.priority} onChange={e => setForm(f => ({ ...f, priority: e.target.value }))}>
                  <option value="ELECTIVE">ELECTIVE</option>
                  <option value="URGENT">URGENT</option>
                  <option value="EMERGENCY">EMERGENCY (STAT)</option>
                </select>
              </div>
              <div className="field">
                <label>Billing Mode</label>
                <select value={form.billingMode} onChange={e => setForm(f => ({ ...f, billingMode: e.target.value }))}>
                  <option value="PACKAGE">PACKAGE</option>
                  <option value="ITEMIZED">ITEMIZED</option>
                  <option value="AAROGYASRI">Aarogyasri</option>
                  <option value="EHS">EHS</option>
                  <option value="INSURANCE">Insurance</option>
                </select>
              </div>
            </div>
          </div>

          <div className="form-section">
            <div className="four-col-grid">
              <div className="field">
                <label>OT Suite / Room</label>
                <select value={form.otRoomId} onChange={e => setForm(f => ({ ...f, otRoomId: e.target.value }))}>
                  <option value="">-- Request without slot --</option>
                  {rooms.map(r => (
                    <option key={r.id} value={r.id}>{r.roomCode} — {r.roomName}</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Scheduled Date</label>
                <DateInput value={form.scheduledDate} min={getTodayIso()} onChange={v => setForm(f => ({ ...f, scheduledDate: v }))} />
              </div>
              <div className="field">
                <label>Start Time (24h)</label>
                <input type="time" value={form.scheduledTime} onChange={e => setForm(f => ({ ...f, scheduledTime: e.target.value }))} />
              </div>
              <div className="field">
                <label>Est. Duration (minutes)</label>
                <input type="number" min="10" required value={form.estimatedDurationMinutes} onChange={e => setForm(f => ({ ...f, estimatedDurationMinutes: e.target.value }))} />
              </div>
            </div>

            <div className="four-col-grid">
              <div className="field">
                <label>Primary Surgeon *</label>
                <SuggestionSelectInput
                  options={doctorOptions}
                  value={form.primarySurgeon}
                  minChars={0}
                  clearOnSelect={false}
                  getOptionKey={d => d.name}
                  getSearchText={d => `${d.name} ${d.department}`}
                  renderPrimary={d => d.name}
                  renderSecondary={d => d.department || 'Doctor'}
                  placeholder="Select or type surgeon..."
                  emptyText="No matching doctor — continue typing name"
                  onChange={val => setForm(f => ({ ...f, primarySurgeon: val }))}
                  onSelect={d => setForm(f => ({ ...f, primarySurgeon: d.name }))}
                />
              </div>
              <div className="field">
                <label>Assistant Surgeon</label>
                <SuggestionSelectInput
                  options={doctorOptions}
                  value={form.assistantSurgeon}
                  minChars={0}
                  clearOnSelect={false}
                  getOptionKey={d => d.name}
                  getSearchText={d => `${d.name} ${d.department}`}
                  renderPrimary={d => d.name}
                  renderSecondary={d => d.department || 'Doctor'}
                  placeholder="Select or type assistant..."
                  emptyText="No matching doctor — continue typing name"
                  onChange={val => setForm(f => ({ ...f, assistantSurgeon: val }))}
                  onSelect={d => setForm(f => ({ ...f, assistantSurgeon: d.name }))}
                />
              </div>
              <div className="field">
                <label>Consultant Anesthetist</label>
                <SuggestionSelectInput
                  options={doctorOptions}
                  value={form.anesthetist}
                  minChars={0}
                  clearOnSelect={false}
                  getOptionKey={d => d.name}
                  getSearchText={d => `${d.name} ${d.department}`}
                  renderPrimary={d => d.name}
                  renderSecondary={d => d.department || 'Doctor'}
                  placeholder="Select or type anesthetist..."
                  emptyText="No matching doctor — continue typing name"
                  onChange={val => setForm(f => ({ ...f, anesthetist: val }))}
                  onSelect={d => setForm(f => ({ ...f, anesthetist: d.name }))}
                />
              </div>
              <div className="field">
                <label>Scrub Nurse</label>
                <input value={form.scrubNurse} onChange={e => setForm(f => ({ ...f, scrubNurse: e.target.value }))} placeholder="Scrub nurse name" />
              </div>
            </div>

            <div className="four-col-grid">
              <div className="field">
                <label>Circulating Nurse</label>
                <input value={form.circulatingNurse} onChange={e => setForm(f => ({ ...f, circulatingNurse: e.target.value }))} placeholder="Circulating nurse name" />
              </div>
              <div className="field">
                <label>Pre-Op Diagnosis</label>
                <input value={form.preOpDiagnosis} onChange={e => setForm(f => ({ ...f, preOpDiagnosis: e.target.value }))} />
              </div>
              <div className="field">
                <label>Required Equipment / CSSD Tray</label>
                <select
                  value={form.requiredEquipment}
                  onChange={e =>
                    setForm(f => ({
                      ...f,
                      requiredEquipment: e.target.value,
                      requiredEquipmentOther: e.target.value === 'OTHERS' ? f.requiredEquipmentOther : ''
                    }))
                  }
                >
                  <option value="">-- Select equipment / tray --</option>
                  {equipment.map(eq => {
                    const label = `${eq.equipmentCode}: ${eq.name}`;
                    return (
                      <option key={eq.id} value={label}>
                        {label}
                      </option>
                    );
                  })}
                  <option value="OTHERS">Others (Specify)</option>
                </select>
                {form.requiredEquipment === 'OTHERS' && (
                  <input
                    style={{ marginTop: 6 }}
                    required
                    value={form.requiredEquipmentOther}
                    onChange={e => setForm(f => ({ ...f, requiredEquipmentOther: e.target.value }))}
                    placeholder="Specify equipment or CSSD tray..."
                  />
                )}
              </div>
              <div className="field">
                <label>Blood / PRBC Requirement</label>
                <input value={form.bloodRequirementNotes} onChange={e => setForm(f => ({ ...f, bloodRequirementNotes: e.target.value }))} placeholder="e.g., 2 PRBC crossmatched" />
              </div>
            </div>

            <div className="four-col-grid">
              <div className="field span-2">
                <label>NPO / Prep Instructions</label>
                <input value={form.npoInstruction} onChange={e => setForm(f => ({ ...f, npoInstruction: e.target.value }))} />
              </div>
              <div className="field span-2">
                <label>Booking Remarks</label>
                <input value={form.remarks} onChange={e => setForm(f => ({ ...f, remarks: e.target.value }))} placeholder="Special notes, implants needed, high-risk info..." />
              </div>
            </div>
          </div>

          <div className="form-actions">
            <button type="submit" className="btn primary" disabled={busy}>
              <PlusCircle size={15} /> {busy ? 'Booking...' : 'Submit OT Booking'}
            </button>
          </div>
        </form>
      )}

      {reschedTarget && (
        <form ref={reschedRef} className="card form-card" onSubmit={handleRescheduleSubmit} style={{ border: '2px solid #0d9488' }}>
          <h3 style={{ marginTop: 0 }}>Assign / Reschedule Slot — {reschedTarget.otCaseNo} ({reschedTarget.procedureName})</h3>
          <div className="four-col-grid">
            <div className="field">
              <label>OT Suite *</label>
              <select required value={reschedForm.otRoomId} onChange={e => setReschedForm(f => ({ ...f, otRoomId: e.target.value }))}>
                <option value="">Select OT Suite</option>
                {rooms.map(r => <option key={r.id} value={r.id}>{r.roomCode} — {r.roomName}</option>)}
              </select>
            </div>
            <div className="field">
              <label>Date *</label>
              <DateInput value={reschedForm.scheduledDate} min={getTodayIso()} onChange={v => setReschedForm(f => ({ ...f, scheduledDate: v }))} />
            </div>
            <div className="field">
              <label>Time *</label>
              <input type="time" required value={reschedForm.scheduledTime} onChange={e => setReschedForm(f => ({ ...f, scheduledTime: e.target.value }))} />
            </div>
            <div className="field">
              <label>Duration (min)</label>
              <input type="number" min="10" value={reschedForm.estimatedDurationMinutes} onChange={e => setReschedForm(f => ({ ...f, estimatedDurationMinutes: e.target.value }))} />
            </div>
            <div className="field">
              <label>Primary Surgeon</label>
              <SuggestionSelectInput
                options={doctorOptions}
                value={reschedForm.primarySurgeon}
                minChars={0}
                clearOnSelect={false}
                getOptionKey={d => d.name}
                getSearchText={d => `${d.name} ${d.department}`}
                renderPrimary={d => d.name}
                renderSecondary={d => d.department || 'Doctor'}
                placeholder="Select or type surgeon..."
                onChange={val => setReschedForm(f => ({ ...f, primarySurgeon: val }))}
                onSelect={d => setReschedForm(f => ({ ...f, primarySurgeon: d.name }))}
              />
            </div>
            <div className="field">
              <label>Anesthetist</label>
              <SuggestionSelectInput
                options={doctorOptions}
                value={reschedForm.anesthetist}
                minChars={0}
                clearOnSelect={false}
                getOptionKey={d => d.name}
                getSearchText={d => `${d.name} ${d.department}`}
                renderPrimary={d => d.name}
                renderSecondary={d => d.department || 'Doctor'}
                placeholder="Select or type anesthetist..."
                onChange={val => setReschedForm(f => ({ ...f, anesthetist: val }))}
                onSelect={d => setReschedForm(f => ({ ...f, anesthetist: d.name }))}
              />
            </div>
            <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
              <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                <input type="checkbox" checked={reschedForm.emergencyOverride} onChange={e => setReschedForm(f => ({ ...f, emergencyOverride: e.target.checked }))} />
                Emergency Override Conflict
              </label>
            </div>
          </div>
          <div className="form-actions">
            <button type="submit" className="btn primary btn-sm" disabled={busy}>Confirm Schedule</button>
            <button type="button" className="btn light btn-sm" onClick={() => setReschedTarget(null)}>Close</button>
          </div>
        </form>
      )}

      {cancelTarget && (
        <form ref={cancelRef} className="card form-card" onSubmit={handleCancelSubmit} style={{ border: '2px solid #dc2626' }}>
          <h3 style={{ marginTop: 0 }}>Postpone / Cancel Surgery — {cancelTarget.otCaseNo}</h3>
          <div className="four-col-grid">
            <div className="field">
              <label>Action</label>
              <select value={cancelAction} onChange={e => setCancelAction(e.target.value)}>
                <option value="POSTPONED">POSTPONED</option>
                <option value="CANCELLED">CANCELLED</option>
              </select>
            </div>
            <div className="field span-2">
              <label>Reason (Mandatory for NABH Audit) *</label>
              <input required value={cancelReason} onChange={e => setCancelReason(e.target.value)} placeholder="Patient unfit / NPO violation / Blood pending / Emergency override..." />
            </div>
          </div>
          <div className="form-actions">
            <button type="submit" className="btn primary btn-sm" disabled={busy}>Save Status</button>
            <button type="button" className="btn light btn-sm" onClick={() => setCancelTarget(null)}>Close</button>
          </div>
        </form>
      )}

      <div className="card search-card">
        <div className="section-heading-row" style={{ marginBottom: 12 }}>
          <h2 style={{ margin: 0 }}>OT Requisitions &amp; Scheduled Queue ({cases.length})</h2>
          <button type="button" className="btn outline btn-sm" onClick={loadAll}>
            <RefreshCw size={14} /> Refresh
          </button>
        </div>

        <div className="four-col-grid" style={{ marginBottom: 12 }}>
          <div className="field">
            <label>Search</label>
            <input value={filterQ} onChange={e => setFilterQ(e.target.value)} placeholder="Case #, UHID, IPID, Surgeon..." />
          </div>
          <div className="field">
            <label>Status</label>
            <select value={filterStatus} onChange={e => setFilterStatus(e.target.value)}>
              <option value="">All Statuses</option>
              <option value="REQUESTED">REQUESTED</option>
              <option value="SCHEDULED">SCHEDULED</option>
              <option value="PRE_OP_HOLDING">PRE_OP_HOLDING</option>
              <option value="IN_OT">IN_OT</option>
              <option value="SURGERY_STARTED">SURGERY_STARTED</option>
              <option value="SURGERY_COMPLETED">SURGERY_COMPLETED</option>
              <option value="RECOVERY_PACU">RECOVERY_PACU</option>
              <option value="TRANSFERRED_TO_WARD">TRANSFERRED_TO_WARD</option>
              <option value="POSTPONED">POSTPONED</option>
              <option value="CANCELLED">CANCELLED</option>
            </select>
          </div>
          <div className="field">
            <label>From Date</label>
            <DateInput value={filterFrom} onChange={setFilterFrom} />
          </div>
          <div className="field" style={{ display: 'flex', alignItems: 'flex-end', gap: 6 }}>
            <div style={{ flex: 1 }}>
              <label>To Date</label>
              <DateInput value={filterTo} onChange={setFilterTo} />
            </div>
            <button type="button" className="btn primary btn-sm" onClick={loadAll}>Filter</button>
          </div>
        </div>

        <div className="table-wrap">
          <table className="data-table fit-page-table">
            <thead>
              <tr>
                <th>Case # / Priority</th>
                <th>Patient</th>
                <th>Procedure &amp; Side</th>
                <th>Suite &amp; Slot</th>
                <th>Surgeon / Anesth</th>
                <th>Remarks</th>
                <th>Status &amp; Actions</th>
              </tr>
            </thead>
            <tbody>
              {casesPag.pagedItems.length === 0 ? (
                <tr><td colSpan={7} className="empty">No OT bookings found.</td></tr>
              ) : (
                casesPag.pagedItems.map(c => (
                  <tr key={c.id}>
                    <td><b>{c.otCaseNo}</b><small>{c.priority} · {c.encounterType} · {c.billingMode}</small></td>
                    <td><b>{c.patientName}</b><small>{c.pmrn} · {c.ipid || c.opid || '-'}</small></td>
                    <td><b>{c.procedureName}</b><small>{c.specialty} · {c.laterality}</small></td>
                    <td>
                      {c.otRoomCode ? <b>{c.otRoomCode}</b> : <span className="muted">Unassigned</span>}
                      <small>{c.scheduledStart ? String(c.scheduledStart).replace('T', ' ').slice(0, 16) : (c.scheduledDate || '-')}</small>
                    </td>
                    <td>
                      <b>{c.primarySurgeon}</b>
                      {c.assistantSurgeon && <small>Asst: {c.assistantSurgeon}</small>}
                      <small>Anesth: {c.anesthetist || '-'}</small>
                    </td>
                    <td><small>{c.remarks || '-'}</small></td>
                    <td>
                      <span className="pill" style={{ marginBottom: 4, display: 'inline-block' }}>{c.status}</span>
                      <div style={{ display: 'flex', gap: 4, flexWrap: 'wrap' }}>
                        {onOpenCase && (
                          <button type="button" className="btn outline btn-sm" onClick={() => onOpenCase(c.id)}>
                            Workbench
                          </button>
                        )}
                        {canSchedule && !['SURGERY_COMPLETED', 'TRANSFERRED_TO_WARD', 'CANCELLED'].includes(c.status) && (
                          <>
                            <button
                              type="button"
                              className="btn light btn-sm"
                              onClick={() => {
                                setReschedTarget(c);
                                setReschedForm({
                                  otRoomId: c.otRoomId ? String(c.otRoomId) : '',
                                  scheduledDate: c.scheduledDate && c.scheduledDate >= getTodayIso() ? c.scheduledDate : getTodayIso(),
                                  scheduledTime: c.scheduledStart ? String(c.scheduledStart).slice(11, 16) : '09:00',
                                  estimatedDurationMinutes: String(c.estimatedDurationMinutes || 90),
                                  primarySurgeon: c.primarySurgeon || '',
                                  anesthetist: c.anesthetist || '',
                                  emergencyOverride: false
                                });
                                setTimeout(() => scrollElementIntoView(reschedRef.current, 'start'), 50);
                              }}
                            >
                              <CalendarDays size={12} /> Slot
                            </button>
                            <button
                              type="button"
                              className="btn light btn-sm"
                              onClick={() => {
                                setCancelTarget(c);
                                setCancelAction('POSTPONED');
                                setCancelReason('');
                                setTimeout(() => scrollElementIntoView(cancelRef.current, 'start'), 50);
                              }}
                            >
                              <XCircle size={12} />
                            </button>
                          </>
                        )}
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar {...casesPag.paginationProps} />
      </div>
    </div>
  );
}
