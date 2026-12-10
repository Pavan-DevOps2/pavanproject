import React, { useEffect, useState } from 'react';
import { CheckCircle2, ClipboardList, HeartHandshake, PlusCircle } from 'lucide-react';
import { useAuth } from './AuthContext';
import {
  createNursingCarePlan,
  createNursingTask,
  getNursingCarePlans,
  getNursingTasks,
  searchIpAdmissions,
  updateNursingCarePlanStatus,
  updateNursingTaskStatus
} from './api';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar, { usePagination } from './PaginationBar';
import { extractErrorMessage } from './opUtils';

const TASK_CATEGORIES = [
  'ASSESSMENT',
  'DRESSING',
  'IV_LINE',
  'CATHETER',
  'MOBILITY',
  'HYGIENE',
  'LAB_PREP',
  'DISCHARGE_PREP',
  'GENERAL'
];
const PRIORITIES = ['ROUTINE', 'HIGH', 'STAT'];
const FREQUENCIES = ['ONCE', 'Q4H', 'Q6H', 'BD', 'DAILY'];

const defaultDueInput = () => {
  const d = new Date(Date.now() + 60 * 60 * 1000);
  const pad = n => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
};

export default function NursingCarePlansTasksScreen({
  wardName,
  preselectedIpid = '',
  embedded = false
}) {
  const { hasPermission } = useAuth();
  const canCare = hasPermission('NURSING_CARE');

  const [viewMode, setViewMode] = useState('tasks');
  const [admitted, setAdmitted] = useState([]);
  const [plans, setPlans] = useState([]);
  const [tasks, setTasks] = useState([]);
  const [filterIpid, setFilterIpid] = useState(preselectedIpid || '');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);
  const [busy, setBusy] = useState(false);

  const [taskForm, setTaskForm] = useState({
    ipid: preselectedIpid || '',
    carePlanId: '',
    taskCategory: 'GENERAL',
    title: '',
    instructions: '',
    priority: 'ROUTINE',
    frequency: 'ONCE',
    dueAt: defaultDueInput(),
    assignedNurse: ''
  });

  const [planForm, setPlanForm] = useState({
    ipid: preselectedIpid || '',
    nursingDiagnosis: '',
    expectedGoal: '',
    interventions: '',
    priority: 'ROUTINE',
    targetDate: ''
  });

  useEffect(() => {
    if (preselectedIpid) {
      setFilterIpid(preselectedIpid);
      setTaskForm(f => ({ ...f, ipid: preselectedIpid }));
      setPlanForm(f => ({ ...f, ipid: preselectedIpid }));
    }
  }, [preselectedIpid]);

  const loadData = async () => {
    try {
      const [admRes, planRes, taskRes] = await Promise.all([
        searchIpAdmissions('', 'ADMITTED'),
        getNursingCarePlans({
          ipid: filterIpid || undefined,
          wardName: wardName || undefined,
          status: 'ALL'
        }),
        getNursingTasks({
          ipid: filterIpid || undefined,
          wardName: wardName || undefined,
          status: statusFilter
        })
      ]);
      const admList = (admRes.data || []).filter(
        a => !wardName || a.wardName === wardName
      );
      setAdmitted(admList);
      setPlans(planRes.data || []);
      setTasks(taskRes.data || []);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load Care Plans & Tasks.'));
    }
  };

  useEffect(() => {
    loadData();
  }, [wardName, filterIpid, statusFilter]);

  const handleCreateTask = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      await createNursingTask({
        ...taskForm,
        carePlanId: taskForm.carePlanId ? Number(taskForm.carePlanId) : null,
        dueAt: taskForm.dueAt || null
      });
      setNotice('Nursing care task added.');
      setTaskForm(f => ({ ...f, title: '', instructions: '', dueAt: defaultDueInput() }));
      loadData();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to create nursing task.'));
    } finally {
      setBusy(false);
    }
  };

  const handleCreatePlan = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const { data } = await createNursingCarePlan({
        ...planForm,
        targetDate: planForm.targetDate || null
      });
      setNotice(`Created Nursing Care Plan ${data.planCode}.`);
      setPlanForm(f => ({
        ...f,
        nursingDiagnosis: '',
        expectedGoal: '',
        interventions: '',
        targetDate: ''
      }));
      loadData();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to create care plan.'));
    } finally {
      setBusy(false);
    }
  };

  const handleTaskStatus = async (id, nextStatus) => {
    setNotice('');
    setIsError(false);
    try {
      await updateNursingTaskStatus(id, nextStatus);
      setNotice(`Task marked ${nextStatus}.`);
      loadData();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Unable to update task.'));
    }
  };

  const activePlansForTask = plans.filter(
    p => (!taskForm.ipid || p.ipid === taskForm.ipid) && p.status === 'ACTIVE'
  );

  const tasksPag = usePagination(tasks, 10);
  const plansPag = usePagination(plans, 10);

  return (
    <div className="old-reg-stack">
      <div className="tabs" style={{ marginBottom: 12 }}>
        <button
          type="button"
          className={viewMode === 'tasks' ? 'selected' : ''}
          onClick={() => setViewMode('tasks')}
        >
          <ClipboardList size={15} /> Patient Care Tasks ({tasks.length})
        </button>
        <button
          type="button"
          className={viewMode === 'plans' ? 'selected' : ''}
          onClick={() => setViewMode('plans')}
        >
          <HeartHandshake size={15} /> Nursing Care Plans ({plans.length})
        </button>

        {!embedded && (
          <div style={{ marginLeft: 'auto', minWidth: 340, flex: '0 1 460px' }}>
            <IpPatientPicker
              patients={admitted}
              selectedIpid={filterIpid}
              onSelect={p => setFilterIpid(p ? p.ipid : '')}
              placeholder="Click to browse or filter by Name, IPID, or Bed..."
            />
          </div>
        )}
      </div>

      {notice && <div className={`notice ${isError ? 'error' : 'success'}`}>{notice}</div>}

      {viewMode === 'tasks' && (
        <>
          {canCare && (
            <form className="card form-card" onSubmit={handleCreateTask}>
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon">
                  <ClipboardList size={18} />
                </div>
                <div>
                  <h2>Add Shift Nursing Care Task</h2>
                  <p>Schedule bedside care tasks optionally linked to an active Nursing Care Plan.</p>
                </div>
              </div>

              {!embedded && (
                <div className="field" style={{ marginBottom: 14 }}>
                  <label>Admitted Patient * (Department Filter + Search by Name / IPID / Bed)</label>
                  <IpPatientPicker
                    patients={admitted}
                    selectedIpid={taskForm.ipid}
                    onSelect={p =>
                      setTaskForm(f => ({ ...f, ipid: p ? p.ipid : '', carePlanId: '' }))
                    }
                  />
                </div>
              )}

              <div className="four-col-grid">
                <div className="field">
                  <label>Category</label>
                  <select
                    value={taskForm.taskCategory}
                    onChange={e => setTaskForm(f => ({ ...f, taskCategory: e.target.value }))}
                  >
                    {TASK_CATEGORIES.map(c => (
                      <option key={c} value={c}>
                        {c}
                      </option>
                    ))}
                  </select>
                </div>
                <div className="field">
                  <label>Priority &amp; Frequency</label>
                  <div style={{ display: 'flex', gap: 6 }}>
                    <select
                      value={taskForm.priority}
                      onChange={e => setTaskForm(f => ({ ...f, priority: e.target.value }))}
                    >
                      {PRIORITIES.map(p => (
                        <option key={p} value={p}>
                          {p}
                        </option>
                      ))}
                    </select>
                    <select
                      value={taskForm.frequency}
                      onChange={e => setTaskForm(f => ({ ...f, frequency: e.target.value }))}
                    >
                      {FREQUENCIES.map(fr => (
                        <option key={fr} value={fr}>
                          {fr}
                        </option>
                      ))}
                    </select>
                  </div>
                </div>
                <div className="field">
                  <label>Due Time</label>
                  <input
                    type="datetime-local"
                    value={taskForm.dueAt}
                    onChange={e => setTaskForm(f => ({ ...f, dueAt: e.target.value }))}
                  />
                </div>
              </div>

              <div className="form-grid" style={{ marginBottom: 14 }}>
                <div className="field">
                  <label>Task Title *</label>
                  <input
                    required
                    value={taskForm.title}
                    onChange={e => setTaskForm(f => ({ ...f, title: e.target.value }))}
                    placeholder="e.g., Check IV cannula site & change dressing"
                  />
                </div>
                <div className="field">
                  <label>Link to Care Plan (Optional)</label>
                  <select
                    value={taskForm.carePlanId}
                    onChange={e => setTaskForm(f => ({ ...f, carePlanId: e.target.value }))}
                  >
                    <option value="">-- Standalone Task --</option>
                    {activePlansForTask.map(p => (
                      <option key={p.id} value={p.id}>
                        {p.planCode} · {p.nursingDiagnosis}
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="actions">
                <button type="submit" className="btn primary" disabled={busy || !taskForm.ipid}>
                  <PlusCircle size={15} /> Add Care Task
                </button>
              </div>
            </form>
          )}

          <div className="card search-card">
            <div
              style={{
                display: 'flex',
                justifyContent: 'space-between',
                alignItems: 'center',
                gap: 10,
                marginBottom: 12
              }}
            >
              <h2 style={{ margin: 0 }}>Care Task Worklist</h2>
              <select
                value={statusFilter}
                onChange={e => setStatusFilter(e.target.value)}
                style={{ maxWidth: 180 }}
              >
                <option value="ALL">All Statuses</option>
                <option value="PENDING">Pending</option>
                <option value="IN_PROGRESS">In Progress</option>
                <option value="COMPLETED">Completed</option>
                <option value="MISSED">Missed</option>
              </select>
            </div>

            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Bed / Patient</th>
                    <th>Task</th>
                    <th>Priority</th>
                    <th>Due At</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {tasks.length === 0 ? (
                    <tr>
                      <td colSpan={6} className="empty">
                        No nursing care tasks match the filter.
                      </td>
                    </tr>
                  ) : (
                    tasksPag.pagedItems.map(t => (
                      <tr key={t.id}>
                        <td>
                          <b>{t.bedNumber}</b>
                          <small style={{ display: 'block' }}>
                            {t.patientName} ({t.ipid})
                          </small>
                        </td>
                        <td>
                          <b>{t.title}</b>
                          <small style={{ display: 'block', color: '#64748b' }}>
                            {t.taskCategory} · {t.frequency}
                            {t.carePlanCode ? ` · Plan ${t.carePlanCode}` : ''}
                          </small>
                        </td>
                        <td>
                          <span
                            className={`pill ${
                              t.priority === 'STAT'
                                ? 'red'
                                : t.priority === 'HIGH'
                                  ? 'amber'
                                  : ''
                            }`}
                          >
                            {t.priority}
                          </span>
                        </td>
                        <td>
                          {new Date(t.dueAt).toLocaleString('en-IN')}
                          {t.overdue && (
                            <span className="pill red" style={{ marginLeft: 6 }}>
                              OVERDUE
                            </span>
                          )}
                        </td>
                        <td>
                          <span className={`pill ${t.status === 'COMPLETED' ? 'green' : ''}`}>
                            {t.status}
                          </span>
                        </td>
                        <td>
                          {canCare && (t.status === 'PENDING' || t.status === 'IN_PROGRESS') && (
                            <div className="row-actions">
                              {t.status === 'PENDING' && (
                                <button
                                  type="button"
                                  className="btn outline btn-sm"
                                  onClick={() => handleTaskStatus(t.id, 'IN_PROGRESS')}
                                >
                                  Start
                                </button>
                              )}
                              <button
                                type="button"
                                className="btn primary btn-sm"
                                onClick={() => handleTaskStatus(t.id, 'COMPLETED')}
                              >
                                <CheckCircle2 size={13} /> Done
                              </button>
                            </div>
                          )}
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
            <PaginationBar {...tasksPag.paginationProps} />
          </div>
        </>
      )}

      {viewMode === 'plans' && (
        <>
          {canCare && (
            <form className="card form-card" onSubmit={handleCreatePlan}>
              <div className="section-title" style={{ marginTop: 0 }}>
                <div className="section-icon">
                  <HeartHandshake size={18} />
                </div>
                <div>
                  <h2>Create Nursing Care Plan</h2>
                  <p>Define nursing diagnoses, goals, and planned interventions per inpatient.</p>
                </div>
              </div>

              {!embedded && (
                <div className="field" style={{ marginBottom: 14 }}>
                  <label>Admitted Patient * (Department Filter + Search by Name / IPID / Bed)</label>
                  <IpPatientPicker
                    patients={admitted}
                    selectedIpid={planForm.ipid}
                    onSelect={p => setPlanForm(f => ({ ...f, ipid: p ? p.ipid : '' }))}
                  />
                </div>
              )}

              <div className="four-col-grid">
                <div className="field">
                  <label>Nursing Diagnosis *</label>
                  <input
                    required
                    value={planForm.nursingDiagnosis}
                    onChange={e => setPlanForm(f => ({ ...f, nursingDiagnosis: e.target.value }))}
                    placeholder="e.g., Risk for infection post-surgery"
                  />
                </div>
                <div className="field">
                  <label>Priority</label>
                  <select
                    value={planForm.priority}
                    onChange={e => setPlanForm(f => ({ ...f, priority: e.target.value }))}
                  >
                    <option value="ROUTINE">ROUTINE</option>
                    <option value="HIGH">HIGH</option>
                    <option value="CRITICAL">CRITICAL</option>
                  </select>
                </div>
                <div className="field">
                  <label>Target Review Date</label>
                  <input
                    type="date"
                    value={planForm.targetDate}
                    onChange={e => setPlanForm(f => ({ ...f, targetDate: e.target.value }))}
                  />
                </div>
              </div>

              <div className="form-grid" style={{ marginBottom: 14 }}>
                <div className="field">
                  <label>Expected Goal</label>
                  <textarea
                    rows={2}
                    value={planForm.expectedGoal}
                    onChange={e => setPlanForm(f => ({ ...f, expectedGoal: e.target.value }))}
                    placeholder="Patient remains afebrile; wound clean and dry..."
                  />
                </div>
                <div className="field">
                  <label>Nursing Interventions</label>
                  <textarea
                    rows={2}
                    value={planForm.interventions}
                    onChange={e => setPlanForm(f => ({ ...f, interventions: e.target.value }))}
                    placeholder="Daily sterile dressing, 4-hrly temperature checks..."
                  />
                </div>
              </div>

              <div className="actions">
                <button type="submit" className="btn primary" disabled={busy || !planForm.ipid}>
                  <PlusCircle size={15} /> Create Care Plan
                </button>
              </div>
            </form>
          )}

          <div className="card search-card">
            <h2 style={{ marginTop: 0 }}>Active &amp; Past Nursing Care Plans</h2>
            <div className="table-wrap">
              <table className="data-table">
                <thead>
                  <tr>
                    <th>Plan #</th>
                    <th>Patient / Bed</th>
                    <th>Diagnosis &amp; Goal</th>
                    <th>Interventions</th>
                    <th>Status</th>
                    <th />
                  </tr>
                </thead>
                <tbody>
                  {plans.length === 0 ? (
                    <tr>
                      <td colSpan={6} className="empty">
                        No nursing care plans recorded yet.
                      </td>
                    </tr>
                  ) : (
                    plansPag.pagedItems.map(p => (
                      <tr key={p.id}>
                        <td>
                          <b>{p.planCode}</b>
                          <small style={{ display: 'block' }}>{p.priority}</small>
                        </td>
                        <td>
                          {p.patientName}
                          <small style={{ display: 'block' }}>
                            {p.ipid} · {p.wardName}/{p.bedNumber}
                          </small>
                        </td>
                        <td>
                          <b>{p.nursingDiagnosis}</b>
                          {p.expectedGoal && <small style={{ display: 'block' }}>{p.expectedGoal}</small>}
                        </td>
                        <td style={{ maxWidth: 260 }}>{p.interventions || '-'}</td>
                        <td>
                          <span className={`pill ${p.status === 'ACHIEVED' ? 'green' : ''}`}>
                            {p.status}
                          </span>
                        </td>
                        <td>
                          {canCare && p.status === 'ACTIVE' && (
                            <button
                              type="button"
                              className="btn outline btn-sm"
                              onClick={() =>
                                updateNursingCarePlanStatus(p.id, 'ACHIEVED').then(loadData)
                              }
                            >
                              Mark Achieved
                            </button>
                          )}
                        </td>
                      </tr>
                    ))
                  )}
                </tbody>
              </table>
            </div>
            <PaginationBar {...plansPag.paginationProps} />
          </div>
        </>
      )}
    </div>
  );
}
