import React, { useEffect, useState } from 'react';
import { CheckCircle2, ClipboardCheck } from 'lucide-react';
import { useAuth } from './AuthContext';
import {
  completeNursingDischargeClearance,
  getIpDischargeSummary,
  searchIpAdmissions
} from './api';
import IpPatientPicker from './IpPatientPicker';
import { extractErrorMessage } from './opUtils';

export default function NursingDischargeClearanceScreen({ wardName = '', preselectedIpid = '', embedded = false }) {
  const { hasPermission } = useAuth();
  const canCare = hasPermission('NURSING_CARE');

  const [admitted, setAdmitted] = useState([]);
  const [selectedIpid, setSelectedIpid] = useState(preselectedIpid || '');
  const [summary, setSummary] = useState(null);
  const [checklist, setChecklist] = useState({
    ivLinesRemoved: false,
    finalVitalsRecorded: false,
    medsAndDietExplained: false,
    remarks: ''
  });
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);

  useEffect(() => {
    searchIpAdmissions('', 'ADMITTED')
      .then(res => setAdmitted((res.data || []).filter(a => !wardName || a.wardName === wardName)))
      .catch(() => setAdmitted([]));
  }, [wardName]);

  useEffect(() => {
    if (preselectedIpid) setSelectedIpid(preselectedIpid);
  }, [preselectedIpid]);

  const loadSummary = async ipid => {
    if (!ipid) {
      setSummary(null);
      return;
    }
    try {
      const { data } = await getIpDischargeSummary(ipid);
      setSummary(data);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load discharge readiness status.'));
    }
  };

  useEffect(() => {
    loadSummary(selectedIpid);
  }, [selectedIpid]);

  const handleSubmit = async e => {
    e.preventDefault();
    if (!selectedIpid) return;
    setBusy(true);
    setNotice('');
    setIsError(false);
    try {
      const { data } = await completeNursingDischargeClearance(selectedIpid, checklist);
      setSummary(data);
      setNotice(`Nursing discharge clearance recorded for ${data.ipid} (${data.status}).`);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to complete nursing discharge clearance.'));
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon">
            <ClipboardCheck size={18} />
          </div>
          <div>
            <h2>Nursing Bedside Discharge Clearance</h2>
            <p>Verify IV line removal, final vitals, and patient discharge education to clear Nursing on Discharge Summary.</p>
          </div>
        </div>

        {!embedded && (
          <div className="field" style={{ marginBottom: 12 }}>
            <label>Select Admitted Patient</label>
            <IpPatientPicker patients={admitted} selectedIpid={selectedIpid} onSelect={p => setSelectedIpid(p ? p.ipid : '')} />
          </div>
        )}

        {notice && (
          <div className={`notice ${isError ? 'error' : 'success'}`} style={{ marginBottom: 12 }}>
            {notice}
          </div>
        )}

        {summary && (
          <form onSubmit={handleSubmit}>
            <div className="saved-ticket" style={{ marginBottom: 14 }}>
              <div>
                <strong>{summary.patientName} · {summary.ipid}</strong>
                <small style={{ display: 'block' }}>
                  {summary.wardName} / {summary.bedNumber} · Discharge Summary Status: <b>{summary.status}</b>
                </small>
              </div>
              <div style={{ display: 'flex', gap: 8 }}>
                <span className={`pill ${summary.nursingCleared ? 'green' : 'amber'}`}>
                  Nursing: {summary.nursingCleared ? `Cleared by ${summary.nursingClearedBy}` : 'Pending'}
                </span>
                <span className={`pill ${summary.billingCleared ? 'green' : ''}`}>
                  Billing: {summary.billingCleared ? 'Cleared' : 'Pending'}
                </span>
                <span className={`pill ${summary.pharmacyCleared ? 'green' : ''}`}>
                  Pharmacy: {summary.pharmacyCleared ? 'Cleared' : 'Pending'}
                </span>
              </div>
            </div>

            {!summary.nursingCleared && canCare && (
              <>
                <div style={{ display: 'grid', gap: 10, marginBottom: 14 }}>
                  <label className="check-pill">
                    <input
                      type="checkbox"
                      checked={checklist.ivLinesRemoved}
                      onChange={e => setChecklist(c => ({ ...c, ivLinesRemoved: e.target.checked }))}
                    />
                    <span>All peripheral IV cannulae / Foley catheters / drains removed or documented for home care</span>
                  </label>
                  <label className="check-pill">
                    <input
                      type="checkbox"
                      checked={checklist.finalVitalsRecorded}
                      onChange={e => setChecklist(c => ({ ...c, finalVitalsRecorded: e.target.checked }))}
                    />
                    <span>Final pre-discharge vital signs recorded and stable</span>
                  </label>
                  <label className="check-pill">
                    <input
                      type="checkbox"
                      checked={checklist.medsAndDietExplained}
                      onChange={e => setChecklist(c => ({ ...c, medsAndDietExplained: e.target.checked }))}
                    />
                    <span>Discharge medications, diet advice, and follow-up instructions explained to patient/attendant</span>
                  </label>
                </div>

                <div className="field" style={{ marginBottom: 14 }}>
                  <label>Nursing Discharge Remarks</label>
                  <input
                    value={checklist.remarks}
                    onChange={e => setChecklist(c => ({ ...c, remarks: e.target.value }))}
                    placeholder="Patient discharged in stable condition with attendant..."
                  />
                </div>

                <button
                  type="submit"
                  className="btn primary"
                  disabled={busy || !checklist.ivLinesRemoved || !checklist.finalVitalsRecorded || !checklist.medsAndDietExplained}
                >
                  <CheckCircle2 size={15} /> Grant Nursing Discharge Clearance
                </button>
              </>
            )}
          </form>
        )}
      </div>
    </div>
  );
}
