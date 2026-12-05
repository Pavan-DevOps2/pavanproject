import React, { useEffect, useState } from 'react';
import {
  Activity,
  Database,
  Eye,
  EyeOff,
  Layers,
  RotateCcw,
  Sparkles,
  UserCheck,
  UserPlus,
  Users
} from 'lucide-react';
import { generateBulkPatients, getBulkPoolSummary, getOpDepartments } from './api';
import {
  extractErrorMessage,
  formatAgeDisplay,
  formatAgeRange,
  formatDateTime,
  formatDobDdMmYy
} from './opUtils';

const createCountsForDepts = depts =>
  depts.reduce((acc, dept) => {
    acc[dept.name] = { newMaleCount: 0, newFemaleCount: 0, oldMaleCount: 0, oldFemaleCount: 0 };
    return acc;
  }, {});

export default function BulkRegistration({ opDepartments: propDepts = [], onGenerated }) {
  const [departments, setDepartments] = useState(propDepts);
  const [counts, setCounts] = useState(() => createCountsForDepts(propDepts));
  const [poolInfo, setPoolInfo] = useState({
    poolCount: 0,
    systemPatientCount: 0,
    actualPatientCount: 0,
    poolPatients: []
  });
  const [showPool, setShowPool] = useState(false);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [result, setResult] = useState(null);

  const loadPool = () => {
    getBulkPoolSummary()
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
    loadPool();
  }, []);

  const updateCount = (spec, field, rawValue) => {
    const num = Math.max(0, Math.min(500, Number.parseInt(rawValue || '0', 10) || 0));
    setCounts(prev => ({
      ...prev,
      [spec]: { ...prev[spec], [field]: num }
    }));
  };

  const totalNewMale = departments.reduce((s, d) => s + (counts[d.name]?.newMaleCount || 0), 0);
  const totalNewFemale = departments.reduce((s, d) => s + (counts[d.name]?.newFemaleCount || 0), 0);
  const totalOldMale = departments.reduce((s, d) => s + (counts[d.name]?.oldMaleCount || 0), 0);
  const totalOldFemale = departments.reduce((s, d) => s + (counts[d.name]?.oldFemaleCount || 0), 0);
  const grandTotal = totalNewMale + totalNewFemale + totalOldMale + totalOldFemale;

  const handleClear = () => {
    setCounts(createCountsForDepts(departments));
    setNotice('');
  };

  const handleGenerate = async e => {
    e.preventDefault();
    if (grandTotal <= 0) {
      setNotice('Please enter at least 1 Male or Female patient count for any specialization.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const payload = {
        items: departments.map(d => ({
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
        `Generated ${data.totalGenerated} system patients (${data.totalNewGenerated} New, ${data.totalOldGenerated} Old · ${data.totalMaleGenerated} Male, ${data.totalFemaleGenerated} Female) from the 100-patient DB pool.`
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
      <div className="report-stats">
        <div className="stat">
          <div className="stat-icon blue">
            <Database />
          </div>
          <div>
            <small>DB patient pool</small>
            <strong>{poolInfo.poolCount} patients</strong>
          </div>
        </div>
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
          <div className="section-heading-row">
            <div>
              <h2>Bulk Patient Registration (By Specialization)</h2>
              <p>
                Enter Male and Female patient counts for New and Old registrations per specialization.
                Patients are picked randomly from the {poolInfo.poolCount}-patient database pool.
              </p>
            </div>
            <button
              type="button"
              className="btn outline btn-sm"
              onClick={() => setShowPool(v => !v)}
            >
              {showPool ? <EyeOff size={14} /> : <Eye size={14} />}
              {showPool ? 'Hide DB Pool' : `View DB Pool (${poolInfo.poolCount})`}
            </button>
          </div>
        </div>

        {notice && <div className={`notice ${result ? 'success' : ''}`}>{notice}</div>}

        <form onSubmit={handleGenerate}>
          <div className="table-wrap">
            <table className="bulk-matrix">
              <thead>
                <tr>
                  <th>Specialization</th>
                  <th>Assigned doctors</th>
                  <th>New Male</th>
                  <th>New Female</th>
                  <th>Old Male</th>
                  <th>Old Female</th>
                  <th>Total</th>
                </tr>
              </thead>
              <tbody>
                {departments.map(dept => {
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
                        <small className="doc-list">
                          {(dept.doctors || []).length > 0 ? dept.doctors.join(', ') : 'Dr. On Duty'}
                        </small>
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
                })}
              </tbody>
              <tfoot>
                <tr className="matrix-total-row">
                  <td colSpan="2">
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

      {showPool && (
        <div className="card search-card">
          <div className="section-title">
            <div className="section-icon">
              <Database size={18} />
            </div>
            <div>
              <h2>DB Patient Pool ({poolInfo.poolPatients?.length || 0} Patients)</h2>
              <p>Random master list of 100 patients stored in `bulk_patient_pool`.</p>
            </div>
          </div>
          <div className="table-wrap pool-scroll">
            <table>
              <thead>
                <tr>
                  <th>#</th>
                  <th>Patient name</th>
                  <th>Age / Gender</th>
                  <th>Date of birth</th>
                  <th>Mobile</th>
                  <th>Address</th>
                  <th>City / State</th>
                </tr>
              </thead>
              <tbody>
                {(poolInfo.poolPatients || []).map(p => (
                  <tr key={p.id}>
                    <td>{p.id}</td>
                    <td>
                      <b>
                        {[p.title, p.firstName, p.middleName, p.lastName].filter(Boolean).join(' ')}
                      </b>
                    </td>
                    <td>
                      {p.age} / {p.gender}
                    </td>
                    <td>{formatDobDdMmYy(p.dateOfBirth) || '—'}</td>
                    <td>{p.mobileNumber || '—'}</td>
                    <td>{p.address}</td>
                    <td>
                      {p.city}, {p.state}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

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
                  <th>PMRN / OPID</th>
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
                {(result.generatedPatients || []).map(r => (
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
                      <small>{formatDobDdMmYy(r.dateOfBirth) || '—'}</small>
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
        </div>
      )}
    </div>
  );
}
