import React, { useEffect, useMemo, useState } from 'react';
import {
  Activity,
  Layers,
  RotateCcw,
  Sparkles,
  UserCheck,
  UserPlus,
  Users
} from 'lucide-react';
import { generateBulkPatients, getBulkPoolSummary, getOpDepartments } from './api';
import SpecializationSelector, { usePersistedSpecializations } from './SpecializationSelector';
import PaginationBar, { usePagination } from './PaginationBar';
import {
  extractErrorMessage,
  formatAgeDisplay,
  formatAgeRange,
  formatDateTime,
  formatDateTimePayload,
  formatIsoToDdMmYyyy,
  getCurrentDateTimeLocal
} from './opUtils';

const createCountsForDepts = depts =>
  depts.reduce((acc, dept) => {
    acc[dept.name] = { newMaleCount: 0, newFemaleCount: 0, oldMaleCount: 0, oldFemaleCount: 0 };
    return acc;
  }, {});

export default function BulkRegistration({ opDepartments: propDepts = [], onGenerated }) {
  const [departments, setDepartments] = useState(propDepts);
  const [counts, setCounts] = useState(() => createCountsForDepts(propDepts));
  const [registrationDateTime, setRegistrationDateTime] = useState(getCurrentDateTimeLocal);
  const [maxDateTimeLocal, setMaxDateTimeLocal] = useState(getCurrentDateTimeLocal);
  const [poolInfo, setPoolInfo] = useState({
    systemPatientCount: 0,
    actualPatientCount: 0
  });
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [result, setResult] = useState(null);
  const generatedPag = usePagination(result?.generatedPatients || [], 10);

  const allSpecNames = useMemo(() => departments.map(d => d.name), [departments]);
  const {
    hasSavedSelection,
    selectedSet,
    toggleSpec,
    selectAll,
    clearAll
  } = usePersistedSpecializations(allSpecNames, 'hms_bulk_op_selected_specializations');
  const visibleDepartments = useMemo(
    () => departments.filter(d => selectedSet.has(d.name)),
    [departments, selectedSet]
  );

  const selectedRegDate = registrationDateTime ? registrationDateTime.slice(0, 10) : '';

  const loadPool = (targetDate = selectedRegDate) => {
    getBulkPoolSummary(targetDate ? { date: targetDate } : {})
      .then(({ data }) => setPoolInfo(data))
      .catch(() => {});
  };

  useEffect(() => {
    if (propDepts.length > 0) {
      setDepartments(propDepts);
      setCounts(prev => {
        const next = createCountsForDepts(propDepts);
        for (const dept of propDepts) {
          if (prev[dept.name]) next[dept.name] = prev[dept.name];
        }
        return next;
      });
    } else {
      getOpDepartments()
        .then(({ data }) => {
          const list = data || [];
          setDepartments(list);
          setCounts(createCountsForDepts(list));
        })
        .catch(() => {});
    }
  }, [propDepts]);

  useEffect(() => {
    loadPool(selectedRegDate);
  }, [selectedRegDate]);

  useEffect(() => {
    const timer = setInterval(() => setMaxDateTimeLocal(getCurrentDateTimeLocal()), 30000);
    return () => clearInterval(timer);
  }, []);

  const handleRegistrationDateTimeChange = rawValue => {
    const currentMax = getCurrentDateTimeLocal();
    setMaxDateTimeLocal(currentMax);
    if (rawValue && rawValue > currentMax) {
      setRegistrationDateTime(currentMax);
      setResult(null);
      setNotice('Registration Date & Time cannot be in the future.');
      return;
    }
    setRegistrationDateTime(rawValue);
  };

  const updateCount = (spec, field, rawValue) => {
    const num = Math.max(0, Math.min(500, Number.parseInt(rawValue || '0', 10) || 0));
    setCounts(prev => ({
      ...prev,
      [spec]: { ...prev[spec], [field]: num }
    }));
  };

  const totalNewMale = visibleDepartments.reduce((s, d) => s + (counts[d.name]?.newMaleCount || 0), 0);
  const totalNewFemale = visibleDepartments.reduce((s, d) => s + (counts[d.name]?.newFemaleCount || 0), 0);
  const totalOldMale = visibleDepartments.reduce((s, d) => s + (counts[d.name]?.oldMaleCount || 0), 0);
  const totalOldFemale = visibleDepartments.reduce((s, d) => s + (counts[d.name]?.oldFemaleCount || 0), 0);
  const grandTotal = totalNewMale + totalNewFemale + totalOldMale + totalOldFemale;

  const handleClear = () => {
    setCounts(createCountsForDepts(departments));
    setRegistrationDateTime(getCurrentDateTimeLocal());
    setNotice('');
  };

  const handleGenerate = async e => {
    e.preventDefault();
    if (grandTotal <= 0) {
      setResult(null);
      setNotice('Please enter at least 1 Male or Female patient count for any specialization.');
      return;
    }
    const currentMax = getCurrentDateTimeLocal();
    setMaxDateTimeLocal(currentMax);
    if (registrationDateTime && registrationDateTime > currentMax) {
      setResult(null);
      setRegistrationDateTime(currentMax);
      setNotice('Registration Date & Time cannot be in the future.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const payload = {
        registrationDateTime: formatDateTimePayload(registrationDateTime),
        items: visibleDepartments.map(d => ({
          specialization: d.name,
          newMaleCount: counts[d.name]?.newMaleCount || 0,
          newFemaleCount: counts[d.name]?.newFemaleCount || 0,
          oldMaleCount: counts[d.name]?.oldMaleCount || 0,
          oldFemaleCount: counts[d.name]?.oldFemaleCount || 0
        }))
      };
      const { data } = await generateBulkPatients(payload);
      setResult(data);
      setNotice(
        `Generated ${data.totalGenerated} system patients (${data.totalNewGenerated} New, ${data.totalOldGenerated} Old · ${data.totalMaleGenerated} Male, ${data.totalFemaleGenerated} Female).`
      );
      loadPool();
      if (onGenerated) onGenerated(data);
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Failed to generate bulk patients. Check backend connection.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="stats">
        <div className="stat">
          <div className="stat-icon teal">
            <Sparkles />
          </div>
          <div>
            <small>System generated patients</small>
            <strong>{poolInfo.systemPatientCount}</strong>
          </div>
        </div>
        <div className="stat">
          <div className="stat-icon green">
            <Users />
          </div>
          <div>
            <small>Actual registered patients</small>
            <strong>{poolInfo.actualPatientCount}</strong>
          </div>
        </div>
        <div className="stat">
          <div className="stat-icon purple">
            <Layers />
          </div>
          <div>
            <small>Pending batch total</small>
            <strong>{grandTotal}</strong>
          </div>
        </div>
      </div>

      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <Layers size={18} />
          </div>
          <div>
            <h2>Bulk Patient Registration (By Specialization)</h2>
            <p>
              Enter Male and Female patient counts for New and Old registrations per specialization.
            </p>
          </div>
        </div>

        {notice && <div className={`notice ${result ? 'success' : ''}`}>{notice}</div>}

        <form onSubmit={handleGenerate}>
          <div className="form-grid" style={{ marginBottom: 16 }}>
            <div className="field">
              <label>Registration Date &amp; Time</label>
              <input
                type="datetime-local"
                max={maxDateTimeLocal}
                value={registrationDateTime}
                onFocus={() => setMaxDateTimeLocal(getCurrentDateTimeLocal())}
                onChange={e => handleRegistrationDateTimeChange(e.target.value)}
              />
            </div>
            <SpecializationSelector
              names={allSpecNames}
              selectedSet={selectedSet}
              hasSavedSelection={hasSavedSelection}
              onToggle={toggleSpec}
              onSelectAll={selectAll}
              onClearAll={clearAll}
              inGrid
            />
          </div>
          <div className="table-wrap">
            <table className="bulk-matrix">
              <thead>
                <tr>
                  <th>Specialization</th>
                  <th>New Male</th>
                  <th>New Female</th>
                  <th>Old Male</th>
                  <th>Old Female</th>
                  <th>Total</th>
                </tr>
              </thead>
              <tbody>
                {visibleDepartments.length === 0 ? (
                  <tr>
                    <td colSpan={6} className="empty">
                      No specialization selected. Click required departments above to enter counts.
                    </td>
                  </tr>
                ) : (
                visibleDepartments.map(dept => {
                  const spec = dept.name;
                  const row = counts[spec] || {
                    newMaleCount: 0,
                    newFemaleCount: 0,
                    oldMaleCount: 0,
                    oldFemaleCount: 0
                  };
                  const rowTotal =
                    row.newMaleCount + row.newFemaleCount + row.oldMaleCount + row.oldFemaleCount;
                  return (
                    <tr key={dept.id || spec}>
                      <td>
                        <b>{spec}</b>
                        {formatAgeRange(dept) && (
                          <small className="doc-list">Age limit: {formatAgeRange(dept)}</small>
                        )}
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          max="500"
                          className="count-input"
                          value={row.newMaleCount}
                          onChange={e => updateCount(spec, 'newMaleCount', e.target.value)}
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          max="500"
                          className="count-input"
                          value={row.newFemaleCount}
                          onChange={e => updateCount(spec, 'newFemaleCount', e.target.value)}
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          max="500"
                          className="count-input"
                          value={row.oldMaleCount}
                          onChange={e => updateCount(spec, 'oldMaleCount', e.target.value)}
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          max="500"
                          className="count-input"
                          value={row.oldFemaleCount}
                          onChange={e => updateCount(spec, 'oldFemaleCount', e.target.value)}
                        />
                      </td>
                      <td>
                        <span className="badge">{rowTotal}</span>
                      </td>
                    </tr>
                  );
                }))}
              </tbody>
              <tfoot>
                <tr className="matrix-total-row">
                  <td>
                    <b>Batch Totals</b>
                  </td>
                  <td>
                    <span className="badge reg-new">
                      <UserPlus size={12} /> {totalNewMale} M
                    </span>
                  </td>
                  <td>
                    <span className="badge reg-new">
                      <UserPlus size={12} /> {totalNewFemale} F
                    </span>
                  </td>
                  <td>
                    <span className="badge reg-old">
                      <UserCheck size={12} /> {totalOldMale} M
                    </span>
                  </td>
                  <td>
                    <span className="badge reg-old">
                      <UserCheck size={12} /> {totalOldFemale} F
                    </span>
                  </td>
                  <td>
                    <b>{grandTotal}</b>
                  </td>
                </tr>
              </tfoot>
            </table>
          </div>

          <div className="form-actions" style={{ marginTop: 18 }}>
            <button type="button" className="btn light" onClick={handleClear}>
              <RotateCcw size={16} /> Clear counts
            </button>
            <button type="submit" className="btn primary" disabled={busy}>
              <Sparkles size={16} /> {busy ? 'Generating...' : 'Generate bulk patients'}
            </button>
          </div>
        </form>
      </div>

      {result && (
        <div className="card search-card">
          <div className="section-title">
            <div className="section-icon">
              <Activity size={18} />
            </div>
            <div>
              <h2>Generated Patient List ({result.generatedPatients?.length || 0})</h2>
              <p>
                System-generated patients ({result.totalNewGenerated} New · {result.totalOldGenerated}{' '}
                Old · {result.totalMaleGenerated} Male · {result.totalFemaleGenerated} Female) with
                all required registration and consultation details.
              </p>
            </div>
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>UHID / OPID</th>
                  <th>Reg. date & time</th>
                  <th>Reg. type</th>
                  <th>Source</th>
                  <th>Patient name</th>
                  <th>Age / Gender / DOB</th>
                  <th>Mobile</th>
                  <th>Address / City</th>
                  <th>Patient type</th>
                  <th>Specialization / Doctor</th>
                  <th>Unit / Fee / Case</th>
                </tr>
              </thead>
              <tbody>
                {generatedPag.pagedItems.map(r => (
                  <tr key={r.consultationId || r.opid}>
                    <td>
                      <b>{r.pmrn}</b>
                      <small>{r.opid}</small>
                    </td>
                    <td>{formatDateTime(r.registrationDate, r.createdAt)}</td>
                    <td>
                      <span
                        className={`badge ${r.registrationType === 'NEW' ? 'reg-new' : 'reg-old'}`}
                      >
                        {r.registrationType}
                      </span>
                    </td>
                    <td>
                      <span className="badge source-system">{r.dataSource}</span>
                    </td>
                    <td>
                      <b>{r.patientName}</b>
                    </td>
                    <td>
                      {formatAgeDisplay(r.age, r.ageUnit)} / {r.gender}
                      <small>{formatIsoToDdMmYyyy(r.dateOfBirth) || '—'}</small>
                    </td>
                    <td>{r.mobileNumber || '—'}</td>
                    <td>
                      {r.address}
                      <small>
                        {r.city}, {r.state}
                      </small>
                    </td>
                    <td>{r.patientType}</td>
                    <td>
                      {r.specialization}
                      <small>{r.doctor}</small>
                    </td>
                    <td>
                      {r.unitName} · {r.feeType || '—'}
                      <small>{r.caseType || '—'}</small>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <PaginationBar {...generatedPag.paginationProps} />
        </div>
      )}
    </div>
  );
}
