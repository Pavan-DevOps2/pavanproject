import React, { useEffect, useRef, useState } from 'react';
import { Edit3, Eye, PlusCircle, Power, RotateCcw, Search, TestTube2 } from 'lucide-react';
import {
  createLabTest,
  getLabDepartments,
  getLabSampleTypes,
  getLabTests,
  toggleLabTestStatus,
  updateLabTest
} from './api';
import PaginationBar from './PaginationBar';
import { extractErrorMessage, formatMoney, scrollElementIntoView } from './opUtils';

const TEST_TYPES = ['SINGLE', 'MULTI_PARAMETER', 'CULTURE', 'DESCRIPTIVE'];

const emptyForm = {
  testCode: '',
  testName: '',
  departmentId: '',
  testCategory: 'Routine',
  testType: 'MULTI_PARAMETER',
  defaultSampleTypeId: '',
  tatHours: '4',
  testPrice: '',
  outsourced: false,
  active: true
};

export default function LabTestMaster() {
  const [departments, setDepartments] = useState([]);
  const [sampleTypes, setSampleTypes] = useState([]);
  const [rows, setRows] = useState([]);
  const [totalItems, setTotalItems] = useState(0);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [search, setSearch] = useState('');
  const [deptFilter, setDeptFilter] = useState('');
  const [categoryFilter, setCategoryFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState(null);
  const [viewing, setViewing] = useState(null);
  const viewCardRef = useRef(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (viewing && viewCardRef.current) {
      scrollElementIntoView(viewCardRef.current, 'start');
    }
  }, [viewing]);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  const loadMasters = async () => {
    try {
      const [deptRes, sampleRes] = await Promise.all([
        getLabDepartments({ size: 200 }),
        getLabSampleTypes({ size: 200 })
      ]);
      setDepartments(deptRes.data.content || []);
      setSampleTypes(sampleRes.data.content || []);
    } catch {
      // handled on list fetch
    }
  };

  const loadTests = async (
    nextPage = page,
    nextSize = pageSize,
    nextSearch = search,
    nextDept = deptFilter,
    nextCat = categoryFilter,
    nextStatus = statusFilter
  ) => {
    setLoading(true);
    try {
      const params = { page: nextPage - 1, size: nextSize };
      if (nextSearch.trim()) params.search = nextSearch.trim();
      if (nextDept) params.departmentId = nextDept;
      if (nextCat.trim()) params.category = nextCat.trim();
      if (nextStatus === 'ACTIVE') params.active = true;
      if (nextStatus === 'INACTIVE') params.active = false;
      const { data } = await getLabTests(params);
      setRows(data.content || []);
      setTotalItems(data.totalElements || 0);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load lab tests.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadMasters();
  }, []);

  useEffect(() => {
    loadTests();
  }, [page, pageSize]);

  const resetForm = () => {
    setForm(emptyForm);
    setEditingId(null);
  };

  const handleSubmit = async e => {
    e.preventDefault();
    if (!form.testCode.trim() || !form.testName.trim() || !form.departmentId) {
      setIsSuccess(false);
      setNotice('Test code, test name, and department are required.');
      return;
    }
    const price = Number(form.testPrice);
    const tat = Number(form.tatHours);
    if (Number.isNaN(price) || price < 0) {
      setIsSuccess(false);
      setNotice('Enter a valid non-negative test price.');
      return;
    }
    if (!Number.isInteger(tat) || tat < 1) {
      setIsSuccess(false);
      setNotice('Turnaround time must be at least 1 hour.');
      return;
    }

    setBusy(true);
    setNotice('');
    try {
      const payload = {
        testCode: form.testCode.trim().toUpperCase(),
        testName: form.testName.trim(),
        departmentId: Number(form.departmentId),
        testCategory: form.testCategory.trim() || null,
        testType: form.testType,
        defaultSampleTypeId: form.defaultSampleTypeId ? Number(form.defaultSampleTypeId) : null,
        tatHours: tat,
        testPrice: price,
        outsourced: Boolean(form.outsourced),
        active: Boolean(form.active)
      };
      if (editingId) {
        await updateLabTest(editingId, payload);
        setNotice(`Test "${payload.testName}" updated.`);
      } else {
        await createLabTest(payload);
        setNotice(`Test "${payload.testName}" created.`);
      }
      setIsSuccess(true);
      resetForm();
      setPage(1);
      loadTests(1, pageSize, search, deptFilter, categoryFilter, statusFilter);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to save lab test.'));
    } finally {
      setBusy(false);
    }
  };

  const handleToggle = async row => {
    if (row.active && !window.confirm(`Deactivate test "${row.testName}" (${row.testCode})?`)) {
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const { data } = await toggleLabTestStatus(row.id);
      setIsSuccess(true);
      setNotice(`Test "${data.testName}" is now ${data.active ? 'Active' : 'Inactive'}.`);
      loadTests();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to update test status.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <TestTube2 size={18} />
          </div>
          <div>
            <h2>{editingId ? 'Edit Lab Test' : 'Test Master'}</h2>
            <p>Configure laboratory investigations, default sample types, TAT, and pricing.</p>
          </div>
        </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`}>{notice}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-grid">
            <div className="field">
              <label>Test Code <b>*</b></label>
              <input
                value={form.testCode}
                onChange={e => setForm(f => ({ ...f, testCode: e.target.value.toUpperCase() }))}
                placeholder="e.g. HEM001"
                maxLength={32}
              />
            </div>
            <div className="field">
              <label>Test Name <b>*</b></label>
              <input
                value={form.testName}
                onChange={e => setForm(f => ({ ...f, testName: e.target.value }))}
                placeholder="e.g. Complete Blood Count (CBC)"
                maxLength={160}
              />
            </div>
            <div className="field">
              <label>Department <b>*</b></label>
              <select
                value={form.departmentId}
                onChange={e => setForm(f => ({ ...f, departmentId: e.target.value }))}
              >
                <option value="">Select department</option>
                {departments.map(d => (
                  <option key={d.id} value={d.id}>
                    {d.name} ({d.code}){d.active ? '' : ' [Inactive]'}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Test Category</label>
              <input
                value={form.testCategory}
                onChange={e => setForm(f => ({ ...f, testCategory: e.target.value }))}
                placeholder="e.g. Routine, Panel, Culture, Pathology"
                maxLength={80}
              />
            </div>
            <div className="field">
              <label>Test Type <b>*</b></label>
              <select
                value={form.testType}
                onChange={e => setForm(f => ({ ...f, testType: e.target.value }))}
              >
                {TEST_TYPES.map(t => (
                  <option key={t} value={t}>
                    {t}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Default Sample Type</label>
              <select
                value={form.defaultSampleTypeId}
                onChange={e => setForm(f => ({ ...f, defaultSampleTypeId: e.target.value }))}
              >
                <option value="">Select sample type (optional)</option>
                {sampleTypes.map(s => (
                  <option key={s.id} value={s.id}>
                    {s.sampleName} ({s.sampleCode}){s.active ? '' : ' [Inactive]'}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Turnaround Time (Hours) <b>*</b></label>
              <input
                type="number"
                min="1"
                value={form.tatHours}
                onChange={e => setForm(f => ({ ...f, tatHours: e.target.value }))}
              />
            </div>
            <div className="field">
              <label>Test Price (₹) <b>*</b></label>
              <input
                type="number"
                min="0"
                step="0.01"
                value={form.testPrice}
                onChange={e => setForm(f => ({ ...f, testPrice: e.target.value }))}
                placeholder="0.00"
              />
            </div>
            <div className="field">
              <label>Outsourced</label>
              <select
                value={form.outsourced ? 'YES' : 'NO'}
                onChange={e => setForm(f => ({ ...f, outsourced: e.target.value === 'YES' }))}
              >
                <option value="NO">No (In-House)</option>
                <option value="YES">Yes (Outsourced)</option>
              </select>
            </div>
          </div>
          <div className="form-actions">
            {editingId && (
              <button type="button" className="btn light" onClick={resetForm}>
                <RotateCcw size={15} /> Cancel Edit
              </button>
            )}
            <button type="submit" className="btn primary" disabled={busy}>
              <PlusCircle size={15} /> {editingId ? 'Update Test' : 'Add Test'}
            </button>
          </div>
        </form>
      </div>

      {viewing && (
        <div ref={viewCardRef} className="card form-card">
          <div className="old-reg-header">
            <div>
              <span className="badge">{viewing.testCode}</span>
              <h2 className="selected-patient-name">{viewing.testName}</h2>
            </div>
            <button type="button" className="btn light btn-sm" onClick={() => setViewing(null)}>
              Close View
            </button>
          </div>
          <p>
            Department: <b>{viewing.departmentName}</b> · Category: {viewing.testCategory || '—'} ·
            Type: <b>{viewing.testType}</b> · Default Sample: {viewing.defaultSampleName || 'Not set'} ·
            TAT: {viewing.tatHours}h · Price: ₹{formatMoney(viewing.testPrice)} ·
            Outsourced: {viewing.outsourced ? 'Yes' : 'No'}
          </p>
        </div>
      )}

      <div className="card search-card">
        <h2>Test Catalogue ({totalItems})</h2>
        <form
          className="searchbar"
          onSubmit={e => {
            e.preventDefault();
            setPage(1);
            loadTests(1, pageSize, search, deptFilter, categoryFilter, statusFilter);
          }}
        >
          <input
            value={search}
            onChange={e => setSearch(e.target.value)}
            placeholder="Search by test code or test name..."
          />
          <select
            value={deptFilter}
            onChange={e => {
              const next = e.target.value;
              setDeptFilter(next);
              setPage(1);
              loadTests(1, pageSize, search, next, categoryFilter, statusFilter);
            }}
            style={{ maxWidth: 200 }}
          >
            <option value="">All Departments</option>
            {departments.map(d => (
              <option key={d.id} value={d.id}>
                {d.name}
              </option>
            ))}
          </select>
          <input
            value={categoryFilter}
            onChange={e => setCategoryFilter(e.target.value)}
            placeholder="Category..."
            style={{ maxWidth: 140 }}
          />
          <select
            value={statusFilter}
            onChange={e => {
              const next = e.target.value;
              setStatusFilter(next);
              setPage(1);
              loadTests(1, pageSize, search, deptFilter, categoryFilter, next);
            }}
            style={{ maxWidth: 140 }}
          >
            <option value="ALL">All Status</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
          </select>
          <button type="submit" className="btn primary" disabled={loading}>
            <Search size={15} /> {loading ? 'Loading...' : 'Filter'}
          </button>
        </form>

        {rows.length > 0 ? (
          <>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Code</th>
                    <th>Test Name</th>
                    <th>Department</th>
                    <th>Type / Category</th>
                    <th>Default Sample</th>
                    <th>TAT</th>
                    <th>Price</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {rows.map(r => (
                    <tr key={r.id}>
                      <td><b>{r.testCode}</b></td>
                      <td>
                        {r.testName}
                        {r.outsourced && <small>Outsourced</small>}
                      </td>
                      <td>{r.departmentName}</td>
                      <td>
                        {r.testType}
                        <small>{r.testCategory || '—'}</small>
                      </td>
                      <td>{r.defaultSampleName || '—'}</td>
                      <td>{r.tatHours} hrs</td>
                      <td>₹{formatMoney(r.testPrice)}</td>
                      <td>
                        <span className={`badge ${r.active ? 'reg-new' : 'locked-badge'}`}>
                          {r.active ? 'Active' : 'Inactive'}
                        </span>
                      </td>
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
                                testCode: r.testCode,
                                testName: r.testName,
                                departmentId: String(r.departmentId),
                                testCategory: r.testCategory || '',
                                testType: r.testType,
                                defaultSampleTypeId: r.defaultSampleTypeId
                                  ? String(r.defaultSampleTypeId)
                                  : '',
                                tatHours: String(r.tatHours),
                                testPrice: String(r.testPrice),
                                outsourced: r.outsourced,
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
          <div className="empty">No lab tests match your filters.</div>
        )}
      </div>
    </div>
  );
}
