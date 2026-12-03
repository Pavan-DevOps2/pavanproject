import React, { useEffect, useState } from 'react';
import { Edit3, FlaskConical, PlusCircle, Power, RotateCcw, Search, Trash2 } from 'lucide-react';
import {
  createLabSampleType,
  deleteLabSampleType,
  getLabSampleTypes,
  toggleLabSampleTypeStatus,
  updateLabSampleType
} from './api';
import PaginationBar from './PaginationBar';
import { extractErrorMessage } from './opUtils';

const emptyForm = {
  sampleCode: '',
  sampleName: '',
  containerName: '',
  description: '',
  active: true
};

export default function LabSampleTypeMaster() {
  const [rows, setRows] = useState([]);
  const [totalItems, setTotalItems] = useState(0);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [search, setSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState(null);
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
      const { data } = await getLabSampleTypes(params);
      setRows(data.content || []);
      setTotalItems(data.totalElements || 0);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load sample types.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadData();
  }, [page, pageSize]);

  const resetForm = () => {
    setForm(emptyForm);
    setEditingId(null);
  };

  const handleSubmit = async e => {
    e.preventDefault();
    if (!form.sampleCode.trim() || !form.sampleName.trim()) {
      setIsSuccess(false);
      setNotice('Sample code and sample name are required.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const payload = {
        sampleCode: form.sampleCode.trim().toUpperCase(),
        sampleName: form.sampleName.trim(),
        containerName: form.containerName.trim() || null,
        description: form.description.trim() || null,
        active: Boolean(form.active)
      };
      if (editingId) {
        await updateLabSampleType(editingId, payload);
        setNotice(`Sample type "${payload.sampleName}" updated.`);
      } else {
        await createLabSampleType(payload);
        setNotice(`Sample type "${payload.sampleName}" created.`);
      }
      setIsSuccess(true);
      resetForm();
      setPage(1);
      loadData(1, pageSize, search, statusFilter);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to save sample type.'));
    } finally {
      setBusy(false);
    }
  };

  const handleToggle = async row => {
    if (row.active && !window.confirm(`Deactivate sample type "${row.sampleName}"?`)) return;
    setBusy(true);
    setNotice('');
    try {
      const { data } = await toggleLabSampleTypeStatus(row.id);
      setIsSuccess(true);
      setNotice(`Sample type "${data.sampleName}" is now ${data.active ? 'Active' : 'Inactive'}.`);
      loadData();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to toggle sample status.'));
    } finally {
      setBusy(false);
    }
  };

  const handleDelete = async row => {
    if (!window.confirm(`Delete sample type "${row.sampleName}" (${row.sampleCode})?`)) return;
    setBusy(true);
    setNotice('');
    try {
      await deleteLabSampleType(row.id);
      setIsSuccess(true);
      setNotice(`Sample type "${row.sampleName}" deleted.`);
      loadData();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Cannot delete sample type.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <FlaskConical size={18} />
          </div>
          <div>
            <h2>{editingId ? 'Edit Sample Type' : 'Sample Type Master'}</h2>
            <p>Manage specimen types and collection containers for laboratory investigations.</p>
          </div>
        </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`}>{notice}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-grid">
            <div className="field">
              <label>Sample Code <b>*</b></label>
              <input
                value={form.sampleCode}
                onChange={e => setForm(f => ({ ...f, sampleCode: e.target.value.toUpperCase() }))}
                placeholder="e.g. WB-EDTA"
                maxLength={32}
              />
            </div>
            <div className="field">
              <label>Sample Name <b>*</b></label>
              <input
                value={form.sampleName}
                onChange={e => setForm(f => ({ ...f, sampleName: e.target.value }))}
                placeholder="e.g. Whole Blood - EDTA"
                maxLength={120}
              />
            </div>
            <div className="field">
              <label>Container Name</label>
              <input
                value={form.containerName}
                onChange={e => setForm(f => ({ ...f, containerName: e.target.value }))}
                placeholder="e.g. Lavender Cap Tube"
                maxLength={120}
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
                placeholder="Handling / storage instructions"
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
              <PlusCircle size={15} /> {editingId ? 'Update Sample Type' : 'Add Sample Type'}
            </button>
          </div>
        </form>
      </div>

      <div className="card search-card">
        <h2>Sample Types ({totalItems})</h2>
        <form
          className="searchbar"
          onSubmit={e => {
            e.preventDefault();
            setPage(1);
            loadData(1, pageSize, search, statusFilter);
          }}
        >
          <input
            value={search}
            onChange={e => setSearch(e.target.value)}
            placeholder="Search by sample code, name, or container..."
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
                    <th>Code</th>
                    <th>Sample Name</th>
                    <th>Container</th>
                    <th>Status</th>
                    <th>Created</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {rows.map(r => (
                    <tr key={r.id}>
                      <td><b>{r.sampleCode}</b></td>
                      <td>{r.sampleName}</td>
                      <td>{r.containerName || '—'}</td>
                      <td>
                        <span className={`badge ${r.active ? 'reg-new' : 'locked-badge'}`}>
                          {r.active ? 'Active' : 'Inactive'}
                        </span>
                      </td>
                      <td>{r.createdAt?.replace('T', ' ').slice(0, 16) || '—'}</td>
                      <td>
                        <div className="row-actions">
                          <button
                            type="button"
                            className="icon-btn"
                            title="Edit"
                            onClick={() => {
                              setEditingId(r.id);
                              setForm({
                                sampleCode: r.sampleCode,
                                sampleName: r.sampleName,
                                containerName: r.containerName || '',
                                description: r.description || '',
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
                            title="Delete if unmapped"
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
          <div className="empty">No sample types match your filters.</div>
        )}
      </div>
    </div>
  );
}
