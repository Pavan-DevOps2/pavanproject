import React, { useEffect, useState } from 'react';
import { ClipboardCheck, HeartPulse, LayoutDashboard } from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import { getIpBedStatus } from './api';
import NurseDashboardScreen from './NurseDashboardScreen';
import NursingPatientChartScreen, { NURSING_PATIENT_TABS } from './NursingPatientChartScreen';
import ShiftHandoverScreen from './ShiftHandoverScreen';

export default function NursingModule() {
  const { hasAnyPermission } = useAuth();
  const canDashboard = hasAnyPermission(
    'NURSING_VIEW',
    'NURSING_CARE',
    'NURSING_MAR',
    'NURSING_REPORTS'
  );
  const canCare = hasAnyPermission('NURSING_CARE', 'NURSING_VIEW');
  const canMar = hasAnyPermission('NURSING_MAR', 'NURSING_VIEW');
  const canHandover = hasAnyPermission('NURSING_REPORTS', 'NURSING_CARE', 'NURSING_VIEW');
  const canBloodRequest = hasAnyPermission(
    'NURSING_CARE',
    'NURSING_VIEW',
    'BB_CROSSMATCH_ISSUE',
    'BB_TRANSFUSION_NURSE',
    'BB_VIEW'
  );
  const canTransfusionMonitor = hasAnyPermission(
    'NURSING_CARE',
    'NURSING_VIEW',
    'BB_TRANSFUSION_NURSE',
    'BB_CROSSMATCH_ISSUE',
    'BB_VIEW'
  );

  const canPatientChart = canCare || canMar || canBloodRequest || canTransfusionMonitor;

  const firstAllowedPatientTab = () => {
    if (canCare) return 'rounds';
    if (canMar) return 'mar';
    if (canBloodRequest) return 'blood-request';
    if (canTransfusionMonitor) return 'transfusion';
    return 'rounds';
  };

  const firstAllowed = () => {
    if (canDashboard) return 'dashboard';
    if (canPatientChart) return 'patient-chart';
    if (canHandover) return 'handover';
    return '';
  };

  const [tab, setTab] = usePersistedTab(
    'hms_nursing_tab',
    firstAllowed,
    ['dashboard', 'patient-chart', 'handover']
  );
  const [patientTab, setPatientTab] = usePersistedTab(
    'hms_nursing_patient_tab',
    firstAllowedPatientTab,
    NURSING_PATIENT_TABS
  );
  const [wardName, setWardName] = useState('');
  const [wards, setWards] = useState([]);
  const [selectedIpid, setSelectedIpid] = useState('');

  useEffect(() => {
    getIpBedStatus({})
      .then(({ data }) => setWards(data?.wards || []))
      .catch(() => setWards([]));
  }, []);

  useEffect(() => {
    const allowedMap = {
      dashboard: canDashboard,
      'patient-chart': canPatientChart,
      handover: canHandover
    };
    if (!allowedMap[tab]) {
      setTab(firstAllowed());
    }
  }, [canDashboard, canPatientChart, canHandover]);

  const jumpToPatientTab = (nextTab, ipid) => {
    setSelectedIpid(ipid || '');
    if (NURSING_PATIENT_TABS.includes(nextTab)) {
      setPatientTab(nextTab);
      setTab('patient-chart');
    } else {
      setTab(nextTab);
    }
  };

  return (
    <div>
      <div className="tabs">
        {canDashboard && (
          <button
            type="button"
            className={tab === 'dashboard' ? 'selected' : ''}
            onClick={() => setTab('dashboard')}
          >
            <LayoutDashboard size={16} /> Nurse Dashboard
          </button>
        )}
        {canPatientChart && (
          <button
            type="button"
            className={tab === 'patient-chart' ? 'selected' : ''}
            onClick={() => setTab('patient-chart')}
          >
            <HeartPulse size={16} /> Nursing Patient Chart
          </button>
        )}
        {canHandover && (
          <button
            type="button"
            className={tab === 'handover' ? 'selected' : ''}
            onClick={() => setTab('handover')}
          >
            <ClipboardCheck size={16} /> Handover &amp; Shift Reports
          </button>
        )}
      </div>

      {canDashboard && tab === 'dashboard' && (
        <NurseDashboardScreen
          wardName={wardName}
          wards={wards}
          onWardChange={setWardName}
          onJumpToPatientTab={jumpToPatientTab}
        />
      )}
      {canPatientChart && tab === 'patient-chart' && (
        <NursingPatientChartScreen
          wardName={wardName}
          selectedIpid={selectedIpid}
          onSelectPatient={setSelectedIpid}
          patientTab={patientTab}
          onPatientTabChange={setPatientTab}
        />
      )}
      {canHandover && tab === 'handover' && (
        <ShiftHandoverScreen wardName={wardName} wards={wards} />
      )}
    </div>
  );
}
