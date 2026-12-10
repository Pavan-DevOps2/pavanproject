import React, { useEffect, useState } from 'react';
import { Link2, PlusCircle, Power, Star, Trash2 } from 'lucide-react';
import {
  addLabTestSampleMapping,
  deleteLabTestSampleMapping,
  getAllLabSampleMappings,
  getLabDepartments,
  getLabSampleTypes,
  getLabTests,
  setDefaultLabTestSampleMapping,
  toggleLabTestSampleMappingStatus
} from './api';
import { extractErrorMessage } from './opUtils';
import PaginationBar, { usePagination } from './PaginationBar';

export default function LabTestSampleMapping() {
  const [departments, setDepartments] = useState([]);
  const [tests, setTests] = useState([]);
  const [sampleTypes, setSampleTypes] = useState([]);
  const [mappings, setMappings] = useState([]);
  const [departmentId, setDepartmentId] = useState('');
  const [testId, setTestId] = useState('');
  const [sampleTypeId, setSampleTypeId] = useState('');
  const [defaultSample, setDefaultSample] = useState(false);
  const [active, setActive] = useState(true);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  const loadMasters = async () => {
    try {
      const [deptRes, sampleRes, testRes] = await Promise.all([
        getLabDepartments({ size: 200 }),
        getLabSampleTypes({ active: true, size: 200 }),
        getLabTests({ size: 200 })
      ]);
      setDepartments(deptRes.data.content || []);
      setSampleTypes(sampleRes.data.content || []);
      setTests(testRes.data.content || []);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load masters.'));
    }
  };

  const loadMappings = async (dept = departmentId) => {
    try {
      const { data } = await getAllLabSampleMappings(dept || null);
      setMappings(data || []);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load sample mappings.'));
    }
  };

  useEffect(() => {
    loadMasters();
    loadMappings();
  }, []);

  const filteredTests = departmentId
    ? tests.filter(t => String(t.departmentId) === String(departmentId))
    : tests;

  const visibleMappings = testId
    ? mappings.filter(m => String(m.testId) === String(testId))
    : mappings;
  const mappingsPag = usePagination(visibleMappings, 10);

  const handleAdd = async e => {
    e.preventDefault();
    if (!testId || !sampleTypeId) {
      setIsSuccess(false);
      setNotice('Please select both Test and Sample Type.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      await addLabTestSampleMapping({
        testId: Number(testId),
        sampleTypeId: Number(sampleTypeId),
        defaultSample,
        active
      });
      setIsSuccess(true);
      setNotice('Sample mapping saved.');
      setSampleTypeId('');
      setDefaultSample(false);
      loadMappings();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to add sample mapping.'));
    } finally {
      setBusy(false);
    }
  };

  const handleSetDefault = async row => {
    setBusy(true);
    setNotice('');
    try {
      await setDefaultLabTestSampleMapping(row.id);
      setIsSuccess(true);
      setNotice(`Default sample for "${row.testName}" set to "${row.sampleName}".`);
      loadMappings();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to set default sample.'));
    } finally {
      setBusy(false);
    }
  };

  const handleToggle = async row => {
    if (row.active && !window.confirm(`Deactivate sample mapping "${row.sampleName}" for "${row.testName}"?`)) {
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      await toggleLabTestSampleMappingStatus(row.id);
      setIsSuccess(true);
      setNotice('Sample mapping status updated.');
      loadMappings();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to toggle sample mapping status.'));
    } finally {
      setBusy(false);
    }
  };

  const handleDelete = async row => {
    if (!window.confirm(`Remove sample "${row.sampleName}" from "${row.testName}"?`)) return;
    setBusy(true);
    setNotice('');
    try {
      await deleteLabTestSampleMapping(row.id);
      setIsSuccess(true);
      setNotice('Sample mapping deleted.');
      loadMappings();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to delete sample mapping.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <Link2 size={18} />
          </div>
          <div>
            <h2>Test Sample Mapping</h2>
            <p>Configure multiple accepted sample types per test and designate one default sample.</p>
          </div>
        </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`}>{notice}</div>}

        <form onSubmit={handleAdd}>
          <div className="form-grid">
            <div className="field">
              <label>Department</label>
              <select
                value={departmentId}
                onChange={e => {
                  const val = e.target.value;
                  setDepartmentId(val);
                  setTestId('');
                  loadMappings(val);
                }}
              >
                <option value="">All Departments</option>
                {departments.map(d => (
                  <option key={d.id} value={d.id}>
                    {d.name} ({d.code})
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Test <b>*</b></label>
              <select value={testId} onChange={e => setTestId(e.target.value)}>
                <option value="">Select test</option>
                {filteredTests.map(t => (
                  <option key={t.id} value={t.id}>
                    {t.testCode} — {t.testName}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Sample Type <b>*</b></label>
              <select value={sampleTypeId} onChange={e => setSampleTypeId(e.target.value)}>
                <option value="">Select sample type</option>
                {sampleTypes.map(s => (
                  <option key={s.id} value={s.id}>
                    {s.sampleName} ({s.sampleCode}) — {s.containerName || 'Standard'}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Set as Default Sample</label>
              <select
                value={defaultSample ? 'YES' : 'NO'}
                onChange={e => setDefaultSample(e.target.value === 'YES')}
              >
                <option value="NO">No (Alternate Sample)</option>
                <option value="YES">Yes (Default Sample)</option>
              </select>
            </div>
            <div className="field">
              <label>Status</label>
              <select
                value={active ? 'ACTIVE' : 'INACTIVE'}
                onChange={e => setActive(e.target.value === 'ACTIVE')}
              >
                <option value="ACTIVE">Active</option>
                <option value="INACTIVE">Inactive</option>
              </select>
            </div>
          </div>
          <div className="form-actions">
            <button type="submit" className="btn primary" disabled={busy}>
              <PlusCircle size={15} /> Map Sample Type
            </button>
          </div>
        </form>
      </div>

      <div className="card search-card">
        <h2>Configured Test Sample Mappings ({visibleMappings.length})</h2>
        {visibleMappings.length > 0 ? (
          <>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Department</th>
                  <th>Test</th>
                  <th>Sample Type</th>
                  <th>Container</th>
                  <th>Default</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {mappingsPag.pagedItems.map(m => (
                  <tr key={m.id}>
                    <td>{m.departmentName}</td>
                    <td>
                      <b>{m.testCode}</b>
                      <small>{m.testName}</small>
                    </td>
                    <td>
                      <b>{m.sampleName}</b>
                      <small>{m.sampleCode}</small>
                    </td>
                    <td>{m.containerName || '—'}</td>
                    <td>
                      {m.defaultSample ? (
                        <span className="badge reg-new">Default</span>
                      ) : (
                        <button
                          type="button"
                          className="badge-btn"
                          disabled={busy || !m.active}
                          onClick={() => handleSetDefault(m)}
                        >
                          <Star size={12} /> Set Default
                        </button>
                      )}
                    </td>
                    <td>
                      <span className={`badge ${m.active ? 'reg-new' : 'locked-badge'}`}>
                        {m.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>
                    <td>
                      <div className="row-actions">
                        <button
                          type="button"
                          className="badge-btn"
                          disabled={busy}
                          onClick={() => handleToggle(m)}
                        >
                          <Power size={13} /> {m.active ? 'Deactivate' : 'Activate'}
                        </button>
                        <button
                          type="button"
                          className="icon-btn"
                          title="Delete mapping"
                          disabled={busy}
                          onClick={() => handleDelete(m)}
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
          <PaginationBar {...mappingsPag.paginationProps} />
          </>
        ) : (
          <div className="empty">No sample mappings found for this selection.</div>
        )}
      </div>
    </div>
  );
}
