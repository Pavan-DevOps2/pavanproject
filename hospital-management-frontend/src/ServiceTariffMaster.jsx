import React, { useEffect, useState } from 'react';
import { Edit3, PlusCircle, Power, RefreshCw, RotateCcw, Search, Tags } from 'lucide-react';
import {
  createBillingService,
  getBillingCategories,
  getBillingServices,
  syncLabTestsToBilling,
  toggleBillingServiceStatus,
  updateBillingService
} from './api';
import PaginationBar from './PaginationBar';
import { extractErrorMessage, formatMoney } from './opUtils';

const emptyForm = {
  code: '',
  name: '',
  categoryId: '',
  opRate: '',
  ipGeneralRate: '',
  ipSpecialRate: '',
  ipIcuRate: '',
  taxPercent: '0',
  active: true
};

export default function ServiceTariffMaster() {
  const [categories, setCategories] = useState([]);
  const [rows, setRows] = useState([]);
  const [totalItems, setTotalItems] = useState(0);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [search, setSearch] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState(null);
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  const loadServices = async (
    nextPage = page,
    nextSize = pageSize,
    nextSearch = search,
    nextCat = categoryFilter,
    nextStatus = statusFilter
  ) => {
    setLoading(true);
    try {
      const params = { page: nextPage - 1, size: nextSize };
      if (nextSearch.trim()) params.search = nextSearch.trim();
      if (nextCat) params.categoryId = nextCat;
      if (nextStatus === 'ACTIVE') params.active = true;
      if (nextStatus === 'INACTIVE') params.active = false;
      const { data } = await getBillingServices(params);
      setRows(data.content || []);
      setTotalItems(data.totalElements || 0);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load services.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    getBillingCategories()
      .then(({ data }) => {
        setCategories(data || []);
        if (data?.length && !form.categoryId) {
          setForm(f => ({ ...f, categoryId: String(data[0].id) }));
        }
      })
      .catch(() => {});
  }, []);

  useEffect(() => {
    loadServices();
  }, [page, pageSize]);

  const resetForm = () => {
    setEditingId(null);
    setForm({ ...emptyForm, categoryId: categories[0] ? String(categories[0].id) : '' });
  };

  const handleSubmit = async e => {
    e.preventDefault();
    if (!form.code.trim() || !form.name.trim() || !form.categoryId) {
      setIsSuccess(false);
      setNotice('Service code, name, and category are required.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const payload = {
        code: form.code.trim().toUpperCase(),
        name: form.name.trim(),
        categoryId: Number(form.categoryId),
        opRate: Number(form.opRate || 0),
        ipGeneralRate: Number(form.ipGeneralRate || form.opRate || 0),
        ipSpecialRate: Number(form.ipSpecialRate || form.ipGeneralRate || form.opRate || 0),
        ipIcuRate: Number(form.ipIcuRate || form.ipSpecialRate || form.opRate || 0),
        taxPercent: Number(form.taxPercent || 0),
        active: Boolean(form.active)
      };
      if (editingId) {
        await updateBillingService(editingId, payload);
        setNotice(`Service "${payload.name}" updated.`);
      } else {
        await createBillingService(payload);
        setNotice(`Service "${payload.name}" created.`);
      }
      setIsSuccess(true);
      resetForm();
      setPage(1);
      loadServices(1, pageSize, search, categoryFilter, statusFilter);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to save service tariff.'));
    } finally {
      setBusy(false);
    }
  };

  const handleSyncLab = async () => {
    setBusy(true);
    setNotice('');
    try {
      const { data } = await syncLabTestsToBilling();
      setIsSuccess(true);
      setNotice(`Synced Central Lab tests into Billing tariffs (${data.created || 0} new added).`);
      loadServices();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to sync lab tests.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <Tags size={18} />
          </div>
          <div className="section-heading-row">
            <div>
              <h2>{editingId ? 'Edit Service Tariff' : 'Service & Tariff Master'}</h2>
              <p>Configure OP and IP ward-tier rates (General / Special / ICU) across hospital services.</p>
            </div>
            <button type="button" className="btn outline btn-sm" disabled={busy} onClick={handleSyncLab}>
              <RefreshCw size={14} /> Sync Lab Tests
            </button>
          </div>
        </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`}>{notice}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-grid">
            <div className="field">
              <label>Service Code <b>*</b></label>
              <input
                value={form.code}
                onChange={e => setForm(f => ({ ...f, code: e.target.value.toUpperCase() }))}
                placeholder="e.g. PROC-ECG"
              />
            </div>
            <div className="field">
              <label>Service Name <b>*</b></label>
              <input
                value={form.name}
                onChange={e => setForm(f => ({ ...f, name: e.target.value }))}
                placeholder="e.g. 12-Lead ECG"
              />
            </div>
            <div className="field">
              <label>Category <b>*</b></label>
              <select
                value={form.categoryId}
                onChange={e => setForm(f => ({ ...f, categoryId: e.target.value }))}
              >
                <option value="">Select category</option>
                {categories.map(c => (
                  <option key={c.id} value={c.id}>
                    {c.name} ({c.code})
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>OP Rate (₹) <b>*</b></label>
              <input
                type="number"
                min="0"
                step="0.01"
                value={form.opRate}
                onChange={e => setForm(f => ({ ...f, opRate: e.target.value }))}
                placeholder="0.00"
              />
            </div>
            <div className="field">
              <label>IP General Rate (₹) <b>*</b></label>
              <input
                type="number"
                min="0"
                step="0.01"
                value={form.ipGeneralRate}
                onChange={e => setForm(f => ({ ...f, ipGeneralRate: e.target.value }))}
                placeholder="0.00"
              />
            </div>
            <div className="field">
              <label>IP Special / Pvt Rate (₹) <b>*</b></label>
              <input
                type="number"
                min="0"
                step="0.01"
                value={form.ipSpecialRate}
                onChange={e => setForm(f => ({ ...f, ipSpecialRate: e.target.value }))}
                placeholder="0.00"
              />
            </div>
            <div className="field">
              <label>IP ICU Rate (₹) <b>*</b></label>
              <input
                type="number"
                min="0"
                step="0.01"
                value={form.ipIcuRate}
                onChange={e => setForm(f => ({ ...f, ipIcuRate: e.target.value }))}
                placeholder="0.00"
              />
            </div>
            <div className="field">
              <label>Tax %</label>
              <input
                type="number"
                min="0"
                step="0.01"
                value={form.taxPercent}
                onChange={e => setForm(f => ({ ...f, taxPercent: e.target.value }))}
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
              <PlusCircle size={15} /> {editingId ? 'Update Tariff' : 'Add Service'}
            </button>
          </div>
        </form>
      </div>

      <div className="card search-card">
        <h2>Service Tariff Catalogue ({totalItems})</h2>
        <form
          className="searchbar"
          onSubmit={e => {
            e.preventDefault();
            setPage(1);
            loadServices(1, pageSize, search, categoryFilter, statusFilter);
          }}
        >
          <input
            value={search}
            onChange={e => setSearch(e.target.value)}
            placeholder="Search by code or service name..."
          />
          <select
            value={categoryFilter}
            onChange={e => {
              const next = e.target.value;
              setCategoryFilter(next);
              setPage(1);
              loadServices(1, pageSize, search, next, statusFilter);
            }}
            style={{ maxWidth: 200 }}
          >
            <option value="">All Categories</option>
            {categories.map(c => (
              <option key={c.id} value={c.id}>
                {c.name}
              </option>
            ))}
          </select>
          <select
            value={statusFilter}
            onChange={e => {
              const next = e.target.value;
              setStatusFilter(next);
              setPage(1);
              loadServices(1, pageSize, search, categoryFilter, next);
            }}
            style={{ maxWidth: 140 }}
          >
            <option value="ALL">All Status</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
          </select>
          <button type="submit" className="btn primary" disabled={loading}>
            <Search size={15} /> Search
          </button>
        </form>

        {rows.length > 0 ? (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Service Name</th>
                    <th>Category</th>
                    <th>OP Rate</th>
                    <th>IP General</th>
                    <th>IP Special</th>
                    <th>IP ICU</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {rows.map(r => (
                    <tr key={r.id}>
                      <td><b>{r.code}</b></td>
                      <td>
                        {r.name}
                        {r.labTestCode && <small>Lab: {r.labTestCode}</small>}
                      </td>
                      <td>{r.categoryName}</td>
                      <td>₹{formatMoney(r.opRate)}</td>
                      <td>₹{formatMoney(r.ipGeneralRate)}</td>
                      <td>₹{formatMoney(r.ipSpecialRate)}</td>
                      <td>₹{formatMoney(r.ipIcuRate)}</td>
                      <td>
                        <span className={`badge ${r.active ? 'reg-new' : 'locked-badge'}`}>
                          {r.active ? 'Active' : 'Inactive'}
                        </span>
                      </td>
                      <td>
                        <div className="row-actions">
                          <button
                            type="button"
                            className="icon-btn"
                            onClick={() => {
                              setEditingId(r.id);
                              setForm({
                                code: r.code,
                                name: r.name,
                                categoryId: String(r.categoryId),
                                opRate: String(r.opRate),
                                ipGeneralRate: String(r.ipGeneralRate),
                                ipSpecialRate: String(r.ipSpecialRate),
                                ipIcuRate: String(r.ipIcuRate),
                                taxPercent: String(r.taxPercent ?? 0),
                                active: r.active
                              });
                            }}
                          >
                            <Edit3 size={15} />
                          </button>
                          <button
                            type="button"
                            className="badge-btn"
                            onClick={async () => {
                              if (r.active && !window.confirm(`Deactivate service "${r.name}"?`)) return;
                              await toggleBillingServiceStatus(r.id);
                              loadServices();
                            }}
                          >
                            <Power size={13} /> {r.active ? 'Disable' : 'Enable'}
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
          <div className="empty">No services match your filters.</div>
        )}
      </div>
    </div>
  );
}
