import React, { useEffect, useState } from 'react';
import {
  Building2,
  CalendarDays,
  Edit3,
  PlusCircle,
  Power,
  RotateCcw,
  Trash2,
  Users
} from 'lucide-react';
import {
  createOpDepartment,
  createOpDoctorSchedule,
  deleteOpDoctorSchedule,
  getOpDepartments,
  getOpDoctorSchedules,
  toggleOpDepartmentStatus,
  toggleOpDoctorScheduleStatus,
  updateOpDepartment,
  updateOpDoctorSchedule
} from './api';
import CascadeField, { uniqueSorted } from './CascadeField';
import PaginationBar from './PaginationBar';
import {
  ROSTER_DAY_OPTIONS,
  WEEK_DAYS,
  extractErrorMessage,
  formatAgeRange,
  formatDayLabel,
  formatMoney
} from './opUtils';

const emptyForm = {
  name: '',
  code: '',
  doctors: '',
  minAge: '',
  maxAge: ''
};

const emptyRosterForm = {
  departmentId: '',
  doctorName: '',
  unitName: '',
  dayOfWeek: 'MONDAY',
  days: ['MONDAY'],
  consultationFee: ''
};

export default function OpDepartmentManager({ onChanged }) {
  const [section, setSection] = useState('specialization');
  const [departments, setDepartments] = useState([]);
  const [deptPage, setDeptPage] = useState(1);
  const [deptPageSize, setDeptPageSize] = useState(20);
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState(null);
  const [customSpecMode, setCustomSpecMode] = useState(false);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  const [schedules, setSchedules] = useState([]);
  const [rosterPage, setRosterPage] = useState(1);
  const [rosterPageSize, setRosterPageSize] = useState(20);
  const [rosterForm, setRosterForm] = useState(emptyRosterForm);
  const [rosterCustom, setRosterCustom] = useState({ doctorName: false, unitName: false });
  const [editingRosterId, setEditingRosterId] = useState(null);
  const [rosterBusy, setRosterBusy] = useState(false);
  const [rosterNotice, setRosterNotice] = useState('');
  const [rosterSuccess, setRosterSuccess] = useState(false);
  const [rosterFilterDept, setRosterFilterDept] = useState('');
  const [rosterFilterDay, setRosterFilterDay] = useState('');

  const loadSchedules = () => {
    getOpDoctorSchedules({ includeInactive: true })
      .then(({ data }) => setSchedules(data || []))
      .catch(err => {
        setRosterSuccess(false);
        setRosterNotice(extractErrorMessage(err, 'Failed to load doctor unit schedules.'));
      });
  };

  const loadAll = () => {
    getOpDepartments(true)
      .then(({ data }) => {
        const list = data || [];
        setDepartments(list);
        setRosterForm(prev => {
          if (prev.departmentId) return prev;
          const firstActive = list.find(d => d.active) || list[0];
          return firstActive ? { ...prev, departmentId: String(firstActive.id) } : prev;
        });
      })
      .catch(err => {
        setIsSuccess(false);
        setNotice(extractErrorMessage(err, 'Failed to load OP departments.'));
      });
    loadSchedules();
  };

  useEffect(() => {
    loadAll();
  }, []);

  const resetForm = () => {
    setForm(emptyForm);
    setEditingId(null);
    setCustomSpecMode(false);
  };

  const handleSubmit = async e => {
    e.preventDefault();
    if (!form.name.trim()) {
      setIsSuccess(false);
      setNotice('Specialization name is required.');
      return;
    }
    if (form.minAge !== '' && form.maxAge !== '' && Number(form.minAge) > Number(form.maxAge)) {
      setIsSuccess(false);
      setNotice('Min age cannot be greater than max age.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const payload = {
        name: form.name.trim(),
        code: form.code.trim() || null,
        doctors: form.doctors.trim() || null,
        minAge: form.minAge !== '' ? Number(form.minAge) : null,
        maxAge: form.maxAge !== '' ? Number(form.maxAge) : null
      };
      if (editingId) {
        const { data } = await updateOpDepartment(editingId, payload);
        setIsSuccess(true);
        setNotice(`OP department "${data.name}" updated.`);
      } else {
        const { data } = await createOpDepartment(payload);
        setIsSuccess(true);
        setNotice(`OP department "${data.name}" created in OP_department.`);
      }
      resetForm();
      loadAll();
      if (onChanged) onChanged();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Unable to save OP department.'));
    } finally {
      setBusy(false);
    }
  };

  const startEdit = dept => {
    setEditingId(dept.id);
    setCustomSpecMode(false);
    setForm({
      name: dept.name || '',
      code: dept.code || '',
      doctors: dept.doctorsText || (dept.doctors || []).join(', '),
      minAge: dept.minAge ?? '',
      maxAge: dept.maxAge ?? ''
    });
    setNotice('');
  };

  const handleToggleStatus = async dept => {
    try {
      const { data } = await toggleOpDepartmentStatus(dept.id);
      setIsSuccess(true);
      setNotice(
        `OP department "${data.name}" marked ${data.active ? 'Active' : 'Inactive'}.`
      );
      loadAll();
      if (onChanged) onChanged();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Unable to update OP department status.'));
    }
  };

  const resetRosterForm = () => {
    const firstActive = departments.find(d => d.active) || departments[0];
    setRosterForm({
      ...emptyRosterForm,
      departmentId: firstActive ? String(firstActive.id) : ''
    });
    setRosterCustom({ doctorName: false, unitName: false });
    setEditingRosterId(null);
  };

  const toggleRosterDay = day => {
    setRosterForm(prev => {
      if (day === 'ALL') {
        const hasAll = prev.days.includes('ALL');
        return { ...prev, days: hasAll ? ['MONDAY'] : ['ALL'] };
      }
      const base = prev.days.filter(d => d !== 'ALL');
      const exists = base.includes(day);
      const next = exists ? base.filter(d => d !== day) : [...base, day];
      return { ...prev, days: next.length > 0 ? next : [day] };
    });
  };

  const handleSaveRoster = async e => {
    e.preventDefault();
    if (!rosterForm.departmentId || !rosterForm.doctorName.trim() || !rosterForm.unitName.trim()) {
      setRosterSuccess(false);
      setRosterNotice('Specialization, Doctor Name, and Unit are required.');
      return;
    }
    if (rosterForm.consultationFee !== '' && Number(rosterForm.consultationFee) < 0) {
      setRosterSuccess(false);
      setRosterNotice('Fee cannot be negative.');
      return;
    }
    const feeVal =
      rosterForm.consultationFee !== '' ? Number(rosterForm.consultationFee) : null;
    setRosterBusy(true);
    setRosterNotice('');
    try {
      if (editingRosterId) {
        const { data } = await updateOpDoctorSchedule(editingRosterId, {
          departmentId: Number(rosterForm.departmentId),
          doctorName: rosterForm.doctorName.trim(),
          unitName: rosterForm.unitName.trim(),
          dayOfWeek: rosterForm.dayOfWeek,
          consultationFee: feeVal
        });
        setRosterSuccess(true);
        setRosterNotice(
          `Updated: ${data.specialization} · ${data.doctorName} → ${data.unitName} (${formatDayLabel(data.dayOfWeek)}).`
        );
      } else {
        const { data } = await createOpDoctorSchedule({
          departmentId: Number(rosterForm.departmentId),
          doctorName: rosterForm.doctorName.trim(),
          unitName: rosterForm.unitName.trim(),
          days: rosterForm.days,
          consultationFee: feeVal
        });
        const count = Array.isArray(data) ? data.length : 1;
        setRosterSuccess(true);
        setRosterNotice(
          `Saved ${count} schedule entry(ies) for ${rosterForm.doctorName.trim()} → ${rosterForm.unitName.trim()}.`
        );
      }
      resetRosterForm();
      loadAll();
      if (onChanged) onChanged();
    } catch (err) {
      setRosterSuccess(false);
      setRosterNotice(extractErrorMessage(err, 'Unable to save doctor unit schedule.'));
    } finally {
      setRosterBusy(false);
    }
  };

  const handleToggleRosterStatus = async row => {
    try {
      const { data } = await toggleOpDoctorScheduleStatus(row.id);
      setRosterSuccess(true);
      setRosterNotice(
        `${data.doctorName} (${data.unitName}, ${formatDayLabel(data.dayOfWeek)}) marked ${data.active ? 'Active' : 'Inactive'}.`
      );
      loadSchedules();
      if (onChanged) onChanged();
    } catch (err) {
      setRosterSuccess(false);
      setRosterNotice(extractErrorMessage(err, 'Unable to toggle schedule status.'));
    }
  };

  const handleDeleteRoster = async row => {
    try {
      await deleteOpDoctorSchedule(row.id);
      setRosterSuccess(true);
      setRosterNotice(
        `Removed schedule: ${row.specialization} · ${row.doctorName} → ${row.unitName} (${formatDayLabel(row.dayOfWeek)}).`
      );
      loadSchedules();
      if (onChanged) onChanged();
    } catch (err) {
      setRosterSuccess(false);
      setRosterNotice(extractErrorMessage(err, 'Unable to delete schedule entry.'));
    }
  };

  const specializationOptions = uniqueSorted(departments.map(d => d.name));

  const selectedRosterDept = departments.find(d => String(d.id) === String(rosterForm.departmentId));
  const deptDoctorSuggestions = uniqueSorted([
    ...(selectedRosterDept?.doctors || []),
    ...schedules
      .filter(s => String(s.departmentId) === String(rosterForm.departmentId))
      .map(s => s.doctorName),
    ...schedules.map(s => s.doctorName)
  ]);

  const unitSuggestions = uniqueSorted(schedules.map(s => s.unitName));

  const filteredSchedules = schedules.filter(s => {
    if (rosterFilterDept && String(s.departmentId) !== String(rosterFilterDept)) return false;
    if (rosterFilterDay && s.dayOfWeek !== rosterFilterDay) return false;
    return true;
  });

  const deptTotalPages = Math.max(1, Math.ceil(departments.length / deptPageSize));
  const safeDeptPage = Math.min(deptPage, deptTotalPages);
  const pagedDepartments = departments.slice(
    (safeDeptPage - 1) * deptPageSize,
    safeDeptPage * deptPageSize
  );

  const rosterTotalPages = Math.max(1, Math.ceil(filteredSchedules.length / rosterPageSize));
  const safeRosterPage = Math.min(rosterPage, rosterTotalPages);
  const pagedSchedules = filteredSchedules.slice(
    (safeRosterPage - 1) * rosterPageSize,
    safeRosterPage * rosterPageSize
  );

  return (
    <div className="old-reg-stack">
      <div className="card form-card" style={{ paddingBottom: 16 }}>
        <div className="section-title">
          <div className="section-icon">
            <Building2 size={18} />
          </div>
          <div>
            <h2>OP Department &amp; Doctor Roster Setup</h2>
            <p>
              Manage hospital specializations in <code>OP_department</code> and configure doctor
              unit &amp; day schedules.
            </p>
          </div>
        </div>

        <div className="source-modes" style={{ marginBottom: 0 }}>
          <button
            type="button"
            className={`report-mode-card ${section === 'specialization' ? 'active' : ''}`}
            onClick={() => {
              setSection('specialization');
              setNotice('');
            }}
          >
            <div className="report-mode-icon">
              <Building2 size={18} />
            </div>
            <div>
              <strong>1. Create Specialization</strong>
              <small>{departments.length} specializations</small>
            </div>
          </button>

          <button
            type="button"
            className={`report-mode-card ${section === 'roster' ? 'active' : ''}`}
            onClick={() => {
              setSection('roster');
              setRosterNotice('');
            }}
          >
            <div className="report-mode-icon">
              <Users size={18} />
            </div>
            <div>
              <strong>2. Doctor Name, Unit &amp; Day Roster</strong>
              <small>{schedules.length} schedule entries</small>
            </div>
          </button>
        </div>
      </div>

      {section === 'specialization' && (
        <>
          <div className="card form-card">
            <div className="section-title">
              <div className="section-icon">
                <Building2 size={18} />
              </div>
              <div>
                <h2>{editingId ? 'Edit Specialization' : 'Create Specialization'}</h2>
                <p>
                  All OP specializations, assigned doctors, and age limits are stored in and loaded
                  from the <code>OP_department</code> table.
                </p>
              </div>
            </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`}>{notice}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-grid">
            {editingId ? (
              <div className="field">
                <label>
                  Specialization Name<b> *</b>
                </label>
                <input
                  required
                  value={form.name}
                  onChange={e => setForm(f => ({ ...f, name: e.target.value }))}
                  placeholder="e.g. Dermatology"
                />
              </div>
            ) : (
              <CascadeField
                label="Specialization Name"
                required
                newActionLabel="+ New Specialization"
                value={form.name}
                options={specializationOptions}
                isCustom={customSpecMode}
                placeholder="e.g. Dermatology"
                onEnterCustomMode={() => {
                  setEditingId(null);
                  setCustomSpecMode(true);
                  setForm({ ...emptyForm });
                }}
                onExitCustomMode={() => {
                  setCustomSpecMode(false);
                  setEditingId(null);
                  setForm({ ...emptyForm });
                }}
                onSelectExisting={val => {
                  setCustomSpecMode(false);
                  setEditingId(null);
                  setForm(f => ({ ...f, name: val }));
                }}
                onCustomChange={val => setForm(f => ({ ...f, name: val }))}
              />
            )}
            <div className="field">
              <label>Department Code</label>
              <input
                value={form.code}
                onChange={e => setForm(f => ({ ...f, code: e.target.value }))}
                placeholder="e.g. DERM"
              />
            </div>
            <div className="field">
              <label>Min Age (optional)</label>
              <input
                type="number"
                min="0"
                max="125"
                value={form.minAge}
                onChange={e => setForm(f => ({ ...f, minAge: e.target.value }))}
                placeholder="e.g. 18 (optional)"
              />
            </div>
            <div className="field">
              <label>Max Age (optional)</label>
              <input
                type="number"
                min="1"
                max="125"
                value={form.maxAge}
                onChange={e => setForm(f => ({ ...f, maxAge: e.target.value }))}
                placeholder="e.g. 14 for Pediatrics (optional)"
              />
            </div>
          </div>

          <div className="form-actions">
            {editingId && (
              <button type="button" className="btn light" onClick={resetForm}>
                <RotateCcw size={16} /> Cancel edit
              </button>
            )}
            <button type="submit" className="btn primary" disabled={busy}>
              <PlusCircle size={16} />{' '}
              {busy
                ? 'Saving...'
                : editingId
                  ? 'Update Specialization'
                  : 'Create Specialization'}
            </button>
          </div>
        </form>
      </div>

      <div className="card search-card">
        <div className="section-title">
          <div className="section-icon">
            <Building2 size={18} />
          </div>
          <div>
            <h2>OP_department Records ({departments.length})</h2>
            <p>Active records appear in New Registration, Old Registration, Bulk OP, and Reports.</p>
          </div>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>#</th>
                <th>Specialization</th>
                <th>Code</th>
                <th style={{ minWidth: 220, maxWidth: 380, whiteSpace: 'normal' }}>
                  Assigned Doctors
                </th>
                <th>Age Limit</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {pagedDepartments.map((d, idx) => (
                <tr key={d.id}>
                  <td>{(safeDeptPage - 1) * deptPageSize + idx + 1}</td>
                  <td>
                    <b>{d.name}</b>
                  </td>
                  <td>{d.code || '—'}</td>
                  <td
                    style={{
                      minWidth: 220,
                      maxWidth: 380,
                      whiteSpace: 'normal',
                      wordBreak: 'break-word',
                      overflowWrap: 'anywhere',
                      lineHeight: 1.45
                    }}
                  >
                    {(d.doctors || []).length > 0 ? d.doctors.join(', ') : '—'}
                  </td>
                  <td>{formatAgeRange(d) || 'No limit'}</td>
                  <td>
                    <span className={`badge ${d.active ? 'reg-new' : 'locked-badge'}`}>
                      {d.active ? 'Active' : 'Inactive'}
                    </span>
                  </td>
                  <td>
                    <div className="row-actions">
                      <button
                        type="button"
                        className="btn outline btn-sm"
                        onClick={() => startEdit(d)}
                      >
                        <Edit3 size={14} /> Edit
                      </button>
                      <button
                        type="button"
                        className="btn light btn-sm"
                        onClick={() => handleToggleStatus(d)}
                      >
                        <Power size={14} /> {d.active ? 'Disable' : 'Enable'}
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
              {departments.length === 0 && (
                <tr>
                  <td colSpan="7">No OP departments found in OP_department.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        <PaginationBar
          totalItems={departments.length}
          currentPage={safeDeptPage}
          pageSize={deptPageSize}
          onPageChange={setDeptPage}
          onPageSizeChange={setDeptPageSize}
          pageSizeOptions={[10, 20, 50, 100]}
        />
      </div>
        </>
      )}

      {section === 'roster' && (
        <>
          <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <Users size={18} />
          </div>
          <div>
            <h2>
              {editingRosterId
                ? 'Edit Doctor · Unit · Day Assignment'
                : 'Doctor Name, Unit & Day Roster'}
            </h2>
            <p>
              Map each doctor to a Specialization, Unit (e.g. Unit-1), and Day (e.g. Monday).
              OP Registration automatically picks the matching unit and doctor based on the day.
            </p>
          </div>
        </div>

        {rosterNotice && (
          <div className={`notice ${rosterSuccess ? 'success' : ''}`}>{rosterNotice}</div>
        )}

        <form onSubmit={handleSaveRoster}>
          <div className="form-grid">
            <div className="field">
              <label>
                Specialization<b> *</b>
              </label>
              <select
                required
                value={rosterForm.departmentId}
                onChange={e =>
                  setRosterForm(prev => ({ ...prev, departmentId: e.target.value }))
                }
              >
                <option value="">Select specialization</option>
                {departments.map(d => (
                  <option key={d.id} value={d.id}>
                    {d.name}{d.active ? '' : ' (Inactive)'}
                  </option>
                ))}
              </select>
            </div>

            {editingRosterId ? (
              <div className="field">
                <label>
                  Doctor Name<b> *</b>
                </label>
                <input
                  required
                  value={rosterForm.doctorName}
                  onChange={e =>
                    setRosterForm(prev => ({ ...prev, doctorName: e.target.value }))
                  }
                  placeholder="e.g. Dr. Sangeetha"
                />
              </div>
            ) : (
              <CascadeField
                label="Doctor Name"
                required
                newActionLabel="+ New Doctor"
                value={rosterForm.doctorName}
                options={deptDoctorSuggestions}
                isCustom={rosterCustom.doctorName}
                placeholder="e.g. Dr. Sangeetha"
                onEnterCustomMode={() => {
                  setRosterCustom(p => ({ ...p, doctorName: true }));
                  setRosterForm(prev => ({ ...prev, doctorName: '' }));
                }}
                onExitCustomMode={() => {
                  setRosterCustom(p => ({ ...p, doctorName: false }));
                  setRosterForm(prev => ({ ...prev, doctorName: '' }));
                }}
                onSelectExisting={val => {
                  setRosterCustom(p => ({ ...p, doctorName: false }));
                  setRosterForm(prev => ({ ...prev, doctorName: val }));
                }}
                onCustomChange={val => setRosterForm(prev => ({ ...prev, doctorName: val }))}
              />
            )}

            {editingRosterId ? (
              <div className="field">
                <label>
                  Unit<b> *</b>
                </label>
                <input
                  required
                  value={rosterForm.unitName}
                  onChange={e =>
                    setRosterForm(prev => ({ ...prev, unitName: e.target.value }))
                  }
                  placeholder="e.g. Unit-1"
                />
              </div>
            ) : (
              <CascadeField
                label="Unit"
                required
                newActionLabel="+ New Unit"
                value={rosterForm.unitName}
                options={unitSuggestions}
                isCustom={rosterCustom.unitName}
                placeholder="e.g. Unit-1"
                onEnterCustomMode={() => {
                  setRosterCustom(p => ({ ...p, unitName: true }));
                  setRosterForm(prev => ({ ...prev, unitName: '' }));
                }}
                onExitCustomMode={() => {
                  setRosterCustom(p => ({ ...p, unitName: false }));
                  setRosterForm(prev => ({ ...prev, unitName: '' }));
                }}
                onSelectExisting={val => {
                  setRosterCustom(p => ({ ...p, unitName: false }));
                  setRosterForm(prev => ({ ...prev, unitName: val }));
                }}
                onCustomChange={val => setRosterForm(prev => ({ ...prev, unitName: val }))}
              />
            )}

            <div className="field">
              <label>Fee (₹)</label>
              <input
                type="number"
                min="0"
                step="0.01"
                value={rosterForm.consultationFee}
                onChange={e =>
                  setRosterForm(prev => ({ ...prev, consultationFee: e.target.value }))
                }
                placeholder="e.g. 300.00"
              />
            </div>

            {editingRosterId ? (
              <div className="field">
                <label>
                  Day<b> *</b>
                </label>
                <select
                  value={rosterForm.dayOfWeek}
                  onChange={e =>
                    setRosterForm(prev => ({ ...prev, dayOfWeek: e.target.value }))
                  }
                >
                  {ROSTER_DAY_OPTIONS.map(d => (
                    <option key={d} value={d}>
                      {formatDayLabel(d)}
                    </option>
                  ))}
                </select>
              </div>
            ) : (
              <div className="field wide">
                <label>
                  Day(s) of Week<b> *</b>
                </label>
                <div style={{ display: 'flex', flexWrap: 'wrap', gap: 6 }}>
                  {WEEK_DAYS.map(day => {
                    const selected = rosterForm.days.includes(day);
                    return (
                      <button
                        key={day}
                        type="button"
                        className={`btn btn-sm ${selected ? 'primary' : 'light'}`}
                        onClick={() => toggleRosterDay(day)}
                      >
                        <CalendarDays size={13} /> {formatDayLabel(day)}
                      </button>
                    );
                  })}
                  <button
                    type="button"
                    className={`btn btn-sm ${rosterForm.days.includes('ALL') ? 'primary' : 'outline'}`}
                    onClick={() => toggleRosterDay('ALL')}
                  >
                    All Days
                  </button>
                </div>
              </div>
            )}
          </div>

          <div className="form-actions">
            {editingRosterId && (
              <button type="button" className="btn light" onClick={resetRosterForm}>
                <RotateCcw size={16} /> Cancel edit
              </button>
            )}
            <button type="submit" className="btn primary" disabled={rosterBusy}>
              <PlusCircle size={16} />{' '}
              {rosterBusy
                ? 'Saving...'
                : editingRosterId
                  ? 'Update Roster Entry'
                  : 'Add Doctor · Unit · Day'}
            </button>
          </div>
        </form>
      </div>

      <div className="card search-card">
        <div className="section-title">
          <div className="section-icon">
            <CalendarDays size={18} />
          </div>
          <div className="section-heading-row">
            <div>
              <h2>Configured Doctor Roster ({filteredSchedules.length})</h2>
              <p>Department, doctor, unit, and day assignments stored in op_doctor_schedule.</p>
            </div>
            <div className="row-actions">
              <select
                value={rosterFilterDept}
                onChange={e => {
                  setRosterFilterDept(e.target.value);
                  setRosterPage(1);
                }}
                style={{ maxWidth: 200 }}
              >
                <option value="">All Specializations</option>
                {departments.map(d => (
                  <option key={d.id} value={d.id}>{d.name}</option>
                ))}
              </select>
              <select
                value={rosterFilterDay}
                onChange={e => {
                  setRosterFilterDay(e.target.value);
                  setRosterPage(1);
                }}
                style={{ maxWidth: 160 }}
              >
                <option value="">All Days</option>
                {ROSTER_DAY_OPTIONS.map(d => (
                  <option key={d} value={d}>{formatDayLabel(d)}</option>
                ))}
              </select>
            </div>
          </div>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>#</th>
                <th>Specialization</th>
                <th>Doctor Name</th>
                <th>Unit</th>
                <th>Day</th>
                <th>Fee</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {pagedSchedules.map((s, idx) => (
                <tr key={s.id}>
                  <td>{(safeRosterPage - 1) * rosterPageSize + idx + 1}</td>
                  <td><b>{s.specialization}</b></td>
                  <td>{s.doctorName}</td>
                  <td><span className="badge source-actual">{s.unitName}</span></td>
                  <td>{formatDayLabel(s.dayOfWeek)}</td>
                  <td>{s.consultationFee != null ? `₹${formatMoney(s.consultationFee)}` : '—'}</td>
                  <td>
                    <span className={`badge ${s.active ? 'reg-new' : 'locked-badge'}`}>
                      {s.active ? 'Active' : 'Inactive'}
                    </span>
                  </td>
                  <td>
                    <div className="row-actions">
                      <button
                        type="button"
                        className="btn outline btn-sm"
                        onClick={() => {
                          setEditingRosterId(s.id);
                          setRosterCustom({ doctorName: false, unitName: false });
                          setRosterForm({
                            departmentId: String(s.departmentId),
                            doctorName: s.doctorName,
                            unitName: s.unitName,
                            dayOfWeek: s.dayOfWeek,
                            days: [s.dayOfWeek],
                            consultationFee: s.consultationFee ?? ''
                          });
                          setRosterNotice('');
                        }}
                      >
                        <Edit3 size={14} /> Edit
                      </button>
                      <button
                        type="button"
                        className="btn light btn-sm"
                        onClick={() => handleToggleRosterStatus(s)}
                      >
                        <Power size={14} /> {s.active ? 'Disable' : 'Enable'}
                      </button>
                      <button
                        type="button"
                        className="btn light btn-sm"
                        onClick={() => handleDeleteRoster(s)}
                        title="Delete schedule entry"
                      >
                        <Trash2 size={14} /> Delete
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
              {filteredSchedules.length === 0 && (
                <tr>
                  <td colSpan="8">
                    No doctor-unit-day schedule entries yet. Add one above (e.g. General Medicine · Dr. Sangeetha · Unit-1 · Monday).
                  </td>
                </tr>
              )}
            </tbody>
          </table>
        </div>

        <PaginationBar
          totalItems={filteredSchedules.length}
          currentPage={safeRosterPage}
          pageSize={rosterPageSize}
          onPageChange={setRosterPage}
          onPageSizeChange={setRosterPageSize}
          pageSizeOptions={[10, 20, 50, 100]}
        />
      </div>
        </>
      )}
    </div>
  );
}
