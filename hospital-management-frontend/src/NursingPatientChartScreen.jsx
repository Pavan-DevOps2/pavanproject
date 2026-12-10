import React, { useEffect, useState } from 'react';
import {
  Activity,
  CheckSquare,
  ClipboardCheck,
  ClipboardList,
  Droplets,
  FileText,
  HeartPulse,
  Pill,
  RefreshCw,
  Stethoscope,
  UserRound,
  Utensils
} from 'lucide-react';
import { useAuth } from './AuthContext';
import { searchIpAdmissions, updateNursingSafetyProfile } from './api';
import IpDietServicesScreen from './IpDietServicesScreen';
import IpPatientPicker from './IpPatientPicker';
import MedicationMarScreen from './MedicationMarScreen';
import NursingBloodRequestScreen from './NursingBloodRequestScreen';
import NursingCarePlansTasksScreen from './NursingCarePlansTasksScreen';
import NursingDischargeClearanceScreen from './NursingDischargeClearanceScreen';
import NursingDoctorRoundsScreen from './NursingDoctorRoundsScreen';
import NursingNotesLinesScreen from './NursingNotesLinesScreen';
import NursingTransfusionMonitorScreen from './NursingTransfusionMonitorScreen';
import NursingVitalsScreen from './NursingVitalsScreen';
import PatientSafetyBanner from './PatientSafetyBanner';
import { extractErrorMessage } from './opUtils';

export const NURSING_PATIENT_TABS = [
  'rounds',
  'vitals',
  'mar',
  'tasks',
  'diet-services',
  'notes-lines',
  'blood-request',
  'transfusion',
  'discharge-clearance'
];

