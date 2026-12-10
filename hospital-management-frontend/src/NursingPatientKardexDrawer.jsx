import React, { useEffect, useState } from 'react';
import {
  Activity,
  CheckCircle2,
  ClipboardList,
  FlaskConical,
  Pill,
  Stethoscope,
  Utensils,
  X
} from 'lucide-react';
import { useAuth } from './AuthContext';
import {
  acknowledgeDietOrder,
  acknowledgeDoctorRound,
  getNursingPatientKardex,
  updateNursingSafetyProfile
} from './api';
import PatientSafetyBanner from './PatientSafetyBanner';
import { extractErrorMessage } from './opUtils';

export default function NursingPatientKardexDrawer({
  ipid,
  onClose,
  onJumpToPatientTab,
  onChanged
}) {
  const { hasPermission } = useAuth();
  const canCare = hasPermission('NURSING_CARE');

  const [kardex, setKardex] = useState(null);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);

  const loadKardex = async () => {
    if (!ipid) return;
    setLoading(true);
    setNotice('');
    setIsError(false);
    try {
      const { data } = await getNursingPatientKardex(ipid);
      setKardex(data);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load bedside Kardex.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadKardex();
  }, [ipid]);

  if (!ipid) return null;

  const adm = kardex?.admission;
  const latestRound = kardex?.rounds?.[0];
  const activeDiet = kardex?.activeDiet;
  const openTasks = (kardex?.tasks || []).filter(t => t.status === 'PENDING' || t.status === 'IN_PROGRESS');
  const pendingServices = (kardex?.serviceOrders || []).filter(s => s.status === 'ORDERED' || s.status === 'IN_PROGRESS');

  const handleAckRound = async roundId => {
    try {
      await acknowledgeDoctorRound(roundId, { createTask: false });
      setNotice('Doctor round note acknowledged.');
      await loadKardex();
      if (onChanged) onChanged();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to acknowledge round.'));
    }
  };

  const handleAckDiet = async dietId => {
    try {
      await acknowledgeDietOrder(dietId);
      setNotice('Diet order acknowledged.');
      await loadKardex();
      if (onChanged) onChanged();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to acknowledge diet order.'));
    }
  };

  const handleSaveSafetyProfile = async payload => {
    try {
      await updateNursingSafetyProfile(ipid, payload);
      setNotice('Updated patient clinical safety profile.');
      await loadKardex();
      if (onChanged) onChanged();
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to update clinical safety flags.'));
    }
  };

  return (
    <div
      style={{
        position: 'fixed',
        inset: 0,
        background: 'rgba(15, 23, 42, 0.5)',
        zIndex: 999,
        display: 'flex',
        justifyContent: 'flex-end'
      }}
      onClick={onClose}
    >
      <div
        style={{
          width: 'min(760px, 96vw)',
          height: '100%',
          background: '#fff',
          overflowY: 'auto',
          padding: 20,
          boxShadow: '-8px 0 30px rgba(15, 23, 42, 0.25)'
        }}
        onClick={e => e.stopPropagation()}
      >
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 14 }}>
          <div>
            <h2 style={{ margin: 0 }}>Bedside Nursing Kardex</h2>
            <small style={{ color: '#64748b' }}>Single-screen clinical summary for {ipid}</small>
          </div>
          <button type="button" className="btn light btn-sm" onClick={onClose}>
            <X size={16} /> Close
          </button>
        </div>

        {notice && (
          <div className={`notice ${isError ? 'error' : 'success'}`} style={{ marginBottom: 12 }}>
            {notice}
          </div>
        )}

        {loading ? (
          <div className="empty">Loading bedside Kardex...</div>
        ) : adm ? (
          <div style={{ display: 'grid', gap: 14 }}>
            <div className="card" style={{ padding: 14, background: '#f8fafc', borderLeft: '4px solid #0d9488' }}>
              <strong style={{ fontSize: 16 }}>{adm.patientName}</strong>{' '}
              <span className="pill">{adm.ipid}</span>{' '}
              <span className="pill">{adm.wardName} / {adm.bedNumber}</span>
              <small style={{ display: 'block', marginTop: 4 }}>
                {adm.age || '-'}y / {adm.gender || '-'} · Consultant: <b>{adm.doctor}</b> ({adm.specialization})
              </small>
              {adm.provisionalDiagnosis && (
                <small style={{ display: 'block', marginTop: 2 }}><b>Diagnosis:</b> {adm.provisionalDiagnosis}</small>
              )}
              {onJumpToPatientTab && (
                <div className="row-actions" style={{ marginTop: 10, gap: 6, flexWrap: 'wrap' }}>
                  <button type="button" className="btn outline btn-sm" onClick={() => { onJumpToPatientTab('vitals', adm.ipid); onClose(); }}>
                    <Activity size={13} /> Log Vitals
                  </button>
                  <button type="button" className="btn outline btn-sm" onClick={() => { onJumpToPatientTab('mar', adm.ipid); onClose(); }}>
                    <Pill size={13} /> Give Meds (MAR)
                  </button>
                  <button type="button" className="btn outline btn-sm" onClick={() => { onJumpToPatientTab('tasks', adm.ipid); onClose(); }}>
                    <ClipboardList size={13} /> Care Tasks
                  </button>
                  <button type="button" className="btn outline btn-sm" onClick={() => { onJumpToPatientTab('diet-services', adm.ipid); onClose(); }}>
                    <Utensils size={13} /> Diet &amp; Services
                  </button>
                </div>
              )}
            </div>

            <PatientSafetyBanner
              admission={adm}
              activeDiet={activeDiet}
              editable={canCare}
              onSaveProfile={handleSaveSafetyProfile}
            />

            <div className="card" style={{ padding: 12 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                <strong><Stethoscope size={15} /> Latest Doctor Round</strong>
                {latestRound && !latestRound.nurseAcknowledged && canCare && (
                  <button type="button" className="btn primary btn-sm" onClick={() => handleAckRound(latestRound.id)}>
                    <CheckCircle2 size={13} /> Acknowledge Round
                  </button>
                )}
              </div>
              {latestRound ? (
                <div style={{ fontSize: 13 }}>
                  <div>
                    <b>{latestRound.roundCode}</b> ({latestRound.doctorName}) ·{' '}
                    <span className={`pill ${latestRound.severityFlag === 'CRITICAL' ? 'red' : latestRound.severityFlag === 'WATCH' ? 'amber' : 'green'}`}>
                      {latestRound.severityFlag}
                    </span>{' '}
                    <span className={`pill ${latestRound.nurseAcknowledged ? 'green' : 'amber'}`}>
                      {latestRound.nurseAcknowledged ? `Ack: ${latestRound.acknowledgedByNurse}` : 'Pending Ack'}
                    </span>
                  </div>
                  <div style={{ marginTop: 4 }}><b>Plan:</b> {latestRound.planAndAdvice}</div>
                  {latestRound.medications && <small style={{ display: 'block', color: '#0f766e' }}><b>Meds:</b> {latestRound.medications}</small>}
                </div>
              ) : (
                <small style={{ color: '#94a3b8' }}>No doctor round notes recorded.</small>
              )}
            </div>

            <div className="card" style={{ padding: 12 }}>
              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 6 }}>
                <strong><Utensils size={15} /> Active Diet &amp; 24h Fluid Balance</strong>
                {activeDiet && !activeDiet.nurseAcknowledged && canCare && (
                  <button type="button" className="btn primary btn-sm" onClick={() => handleAckDiet(activeDiet.id)}>
                    <CheckCircle2 size={13} /> Acknowledge Diet
                  </button>
                )}
              </div>
              {activeDiet ? (
                <div style={{ fontSize: 13 }}>
                  <div>
                    {activeDiet.npo ? <span className="pill red">NPO · NIL BY MOUTH</span> : <b>{activeDiet.dietType}</b>}
                    {activeDiet.caloriesTarget ? ` · ${activeDiet.caloriesTarget} kcal/day` : ''}
                  </div>
                  {activeDiet.allergiesAndRestrictions && (
                    <div style={{ color: '#b91c1c' }}><b>Allergies:</b> {activeDiet.allergiesAndRestrictions}</div>
                  )}
                  {activeDiet.instructions && <div><b>Instructions:</b> {activeDiet.instructions}</div>}
                </div>
              ) : (
                <small style={{ color: '#94a3b8' }}>No active diet order.</small>
              )}
              {kardex.fluidBalance24h && (
                <div style={{ marginTop: 8, display: 'flex', gap: 8, flexWrap: 'wrap' }}>
                  <span className="pill">24h Intake: {kardex.fluidBalance24h.totalIntakeMl} mL</span>
                  <span className="pill">24h Output: {kardex.fluidBalance24h.totalOutputMl} mL</span>
                  <span className="pill green">Net: {kardex.fluidBalance24h.netBalanceMl} mL</span>
                </div>
              )}
            </div>

            <div className="card" style={{ padding: 12 }}>
              <strong><Pill size={15} /> Today&apos;s MAR ({(kardex.todayMar || []).length}) &amp; Open Tasks ({openTasks.length}) &amp; Services ({pendingServices.length})</strong>
              <div style={{ marginTop: 8, fontSize: 12.5, display: 'grid', gap: 6 }}>
                {(kardex.todayMar || []).slice(0, 6).map(m => (
                  <div key={m.id}>
                    <b>{m.scheduledTimeLabel}</b> — {m.drugName} ({m.dose}) · <span className={`pill ${m.actionStatus === 'GIVEN' ? 'green' : 'amber'}`}>{m.actionStatus}</span>
                  </div>
                ))}
                {openTasks.slice(0, 5).map(t => (
                  <div key={t.id}>
                    <span className="pill amber">TASK</span> <b>{t.title}</b> ({t.priority})
                  </div>
                ))}
                {pendingServices.slice(0, 5).map(s => (
                  <div key={s.id}>
                    <span className="pill">SRV</span> <b>{s.serviceName}</b> ({s.status})
                  </div>
                ))}
              </div>
            </div>

            <div className="card" style={{ padding: 12 }}>
              <strong><FlaskConical size={15} /> Diagnostics Summary (Lab {(kardex.labOrders || []).length} · Radiology {(kardex.radiologyOrders || []).length})</strong>
              <div style={{ marginTop: 8, fontSize: 12.5, display: 'grid', gap: 6 }}>
                {(kardex.labOrders || []).slice(0, 4).map(o => (
                  <div key={o.id}>
                    <b>{o.labOrderNo}</b> · <span className="pill">{o.status}</span> — {(o.tests || []).map(t => `${t.testName} (${t.status})`).join(', ')}
                  </div>
                ))}
                {(kardex.radiologyOrders || []).slice(0, 4).map(r => (
                  <div key={r.id}>
                    <b>{r.radOrderNo}</b> · <span className="pill">{r.status}</span> — {(r.items || []).map(i => `${i.studyName} (${i.itemStatus || r.status})`).join(', ')}
                  </div>
                ))}
                {(kardex.labOrders || []).length === 0 && (kardex.radiologyOrders || []).length === 0 && (
                  <small style={{ color: '#94a3b8' }}>No lab or radiology orders yet.</small>
                )}
              </div>
            </div>
          </div>
        ) : null}
      </div>
    </div>
  );
}
