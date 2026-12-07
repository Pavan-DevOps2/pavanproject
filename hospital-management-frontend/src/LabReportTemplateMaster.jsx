import React, { useEffect, useState } from 'react';
import { Edit3, FileText, PlusCircle, Power, Printer, RotateCcw, Search, Trash2, Upload } from 'lucide-react';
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
  technicianSignature: '',
  administratorSignature: '',
  pathologistSignature: '',
  active: true
};

function readSignatureFile(file) {
  return new Promise((resolve, reject) => {
    if (!file || !file.type || !file.type.startsWith('image/')) {
      reject(new Error('Please select a valid image file (PNG, JPG, or WebP).'));
      return;
    }
    const reader = new FileReader();
    reader.onerror = () => reject(new Error('Failed to read signature image file.'));
    reader.onload = () => {
      const img = new Image();
      img.onerror = () => reject(new Error('Invalid signature image format.'));
      img.onload = () => {
        const maxW = 420;
        const maxH = 140;
        const scale = Math.min(1, maxW / (img.width || maxW), maxH / (img.height || maxH));
        const width = Math.max(1, Math.round(img.width * scale));
        const height = Math.max(1, Math.round(img.height * scale));
        const canvas = document.createElement('canvas');
        canvas.width = width;
        canvas.height = height;
        const ctx = canvas.getContext('2d');
        ctx.clearRect(0, 0, width, height);
        ctx.drawImage(img, 0, 0, width, height);
        resolve(canvas.toDataURL('image/png'));
      };
      img.src = reader.result;
    };
    reader.readAsDataURL(file);
  });
}

const SIGNATURE_SLOTS = [
  { key: 'technicianSignature', label: 'Entered By Technician Signature' },
  { key: 'administratorSignature', label: 'Hospital Administrator Signature' },
  { key: 'pathologistSignature', label: 'Verified By Pathologist Signature' }
];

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
        technicianSignature: form.technicianSignature || null,
        administratorSignature: form.administratorSignature || null,
        pathologistSignature: form.pathologistSignature || null,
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

          <div style={{ marginBottom: 18 }}>
            <label
              style={{
                display: 'block',
                fontSize: 11,
                fontWeight: 600,
                color: '#4d6075',
                marginBottom: 8
              }}
            >
              Report-Wise Signatures (shown on printed / downloaded PDF reports)
            </label>
            <div className="form-grid" style={{ marginBottom: 0 }}>
              {SIGNATURE_SLOTS.map(slot => (
                <div
                  key={slot.key}
                  style={{
                    border: '1px solid #dce5ed',
                    borderRadius: 10,
                    padding: 12,
                    background: '#f8fafc',
                    display: 'flex',
                    flexDirection: 'column',
                    gap: 8
                  }}
                >
                  <div style={{ fontSize: 12, fontWeight: 600, color: '#102a43' }}>{slot.label}</div>
                  {form[slot.key] ? (
                    <div
                      style={{
                        background: '#fff',
                        border: '1px solid #e2e8f0',
                        borderRadius: 6,
                        padding: 6,
                        display: 'grid',
                        placeItems: 'center',
                        minHeight: 62
                      }}
                    >
                      <img
                        src={form[slot.key]}
                        alt={slot.label}
                        style={{ maxHeight: 50, maxWidth: '100%', objectFit: 'contain' }}
                      />
                    </div>
                  ) : (
                    <div
                      style={{
                        background: '#fff',
                        border: '1px dashed #cbd5e1',
                        borderRadius: 6,
                        padding: 10,
                        textAlign: 'center',
                        fontSize: 11,
                        color: '#64748b',
                        minHeight: 62,
                        display: 'grid',
                        placeItems: 'center'
                      }}
                    >
                      No signature uploaded
                    </div>
                  )}
                  <div style={{ display: 'flex', gap: 6, alignItems: 'center', flexWrap: 'wrap' }}>
                    <label
                      className="btn outline btn-sm"
                      style={{ cursor: 'pointer', display: 'inline-flex', alignItems: 'center', gap: 5 }}
                    >
                      <Upload size={13} /> {form[slot.key] ? 'Replace' : 'Upload'}
                      <input
                        type="file"
                        accept="image/png,image/jpeg,image/webp,image/*"
                        style={{ display: 'none' }}
                        onChange={async e => {
                          const file = e.target.files?.[0];
                          e.target.value = '';
                          if (!file) return;
                          try {
                            const dataUrl = await readSignatureFile(file);
                            setForm(f => ({ ...f, [slot.key]: dataUrl }));
                          } catch (err) {
                            setIsSuccess(false);
                            setNotice(err.message || 'Failed to upload signature.');
                          }
                        }}
                      />
                    </label>
                    {form[slot.key] && (
                      <button
                        type="button"
                        className="btn light btn-sm"
                        onClick={() => setForm(f => ({ ...f, [slot.key]: '' }))}
                      >
                        <Trash2 size={13} /> Remove
                      </button>
                    )}
                  </div>
                </div>
              ))}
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
                    <th>Signatory &amp; Signatures</th>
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
                      <td>
                        <div>{r.signatoryTitle || '—'}</div>
                        <small style={{ color: '#64748b' }}>
                          {[
                            r.technicianSignature ? 'Tech' : null,
                            r.administratorSignature ? 'Admin' : null,
                            r.pathologistSignature ? 'Pathologist' : null
                          ]
                            .filter(Boolean)
                            .join(' · ') || 'No signatures'}
                        </small>
                      </td>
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
                                technicianSignature: r.technicianSignature || '',
                                administratorSignature: r.administratorSignature || '',
                                pathologistSignature: r.pathologistSignature || '',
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
