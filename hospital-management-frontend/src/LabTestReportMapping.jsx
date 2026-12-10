import React, { useEffect, useState } from 'react';
import {
  ArrowDown,
  ArrowUp,
  FileCheck2,
  FileText,
  PlusCircle,
  Power,
  Printer,
  RotateCcw
} from 'lucide-react';
import {
  createLabTestReportMapping,
  getLabReportTemplates,
  getLabTestParameters,
  getLabTestReportMappings,
  getLabTests,
  toggleLabTestReportMappingStatus,
  updateLabTestReportMapping
} from './api';
import { exportLabReportPdf } from './pdfReportUtils';
import PaginationBar, { usePagination } from './PaginationBar';
import { extractErrorMessage } from './opUtils';

export default function LabTestReportMapping() {
  const [tests, setTests] = useState([]);
  const [templates, setTemplates] = useState([]);
  const [selectedTestId, setSelectedTestId] = useState('');
  const [selectedTemplateId, setSelectedTemplateId] = useState('');
  const [defaultMapping, setDefaultMapping] = useState(true);
  const [active, setActive] = useState(true);
  const [paramItems, setParamItems] = useState([]);
  const [mappings, setMappings] = useState([]);
  const [editingMappingId, setEditingMappingId] = useState(null);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);
  const mappingsPag = usePagination(mappings, 10);

  const loadMasters = async () => {
    try {
      const [testRes, tplRes] = await Promise.all([
        getLabTests({ size: 200 }),
        getLabReportTemplates({ size: 200 })
      ]);
      const testList = testRes.data.content || [];
      setTests(testList);
      setTemplates(tplRes.data.content || []);
      if (testList.length > 0) {
        const cbc = testList.find(t => t.testCode === 'HEM001') || testList[0];
        setSelectedTestId(String(cbc.id));
      }
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load tests and report templates.'));
    }
  };

  useEffect(() => {
    loadMasters();
  }, []);

  const loadForTest = async testId => {
    if (!testId) {
      setMappings([]);
      setParamItems([]);
      return;
    }
    try {
      const [mapRes, paramRes] = await Promise.all([
        getLabTestReportMappings(testId),
        getLabTestParameters(testId, true)
      ]);
      setMappings(mapRes.data || []);
      const defaultItems = (paramRes.data || []).map((p, idx) => ({
        parameterId: p.id,
        parameterCode: p.parameterCode,
        parameterName: p.parameterName,
        unit: p.unit,
        dataType: p.dataType,
        displayOrder: p.displayOrder || idx + 1,
        visible: p.active,
        customLabel: ''
      }));
      setParamItems(defaultItems);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load test mappings.'));
    }
  };

  useEffect(() => {
    setEditingMappingId(null);
    setSelectedTemplateId('');
    setDefaultMapping(true);
    setActive(true);
    loadForTest(selectedTestId);
  }, [selectedTestId]);

  const selectedTest = tests.find(t => String(t.id) === String(selectedTestId));

  const moveParamItem = (idx, delta) => {
    const target = idx + delta;
    if (target < 0 || target >= paramItems.length) return;
    const copy = [...paramItems];
    const [moved] = copy.splice(idx, 1);
    copy.splice(target, 0, moved);
    setParamItems(copy.map((item, i) => ({ ...item, displayOrder: i + 1 })));
  };

  const handleSubmit = async e => {
    e.preventDefault();
    if (!selectedTestId || !selectedTemplateId) {
      setIsSuccess(false);
      setNotice('Please select both Test and Report Template.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const payload = {
        testId: Number(selectedTestId),
        templateId: Number(selectedTemplateId),
        defaultMapping,
        active,
        parameterMappings: paramItems.map((item, i) => ({
          parameterId: item.parameterId,
          displayOrder: item.displayOrder || i + 1,
          visible: item.visible,
          customLabel: item.customLabel?.trim() || null
        }))
      };
      if (editingMappingId) {
        await updateLabTestReportMapping(editingMappingId, payload);
        setNotice('Test report mapping and parameter layout updated.');
      } else {
        await createLabTestReportMapping(payload);
        setNotice('Test mapped to report template.');
      }
      setIsSuccess(true);
      setEditingMappingId(null);
      setSelectedTemplateId('');
      loadForTest(selectedTestId);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to save report mapping.'));
    } finally {
      setBusy(false);
    }
  };

  const handlePreviewMapping = (mappingRow, action) => {
    const tpl =
      templates.find(t => String(t.id) === String(mappingRow.templateId)) || {
        templateName: mappingRow.templateName,
        templateType: mappingRow.templateType
      };
    const visibleParams = (mappingRow.parameterMappings || []).filter(p => p.visible);
    exportLabReportPdf({
      action,
      filename: `${mappingRow.testCode.toLowerCase()}-${mappingRow.templateCode.toLowerCase()}.pdf`,
      template: tpl,
      test: selectedTest || {
        testName: mappingRow.testName,
        departmentName: 'Central Laboratory'
      },
      rows: visibleParams.map(p => [
        p.customLabel || p.parameterName,
        p.dataType === 'NUMERIC' ? '13.5' : 'Normal',
        p.unit || '-',
        'Configured Ref Range',
        'NORMAL'
      ]),
      onPopupBlocked: msg => {
        setIsSuccess(false);
        setNotice(msg);
      }
    });
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <FileCheck2 size={18} />
          </div>
          <div>
            <h2>{editingMappingId ? 'Edit Test Report Mapping' : 'Test Report Mapping'}</h2>
            <p>
              Map tests to compatible report templates and configure parameter visibility & order.
            </p>
          </div>
        </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`}>{notice}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-grid">
            <div className="field">
              <label>Test <b>*</b></label>
              <select value={selectedTestId} onChange={e => setSelectedTestId(e.target.value)}>
                <option value="">Select test</option>
                {tests.map(t => (
                  <option key={t.id} value={t.id}>
                    {t.testCode} — {t.testName} ({t.testType})
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Report Template <b>*</b></label>
              <select
                value={selectedTemplateId}
                onChange={e => setSelectedTemplateId(e.target.value)}
              >
                <option value="">Select template</option>
                {templates.map(tpl => (
                  <option key={tpl.id} value={tpl.id}>
                    {tpl.templateCode} — {tpl.templateName} ({tpl.templateType})
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Default Mapping</label>
              <select
                value={defaultMapping ? 'YES' : 'NO'}
                onChange={e => setDefaultMapping(e.target.value === 'YES')}
              >
                <option value="YES">Default Template</option>
                <option value="NO">Alternate Template</option>
              </select>
            </div>
          </div>

          {paramItems.length > 0 && (
            <div className="dept-checklist-box">
              <div className="dept-checklist-head">
                <strong>Report Parameter Order & Visibility</strong>
                <small>{paramItems.filter(p => p.visible).length} visible on report</small>
              </div>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>Order</th>
                      <th>Visible</th>
                      <th>Parameter</th>
                      <th>Unit</th>
                      <th>Custom Print Label (Optional)</th>
                    </tr>
                  </thead>
                  <tbody>
                    {paramItems.map((item, idx) => (
                      <tr key={item.parameterId}>
                        <td>
                          <div className="row-actions">
                            <span>{item.displayOrder}</span>
                            <button
                              type="button"
                              className="icon-btn"
                              disabled={idx === 0}
                              onClick={() => moveParamItem(idx, -1)}
                            >
                              <ArrowUp size={13} />
                            </button>
                            <button
                              type="button"
                              className="icon-btn"
                              disabled={idx === paramItems.length - 1}
                              onClick={() => moveParamItem(idx, 1)}
                            >
                              <ArrowDown size={13} />
                            </button>
                          </div>
                        </td>
                        <td>
                          <input
                            type="checkbox"
                            checked={item.visible}
                            onChange={e => {
                              const checked = e.target.checked;
                              setParamItems(prev =>
                                prev.map((x, i) => (i === idx ? { ...x, visible: checked } : x))
                              );
                            }}
                          />
                        </td>
                        <td>
                          <b>{item.parameterName}</b>
                          <small>{item.parameterCode}</small>
                        </td>
                        <td>{item.unit || '—'}</td>
                        <td>
                          <input
                            value={item.customLabel || ''}
                            onChange={e => {
                              const val = e.target.value;
                              setParamItems(prev =>
                                prev.map((x, i) => (i === idx ? { ...x, customLabel: val } : x))
                              );
                            }}
                            placeholder={item.parameterName}
                            style={{ padding: '6px 8px', border: '1px solid #dce5ed', borderRadius: 6 }}
                          />
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}

          <div className="form-actions">
            {editingMappingId && (
              <button
                type="button"
                className="btn light"
                onClick={() => {
                  setEditingMappingId(null);
                  setSelectedTemplateId('');
                  loadForTest(selectedTestId);
                }}
              >
                <RotateCcw size={15} /> Cancel Edit
              </button>
            )}
            <button type="submit" className="btn primary" disabled={busy}>
              <PlusCircle size={15} /> {editingMappingId ? 'Update Report Mapping' : 'Save Report Mapping'}
            </button>
          </div>
        </form>
      </div>

      <div className="card search-card">
        <h2>
          Mapped Report Templates{selectedTest ? ` — ${selectedTest.testName}` : ''} ({mappings.length})
        </h2>
        {mappings.length > 0 ? (
          <>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Template</th>
                  <th>Type</th>
                  <th>Default</th>
                  <th>Mapped Parameters</th>
                  <th>Status</th>
                  <th>Actions</th>
                </tr>
              </thead>
              <tbody>
                {mappingsPag.pagedItems.map(m => (
                  <tr key={m.id}>
                    <td>
                      <b>{m.templateCode}</b>
                      <small>{m.templateName}</small>
                    </td>
                    <td>{m.templateType}</td>
                    <td>
                      {m.defaultMapping ? (
                        <span className="badge reg-new">Default</span>
                      ) : (
                        <span className="badge locked-badge">Alternate</span>
                      )}
                    </td>
                    <td>
                      {(m.parameterMappings || []).filter(p => p.visible).length} /{' '}
                      {(m.parameterMappings || []).length} visible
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
                          onClick={() => handlePreviewMapping(m, 'print')}
                        >
                          <Printer size={12} /> Print Preview
                        </button>
                        <button
                          type="button"
                          className="badge-btn"
                          onClick={() => handlePreviewMapping(m, 'download')}
                        >
                          <FileText size={12} /> PDF
                        </button>
                        <button
                          type="button"
                          className="badge-btn"
                          onClick={() => {
                            setEditingMappingId(m.id);
                            setSelectedTemplateId(String(m.templateId));
                            setDefaultMapping(m.defaultMapping);
                            setActive(m.active);
                            if (m.parameterMappings?.length) {
                              setParamItems(m.parameterMappings);
                            }
                          }}
                        >
                          Edit Layout
                        </button>
                        <button
                          type="button"
                          className="badge-btn"
                          onClick={async () => {
                            if (m.active && !window.confirm('Deactivate this test report mapping?')) {
                              return;
                            }
                            await toggleLabTestReportMappingStatus(m.id);
                            loadForTest(selectedTestId);
                          }}
                        >
                          <Power size={12} /> {m.active ? 'Disable' : 'Enable'}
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
          <div className="empty">No report templates mapped to this test yet.</div>
        )}
      </div>
    </div>
  );
}
