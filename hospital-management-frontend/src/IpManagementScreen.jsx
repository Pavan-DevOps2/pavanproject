import React, { useEffect, useMemo, useState } from 'react';
import {
  BedDouble,
  Building2,
  Edit3,
  Layers,
  PlusCircle,
  Power,
  RotateCcw
} from 'lucide-react';
import {
  createIpBed,
  createIpDepartment,
  createIpWard,
  getIpManagementOverview,
  toggleIpBedStatus,
  toggleIpDepartmentStatus,
  toggleIpWardStatus,
  updateIpBed,
  updateIpDepartment,
  updateIpWard
} from './api';
import CascadeField, { uniqueSorted } from './CascadeField';
import { extractErrorMessage } from './opUtils';

const BED_TYPES = ['GENERAL BED', 'SEMI-PRIVATE', 'PRIVATE', 'ICU', 'NICU'];

export default function IpManagementScreen() {
  const [section, setSection] = useState('department');
  const [overview, setOverview] = useState({ departments: [], wards: [], beds: [] });
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);
  const [busy, setBusy] = useState(false);

  const [deptForm, setDeptForm] = useState({ name: '', code: '' });
  const [editingDeptId, setEditingDeptId] = useState(null);

  const [wardForm, setWardForm] = useState({ departmentName: '', wardName: '', floor: 'Ground' });
  const [editingWardId, setEditingWardId] = useState(null);

  const [bedForm, setBedForm] = useState({ wardName: '', bedNumber: '', bedType: 'GENERAL BED' });
  const [editingBedId, setEditingBedId] = useState(null);

  const [customModes, setCustomModes] = useState({
    deptName: false,
    wardName: false,
    floor: false,
    bedNumber: false
  });

  const [bedWardFilter, setBedWardFilter] = useState('');

  const loadOverview = () => {
    getIpManagementOverview()
      .then(({ data }) => {
        setOverview(data);
        const activeDepts = (data.departments || []).filter(d => d.active);
        const activeWards = (data.wards || []).filter(w => w.active);
        setWardForm(prev =>
          prev.departmentName || !activeDepts.length
            ? prev
            : { ...prev, departmentName: activeDepts[0].name }
        );
        setBedForm(prev =>
          prev.wardName || !activeWards.length
            ? prev
            : { ...prev, wardName: activeWards[0].wardName }
        );
      })
      .catch(err => {
        setIsSuccess(false);
        setNotice(extractErrorMessage(err, 'Failed to load IP management data.'));
      });
  };

  useEffect(() => {
    loadOverview();
  }, []);

  const activeDepartments = useMemo(
    () => (overview.departments || []).filter(d => d.active),
    [overview.departments]
  );

  const activeWards = useMemo(
    () => (overview.wards || []).filter(w => w.active),
    [overview.wards]
  );

  const departmentOptions = useMemo(
    () => uniqueSorted((overview.departments || []).map(d => d.name)),
    [overview.departments]
  );

  const wardOptionsForDept = useMemo(() => {
    const scoped = wardForm.departmentName
      ? (overview.wards || []).filter(w => w.departmentName === wardForm.departmentName)
      : overview.wards || [];
    return uniqueSorted(scoped.map(w => w.wardName));
  }, [overview.wards, wardForm.departmentName]);

  const floorOptions = useMemo(
    () =>
      uniqueSorted([
        'Ground',
        '1st Floor',
        '2nd Floor',
        '3rd Floor',
        '4th Floor',
        ...(overview.wards || []).map(w => w.floor)
      ]),
    [overview.wards]
  );

  const bedOptionsForWard = useMemo(() => {
    const scoped = bedForm.wardName
      ? (overview.beds || []).filter(b => b.wardName === bedForm.wardName)
      : overview.beds || [];
    return uniqueSorted(scoped.map(b => b.bedNumber));
  }, [overview.beds, bedForm.wardName]);

  const bedCountsByWard = useMemo(() => {
    const map = {};
    for (const b of overview.beds || []) {
      map[b.wardName] = (map[b.wardName] || 0) + 1;
    }
    return map;
  }, [overview.beds]);

  const filteredBeds = useMemo(() => {
    if (!bedWardFilter) return overview.beds || [];
    return (overview.beds || []).filter(b => b.wardName === bedWardFilter);
  }, [overview.beds, bedWardFilter]);

  const resetDeptEdit = () => {
    setEditingDeptId(null);
    setDeptForm({ name: '', code: '' });
    setCustomModes(m => ({ ...m, deptName: false }));
  };

  const resetWardEdit = () => {
    setEditingWardId(null);
    setWardForm({
      departmentName: activeDepartments[0]?.name || '',
      wardName: '',
      floor: 'Ground'
    });
    setCustomModes(m => ({ ...m, wardName: false, floor: false }));
  };

  const resetBedEdit = () => {
    setEditingBedId(null);
    setBedForm({
      wardName: activeWards[0]?.wardName || '',
      bedNumber: '',
      bedType: 'GENERAL BED'
    });
    setCustomModes(m => ({ ...m, bedNumber: false }));
  };

  const handleSaveDepartment = async e => {
    e.preventDefault();
    if (!deptForm.name.trim()) {
      setIsSuccess(false);
      setNotice('Department name is required.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      if (editingDeptId) {
        const { data } = await updateIpDepartment(editingDeptId, deptForm);
        setIsSuccess(true);
        setNotice(`Department "${data.name}" updated successfully.`);
      } else {
        const { data } = await createIpDepartment(deptForm);
        setIsSuccess(true);
        setNotice(`Department "${data.name}" created successfully.`);
      }
      resetDeptEdit();
      loadOverview();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Unable to save department.'));
    } finally {
      setBusy(false);
    }
  };

  const startEditDepartment = dept => {
    setEditingDeptId(dept.id);
    setDeptForm({ name: dept.name || '', code: dept.code || '' });
    setCustomModes(m => ({ ...m, deptName: false }));
    setNotice('');
  };

  const handleToggleDepartmentStatus = async dept => {
    try {
      const { data } = await toggleIpDepartmentStatus(dept.id);
      setIsSuccess(true);
      setNotice(`Department "${data.name}" marked ${data.active ? 'Active' : 'Inactive'}.`);
      loadOverview();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Unable to update department status.'));
    }
  };

  const handleSaveWard = async e => {
    e.preventDefault();
    if (!wardForm.departmentName || !wardForm.wardName.trim()) {
      setIsSuccess(false);
      setNotice('Department and Ward Name are required.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      if (editingWardId) {
        const { data } = await updateIpWard(editingWardId, wardForm);
        setIsSuccess(true);
        setNotice(`Ward "${data.wardName}" updated successfully.`);
        resetWardEdit();
      } else {
        const { data } = await createIpWard(wardForm);
        setIsSuccess(true);
        setNotice(`Ward "${data.wardName}" created under ${data.departmentName}.`);
        setWardForm(prev => ({ ...prev, wardName: '' }));
      }
      loadOverview();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Unable to save ward.'));
    } finally {
      setBusy(false);
    }
  };

  const startEditWard = ward => {
    setEditingWardId(ward.id);
    setWardForm({
      departmentName: ward.departmentName || '',
      wardName: ward.wardName || '',
      floor: ward.floor || ''
    });
    setCustomModes(m => ({ ...m, wardName: false, floor: true }));
    setNotice('');
  };

  const handleToggleWardStatus = async ward => {
    try {
      const { data } = await toggleIpWardStatus(ward.id);
      setIsSuccess(true);
      setNotice(`Ward "${data.wardName}" marked ${data.active ? 'Active' : 'Inactive'}.`);
      loadOverview();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Unable to update ward status.'));
    }
  };

  const handleSaveBed = async e => {
    e.preventDefault();
    if (!bedForm.wardName || !bedForm.bedNumber.trim()) {
      setIsSuccess(false);
      setNotice('Select Ward and Bed Number are required.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      if (editingBedId) {
        const { data } = await updateIpBed(editingBedId, bedForm);
        setIsSuccess(true);
        setNotice(`Bed "${data.bedNumber}" updated in ward "${data.wardName}".`);
        resetBedEdit();
      } else {
        const { data } = await createIpBed(bedForm);
        setIsSuccess(true);
        setNotice(`Bed "${data.bedNumber}" created in ward "${data.wardName}".`);
        setBedForm(prev => ({ ...prev, bedNumber: '' }));
      }
      loadOverview();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Unable to save bed number.'));
    } finally {
      setBusy(false);
    }
  };

  const startEditBed = bed => {
    setEditingBedId(bed.id);
    setBedForm({
      wardName: bed.wardName || '',
      bedNumber: bed.bedNumber || '',
      bedType: bed.bedType || 'GENERAL BED'
    });
    setCustomModes(m => ({ ...m, bedNumber: false }));
    setNotice('');
  };

  const handleToggleBedStatus = async bed => {
    try {
      const { data } = await toggleIpBedStatus(bed.id);
      setIsSuccess(true);
      setNotice(`Bed "${data.bedNumber}" marked ${data.status}.`);
      loadOverview();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Unable to update bed status.'));
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <Layers size={18} />
          </div>
          <div>
            <h2>IP Management</h2>
            <p>Manage Departments, create Wards, and create Bed Numbers for IP admissions.</p>
          </div>
        </div>

        <div className="source-modes">
          <button
            type="button"
            className={`report-mode-card ${section === 'department' ? 'active' : ''}`}
            onClick={() => {
              setSection('department');
              setNotice('');
            }}
          >
            <div className="report-mode-icon">
              <Building2 size={18} />
            </div>
            <div>
              <strong>1. Department</strong>
              <small>{overview.departments?.length || 0} departments</small>
            </div>
          </button>

          <button
            type="button"
            className={`report-mode-card ${section === 'ward' ? 'active' : ''}`}
            onClick={() => {
              setSection('ward');
              setNotice('');
            }}
          >
            <div className="report-mode-icon">
              <Layers size={18} />
            </div>
            <div>
              <strong>2. Create Ward</strong>
              <small>{overview.wards?.length || 0} wards</small>
            </div>
          </button>

          <button
            type="button"
            className={`report-mode-card ${section === 'bed' ? 'active' : ''}`}
            onClick={() => {
              setSection('bed');
              setNotice('');
            }}
          >
            <div className="report-mode-icon">
              <BedDouble size={18} />
            </div>
            <div>
              <strong>3. Create Bed Number</strong>
              <small>{overview.beds?.length || 0} beds</small>
            </div>
          </button>
        </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`}>{notice}</div>}

        {section === 'department' && (
          <form onSubmit={handleSaveDepartment}>
            <div className="form-grid">
              {editingDeptId ? (
                <div className="field">
                  <label>Department Name<b> *</b></label>
                  <input
                    required
                    value={deptForm.name}
                    onChange={e => setDeptForm(f => ({ ...f, name: e.target.value }))}
                    placeholder="e.g. Neurology"
                  />
                </div>
              ) : (
                <CascadeField
                  label="Department Name"
                  required
                  newActionLabel="+ New Department"
                  value={deptForm.name}
                  options={departmentOptions}
                  isCustom={customModes.deptName}
                  placeholder="e.g. Neurology"
                  onEnterCustomMode={() => {
                    setEditingDeptId(null);
                    setCustomModes(m => ({ ...m, deptName: true }));
                    setDeptForm({ name: '', code: '' });
                  }}
                  onExitCustomMode={() => {
                    setEditingDeptId(null);
                    setCustomModes(m => ({ ...m, deptName: false }));
                    setDeptForm({ name: '', code: '' });
                  }}
                  onSelectExisting={val => {
                    setCustomModes(m => ({ ...m, deptName: false }));
                    const match = (overview.departments || []).find(d => d.name === val);
                    if (match) startEditDepartment(match);
                    else setDeptForm(f => ({ ...f, name: val }));
                  }}
                  onCustomChange={val => setDeptForm(f => ({ ...f, name: val }))}
                />
              )}
              <div className="field">
                <label>Department Code</label>
                <input
                  value={deptForm.code}
                  onChange={e => setDeptForm(f => ({ ...f, code: e.target.value }))}
                  placeholder="e.g. NEURO"
                />
              </div>
            </div>
            <div className="form-actions">
              {editingDeptId && (
                <button type="button" className="btn light" onClick={resetDeptEdit}>
                  <RotateCcw size={16} /> Cancel edit
                </button>
              )}
              <button type="submit" className="btn primary" disabled={busy}>
                <PlusCircle size={16} />{' '}
                {busy
                  ? 'Saving...'
                  : editingDeptId
                    ? 'Update Department'
                    : 'Create Department'}
              </button>
            </div>
          </form>
        )}

        {section === 'ward' && (
          <form onSubmit={handleSaveWard}>
            <div className="form-grid">
              <div className="field">
                <label>Department<b> *</b></label>
                <select
                  value={wardForm.departmentName}
                  onChange={e => setWardForm(f => ({ ...f, departmentName: e.target.value }))}
                  required
                >
                  <option value="">Select Department</option>
                  {(overview.departments || [])
                    .filter(d => d.active || d.name === wardForm.departmentName)
                    .map(d => (
                      <option key={d.id} value={d.name}>
                        {d.name}
                      </option>
                    ))}
                </select>
              </div>
              {editingWardId ? (
                <div className="field">
                  <label>Ward Name<b> *</b></label>
                  <input
                    required
                    value={wardForm.wardName}
                    onChange={e => setWardForm(f => ({ ...f, wardName: e.target.value }))}
                    placeholder="e.g. NEURO-WARD-1"
                  />
                </div>
              ) : (
                <CascadeField
                  label="Ward Name"
                  required
                  newActionLabel="+ New Ward"
                  value={wardForm.wardName}
                  options={wardOptionsForDept}
                  isCustom={customModes.wardName}
                  placeholder="e.g. NEURO-WARD-1"
                  onEnterCustomMode={() => {
                    setEditingWardId(null);
                    setCustomModes(m => ({ ...m, wardName: true }));
                    setWardForm(f => ({ ...f, wardName: '' }));
                  }}
                  onExitCustomMode={() => {
                    setEditingWardId(null);
                    setCustomModes(m => ({ ...m, wardName: false }));
                    setWardForm(f => ({ ...f, wardName: '' }));
                  }}
                  onSelectExisting={val => {
                    setCustomModes(m => ({ ...m, wardName: false }));
                    const match = (overview.wards || []).find(
                      w => w.wardName === val && (!wardForm.departmentName || w.departmentName === wardForm.departmentName)
                    );
                    if (match) startEditWard(match);
                    else setWardForm(f => ({ ...f, wardName: val }));
                  }}
                  onCustomChange={val => setWardForm(f => ({ ...f, wardName: val }))}
                />
              )}
              <CascadeField
                label="Floor"
                newActionLabel="+ New Floor"
                value={wardForm.floor}
                options={floorOptions}
                isCustom={customModes.floor}
                placeholder="e.g. 2nd Floor"
                onEnterCustomMode={() => {
                  setCustomModes(m => ({ ...m, floor: true }));
                  setWardForm(f => ({ ...f, floor: '' }));
                }}
                onExitCustomMode={() => {
                  setCustomModes(m => ({ ...m, floor: false }));
                  setWardForm(f => ({ ...f, floor: 'Ground' }));
                }}
                onSelectExisting={val => {
                  setCustomModes(m => ({ ...m, floor: false }));
                  setWardForm(f => ({ ...f, floor: val }));
                }}
                onCustomChange={val => setWardForm(f => ({ ...f, floor: val }))}
              />
            </div>
            <div className="form-actions">
              {editingWardId && (
                <button type="button" className="btn light" onClick={resetWardEdit}>
                  <RotateCcw size={16} /> Cancel edit
                </button>
              )}
              <button type="submit" className="btn primary" disabled={busy}>
                <PlusCircle size={16} />{' '}
                {busy ? 'Saving...' : editingWardId ? 'Update Ward' : 'Create Ward'}
              </button>
            </div>
          </form>
        )}

        {section === 'bed' && (
          <form onSubmit={handleSaveBed}>
            <div className="form-grid">
              <div className="field">
                <label>Select Ward<b> *</b></label>
                <select
                  value={bedForm.wardName}
                  onChange={e => setBedForm(f => ({ ...f, wardName: e.target.value }))}
                  required
                >
                  <option value="">Select Ward</option>
                  {(overview.wards || [])
                    .filter(w => w.active || w.wardName === bedForm.wardName)
                    .map(w => (
                      <option key={w.id} value={w.wardName}>
                        {w.wardName} ({w.departmentName})
                      </option>
                    ))}
                </select>
              </div>
              {editingBedId ? (
                <div className="field">
                  <label>Bed Number<b> *</b></label>
                  <input
                    required
                    value={bedForm.bedNumber}
                    onChange={e => setBedForm(f => ({ ...f, bedNumber: e.target.value }))}
                    placeholder="e.g. NW1-01"
                  />
                </div>
              ) : (
                <CascadeField
                  label="Bed Number"
                  required
                  newActionLabel="+ New Bed"
                  value={bedForm.bedNumber}
                  options={bedOptionsForWard}
                  isCustom={customModes.bedNumber}
                  placeholder="e.g. NW1-01"
                  onEnterCustomMode={() => {
                    setEditingBedId(null);
                    setCustomModes(m => ({ ...m, bedNumber: true }));
                    setBedForm(f => ({ ...f, bedNumber: '' }));
                  }}
                  onExitCustomMode={() => {
                    setEditingBedId(null);
                    setCustomModes(m => ({ ...m, bedNumber: false }));
                    setBedForm(f => ({ ...f, bedNumber: '' }));
                  }}
                  onSelectExisting={val => {
                    setCustomModes(m => ({ ...m, bedNumber: false }));
                    const match = (overview.beds || []).find(
                      b => b.bedNumber === val && (!bedForm.wardName || b.wardName === bedForm.wardName)
                    );
                    if (match) startEditBed(match);
                    else setBedForm(f => ({ ...f, bedNumber: val }));
                  }}
                  onCustomChange={val => setBedForm(f => ({ ...f, bedNumber: val }))}
                />
              )}
              <div className="field">
                <label>Bed Type<b> *</b></label>
                <select
                  value={bedForm.bedType}
                  onChange={e => setBedForm(f => ({ ...f, bedType: e.target.value }))}
                  required
                >
                  {BED_TYPES.map(t => (
                    <option key={t}>{t}</option>
                  ))}
                </select>
              </div>
            </div>
            <div className="form-actions">
              {editingBedId && (
                <button type="button" className="btn light" onClick={resetBedEdit}>
                  <RotateCcw size={16} /> Cancel edit
                </button>
              )}
              <button type="submit" className="btn primary" disabled={busy}>
                <PlusCircle size={16} />{' '}
                {busy
                  ? 'Saving...'
                  : editingBedId
                    ? 'Update Bed Number'
                    : 'Create Bed Number'}
              </button>
            </div>
          </form>
        )}
      </div>

      <div className="card search-card">
        {section === 'department' && (
          <>
            <div className="section-title">
              <div className="section-icon">
                <Building2 size={18} />
              </div>
              <div>
                <h2>Departments ({overview.departments?.length || 0})</h2>
                <p>All configured inpatient departments.</p>
              </div>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>#</th>
                    <th>Department Name</th>
                    <th>Code</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {(overview.departments || []).map((d, idx) => (
                    <tr key={d.id}>
                      <td>{idx + 1}</td>
                      <td>
                        <b>{d.name}</b>
                      </td>
                      <td>{d.code || '—'}</td>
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
                            onClick={() => startEditDepartment(d)}
                          >
                            <Edit3 size={14} /> Edit
                          </button>
                          <button
                            type="button"
                            className="btn light btn-sm"
                            onClick={() => handleToggleDepartmentStatus(d)}
                          >
                            <Power size={14} /> {d.active ? 'Disable' : 'Enable'}
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        )}

        {section === 'ward' && (
          <>
            <div className="section-title">
              <div className="section-icon">
                <Layers size={18} />
              </div>
              <div>
                <h2>Wards ({overview.wards?.length || 0})</h2>
                <p>All inpatient wards mapped to departments.</p>
              </div>
            </div>
            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>#</th>
                    <th>Ward Name</th>
                    <th>Department</th>
                    <th>Floor</th>
                    <th>Beds</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {(overview.wards || []).map((w, idx) => (
                    <tr key={w.id}>
                      <td>{idx + 1}</td>
                      <td>
                        <b>{w.wardName}</b>
                      </td>
                      <td>{w.departmentName}</td>
                      <td>{w.floor || '—'}</td>
                      <td>
                        <span className="badge">{bedCountsByWard[w.wardName] || 0} beds</span>
                      </td>
                      <td>
                        <span className={`badge ${w.active ? 'reg-new' : 'locked-badge'}`}>
                          {w.active ? 'Active' : 'Inactive'}
                        </span>
                      </td>
                      <td>
                        <div className="row-actions">
                          <button
                            type="button"
                            className="btn outline btn-sm"
                            onClick={() => startEditWard(w)}
                          >
                            <Edit3 size={14} /> Edit
                          </button>
                          <button
                            type="button"
                            className="btn light btn-sm"
                            onClick={() => handleToggleWardStatus(w)}
                          >
                            <Power size={14} /> {w.active ? 'Disable' : 'Enable'}
                          </button>
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </>
        )}

        {section === 'bed' && (
          <>
            <div className="section-title">
              <div className="section-icon">
                <BedDouble size={18} />
              </div>
              <div className="section-heading-row">
                <div>
                  <h2>Bed Numbers ({filteredBeds.length})</h2>
                  <p>All configured ward beds and their current status.</p>
                </div>
                <select
                  value={bedWardFilter}
                  onChange={e => setBedWardFilter(e.target.value)}
                  style={{ maxWidth: 240 }}
                >
                  <option value="">All Wards</option>
                  {(overview.wards || []).map(w => (
                    <option key={w.id} value={w.wardName}>
                      {w.wardName}
                    </option>
                  ))}
                </select>
              </div>
            </div>
            <div className="table-wrap pool-scroll">
              <table>
                <thead>
                  <tr>
                    <th>Ward</th>
                    <th>Bed Number</th>
                    <th>Bed Type</th>
                    <th>Status</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {filteredBeds.map(b => {
                    const isOccupied = b.status === 'OCCUPIED';
                    const isDisabled = b.status === 'DISABLED';
                    return (
                      <tr key={b.id}>
                        <td>{b.wardName}</td>
                        <td>
                          <b>{b.bedNumber}</b>
                        </td>
                        <td>{b.bedType}</td>
                        <td>
                          <span
                            className={`badge ${
                              b.status === 'AVAILABLE'
                                ? 'reg-new'
                                : isOccupied
                                  ? 'source-system'
                                  : 'locked-badge'
                            }`}
                          >
                            {b.status}
                          </span>
                        </td>
                        <td>
                          <div className="row-actions">
                            <button
                              type="button"
                              className="btn outline btn-sm"
                              onClick={() => startEditBed(b)}
                              disabled={isOccupied}
                            >
                              <Edit3 size={14} /> Edit
                            </button>
                            <button
                              type="button"
                              className="btn light btn-sm"
                              onClick={() => handleToggleBedStatus(b)}
                              disabled={isOccupied}
                            >
                              <Power size={14} /> {isDisabled ? 'Enable' : 'Disable'}
                            </button>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          </>
        )}
      </div>
    </div>
  );
}
