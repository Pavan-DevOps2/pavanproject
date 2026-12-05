import React, { useEffect, useState } from 'react';
import { Activity, ClipboardCheck, HeartHandshake, LayoutDashboard, Pill } from 'lucide-react';
import { useAuth } from './AuthContext';
import { getIpBedStatus } from './api';
import MedicationMarScreen from './MedicationMarScreen';
import NurseDashboardScreen from './NurseDashboardScreen';
import NursingCarePlansTasksScreen from './NursingCarePlansTasksScreen';
import NursingVitalsScreen from './NursingVitalsScreen';
import ShiftHandoverScreen from './ShiftHandoverScreen';

export default function NursingModule() {
  const { hasAnyPermission, hasPermission } = useAuth();
  const canDashboard = hasAnyPermission(
    'NURSING_VIEW',
    'NURSING_CARE',
    'NURSING_MAR',
    'NURSING_REPORTS'
  );
  const canCare = hasAnyPermission('NURSING_CARE', 'NURSING_VIEW');
  const canMar = hasAnyPermission('NURSING_MAR', 'NURSING_VIEW');
  const canHandover = hasAnyPermission('NURSING_REPORTS', 'NURSING_CARE', 'NURSING_VIEW');

  const firstAllowed = () => {
    if (canDashboard) return 'dashboard';
    if (canCare) return 'tasks';
    if (canMar) return 'mar';
    if (canCare) return 'vitals';
    if (canHandover) return 'handover';
    return '';
  };

  const [tab, setTab] = useState(firstAllowed);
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
      tasks: canCare,
      mar: canMar,
      vitals: canCare,
      handover: canHandover
    };
    if (!allowedMap[tab]) {
      setTab(firstAllowed());
    }
  }, [canDashboard, canCare, canMar, canHandover]);

  const jumpToPatientTab = (nextTab, ipid) => {
    setSelectedIpid(ipid);
    setTab(nextTab);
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
        {canCare && (
          <button
            type="button"
            className={tab === 'tasks' ? 'selected' : ''}
            onClick={() => setTab('tasks')}
          >
            <HeartHandshake size={16} /> Care Plans &amp; Tasks
          </button>
        )}
        {canMar && (
          <button
            type="button"
            className={tab === 'mar' ? 'selected' : ''}
            onClick={() => setTab('mar')}
          >
            <Pill size={16} /> Medication MAR
          </button>
        )}
        {canCare && (
          <button
            type="button"
            className={tab === 'vitals' ? 'selected' : ''}
            onClick={() => setTab('vitals')}
          >
            <Activity size={16} /> Vitals Monitoring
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
      {canCare && tab === 'tasks' && (
        <NursingCarePlansTasksScreen wardName={wardName} preselectedIpid={selectedIpid} />
      )}
      {canMar && tab === 'mar' && (
        <MedicationMarScreen wardName={wardName} preselectedIpid={selectedIpid} />
      )}
      {canCare && tab === 'vitals' && (
        <NursingVitalsScreen wardName={wardName} preselectedIpid={selectedIpid} />
      )}
      {canHandover && tab === 'handover' && (
        <ShiftHandoverScreen wardName={wardName} wards={wards} />
      )}
    </div>
  );
}
