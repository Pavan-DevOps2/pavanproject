import React, { useEffect, useState } from 'react';
import { ClipboardList, PlusCircle, Stethoscope } from 'lucide-react';
import { useAuth } from './AuthContext';
import { createIpRound, getIpRounds, searchIpAdmissions } from './api';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar, { usePagination } from './PaginationBar';
import { extractErrorMessage } from './opUtils';

const ROUND_TYPES = ['MORNING', 'EVENING', 'NIGHT', 'SPECIALIST', 'EMERGENCY'];
const SEVERITIES = ['STABLE', 'WATCH', 'CRITICAL'];

const nowLocalInput = () => {
  const d = new Date();
  const pad = n => String(n).padStart(2, '0');
  return `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}T${pad(d.getHours())}:${pad(d.getMinutes())}`;
};

export default function IpDailyRoundsScreen() {
  const { hasPermission } = useAuth();
  const canWrite = hasPermission('IP_ROUNDS');

  const [admitted, setAdmitted] = useState([]);
  const [rounds, setRounds] = useState([]);
  const [filterIpid, setFilterIpid] = useState('');
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);
  const [busy, setBusy] = useState(false);
  const roundsPag = usePagination(rounds, 10);

  const [form, setForm] = useState({
    ipid: '',
    roundDateTime: nowLocalInput(),
    roundType: 'MORNING',
    doctorName: '',
    severityFlag: 'STABLE',
    subjectiveFindings: '',
    objectiveFindings: '',
    assessment: '',
    planAndAdvice: '',
    medications: ''
  });

  const loadData = async (ipid = filterIpid) => {
    try {
      const [admRes, rndRes] = await Promise.all([
        searchIpAdmissions('', 'ADMITTED'),
        getIpRounds(ipid ? { ipid } : {})
      ]);
      const admList = admRes.data || [];
      setAdmitted(admList);
      setRounds(rndRes.data || []);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load daily rounds.'));
    }
  };

  useEffect(() => {
    loadData('');
  }, []);

  const handleSelectAdmission = ipid => {
    const match = admitted.find(a => a.ipid === ipid);
    setForm(f => ({
      ...f,
      ipid,
      doctorName: match?.doctor || f.doctorName
    }));
  };

  const handleSubmit = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const { data } = await createIpRound({
        ...form,
        roundDateTime: form.roundDateTime || null
      });
      setNotice(`Recorded round note ${data.roundCode} for ${data.ipid}.`);
      setForm(f => ({
        ...f,
        subjectiveFindings: '',
        objectiveFindings: '',
        assessment: '',
        planAndAdvice: '',
        medications: '',
        roundDateTime: nowLocalInput()
      }));
      loadData(filterIpid);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Unable to save round note.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      {notice && <div className={`notice ${isError ? 'error' : 'success'}`}>{notice}</div>}

      {canWrite && (
        <form className="card form-card" onSubmit={handleSubmit}>
          <div className="section-title" style={{ marginTop: 0 }}>
            <div className="section-icon">
              <Stethoscope size={18} />
            </div>
            <div>
              <h2>Daily Doctor Rounds &amp; Progress Notes</h2>
              <p>Document inpatient round observations, severity status, and clinical advice.</p>
            </div>
          </div>

          <div className="field" style={{ marginBottom: 14 }}>
            <label>Admitted Patient * (Department Filter + Search by Name / IPID / Bed)</label>
            <IpPatientPicker
              patients={admitted}
              selectedIpid={form.ipid}
              onSelect={p => handleSelectAdmission(p ? p.ipid : '')}
            />
          </div>

          <div className="four-col-grid">
            <div className="field">
              <label>Round Date &amp; Time</label>
              <input
                type="datetime-local"
                value={form.roundDateTime}
                onChange={e => setForm(f => ({ ...f, roundDateTime: e.target.value }))}
              />
            </div>
            <div className="field">
              <label>Round Type</label>
              <select
                value={form.roundType}
                onChange={e => setForm(f => ({ ...f, roundType: e.target.value }))}
              >
                {ROUND_TYPES.map(rt => (
                  <option key={rt} value={rt}>
                    {rt}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Severity Flag</label>
              <select
                value={form.severityFlag}
                onChange={e => setForm(f => ({ ...f, severityFlag: e.target.value }))}
              >
                {SEVERITIES.map(s => (
                  <option key={s} value={s}>
                    {s}
                  </option>
                ))}
              </select>
            </div>
          </div>

          <div className="form-grid" style={{ marginBottom: 14 }}>
            <div className="field">
              <label>Doctor Name</label>
              <input
                value={form.doctorName}
                onChange={e => setForm(f => ({ ...f, doctorName: e.target.value }))}
                placeholder="Visiting / attending consultant"
              />
            </div>
            <div className="field">
              <label>Assessment / Impression</label>
              <input
                value={form.assessment}
                onChange={e => setForm(f => ({ ...f, assessment: e.target.value }))}
                placeholder="Improving / febrile / post-op day 1..."
              />
            </div>
            <div className="field">
              <label>Subjective Findings (Symptoms)</label>
              <textarea
                rows={2}
                value={form.subjectiveFindings}
                onChange={e => setForm(f => ({ ...f, subjectiveFindings: e.target.value }))}
                placeholder="Patient complaints, pain, sleep, appetite..."
              />
            </div>
            <div className="field">
              <label>Objective Findings (Exam / Labs)</label>
              <textarea
                rows={2}
                value={form.objectiveFindings}
                onChange={e => setForm(f => ({ ...f, objectiveFindings: e.target.value }))}
                placeholder="Exam findings, systemic status, review of labs..."
              />
            </div>
            <div className="field">
              <label>Medications</label>
              <textarea
                rows={2}
                value={form.medications}
                onChange={e => setForm(f => ({ ...f, medications: e.target.value }))}
                placeholder="Prescribed / continued inpatient medications, dose, route, frequency..."
              />
            </div>
          </div>

          <div className="field" style={{ marginBottom: 16 }}>
            <label>Plan &amp; Clinical Orders *</label>
            <textarea
              rows={2}
              required
              value={form.planAndAdvice}
              onChange={e => setForm(f => ({ ...f, planAndAdvice: e.target.value }))}
              placeholder="Continue antibiotics, repeat CBC tomorrow, soft diet, mobilize..."
            />
          </div>

          <div className="actions">
            <button type="submit" className="btn primary" disabled={busy || !form.ipid}>
              <PlusCircle size={15} /> Save Round Note
            </button>
          </div>
        </form>
      )}

      <div className="card search-card">
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 12,
            flexWrap: 'wrap',
            marginBottom: 12
          }}
        >
          <div style={{ display: 'flex', alignItems: 'center', gap: 8 }}>
            <ClipboardList size={18} color="#0d9488" />
            <h2 style={{ margin: 0 }}>Progress Notes History ({rounds.length})</h2>
          </div>
          <div style={{ minWidth: 360, flex: '0 1 460px' }}>
            <IpPatientPicker
              patients={admitted}
              selectedIpid={filterIpid}
              onSelect={p => {
                const nextIpid = p ? p.ipid : '';
                setFilterIpid(nextIpid);
                loadData(nextIpid);
              }}
              placeholder="Enter min 3 characters to filter history by Name, IPID, or Bed..."
            />
          </div>
        </div>

        <div className="table-wrap">
          <table className="data-table">
            <thead>
              <tr>
                <th>Code / Time</th>
                <th>Patient / Bed</th>
                <th>Round &amp; Severity</th>
                <th>Clinical Findings</th>
                <th>Plan &amp; Advice</th>
                <th>Medications</th>
                <th>Doctor</th>
              </tr>
            </thead>
            <tbody>
              {rounds.length === 0 ? (
                <tr>
                  <td colSpan={7} className="empty">
                    No daily round notes recorded yet.
                  </td>
                </tr>
              ) : (
                roundsPag.pagedItems.map(r => (
                  <tr key={r.id}>
                    <td>
                      <b>{r.roundCode}</b>
                      <small style={{ display: 'block', color: '#64748b' }}>
                        {new Date(r.roundDateTime).toLocaleString('en-IN')}
                      </small>
                    </td>
                    <td>
                      <b>{r.patientName}</b>
                      <small style={{ display: 'block' }}>
                        {r.ipid} · {r.wardName}/{r.bedNumber}
                      </small>
                    </td>
                    <td>
                      <div>{r.roundType}</div>
                      <span
                        className={`pill ${
                          r.severityFlag === 'CRITICAL'
                            ? 'red'
                            : r.severityFlag === 'WATCH'
                              ? 'amber'
                              : 'green'
                        }`}
                      >
                        {r.severityFlag}
                      </span>
                    </td>
                    <td style={{ maxWidth: 260 }}>
                      {r.assessment && (
                        <div>
                          <b>{r.assessment}</b>
                        </div>
                      )}
                      {r.subjectiveFindings && <small>S: {r.subjectiveFindings} </small>}
                      {r.objectiveFindings && <small>O: {r.objectiveFindings}</small>}
                    </td>
                    <td style={{ maxWidth: 260 }}>{r.planAndAdvice}</td>
                    <td style={{ maxWidth: 240 }}>{r.medications || '-'}</td>
                    <td>{r.doctorName}</td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar {...roundsPag.paginationProps} />
      </div>
    </div>
  );
}
