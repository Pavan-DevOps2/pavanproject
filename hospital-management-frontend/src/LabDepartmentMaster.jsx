import React, { useEffect, useState } from 'react';
import { Edit3, Eye, PlusCircle, Power, RotateCcw, Search, Trash2 } from 'lucide-react';
import {
  createLabDepartment,
  deleteLabDepartment,
  getLabDepartments,
  toggleLabDepartmentStatus,
  updateLabDepartment
} from './api';
import PaginationBar from './PaginationBar';
import { extractErrorMessage } from './opUtils';

const emptyForm = {
  code: '',
  name: '',
  description: '',
  displayOrder: 1,
  active: true
};

export default function LabDepartmentMaster() {
  const [rows, setRows] = useState([]);
  const [totalItems, setTotalItems] = useState(0);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState(null);
  const [viewing, setViewing] = useState(null);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  const loadData = async (nextPage = page, nextSize = pageSize, nextSearch = search, nextStatus = statusFilter) => {
    setLoading(true);
    try {
      const params = { page: nextPage - 1, size: nextSize };
      if (nextSearch.trim()) params.search = nextSearch.trim();
      if (nextStatus === 'ACTIVE') params.active = true;
      if (nextStatus === 'INACTIVE') params.active = false;
      const { data } = await getLabDepartments(params);
      setRows(data.content || []);
      setTotalItems(data.totalElements || 0);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load lab departments.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [page, pageSize]);

  const handleFilterSubmit = e => {
    e.preventDefault();
    setPage(1);
    loadData(1, pageSize, search, statusFilter);
  };

  const resetForm = () => {
    setForm(emptyForm);
    setEditingId(null);
  };

  const handleSubmit = async e => {
    e.preventDefault();
    if (!form.code.trim() || !form.name.trim()) {
      setIsSuccess(false);
      setNotice('Department code and name are required.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const payload = {
        code: form.code.trim().toUpperCase(),
        name: form.name.trim(),
        description: form.description.trim() || null,
        displayOrder: Number(form.displayOrder || 1),
        active: Boolean(form.active)
      };
      if (editingId) {
        await updateLabDepartment(editingId, payload);
        setNotice(`Department "${payload.name}" updated.`);
      } else {
        await createLabDepartment(payload);
        setNotice(`Department "${payload.name}" created.`);
      }
      setIsSuccess(true);
      resetForm();
      loadData(1, pageSize, search, statusFilter);
      setPage(1);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to save department.'));
    } finally {
      setBusy(false);
    }
  };

  const handleToggle = async row => {
    if (row.active && !window.confirm(`Deactivate department "${row.name}" (${row.code})?`)) {
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const { data } = await toggleLabDepartmentStatus(row.id);
      setIsSuccess(true);
      setNotice(`Department "${data.name}" is now ${data.active ? 'Active' : 'Inactive'}.`);
      loadData();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to toggle status.'));
    } finally {
      setBusy(false);
    }
  };

  const handleDelete = async row => {
    if (!window.confirm(`Delete department "${row.name}" (${row.code})?`)) {
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      await deleteLabDepartment(row.id);
      setIsSuccess(true);
      setNotice(`Department "${row.name}" deleted.`);
      loadData();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Cannot delete department.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <PlusCircle size={18} />
          </div>
          <div>
            <h2>{editingId ? 'Edit Lab Department' : 'Department Master'}</h2>
            <p>Configure central laboratory departments, display order, and active status.</p>
          </div>
        </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`}>{notice}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-grid">
            <div className="field">
              <label>Department Code <b>*</b></label>
              <input
                value={form.code}
                onChange={e => setForm(f => ({ ...f, code: e.target.value.toUpperCase() }))}
                placeholder="e.g. HEM"
                maxLength={24}
              />
            </div>
            <div className="field">
              <label>Department Name <b>*</b></label>
              <input
                value={form.name}
                onChange={e => setForm(f => ({ ...f, name: e.target.value }))}
                placeholder="e.g. Hematology"
                maxLength={120}
              />
            </div>
            <div className="field">
              <label>Display Order</label>
              <input
                type="number"
                min="0"
                value={form.displayOrder}
                onChange={e => setForm(f => ({ ...f, displayOrder: e.target.value }))}
              />
            </div>
            <div className="field">
              <label>Status</label>
              <select
                value={form.active ? 'ACTIVE' : 'INACTIVE'}
                onChange={e => setForm(f => ({ ...f, active: e.target.value === 'ACTIVE' }))}
              >
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
              </select>
            </div>
            <div className="field wide">
              <label>Description</label>
              <input
                value={form.description}
                onChange={e => setForm(f => ({ ...f, description: e.target.value }))}
                placeholder="Scope of laboratory testing in this department"
                maxLength={500}
              />
            </div>
          </div>
          <div className="form-actions">
            {editingId && (
              <button type="button" className="btn light" onClick={resetForm}>
                <RotateCcw size={15} /> Cancel Edit
              </button>
            )}
            <button type="submit" className="btn primary" disabled={busy}>
              <PlusCircle size={15} /> {editingId ? 'Update Department' : 'Add Department'}
            </button>
          </div>
        </form>
      </div>

      {viewing && (
        <div className="card form-card">
          <div className="old-reg-header">
            <div>
              <span className="badge">{viewing.code}</span>
              <h2 className="selected-patient-name">{viewing.name}</h2>
            </div>
            <button type="button" className="btn light btn-sm" onClick={() => setViewing(null)}>
              Close View
            </button>
          </div>
          <p>{viewing.description || 'No description configured.'}</p>
          <small>
            Display Order: {viewing.displayOrder} · Status: {viewing.active ? 'Active' : 'Inactive'} ·
            Updated: {viewing.updatedAt?.replace('T', ' ').slice(0, 16) || '—'}
          </small>
        </div>
      )}

      <div className="card search-card">
        <div className="section-heading-row">
          <div>
            <h2>Lab Departments ({totalItems})</h2>
            <p>Search by code or name and manage activation status.</p>
          </div>
        </div>

        <form className="searchbar" onSubmit={handleFilterSubmit}>
          <input
            value={search}
            onChange={e => setSearch(e.target.value)}
            placeholder="Search by department code or name..."
          />
          <select
            value={statusFilter}
            onChange={e => {
              const next = e.target.value;
              setStatusFilter(next);
              setPage(1);
              loadData(1, pageSize, search, next);
            }}
            style={{ maxWidth: 160 }}
          >
            <option value="ALL">All Status</option>
            <option value="ACTIVE">Active Only</option>
            <option value="INACTIVE">Inactive Only</option>
          </select>
          <button type="submit" className="btn primary" disabled={loading}>
            <Search size={15} /> {loading ? 'Loading...' : 'Search'}
          </button>
        </form>

        {rows.length > 0 ? (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Order</th>
                    <th>Code</th>
                    <th>Department Name</th>
                    <th>Description</th>
                    <th>Status</th>
                    <th>Updated</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {rows.map(r => (
                    <tr key={r.id}>
                      <td>{r.displayOrder}</td>
                      <td><b>{r.code}</b></td>
                      <td>{r.name}</td>
                      <td>{r.description || '—'}</td>
                      <td>
                        <span className={`badge ${r.active ? 'reg-new' : 'locked-badge'}`}>
                          {r.active ? 'Active' : 'Inactive'}
                        </span>
                      </td>
                      <td>{r.updatedAt?.replace('T', ' ').slice(0, 16) || '—'}</td>
                      <td>
                        <div className="row-actions">
                          <button type="button" className="icon-btn" title="View" onClick={() => setViewing(r)}>
                            <Eye size={15} />
                          </button>
                          <button
                            type="button"
                            className="icon-btn"
                            title="Edit"
                            onClick={() => {
                              setEditingId(r.id);
                              setForm({
                                code: r.code,
                                name: r.name,
                                description: r.description || '',
                                displayOrder: r.displayOrder ?? 1,
                                active: r.active
                              });
                            }}
                          >
                            <Edit3 size={15} />
                          </button>
                          <button
                            type="button"
                            className="badge-btn"
                            disabled={busy}
                            onClick={() => handleToggle(r)}
                          >
                            <Power size={13} /> {r.active ? 'Deactivate' : 'Activate'}
                          </button>
                          <button
                            type="button"
                            className="icon-btn"
                            title="Delete if unused"
                            disabled={busy}
                            onClick={() => handleDelete(r)}
                          >
                            <Trash2 size={15} />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar
              totalItems={totalItems}
              currentPage={page}
              pageSize={pageSize}
              onPageChange={setPage}
              onPageSizeChange={setPageSize}
              pageSizeOptions={[10, 25, 50]}
            />
          </>
        ) : (
          <div className="empty">No lab departments match your filters.</div>
        )}
      </div>
    </div>
  );
}
