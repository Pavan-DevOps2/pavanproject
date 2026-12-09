import React, { useEffect, useRef, useState } from 'react';
import {
  ArrowDown,
  ArrowUp,
  Edit3,
  ListChecks,
  PlusCircle,
  Power,
  RotateCcw,
  SlidersHorizontal,
  Trash2
} from 'lucide-react';
import {
  createLabParameterRange,
  createLabTestParameter,
  deleteLabParameterRange,
  getLabParameterRanges,
  getLabTestParameters,
  getLabTests,
  reorderLabTestParameters,
  toggleLabParameterStatus,
  toggleLabRangeStatus,
  updateLabParameterRange,
  updateLabTestParameter
} from './api';
import DateInput from './DateInput';
import PaginationBar, { usePagination } from './PaginationBar';
import { extractErrorMessage, scrollElementIntoView } from './opUtils';

const DATA_TYPES = ['NUMERIC', 'TEXT', 'BOOLEAN', 'DROPDOWN'];

const emptyParam = {
  parameterCode: '',
  parameterName: '',
  groupHeader: '',
  unit: '',
  dataType: 'NUMERIC',
  allowedOptions: '',
  decimalPlaces: 2,
  displayOrder: 1,
  required: true,
  active: true
};

const emptyRange = {
  gender: 'ALL',
  minAgeDays: '0',
  maxAgeDays: '45000',
  normalLow: '',
  normalHigh: '',
  criticalLow: '',
  criticalHigh: '',
  displayRange: '',
  methodName: '',
  effectiveFrom: '',
  effectiveTo: '',
  applicableConditions: '',
  approved: true,
  approvedBy: 'Lab Director'
};

