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
import { generateBulkPatients, getBulkPoolSummary } from './api';
import { doctorsBySpecialization, extractErrorMessage } from './opUtils';

const SPECIALIZATIONS = Object.keys(doctorsBySpecialization);

const createInitialCounts = () =>
  SPECIALIZATIONS.reduce((acc, spec) => {
    acc[spec] = { newCount: 0, oldCount: 0 };
    return acc;
  }, {});

export default function BulkRegistration({ onGenerated }) {
  const [counts, setCounts] = useState(createInitialCounts);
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
    loadPool();
  }, []);

  const updateCount = (spec, field, rawValue) => {
    const num = Math.max(0, Math.min(500, Number.parseInt(rawValue || '0', 10) || 0));
    setCounts(prev => ({
      ...prev,
      [spec]: { ...prev[spec], [field]: num }
    }));
  };

  const totalNew = SPECIALIZATIONS.reduce((s, spec) => s + (counts[spec]?.newCount || 0), 0);
  const totalOld = SPECIALIZATIONS.reduce((s, spec) => s + (counts[spec]?.oldCount || 0), 0);
  const grandTotal = totalNew + totalOld;

  const handleClear = () => {
    setCounts(createInitialCounts());
    setNotice('');
  };

  const handleGenerate = async e => {
    e.preventDefault();
    if (grandTotal <= 0) {
      setNotice('Please enter at least 1 New or Old patient count for any specialization.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const payload = {
        items: SPECIALIZATIONS.map(spec => ({
          specialization: spec,
          newCount: counts[spec]?.newCount || 0,
          oldCount: counts[spec]?.oldCount || 0
        }))
      };
      const { data } = await generateBulkPatients(payload);
      setResult(data);
      setNotice(
        `Generated ${data.totalGenerated} system patients (${data.totalNewGenerated} New, ${data.totalOldGenerated} Old) from the 100-patient DB pool.`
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
                Enter the number of New and Old patients per specialization. Patients are picked
                randomly from the {poolInfo.poolCount}-patient database pool.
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
                  <th>New patients</th>
                  <th>Old patients</th>
                  <th>Total</th>
                </tr>
              </thead>
              <tbody>
                {SPECIALIZATIONS.map(spec => {
                  const row = counts[spec] || { newCount: 0, oldCount: 0 };
                  const rowTotal = row.newCount + row.oldCount;
                  return (
                    <tr key={spec}>
                      <td>
                        <b>{spec}</b>
                        {spec === 'Pediatrics' && (
                          <small className="doc-list">Age limit: up to 14 years</small>
                        )}
                      </td>
                      <td>
                        <small className="doc-list">
                          {(doctorsBySpecialization[spec] || []).join(', ')}
                        </small>
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          max="500"
                          className="count-input"
                          value={row.newCount}
                          onChange={e => updateCount(spec, 'newCount', e.target.value)}
                        />
                      </td>
                      <td>
                        <input
                          type="number"
                          min="0"
                          max="500"
                          className="count-input"
                          value={row.oldCount}
                          onChange={e => updateCount(spec, 'oldCount', e.target.value)}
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
                      <UserPlus size={12} /> {totalNew} New
                    </span>
                  </td>
                  <td>
                    <span className="badge reg-old">
                      <UserCheck size={12} /> {totalOld} Old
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
                    <td>{p.dateOfBirth || '—'}</td>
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
                Old) with all required registration and consultation details.
              </p>
            </div>
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>PMRN / OPID</th>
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
                      {r.age} / {r.gender}
                      <small>{r.dateOfBirth || '—'}</small>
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
