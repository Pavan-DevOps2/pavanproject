import React, { useState } from 'react';
import { AlertTriangle, Edit3, Save, ShieldAlert, X } from 'lucide-react';

export default function PatientSafetyBanner({
  admission,
  activeDiet = null,
  editable = false,
  onSaveProfile
}) {
  const [editing, setEditing] = useState(false);
  const [busy, setBusy] = useState(false);
  const [saveError, setSaveError] = useState('');
  const [form, setForm] = useState({
    drugAllergies: admission?.drugAllergies || '',
    foodAllergies: admission?.foodAllergies || '',
    fallRiskLevel: admission?.fallRiskLevel || 'LOW',
    isolationPrecautions: admission?.isolationPrecautions || 'NONE',
    codeStatus: admission?.codeStatus || 'FULL'
  });

  if (!admission) return null;

  const hasAlerts =
    Boolean(admission.drugAllergies) ||
    Boolean(admission.foodAllergies) ||
    (admission.fallRiskLevel && admission.fallRiskLevel !== 'LOW') ||
    (admission.isolationPrecautions && admission.isolationPrecautions !== 'NONE') ||
    admission.codeStatus === 'DNR' ||
    Boolean(activeDiet?.npo) ||
    Boolean(admission.mlc);

  const openEdit = () => {
    setSaveError('');
    setForm({
      drugAllergies: admission.drugAllergies || '',
      foodAllergies: admission.foodAllergies || '',
      fallRiskLevel: admission.fallRiskLevel || 'LOW',
      isolationPrecautions: admission.isolationPrecautions || 'NONE',
      codeStatus: admission.codeStatus || 'FULL'
    });
    setEditing(true);
  };

  const handleSave = async e => {
    e.preventDefault();
    if (!onSaveProfile) return;
    setBusy(true);
    setSaveError('');
    try {
      await onSaveProfile(form);
      setEditing(false);
    } catch (err) {
      setSaveError(err?.response?.data?.message || err?.message || 'Unable to update safety profile.');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div
      className="card"
      style={{
        padding: '10px 14px',
        background: hasAlerts ? '#fef2f2' : '#f8fafc',
        border: `1px solid ${hasAlerts ? '#fecaca' : '#e2e8f0'}`,
        borderLeft: `4px solid ${hasAlerts ? '#dc2626' : '#0d9488'}`
      }}
    >
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, flexWrap: 'wrap' }}>
        <div style={{ display: 'flex', alignItems: 'center', gap: 8, flexWrap: 'wrap' }}>
          {hasAlerts ? <AlertTriangle size={16} color="#dc2626" /> : <ShieldAlert size={16} color="#0d9488" />}
          <strong style={{ fontSize: 13 }}>Safety Flags ({admission.ipid}):</strong>
          {admission.drugAllergies ? (
            <span className="pill red">Drug Allergy: {admission.drugAllergies}</span>
          ) : (
            <span className="pill">NKDA</span>
          )}
          {admission.foodAllergies && (
            <span className="pill amber">Food Allergy: {admission.foodAllergies}</span>
          )}
          {activeDiet?.npo && <span className="pill red" style={{ fontWeight: 700 }}>NPO</span>}
          <span className={`pill ${admission.fallRiskLevel === 'HIGH' ? 'red' : admission.fallRiskLevel === 'MODERATE' ? 'amber' : ''}`}>
            Fall Risk: {admission.fallRiskLevel || 'LOW'}
          </span>
          {admission.isolationPrecautions && admission.isolationPrecautions !== 'NONE' && (
            <span className="pill red">Isolation: {admission.isolationPrecautions}</span>
          )}
          {admission.codeStatus === 'DNR' && <span className="pill red">CODE: DNR</span>}
          {admission.mlc && <span className="pill red">MLC {admission.mlcNumber || ''}</span>}
        </div>

        {editable && onSaveProfile && !editing && (
          <button type="button" className="btn outline btn-sm" onClick={openEdit}>
            <Edit3 size={13} /> Edit Safety Flags
          </button>
        )}
      </div>

      {editing && (
        <form onSubmit={handleSave} style={{ marginTop: 10, paddingTop: 10, borderTop: '1px solid #e2e8f0' }}>
          {saveError && (
            <div className="notice error" style={{ marginBottom: 8 }}>
              {saveError}
            </div>
          )}
          <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(175px, 1fr))', gap: 10, marginBottom: 8 }}>
            <div className="field">
              <label>Drug Allergies</label>
              <input
                value={form.drugAllergies}
                onChange={e => setForm(f => ({ ...f, drugAllergies: e.target.value }))}
                placeholder="Penicillin, NSAIDs, Sulfa..."
              />
            </div>
            <div className="field">
              <label>Food Allergies</label>
              <input
                value={form.foodAllergies}
                onChange={e => setForm(f => ({ ...f, foodAllergies: e.target.value }))}
                placeholder="Peanuts, lactose, gluten..."
              />
            </div>
            <div className="field">
              <label>Fall Risk</label>
              <select value={form.fallRiskLevel} onChange={e => setForm(f => ({ ...f, fallRiskLevel: e.target.value }))}>
                <option value="LOW">LOW</option>
                <option value="MODERATE">MODERATE</option>
                <option value="HIGH">HIGH</option>
              </select>
            </div>
            <div className="field">
              <label>Isolation Precautions</label>
              <select value={form.isolationPrecautions} onChange={e => setForm(f => ({ ...f, isolationPrecautions: e.target.value }))}>
                <option value="NONE">NONE</option>
                <option value="CONTACT">CONTACT</option>
                <option value="DROPLET">DROPLET</option>
                <option value="AIRBORNE">AIRBORNE</option>
              </select>
            </div>
            <div className="field">
              <label>Code Status</label>
              <select value={form.codeStatus} onChange={e => setForm(f => ({ ...f, codeStatus: e.target.value }))}>
                <option value="FULL">FULL CODE</option>
                <option value="DNR">DNR</option>
              </select>
            </div>
          </div>
          <div className="row-actions" style={{ gap: 8 }}>
            <button type="submit" className="btn primary btn-sm" disabled={busy}>
              <Save size={13} /> Save Safety Profile
            </button>
            <button type="button" className="btn light btn-sm" onClick={() => setEditing(false)}>
              <X size={13} /> Cancel
            </button>
          </div>
        </form>
      )}
    </div>
  );
}
