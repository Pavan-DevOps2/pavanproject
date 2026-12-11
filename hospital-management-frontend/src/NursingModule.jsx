import React, { useEffect, useRef, useState } from 'react';
import { ClipboardCheck, HeartPulse, LayoutDashboard, Package } from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import { getIpBedStatus } from './api';
import { scrollElementIntoView } from './opUtils';
import NurseDashboardScreen from './NurseDashboardScreen';
import NursingPatientChartScreen, { NURSING_PATIENT_TABS } from './NursingPatientChartScreen';
import ShiftHandoverScreen from './ShiftHandoverScreen';
import NursingWardStoreTab from './NursingWardStoreTab';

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
  const canWardStore = hasAnyPermission('STORE_INDENT', 'STORE_VIEW', 'NURSING_CARE', 'NURSING_VIEW');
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
    ['dashboard', 'patient-chart', 'handover', 'ward-store']
  );
  const [patientTab, setPatientTab] = usePersistedTab(
    'hms_nursing_patient_tab',
    firstAllowedPatientTab,
    NURSING_PATIENT_TABS
  );
  const [wardName, setWardName] = useState('');
  const [wards, setWards] = useState([]);
  const [selectedIpid, setSelectedIpid] = useState('');
  const moduleTopRef = useRef(null);

  const selectTab = nextTab => {
    setTab(nextTab);
    scrollElementIntoView(moduleTopRef.current, 'start');
  };

  useEffect(() => {
    getIpBedStatus({})
      .then(({ data }) => setWards(data?.wards || []))
      .catch(() => setWards([]));
  }, []);

  useEffect(() => {
    const allowedMap = {
      dashboard: canDashboard,
      'patient-chart': canPatientChart,
      handover: canHandover,
      'ward-store': canWardStore
    };
    if (!allowedMap[tab]) {
      setTab(firstAllowed());
    }
  }, [canDashboard, canPatientChart, canHandover, canWardStore]);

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
    <div ref={moduleTopRef}>
      <div className="tabs">
        {canDashboard && (
          <button
            type="button"
            className={tab === 'dashboard' ? 'selected' : ''}
            onClick={() => selectTab('dashboard')}
          >
            <LayoutDashboard size={16} /> Nurse Dashboard
          </button>
        )}
        {canPatientChart && (
          <button
            type="button"
            className={tab === 'patient-chart' ? 'selected' : ''}
            onClick={() => selectTab('patient-chart')}
          >
            <HeartPulse size={16} /> Nursing Patient Chart
          </button>
        )}
        {canHandover && (
          <button
            type="button"
            className={tab === 'handover' ? 'selected' : ''}
            onClick={() => selectTab('handover')}
          >
            <ClipboardCheck size={16} /> Handover &amp; Shift Reports
          </button>
        )}
        {canWardStore && (
          <button
            type="button"
            className={tab === 'ward-store' ? 'selected' : ''}
            onClick={() => selectTab('ward-store')}
          >
            <Package size={16} /> Ward Stock &amp; Indent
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
      {canWardStore && tab === 'ward-store' && (
        <NursingWardStoreTab wardName={wardName} />
      )}
    </div>
  );
}
