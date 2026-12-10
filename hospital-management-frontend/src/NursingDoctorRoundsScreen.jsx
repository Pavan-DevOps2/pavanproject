import React, { useEffect, useMemo, useRef, useState } from 'react';
import { CheckCircle2, ClipboardPlus, Pill, RefreshCw, Stethoscope } from 'lucide-react';
import { useAuth } from './AuthContext';
import { acknowledgeDoctorRound, getIpRounds, searchIpAdmissions } from './api';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar, { usePagination } from './PaginationBar';
import { extractErrorMessage, scrollElementIntoView } from './opUtils';

export default function NursingDoctorRoundsScreen({
  wardName = '',
  preselectedIpid = '',
  onJumpToPatientTab,
  embedded = false
}) {
  const { hasPermission } = useAuth();
  const canCare = hasPermission('NURSING_CARE');

  const [admitted, setAdmitted] = useState([]);
  const [rounds, setRounds] = useState([]);
  const [filterIpid, setFilterIpid] = useState(preselectedIpid || '');
  const [unackOnly, setUnackOnly] = useState(false);
  const [loading, setLoading] = useState(false);
  const [busyId, setBusyId] = useState(null);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);

  const [taskModalRound, setTaskModalRound] = useState(null);
  const taskModalRef = useRef(null);
  const [taskForm, setTaskForm] = useState({
    acknowledgementNotes: '',
    createTask: true,
    taskCategory: 'DOCTOR_ORDER',
    taskTitle: '',
    taskInstructions: '',
    priority: 'URGENT',
    dueAt: ''
  });

  useEffect(() => {
    if (preselectedIpid !== undefined) {
      setFilterIpid(preselectedIpid || '');
    }
  }, [preselectedIpid]);

  const loadData = async (ipid = filterIpid) => {
    setLoading(true);
    try {
      const [admRes, rndRes] = await Promise.all([
        searchIpAdmissions('', 'ADMITTED'),
        getIpRounds({
          ipid: ipid || undefined,
          wardName: wardName || undefined
        })
      ]);
      setAdmitted(admRes.data || []);
      setRounds(rndRes.data || []);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load doctor rounds.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData(filterIpid);
  }, [wardName, filterIpid]);

  const filteredRounds = useMemo(() => {
    if (!unackOnly) return rounds;
    return rounds.filter(r => !r.nurseAcknowledged);
  }, [rounds, unackOnly]);

  const unackCount = useMemo(() => rounds.filter(r => !r.nurseAcknowledged).length, [rounds]);
  const roundsPag = usePagination(filteredRounds, 10);

  const handleQuickAck = async round => {
    setBusyId(round.id);
    setNotice('');
    setIsError(false);
    try {
      const { data } = await acknowledgeDoctorRound(round.id, { createTask: false });
      const syncedCount = data?.syncedMedicationOrders?.length || 0;
      setNotice(
        syncedCount > 0
          ? `Acknowledged round ${round.roundCode} for ${round.patientName || round.ipid} and auto-filled ${syncedCount} prescribed medication(s) into MAR.`
          : `Acknowledged round ${round.roundCode} for ${round.patientName || round.ipid} (MAR synced).`
      );
      await loadData(filterIpid);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to acknowledge round note.'));
    } finally {
      setBusyId(null);
    }
  };

  const openTaskModal = round => {
    const defaultDue = new Date(Date.now() + 60 * 60 * 1000);
    const pad = n => String(n).padStart(2, '0');
    const dueLocal = `${defaultDue.getFullYear()}-${pad(defaultDue.getMonth() + 1)}-${pad(defaultDue.getDate())}T${pad(defaultDue.getHours())}:${pad(defaultDue.getMinutes())}`;
    setTaskModalRound(round);
    setTaskForm({
      acknowledgementNotes: 'Read & converted to nursing task',
      createTask: true,
      taskCategory: 'DOCTOR_ORDER',
      taskTitle: `Doctor Order (${round.roundCode}): ${(round.planAndAdvice || '').slice(0, 80)}`,
      taskInstructions: round.planAndAdvice || '',
      priority: round.severityFlag === 'CRITICAL' ? 'STAT' : 'URGENT',
      dueAt: dueLocal
    });
    requestAnimationFrame(() => {
      if (taskModalRef.current) scrollElementIntoView(taskModalRef.current, 'start');
    });
  };

  const handleConfirmAckWithTask = async e => {
    e.preventDefault();
    if (!taskModalRound) return;
    setBusyId(taskModalRound.id);
    setNotice('');
    setIsError(false);
    try {
      const { data } = await acknowledgeDoctorRound(taskModalRound.id, {
        acknowledgementNotes: taskForm.acknowledgementNotes,
        createTask: true,
        taskCategory: taskForm.taskCategory,
        taskTitle: taskForm.taskTitle,
        taskInstructions: taskForm.taskInstructions,
        priority: taskForm.priority,
        dueAt: taskForm.dueAt || null
      });
      const syncedCount = data?.syncedMedicationOrders?.length || 0;
      setNotice(
        syncedCount > 0
          ? `Acknowledged ${data.round?.roundCode}, created nursing task "${data.createdTask?.title || ''}", and auto-filled ${syncedCount} prescribed medication(s) into MAR.`
          : `Acknowledged ${data.round?.roundCode} and created nursing task "${data.createdTask?.title || ''}".`
      );
      setTaskModalRound(null);
      await loadData(filterIpid);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to acknowledge and create task.'));
    } finally {
      setBusyId(null);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card" style={{ paddingBottom: 16 }}>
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
              <h2>Doctor Rounds &amp; Clinical Orders Inbox</h2>
              <p>
                Review latest consultant SOAP round notes, acknowledge receipt (auto-syncing
                prescribed medications to MAR), and convert orders into ward nursing tasks.
              </p>
            </div>
          </div>

          <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
            <button
              type="button"
              className={`btn btn-sm ${unackOnly ? 'primary' : 'outline'}`}
              onClick={() => setUnackOnly(v => !v)}
            >
              Unacknowledged Only ({unackCount})
            </button>
            <button
              type="button"
              className="btn outline btn-sm"
              onClick={() => loadData(filterIpid)}
              disabled={loading}
            >
              <RefreshCw size={14} /> Refresh
            </button>
          </div>
        </div>

        {!embedded && (
          <div className="field">
            <label>Filter by Admitted Patient (Name / IPID / Bed)</label>
            <IpPatientPicker
              patients={admitted}
              selectedIpid={filterIpid}
              onSelect={p => setFilterIpid(p ? p.ipid : '')}
              placeholder="All ward patients (or enter min 3 chars to filter)..."
            />
          </div>
        )}
      </div>

      {notice && (
        <div className={`notice ${isError ? 'error' : 'success'}`}>
          <span>{notice}</span>
          <button type="button" className="notice-close" onClick={() => setNotice('')}>
            ×
          </button>
        </div>
      )}

      {taskModalRound && (
        <form ref={taskModalRef} className="card form-card" onSubmit={handleConfirmAckWithTask} style={{ border: '2px solid #0d9488' }}>
          <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 10 }}>
            <h3 style={{ margin: 0 }}>
              Acknowledge {taskModalRound.roundCode} &amp; Create Nursing Task — {taskModalRound.patientName} ({taskModalRound.ipid})
            </h3>
            <button type="button" className="btn light btn-sm" onClick={() => setTaskModalRound(null)}>
              Cancel
            </button>
          </div>
          <div className="four-col-grid" style={{ marginBottom: 10 }}>
            <div className="field">
              <label>Task Title *</label>
              <input
                required
                value={taskForm.taskTitle}
                onChange={e => setTaskForm(f => ({ ...f, taskTitle: e.target.value }))}
              />
            </div>
            <div className="field">
              <label>Category</label>
              <select
                value={taskForm.taskCategory}
                onChange={e => setTaskForm(f => ({ ...f, taskCategory: e.target.value }))}
              >
                <option value="DOCTOR_ORDER">DOCTOR_ORDER</option>
                <option value="VITALS">VITALS</option>
                <option value="LAB_SAMPLE">LAB_SAMPLE</option>
                <option value="PROCEDURE">PROCEDURE</option>
                <option value="MEDICATION">MEDICATION</option>
                <option value="GENERAL">GENERAL</option>
              </select>
            </div>
            <div className="field">
              <label>Priority</label>
              <select
                value={taskForm.priority}
                onChange={e => setTaskForm(f => ({ ...f, priority: e.target.value }))}
              >
                <option value="STAT">STAT</option>
                <option value="URGENT">URGENT</option>
                <option value="ROUTINE">ROUTINE</option>
              </select>
            </div>
            <div className="field">
              <label>Due Date &amp; Time</label>
              <input
                type="datetime-local"
                value={taskForm.dueAt}
                onChange={e => setTaskForm(f => ({ ...f, dueAt: e.target.value }))}
              />
            </div>
          </div>
          <div className="form-grid" style={{ marginBottom: 12 }}>
            <div className="field">
              <label>Task Instructions</label>
              <textarea
                rows={2}
                value={taskForm.taskInstructions}
                onChange={e => setTaskForm(f => ({ ...f, taskInstructions: e.target.value }))}
              />
            </div>
            <div className="field">
              <label>Nurse Acknowledgement Note</label>
              <textarea
                rows={2}
                value={taskForm.acknowledgementNotes}
                onChange={e => setTaskForm(f => ({ ...f, acknowledgementNotes: e.target.value }))}
              />
            </div>
          </div>
          <div className="actions">
            <button type="submit" className="btn primary" disabled={busyId === taskModalRound.id}>
              <CheckCircle2 size={15} /> Confirm Acknowledge &amp; Create Task
            </button>
          </div>
        </form>
      )}

      <div className="card search-card">
        <div className="table-wrap">
          <table className="data-table fit-page-table">
            <thead>
              <tr>
                <th style={{ width: '13%' }}>Round / Time</th>
                <th style={{ width: '15%' }}>Patient / Bed</th>
                <th style={{ width: '12%' }}>Severity &amp; Doctor</th>
                <th style={{ width: '19%' }}>SOAP Findings</th>
                <th style={{ width: '20%' }}>Plan &amp; Medications</th>
                <th style={{ width: '9%' }}>Nurse Ack</th>
                <th style={{ width: '12%' }}>Actions</th>
              </tr>
            </thead>
            <tbody>
              {filteredRounds.length === 0 ? (
                <tr>
                  <td colSpan={7} className="empty">
                    {unackOnly
                      ? 'All doctor round notes in this scope have been acknowledged.'
                      : 'No doctor round notes found.'}
                  </td>
                </tr>
              ) : (
                roundsPag.pagedItems.map(r => (
                  <tr key={r.id} style={!r.nurseAcknowledged ? { background: '#fffbeb' } : undefined}>
                    <td>
                      <b>{r.roundCode}</b>
                      <small style={{ display: 'block', color: '#64748b' }}>
                        {r.roundType} · {r.roundDateTime ? new Date(r.roundDateTime).toLocaleString('en-IN') : '-'}
                      </small>
                    </td>
                    <td>
                      <b>{r.patientName}</b>
                      <small style={{ display: 'block' }}>
                        {r.ipid} · {r.wardName}/{r.bedNumber}
                      </small>
                    </td>
                    <td>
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
                      <small style={{ display: 'block', marginTop: 4 }}>{r.doctorName}</small>
                    </td>
                    <td style={{ maxWidth: 260 }}>
                      {r.assessment && <div><b>A:</b> {r.assessment}</div>}
                      {r.subjectiveFindings && <small style={{ display: 'block' }}><b>S:</b> {r.subjectiveFindings}</small>}
                      {r.objectiveFindings && <small style={{ display: 'block' }}><b>O:</b> {r.objectiveFindings}</small>}
                    </td>
                    <td style={{ maxWidth: 280 }}>
                      <div><b>Plan:</b> {r.planAndAdvice}</div>
                      {r.medications && (
                        <small style={{ display: 'block', color: '#0f766e', marginTop: 4 }}>
                          <b>Meds:</b> {r.medications}
                        </small>
                      )}
                    </td>
                    <td>
                      {r.nurseAcknowledged ? (
                        <div>
                          <span className="pill green">Acknowledged</span>
                          <small style={{ display: 'block', color: '#64748b', marginTop: 3 }}>
                            {r.acknowledgedByNurse}
                          </small>
                        </div>
                      ) : (
                        <span className="pill amber">Pending Ack</span>
                      )}
                    </td>
                    <td>
                      <div className="row-actions" style={{ flexWrap: 'wrap', gap: 5 }}>
                        {canCare && !r.nurseAcknowledged && (
                          <button
                            type="button"
                            className="btn primary btn-sm"
                            disabled={busyId === r.id}
                            onClick={() => handleQuickAck(r)}
                          >
                            <CheckCircle2 size={13} /> Acknowledge
                          </button>
                        )}
                        {canCare && (
                          <button
                            type="button"
                            className="btn outline btn-sm"
                            disabled={busyId === r.id}
                            onClick={() => openTaskModal(r)}
                          >
                            <ClipboardPlus size={13} /> Create Task
                          </button>
                        )}
                        {onJumpToPatientTab && (
                          <button
                            type="button"
                            className="btn outline btn-sm"
                            onClick={() => onJumpToPatientTab('mar', r.ipid)}
                          >
                            <Pill size={13} /> Open MAR
                          </button>
                        )}
                      </div>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar {...roundsPag.paginationProps} />
      </div>
    </div>
  );
}
