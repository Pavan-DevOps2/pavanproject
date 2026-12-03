import React, { useEffect, useState } from 'react';
import { Edit3, FileText, PlusCircle, Power, Printer, RotateCcw, Search } from 'lucide-react';
import {
  createLabReportTemplate,
  getLabReportTemplates,
  toggleLabReportTemplateStatus,
  updateLabReportTemplate
} from './api';
import PaginationBar from './PaginationBar';
import { exportLabReportPdf } from './pdfReportUtils';
import { extractErrorMessage } from './opUtils';

const TEMPLATE_TYPES = ['PARAMETER', 'CULTURE', 'DESCRIPTIVE', 'GENERIC'];

const emptyForm = {
  templateCode: '',
  templateName: '',
  templateType: 'PARAMETER',
  templateVersion: 1,
  headerNote: 'Central Diagnostic Laboratory - Accredited Clinical Reporting',
  footerDisclaimer: 'Results correlate clinically. Not valid for medico-legal purposes unless signed.',
  signatoryTitle: 'Consultant Pathologist',
  active: true
};

export default function LabReportTemplateMaster() {
  const [rows, setRows] = useState([]);
  const [totalItems, setTotalItems] = useState(0);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [search, setSearch] = useState('');
  const [typeFilter, setTypeFilter] = useState('');
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState(null);
  const [loading, setLoading] = useState(false);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  const loadData = async (
    nextPage = page,
    nextSize = pageSize,
    nextSearch = search,
    nextType = typeFilter,
    nextStatus = statusFilter
  ) => {
    setLoading(true);
    try {
      const params = { page: nextPage - 1, size: nextSize };
      if (nextSearch.trim()) params.search = nextSearch.trim();
      if (nextType) params.templateType = nextType;
      if (nextStatus === 'ACTIVE') params.active = true;
      if (nextStatus === 'INACTIVE') params.active = false;
      const { data } = await getLabReportTemplates(params);
      setRows(data.content || []);
      setTotalItems(data.totalElements || 0);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load report templates.'));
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
    if (!form.templateCode.trim() || !form.templateName.trim()) {
      setIsSuccess(false);
      setNotice('Template code and name are required.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const payload = {
        templateCode: form.templateCode.trim().toUpperCase(),
        templateName: form.templateName.trim(),
        templateType: form.templateType,
        templateVersion: Number(form.templateVersion || 1),
        headerNote: form.headerNote.trim() || null,
        footerDisclaimer: form.footerDisclaimer.trim() || null,
        signatoryTitle: form.signatoryTitle.trim() || null,
        active: Boolean(form.active)
      };
      if (editingId) {
        await updateLabReportTemplate(editingId, payload);
        setNotice(`Report template "${payload.templateName}" updated.`);
      } else {
        await createLabReportTemplate(payload);
        setNotice(`Report template "${payload.templateName}" created.`);
      }
      setIsSuccess(true);
      resetForm();
      setPage(1);
      loadData(1, pageSize, search, typeFilter, statusFilter);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to save report template.'));
    } finally {
      setBusy(false);
    }
  };

  const handlePreviewPdf = (tpl, action) => {
    exportLabReportPdf({
      action,
      filename: `${tpl.templateCode.toLowerCase()}-sample.pdf`,
      template: tpl,
      test: {
        testName: `${tpl.templateName} (Sample Layout)`,
        departmentName: 'Central Laboratory',
        defaultSampleName: 'Configured Sample'
      },
      rows: [
        ['Hemoglobin', '13.8', 'g/dL', '13.0 - 17.0 g/dL', 'NORMAL'],
        ['Total WBC Count', '12,400', 'cells/uL', '4000 - 11000', 'HIGH (H)']
      ],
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
            <FileText size={18} />
          </div>
          <div>
            <h2>{editingId ? 'Edit Report Template' : 'Report Template Master'}</h2>
            <p>Manage reusable A4 PDF & print report layouts across investigations.</p>
          </div>
        </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`}>{notice}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-grid">
            <div className="field">
              <label>Template Code <b>*</b></label>
              <input
                value={form.templateCode}
                onChange={e => setForm(f => ({ ...f, templateCode: e.target.value.toUpperCase() }))}
                placeholder="e.g. RPT-CBC"
              />
            </div>
            <div className="field">
              <label>Template Name <b>*</b></label>
              <input
                value={form.templateName}
                onChange={e => setForm(f => ({ ...f, templateName: e.target.value }))}
                placeholder="e.g. CBC Report"
              />
            </div>
            <div className="field">
              <label>Template Type <b>*</b></label>
              <select
                value={form.templateType}
                onChange={e => setForm(f => ({ ...f, templateType: e.target.value }))}
              >
                {TEMPLATE_TYPES.map(t => (
                  <option key={t} value={t}>
                    {t}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Version</label>
              <input
                type="number"
                min="1"
                value={form.templateVersion}
                onChange={e => setForm(f => ({ ...f, templateVersion: e.target.value }))}
              />
            </div>
            <div className="field">
              <label>Authorized Signatory Title</label>
              <input
                value={form.signatoryTitle}
                onChange={e => setForm(f => ({ ...f, signatoryTitle: e.target.value }))}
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
              <label>Header Subtitle / Lab Note</label>
              <input
                value={form.headerNote}
                onChange={e => setForm(f => ({ ...f, headerNote: e.target.value }))}
              />
            </div>
            <div className="field wide">
              <label>Footer Disclaimer</label>
              <input
                value={form.footerDisclaimer}
                onChange={e => setForm(f => ({ ...f, footerDisclaimer: e.target.value }))}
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
              <PlusCircle size={15} /> {editingId ? 'Update Template' : 'Add Template'}
            </button>
          </div>
        </form>
      </div>

      <div className="card search-card">
        <h2>Reusable Report Templates ({totalItems})</h2>
        <form
          className="searchbar"
          onSubmit={e => {
            e.preventDefault();
            setPage(1);
            loadData(1, pageSize, search, typeFilter, statusFilter);
          }}
        >
          <input
            value={search}
            onChange={e => setSearch(e.target.value)}
            placeholder="Search by template code or name..."
          />
          <select
            value={typeFilter}
            onChange={e => {
              const next = e.target.value;
              setTypeFilter(next);
              setPage(1);
              loadData(1, pageSize, search, next, statusFilter);
            }}
            style={{ maxWidth: 160 }}
          >
            <option value="">All Types</option>
            {TEMPLATE_TYPES.map(t => (
              <option key={t} value={t}>
                {t}
              </option>
            ))}
          </select>
          <select
            value={statusFilter}
            onChange={e => {
              const next = e.target.value;
              setStatusFilter(next);
              setPage(1);
              loadData(1, pageSize, search, typeFilter, next);
            }}
            style={{ maxWidth: 140 }}
          >
            <option value="ALL">All Status</option>
            <option value="ACTIVE">Active</option>
            <option value="INACTIVE">Inactive</option>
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
                    <th>Template Name</th>
                    <th>Type</th>
                    <th>Version</th>
                    <th>Signatory</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {rows.map(r => (
                    <tr key={r.id}>
                      <td><b>{r.templateCode}</b></td>
                      <td>{r.templateName}</td>
                      <td>{r.templateType}</td>
                      <td>v{r.templateVersion}</td>
                      <td>{r.signatoryTitle || '—'}</td>
                      <td>
                        <span className={`badge ${r.active ? 'reg-new' : 'locked-badge'}`}>
                          {r.active ? 'Active' : 'Inactive'}
                        </span>
                      </td>
                      <td>
                        <div className="row-actions">
                          <button
                            type="button"
                            className="badge-btn"
                            onClick={() => handlePreviewPdf(r, 'print')}
                          >
                            <Printer size={12} /> Print Sample
                          </button>
                          <button
                            type="button"
                            className="badge-btn"
                            onClick={() => handlePreviewPdf(r, 'download')}
                          >
                            <FileText size={12} /> PDF
                          </button>
                          <button
                            type="button"
                            className="icon-btn"
                            onClick={() => {
                              setEditingId(r.id);
                              setForm({
                                templateCode: r.templateCode,
                                templateName: r.templateName,
                                templateType: r.templateType,
                                templateVersion: r.templateVersion ?? 1,
                                headerNote: r.headerNote || '',
                                footerDisclaimer: r.footerDisclaimer || '',
                                signatoryTitle: r.signatoryTitle || '',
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
                              if (r.active && !window.confirm(`Deactivate template "${r.templateName}"?`)) {
                                return;
                              }
                              await toggleLabReportTemplateStatus(r.id);
                              loadData();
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
          <div className="empty">No report templates found.</div>
        )}
      </div>
    </div>
  );
}
