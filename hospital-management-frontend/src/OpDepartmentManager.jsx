import React, { useEffect, useState } from 'react';
import { Building2, Edit3, PlusCircle, Power, RotateCcw } from 'lucide-react';
import {
  createOpDepartment,
  getOpDepartments,
  toggleOpDepartmentStatus,
  updateOpDepartment
} from './api';
import { extractErrorMessage, formatAgeRange } from './opUtils';

const emptyForm = {
  name: '',
  code: '',
  doctors: '',
  minAge: '',
  maxAge: ''
};

export default function OpDepartmentManager({ onChanged }) {
  const [departments, setDepartments] = useState([]);
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState(null);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  const loadAll = () => {
    getOpDepartments(true)
      .then(({ data }) => setDepartments(data || []))
      .catch(err => {
        setIsSuccess(false);
        setNotice(extractErrorMessage(err, 'Failed to load OP departments.'));
      });
  };

  useEffect(() => {
    loadAll();
  }, []);

  const resetForm = () => {
    setForm(emptyForm);
    setEditingId(null);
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

  return (
    <div className="old-reg-stack">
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
            <div className="field">
              <label>
                Specialization Name<b> *</b>
              </label>
              <input
                value={form.name}
                onChange={e => setForm(f => ({ ...f, name: e.target.value }))}
                placeholder="e.g. Dermatology"
                required
              />
            </div>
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
            <div className="field wide">
              <label>Doctor Name(s) (optional, comma-separated)</label>
              <input
                value={form.doctors}
                onChange={e => setForm(f => ({ ...f, doctors: e.target.value }))}
                placeholder="e.g. Dr. Kavitha Rao, Dr. Arjun Mehta (optional)"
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
                <th>Assigned Doctors</th>
                <th>Age Limit</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {departments.map((d, idx) => (
                <tr key={d.id}>
                  <td>{idx + 1}</td>
                  <td>
                    <b>{d.name}</b>
                  </td>
                  <td>{d.code || '—'}</td>
                  <td>{(d.doctors || []).length > 0 ? d.doctors.join(', ') : '—'}</td>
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
      </div>
    </div>
  );
}