export default function NursingPatientChartScreen({
  wardName = '',
  selectedIpid = '',
  onSelectPatient,
  patientTab = 'rounds',
  onPatientTabChange,
  onOpenKardex
}) {
  const { hasAnyPermission, hasPermission } = useAuth();
  const canCare = hasAnyPermission('NURSING_CARE', 'NURSING_VIEW');
  const canEditCare = hasPermission('NURSING_CARE');
  const canMar = hasAnyPermission('NURSING_MAR', 'NURSING_VIEW');
  const canBloodRequest = hasAnyPermission(
    'NURSING_CARE',
    'NURSING_VIEW',
    'BB_CROSSMATCH_ISSUE',
    'BB_TRANSFUSION_NURSE',
    'BB_VIEW'
  );
  const canBloodEdit = hasAnyPermission(
    'NURSING_CARE',
    'BB_CROSSMATCH_ISSUE',
    'BB_TRANSFUSION_NURSE'
  );
  const canTransfusionMonitor = hasAnyPermission(
    'NURSING_CARE',
    'NURSING_VIEW',
    'BB_TRANSFUSION_NURSE',
    'BB_CROSSMATCH_ISSUE',
    'BB_VIEW'
  );
  const canTransfusionEdit = hasAnyPermission(
    'NURSING_CARE',
    'BB_TRANSFUSION_NURSE',
    'BB_CROSSMATCH_ISSUE'
  );

  const [admissions, setAdmissions] = useState([]);
  const [loadingAdmissions, setLoadingAdmissions] = useState(false);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);

  const loadAdmissions = async () => {
    setLoadingAdmissions(true);
    try {
      const { data } = await searchIpAdmissions('', 'ADMITTED');
      setAdmissions(Array.isArray(data) ? data : []);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load admitted IP patients.'));
    } finally {
      setLoadingAdmissions(false);
    }
  };

  useEffect(() => {
    loadAdmissions();
  }, [wardName]);

  const visibleAdmissions = wardName
    ? admissions.filter(a => a.wardName === wardName)
    : admissions;
  const activeAdmission = admissions.find(a => a.ipid === selectedIpid) || null;

  const availableTabs = [
    canCare && { key: 'rounds', label: 'Doctor Rounds & Orders', icon: Stethoscope },
    canCare && { key: 'vitals', label: 'Vitals & 24h I/O', icon: HeartPulse },
    canMar && { key: 'mar', label: 'Medication MAR', icon: Pill },
    canCare && { key: 'tasks', label: 'Care Plans & Tasks', icon: ClipboardCheck },
    canCare && { key: 'diet-services', label: 'Diet & Ward Services', icon: Utensils },
    canCare && { key: 'notes-lines', label: 'DAR Notes & Lines', icon: FileText },
    canBloodRequest && { key: 'blood-request', label: 'Blood Request', icon: Droplets },
    canTransfusionMonitor && { key: 'transfusion', label: 'Transfusion Monitoring', icon: Activity },
    canCare && { key: 'discharge-clearance', label: 'Discharge Clearance', icon: CheckSquare }
  ].filter(Boolean);

  const resolvedTab = availableTabs.some(t => t.key === patientTab)
    ? patientTab
    : availableTabs[0]?.key || '';

  useEffect(() => {
    if (resolvedTab && resolvedTab !== patientTab && onPatientTabChange) {
      onPatientTabChange(resolvedTab);
    }
  }, [resolvedTab, patientTab, onPatientTabChange]);

  const handleSaveSafetyProfile = async form => {
    if (!activeAdmission) return;
    setNotice('');
    setIsError(false);
    await updateNursingSafetyProfile(activeAdmission.ipid, form);
    setNotice(`Updated safety profile for ${activeAdmission.patientName} (${activeAdmission.ipid}).`);
    await loadAdmissions();
  };

  const handleSelect = ipid => {
    setNotice('');
    setIsError(false);
    onSelectPatient?.(ipid || '');
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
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
          <div className="section-title" style={{ marginBottom: 0 }}>
            <div className="section-icon" style={{ background: '#e0f2fe', color: '#0369a1' }}>
              <HeartPulse size={18} />
            </div>
            <div>
              <h2>Nursing Patient Chart</h2>
              <p>
                Select an admitted IP patient once and switch between rounds, vitals, MAR, care plans, diet, notes,
                blood bank, and discharge clearance.
              </p>
            </div>
          </div>
          <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
            {selectedIpid && onOpenKardex && (
              <button
                type="button"
                className="btn outline btn-sm"
                onClick={() => onOpenKardex(selectedIpid)}
              >
                <ClipboardList size={14} /> Open Kardex
              </button>
            )}
            <button
              type="button"
              className="btn outline btn-sm"
              onClick={loadAdmissions}
              disabled={loadingAdmissions}
            >
              <RefreshCw size={14} /> Refresh Patient
            </button>
          </div>
        </div>

        {notice && (
          <div className={`notice ${isError ? 'error' : 'success'}`} style={{ marginBottom: 12 }}>
            {notice}
          </div>
        )}

        <div className="field" style={{ marginBottom: 0 }}>
          <label>Admitted IP Patient *</label>
          <IpPatientPicker
            patients={visibleAdmissions}
            selectedIpid={selectedIpid}
            onSelect={p => handleSelect(p ? p.ipid : '')}
          />
        </div>
      </div>

      {!selectedIpid ? (
        <div className="card" style={{ textAlign: 'center', padding: '42px 24px', color: '#64748b' }}>
          <UserRound size={32} style={{ margin: '0 auto 10px', opacity: 0.65 }} />
          <div style={{ fontWeight: 700, fontSize: 16, color: '#0f172a', marginBottom: 6 }}>
            Select an admitted patient above to open their Nursing Chart
          </div>
          <div style={{ fontSize: 13 }}>
            All nursing tabs below stay synced to the selected patient without re-selecting on each screen.
          </div>
        </div>
      ) : (
        <>
          {activeAdmission && (
            <div className="card" style={{ padding: '14px 18px', borderLeft: '4px solid #0284c7' }}>
              <div
                style={{
                  display: 'flex',
                  justifyContent: 'space-between',
                  alignItems: 'center',
                  gap: 12,
                  flexWrap: 'wrap'
                }}
              >
                <div>
                  <div style={{ display: 'flex', gap: 8, alignItems: 'center', flexWrap: 'wrap' }}>
                    <strong style={{ fontSize: 17 }}>{activeAdmission.patientName}</strong>
                    <span className="pill">{activeAdmission.ipid}</span>
                    <span className="pill" style={{ background: '#e0f2fe', color: '#0369a1' }}>
                      {activeAdmission.pmrn}
                    </span>
                    <span className="pill" style={{ background: '#f1f5f9', color: '#334155' }}>
                      {activeAdmission.wardName || 'Ward'} · Bed {activeAdmission.bedNumber || '—'}
                    </span>
                    {activeAdmission.mlc && (
                      <span className="pill" style={{ background: '#fee2e2', color: '#991b1b' }}>
                        MLC {activeAdmission.mlcNumber || ''}
                      </span>
                    )}
                  </div>
                  <div style={{ fontSize: 13, color: '#475569', marginTop: 4 }}>
                    {activeAdmission.age ? `${activeAdmission.age} yrs` : '—'} ·{' '}
                    {activeAdmission.gender || '—'} · Doctor:{' '}
                    <strong>{activeAdmission.doctor || '—'}</strong>
                    {activeAdmission.specialization ? ` (${activeAdmission.specialization})` : ''}
                    {activeAdmission.provisionalDiagnosis
                      ? ` · Dx: ${activeAdmission.provisionalDiagnosis}`
                      : ''}
                  </div>
                </div>
              </div>
            </div>
          )}

          {activeAdmission && (
            <PatientSafetyBanner
              admission={activeAdmission}
              editable={canEditCare}
              onSaveProfile={handleSaveSafetyProfile}
            />
          )}

          <div className="tabs">
            {availableTabs.map(t => {
              const Icon = t.icon;
              return (
                <button
                  key={t.key}
                  type="button"
                  className={resolvedTab === t.key ? 'selected' : ''}
                  onClick={() => onPatientTabChange?.(t.key)}
                >
                  <Icon size={15} /> {t.label}
                </button>
              );
            })}
          </div>

          {canCare && resolvedTab === 'rounds' && (
            <NursingDoctorRoundsScreen
              embedded
              wardName={wardName}
              preselectedIpid={selectedIpid}
              onJumpToPatientTab={nextTab => onPatientTabChange?.(nextTab)}
            />
          )}
          {canCare && resolvedTab === 'vitals' && (
            <NursingVitalsScreen
              embedded
              wardName={wardName}
              preselectedIpid={selectedIpid}
            />
          )}
          {canMar && resolvedTab === 'mar' && (
            <MedicationMarScreen
              embedded
              wardName={wardName}
              preselectedIpid={selectedIpid}
            />
          )}
          {canCare && resolvedTab === 'tasks' && (
            <NursingCarePlansTasksScreen
              embedded
              wardName={wardName}
              preselectedIpid={selectedIpid}
            />
          )}
          {canCare && resolvedTab === 'diet-services' && (
            <IpDietServicesScreen
              embedded
              nursingMode
              wardName={wardName}
              preselectedIpid={selectedIpid}
            />
          )}
          {canCare && resolvedTab === 'notes-lines' && (
            <NursingNotesLinesScreen
              embedded
              wardName={wardName}
              preselectedIpid={selectedIpid}
            />
          )}
          {canBloodRequest && resolvedTab === 'blood-request' && (
            <NursingBloodRequestScreen
              embedded
              canEdit={canBloodEdit}
              wardName={wardName}
              preselectedIpid={selectedIpid}
            />
          )}
          {canTransfusionMonitor && resolvedTab === 'transfusion' && (
            <NursingTransfusionMonitorScreen
              embedded
              canEdit={canTransfusionEdit}
              preselectedIpid={selectedIpid}
            />
          )}
          {canCare && resolvedTab === 'discharge-clearance' && (
            <NursingDischargeClearanceScreen
              embedded
              wardName={wardName}
              preselectedIpid={selectedIpid}
            />
          )}
        </>
      )}
    </div>
  );
}