export default function LabTestParameterMaster() {
  const [tests, setTests] = useState([]);
  const [selectedTestId, setSelectedTestId] = useState('');
  const [params, setParams] = useState([]);
  const [paramForm, setParamForm] = useState(emptyParam);
  const [editingParamId, setEditingParamId] = useState(null);

  const [selectedParamForRange, setSelectedParamForRange] = useState(null);
  const rangesCardRef = useRef(null);
  const [ranges, setRanges] = useState([]);
  const paramsPag = usePagination(params, 10);
  const rangesPag = usePagination(ranges, 10);

  useEffect(() => {
    if (selectedParamForRange && rangesCardRef.current) {
      scrollElementIntoView(rangesCardRef.current, 'start');
    }
  }, [selectedParamForRange?.id]);
  const [rangeForm, setRangeForm] = useState(emptyRange);
  const [editingRangeId, setEditingRangeId] = useState(null);

  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  useEffect(() => {
    getLabTests({ size: 200 })
      .then(({ data }) => {
        const list = data.content || [];
        setTests(list);
        if (list.length > 0) {
          const cbc = list.find(t => t.testCode === 'HEM001') || list[0];
          setSelectedTestId(String(cbc.id));
        }
      })
      .catch(err => {
        setIsSuccess(false);
        setNotice(extractErrorMessage(err, 'Failed to load tests.'));
      });
  }, []);

  const loadParams = async (testId = selectedTestId) => {
    if (!testId) {
      setParams([]);
      return;
    }
    try {
      const { data } = await getLabTestParameters(testId, true);
      setParams(data || []);
      if (!editingParamId) {
        setParamForm(f => ({ ...f, displayOrder: (data?.length || 0) + 1 }));
      }
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load parameters.'));
    }
  };

  const loadRanges = async paramId => {
    if (!paramId) {
      setRanges([]);
      return;
    }
    try {
      const { data } = await getLabParameterRanges(paramId, true);
      setRanges(data || []);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load reference ranges.'));
    }
  };

  useEffect(() => {
    setSelectedParamForRange(null);
    setRanges([]);
    setEditingParamId(null);
    setParamForm(emptyParam);
    loadParams(selectedTestId);
  }, [selectedTestId]);

  const handleParamSubmit = async e => {
    e.preventDefault();
    if (!selectedTestId) {
      setIsSuccess(false);
      setNotice('Please select a test first.');
      return;
    }
    if (!paramForm.parameterCode.trim() || !paramForm.parameterName.trim()) {
      setIsSuccess(false);
      setNotice('Parameter code and name are required.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const payload = {
        parameterCode: paramForm.parameterCode.trim().toUpperCase(),
        parameterName: paramForm.parameterName.trim(),
        groupHeader: paramForm.groupHeader.trim() || null,
        unit: paramForm.unit.trim() || null,
        dataType: paramForm.dataType,
        allowedOptions: paramForm.allowedOptions.trim() || null,
        decimalPlaces: Number(paramForm.decimalPlaces || 0),
        displayOrder: Number(paramForm.displayOrder || 1),
        required: Boolean(paramForm.required),
        active: Boolean(paramForm.active)
      };
      if (editingParamId) {
        await updateLabTestParameter(editingParamId, payload);
        setNotice(`Parameter "${payload.parameterName}" updated.`);
      } else {
        await createLabTestParameter(selectedTestId, payload);
        setNotice(`Parameter "${payload.parameterName}" added.`);
      }
      setIsSuccess(true);
      setEditingParamId(null);
      setParamForm(emptyParam);
      await loadParams(selectedTestId);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to save parameter.'));
    } finally {
      setBusy(false);
    }
  };

  const moveParam = async (index, delta) => {
    const targetIdx = index + delta;
    if (targetIdx < 0 || targetIdx >= params.length) return;
    const copy = [...params];
    const [item] = copy.splice(index, 1);
    copy.splice(targetIdx, 0, item);
    setBusy(true);
    try {
      const { data } = await reorderLabTestParameters(
        selectedTestId,
        copy.map(p => p.id)
      );
      setParams(data || []);
      setIsSuccess(true);
      setNotice('Parameter display order updated.');
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to reorder parameters.'));
    } finally {
      setBusy(false);
    }
  };

  const handleToggleParam = async p => {
    if (p.active && !window.confirm(`Deactivate parameter "${p.parameterName}"?`)) return;
    setBusy(true);
    try {
      await toggleLabParameterStatus(p.id);
      setIsSuccess(true);
      setNotice(`Parameter "${p.parameterName}" status updated.`);
      loadParams(selectedTestId);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to update parameter status.'));
    } finally {
      setBusy(false);
    }
  };

  const handleRangeSubmit = async e => {
    e.preventDefault();
    if (!selectedParamForRange) return;
    setBusy(true);
    setNotice('');
    try {
      const payload = {
        gender: rangeForm.gender,
        minAgeDays: rangeForm.minAgeDays !== '' ? Number(rangeForm.minAgeDays) : null,
        maxAgeDays: rangeForm.maxAgeDays !== '' ? Number(rangeForm.maxAgeDays) : null,
        normalLow: rangeForm.normalLow !== '' ? Number(rangeForm.normalLow) : null,
        normalHigh: rangeForm.normalHigh !== '' ? Number(rangeForm.normalHigh) : null,
        criticalLow: rangeForm.criticalLow !== '' ? Number(rangeForm.criticalLow) : null,
        criticalHigh: rangeForm.criticalHigh !== '' ? Number(rangeForm.criticalHigh) : null,
        displayRange: rangeForm.displayRange.trim() || null,
        methodName: rangeForm.methodName.trim() || null,
        effectiveFrom: rangeForm.effectiveFrom || null,
        effectiveTo: rangeForm.effectiveTo || null,
        applicableConditions: rangeForm.applicableConditions.trim() || null,
        approved: Boolean(rangeForm.approved),
        approvedBy: rangeForm.approvedBy.trim() || null,
        active: true
      };
      if (editingRangeId) {
        await updateLabParameterRange(editingRangeId, payload);
        setNotice('Reference range updated.');
      } else {
        await createLabParameterRange(selectedParamForRange.id, payload);
        setNotice('Reference range added.');
      }
      setIsSuccess(true);
      setEditingRangeId(null);
      setRangeForm(emptyRange);
      loadRanges(selectedParamForRange.id);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to save reference range.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <ListChecks size={18} />
          </div>
          <div>
            <h2>Test Parameter Master</h2>
            <p>Add result parameters, units, data types, display order, and configurable reference ranges.</p>
          </div>
        </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`}>{notice}</div>}

        <div className="form-grid" style={{ marginBottom: 18 }}>
          <div className="field wide">
            <label>Select Test <b>*</b></label>
            <select value={selectedTestId} onChange={e => setSelectedTestId(e.target.value)}>
              <option value="">Choose a test...</option>
              {tests.map(t => (
                <option key={t.id} value={t.id}>
                  {t.testCode} — {t.testName} ({t.departmentName} · {t.testType})
                </option>
              ))}
            </select>
          </div>
        </div>

        <form onSubmit={handleParamSubmit}>
          <div className="form-grid">
            <div className="field">
              <label>Parameter Code <b>*</b></label>
              <input
                value={paramForm.parameterCode}
                onChange={e =>
                  setParamForm(f => ({ ...f, parameterCode: e.target.value.toUpperCase() }))
                }
                placeholder="e.g. CBC-HB"
              />
            </div>
            <div className="field">
              <label>Parameter Name <b>*</b></label>
              <input
                value={paramForm.parameterName}
                onChange={e => setParamForm(f => ({ ...f, parameterName: e.target.value }))}
                placeholder="e.g. Hemoglobin"
              />
            </div>
            <div className="field">
              <label>Group Header</label>
              <input
                value={paramForm.groupHeader}
                onChange={e => setParamForm(f => ({ ...f, groupHeader: e.target.value }))}
                placeholder="e.g. RBC Indices"
              />
            </div>
            <div className="field">
              <label>Unit</label>
              <input
                value={paramForm.unit}
                onChange={e => setParamForm(f => ({ ...f, unit: e.target.value }))}
                placeholder="e.g. g/dL, cells/µL"
              />
            </div>
            <div className="field">
              <label>Data Type <b>*</b></label>
              <select
                value={paramForm.dataType}
                onChange={e => setParamForm(f => ({ ...f, dataType: e.target.value }))}
              >
                {DATA_TYPES.map(dt => (
                  <option key={dt} value={dt}>
                    {dt}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Display Order</label>
              <input
                type="number"
                min="1"
                value={paramForm.displayOrder}
                onChange={e => setParamForm(f => ({ ...f, displayOrder: e.target.value }))}
              />
            </div>
            <div className="field">
              <label>Decimal Places</label>
              <input
                type="number"
                min="0"
                max="4"
                value={paramForm.decimalPlaces}
                onChange={e => setParamForm(f => ({ ...f, decimalPlaces: e.target.value }))}
              />
            </div>
            <div className="field">
              <label>Required Result</label>
              <select
                value={paramForm.required ? 'YES' : 'NO'}
                onChange={e => setParamForm(f => ({ ...f, required: e.target.value === 'YES' }))}
              >
                <option value="YES">Required</option>
                <option value="NO">Optional</option>
              </select>
            </div>
            {paramForm.dataType === 'DROPDOWN' && (
              <div className="field wide">
                <label>Allowed Dropdown Options (comma-separated)</label>
                <input
                  value={paramForm.allowedOptions}
                  onChange={e => setParamForm(f => ({ ...f, allowedOptions: e.target.value }))}
                  placeholder="e.g. Nil,Trace,1+,2+,3+"
                />
              </div>
            )}
          </div>
          <div className="form-actions">
            {editingParamId && (
              <button
                type="button"
                className="btn light"
                onClick={() => {
                  setEditingParamId(null);
                  setParamForm({ ...emptyParam, displayOrder: params.length + 1 });
                }}
              >
                <RotateCcw size={15} /> Cancel Edit
              </button>
            )}
            <button type="submit" className="btn primary" disabled={busy || !selectedTestId}>
              <PlusCircle size={15} /> {editingParamId ? 'Update Parameter' : 'Add Parameter'}
            </button>
          </div>
        </form>
      </div>

      <div className="card search-card">
        <h2>Configured Parameters ({params.length})</h2>
        {params.length > 0 ? (
          <>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Order</th>
                  <th>Code</th>
                  <th>Parameter Name</th>
                  <th>Group</th>
                  <th>Unit</th>
                  <th>Type</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {paramsPag.pagedItems.map((p, idx) => {
                  const globalIdx = (paramsPag.page - 1) * paramsPag.pageSize + idx;
                  return (
                  <tr
                    key={p.id}
                    className={selectedParamForRange?.id === p.id ? 'highlight-row' : ''}
                  >
                    <td>
                      <div className="row-actions">
                        <span>{p.displayOrder}</span>
                        <button
                          type="button"
                          className="icon-btn"
                          disabled={globalIdx === 0 || busy}
                          onClick={() => moveParam(globalIdx, -1)}
                          title="Move Up"
                        >
                          <ArrowUp size={13} />
                        </button>
                        <button
                          type="button"
                          className="icon-btn"
                          disabled={globalIdx === params.length - 1 || busy}
                          onClick={() => moveParam(globalIdx, 1)}
                          title="Move Down"
                        >
                          <ArrowDown size={13} />
                        </button>
                      </div>
                    </td>
                    <td><b>{p.parameterCode}</b></td>
                    <td>
                      {p.parameterName}
                      {p.required && <small>Required</small>}
                    </td>
                    <td>{p.groupHeader || '—'}</td>
                    <td>{p.unit || '—'}</td>
                    <td>
                      {p.dataType}
                      {p.allowedOptions && <small>{p.allowedOptions}</small>}
                    </td>
                    <td>
                      <span className={`badge ${p.active ? 'reg-new' : 'locked-badge'}`}>
                        {p.active ? 'Active' : 'Inactive'}
                      </span>
                    </td>
                    <td>
                      <div className="row-actions">
                        <button
                          type="button"
                          className="badge-btn"
                          onClick={() => {
                            setSelectedParamForRange(p);
                            setEditingRangeId(null);
                            setRangeForm(emptyRange);
                            loadRanges(p.id);
                          }}
                        >
                          <SlidersHorizontal size={13} /> Ranges
                        </button>
                        <button
                          type="button"
                          className="icon-btn"
                          title="Edit"
                          onClick={() => {
                            setEditingParamId(p.id);
                            setParamForm({
                              parameterCode: p.parameterCode,
                              parameterName: p.parameterName,
                              groupHeader: p.groupHeader || '',
                              unit: p.unit || '',
                              dataType: p.dataType,
                              allowedOptions: p.allowedOptions || '',
                              decimalPlaces: p.decimalPlaces ?? 2,
                              displayOrder: p.displayOrder ?? 1,
                              required: p.required,
                              active: p.active
                            });
                          }}
                        >
                          <Edit3 size={15} />
                        </button>
                        <button
                          type="button"
                          className="badge-btn"
                          disabled={busy}
                          onClick={() => handleToggleParam(p)}
                        >
                          <Power size={13} /> {p.active ? 'Disable' : 'Enable'}
                        </button>
                      </div>
                    </td>
                  </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
          <PaginationBar {...paramsPag.paginationProps} />
          </>
        ) : (
          <div className="empty">No parameters defined for this test yet.</div>
        )}
      </div>

      {selectedParamForRange && (
        <div ref={rangesCardRef} className="card form-card">
          <div className="old-reg-header">
            <div>
              <span className="badge">{selectedParamForRange.parameterCode}</span>
              <h2 className="selected-patient-name">
                Reference Ranges — {selectedParamForRange.parameterName}
              </h2>
            </div>
            <button
              type="button"
              className="btn light btn-sm"
              onClick={() => setSelectedParamForRange(null)}
            >
              Close Ranges
            </button>
          </div>

          <form onSubmit={handleRangeSubmit}>
            <div className="form-grid">
              <div className="field">
                <label>Sex</label>
                <select
                  value={rangeForm.gender}
                  onChange={e => setRangeForm(f => ({ ...f, gender: e.target.value }))}
                >
                  <option value="ALL">ALL</option>
                  <option value="MALE">MALE</option>
                  <option value="FEMALE">FEMALE</option>
                </select>
              </div>
              <div className="field">
                <label>Min Age (Days)</label>
                <input
                  type="number"
                  min="0"
                  value={rangeForm.minAgeDays}
                  onChange={e => setRangeForm(f => ({ ...f, minAgeDays: e.target.value }))}
                />
              </div>
              <div className="field">
                <label>Max Age (Days)</label>
                <input
                  type="number"
                  min="0"
                  value={rangeForm.maxAgeDays}
                  onChange={e => setRangeForm(f => ({ ...f, maxAgeDays: e.target.value }))}
                />
              </div>
              <div className="field">
                <label>Normal Low</label>
                <input
                  type="number"
                  step="any"
                  value={rangeForm.normalLow}
                  onChange={e => setRangeForm(f => ({ ...f, normalLow: e.target.value }))}
                />
              </div>
              <div className="field">
                <label>Normal High</label>
                <input
                  type="number"
                  step="any"
                  value={rangeForm.normalHigh}
                  onChange={e => setRangeForm(f => ({ ...f, normalHigh: e.target.value }))}
                />
              </div>
              <div className="field">
                <label>Display Range Text</label>
                <input
                  value={rangeForm.displayRange}
                  onChange={e => setRangeForm(f => ({ ...f, displayRange: e.target.value }))}
                  placeholder="e.g. 13.0 - 17.0 g/dL"
                />
              </div>
              <div className="field">
                <label>Critical Low</label>
                <input
                  type="number"
                  step="any"
                  value={rangeForm.criticalLow}
                  onChange={e => setRangeForm(f => ({ ...f, criticalLow: e.target.value }))}
                />
              </div>
              <div className="field">
                <label>Critical High</label>
                <input
                  type="number"
                  step="any"
                  value={rangeForm.criticalHigh}
                  onChange={e => setRangeForm(f => ({ ...f, criticalHigh: e.target.value }))}
                />
              </div>
              <div className="field">
                <label>Method</label>
                <input
                  value={rangeForm.methodName}
                  onChange={e => setRangeForm(f => ({ ...f, methodName: e.target.value }))}
                  placeholder="e.g. Automated Analyzer"
                />
              </div>
              <div className="field">
                <label>Effective From</label>
                <DateInput
                  value={rangeForm.effectiveFrom}
                  onChange={val => setRangeForm(f => ({ ...f, effectiveFrom: val }))}
                />
              </div>
              <div className="field">
                <label>Effective To</label>
                <DateInput
                  value={rangeForm.effectiveTo}
                  onChange={val => setRangeForm(f => ({ ...f, effectiveTo: val }))}
                />
              </div>
              <div className="field">
                <label>Approved By Lab Staff</label>
                <div className="age-input-group">
                  <select
                    value={rangeForm.approved ? 'YES' : 'NO'}
                    onChange={e =>
                      setRangeForm(f => ({ ...f, approved: e.target.value === 'YES' }))
                    }
                  >
                    <option value="YES">Approved</option>
                    <option value="NO">Draft</option>
                  </select>
                  <input
                    value={rangeForm.approvedBy}
                    onChange={e => setRangeForm(f => ({ ...f, approvedBy: e.target.value }))}
                    placeholder="Pathologist name"
                  />
                </div>
              </div>
              <div className="field wide">
                <label>Applicable Conditions</label>
                <input
                  value={rangeForm.applicableConditions}
                  onChange={e =>
                    setRangeForm(f => ({ ...f, applicableConditions: e.target.value }))
                  }
                  placeholder="e.g. Adult fasting, 1st Trimester, Newborn"
                />
              </div>
            </div>
            <div className="form-actions">
              {editingRangeId && (
                <button
                  type="button"
                  className="btn light"
                  onClick={() => {
                    setEditingRangeId(null);
                    setRangeForm(emptyRange);
                  }}
                >
                  Cancel Edit
                </button>
              )}
              <button type="submit" className="btn primary" disabled={busy}>
                <PlusCircle size={15} /> {editingRangeId ? 'Update Range' : 'Add Range'}
              </button>
            </div>
          </form>

          {ranges.length > 0 ? (
            <>
            <div className="table-wrap" style={{ marginTop: 18 }}>
              <table>
                <thead>
                  <tr>
                    <th>Sex</th>
                    <th>Age (Days)</th>
                    <th>Normal Range</th>
                    <th>Method / Conditions</th>
                    <th>Approved</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {rangesPag.pagedItems.map(rg => (
                    <tr key={rg.id}>
                      <td><b>{rg.gender}</b></td>
                      <td>{rg.minAgeDays ?? 0} – {rg.maxAgeDays ?? '∞'}</td>
                      <td>
                        {rg.displayRange || `${rg.normalLow ?? ''} - ${rg.normalHigh ?? ''}`}
                      </td>
                      <td>
                        {rg.methodName || '—'}
                        {rg.applicableConditions && <small>{rg.applicableConditions}</small>}
                      </td>
                      <td>
                        {rg.approved ? (
                          <span className="badge reg-new">{rg.approvedBy || 'Approved'}</span>
                        ) : (
                          <span className="badge locked-badge">Draft</span>
                        )}
                      </td>
                      <td>
                        <span className={`badge ${rg.active ? 'reg-new' : 'locked-badge'}`}>
                          {rg.active ? 'Active' : 'Inactive'}
                        </span>
                      </td>
                      <td>
                        <div className="row-actions">
                          <button
                            type="button"
                            className="icon-btn"
                            onClick={() => {
                              setEditingRangeId(rg.id);
                              setRangeForm({
                                gender: rg.gender,
                                minAgeDays: rg.minAgeDays ?? '',
                                maxAgeDays: rg.maxAgeDays ?? '',
                                normalLow: rg.normalLow ?? '',
                                normalHigh: rg.normalHigh ?? '',
                                criticalLow: rg.criticalLow ?? '',
                                criticalHigh: rg.criticalHigh ?? '',
                                displayRange: rg.displayRange || '',
                                methodName: rg.methodName || '',
                                effectiveFrom: rg.effectiveFrom || '',
                                effectiveTo: rg.effectiveTo || '',
                                applicableConditions: rg.applicableConditions || '',
                                approved: rg.approved,
                                approvedBy: rg.approvedBy || ''
                              });
                            }}
                          >
                            <Edit3 size={14} />
                          </button>
                          <button
                            type="button"
                            className="badge-btn"
                            onClick={async () => {
                              await toggleLabRangeStatus(rg.id);
                              loadRanges(selectedParamForRange.id);
                            }}
                          >
                            <Power size={12} /> {rg.active ? 'Disable' : 'Enable'}
                          </button>
                          <button
                            type="button"
                            className="icon-btn"
                            onClick={async () => {
                              if (!window.confirm('Delete this reference range?')) return;
                              await deleteLabParameterRange(rg.id);
                              loadRanges(selectedParamForRange.id);
                            }}
                          >
                            <Trash2 size={14} />
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar {...rangesPag.paginationProps} />
            </>
          ) : (
            <div className="empty" style={{ marginTop: 16 }}>
              No reference ranges configured for this parameter yet.
            </div>
          )}
        </div>
      )}
    </div>
  );
}
