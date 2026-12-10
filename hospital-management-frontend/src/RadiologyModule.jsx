import React, { useEffect, useState } from 'react';
import { BarChart3, BedDouble, LayoutDashboard, Scan, Settings, UserCheck } from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import RadiologyDashboardScreen from './RadiologyDashboardScreen';
import RadiologyMastersScreen from './RadiologyMastersScreen';
import RadiologyReportsScreen from './RadiologyReportsScreen';
import RadiologyWorkbenchScreen from './RadiologyWorkbenchScreen';

export default function RadiologyModule() {
  const { hasAnyPermission, hasPermission } = useAuth();

  const canDashboard = hasAnyPermission('RAD_VIEW', 'RAD_WORKBENCH', 'RAD_VERIFY', 'RAD_REPORTS');
  const canWorkbench = hasAnyPermission('RAD_WORKBENCH', 'RAD_VERIFY', 'RAD_VIEW');
  const canReports = hasAnyPermission('RAD_REPORTS', 'RAD_VIEW', 'RAD_VERIFY');
  const canMasters = hasPermission('RAD_MASTERS');

  const firstAllowed = () => {
    if (canDashboard) return 'dashboard';
    if (canWorkbench) return 'op';
    if (canReports) return 'reports';
    if (canMasters) return 'masters';
    return '';
  };

  const [tab, setTab] = usePersistedTab(
    'hms_radiology_tab',
    firstAllowed,
    ['dashboard', 'op', 'ip', 'reports', 'masters']
  );
  const [jumpOrderId, setJumpOrderId] = useState(null);

  useEffect(() => {
    const allowed = {
      dashboard: canDashboard,
      op: canWorkbench,
      ip: canWorkbench,
      reports: canReports,
      masters: canMasters
    };
    if (!allowed[tab]) setTab(firstAllowed());
  }, [canDashboard, canWorkbench, canReports, canMasters]);

  const handleOpenFromDashboard = order => {
    setJumpOrderId(order.id);
    setTab(order.encounterType === 'IP' ? 'ip' : 'op');
  };

  return (
    <div>
      <div className="tabs">
        {canDashboard && (
          <button type="button" className={tab === 'dashboard' ? 'selected' : ''} onClick={() => setTab('dashboard')}>
            <LayoutDashboard size={16} /> Dashboard
          </button>
        )}
        {canWorkbench && (
          <>
            <button type="button" className={tab === 'op' ? 'selected' : ''} onClick={() => { setJumpOrderId(null); setTab('op'); }}>
              <UserCheck size={16} /> OP Radiology
            </button>
            <button type="button" className={tab === 'ip' ? 'selected' : ''} onClick={() => { setJumpOrderId(null); setTab('ip'); }}>
              <BedDouble size={16} /> IP Radiology
            </button>
          </>
        )}
        {canReports && (
          <button type="button" className={tab === 'reports' ? 'selected' : ''} onClick={() => setTab('reports')}>
            <BarChart3 size={16} /> Radiology Reports
          </button>
        )}
        {canMasters && (
          <button type="button" className={tab === 'masters' ? 'selected' : ''} onClick={() => setTab('masters')}>
            <Settings size={16} /> Radiology Masters
          </button>
        )}
      </div>

      {canDashboard && tab === 'dashboard' && (
        <RadiologyDashboardScreen onOpenOrder={canWorkbench ? handleOpenFromDashboard : null} />
      )}
      {canWorkbench && tab === 'op' && (
        <RadiologyWorkbenchScreen key="rad-op" encounterType="OP" initialOrderId={jumpOrderId} />
      )}
      {canWorkbench && tab === 'ip' && (
        <RadiologyWorkbenchScreen key="rad-ip" encounterType="IP" initialOrderId={jumpOrderId} />
      )}
      {canReports && tab === 'reports' && <RadiologyReportsScreen />}
      {canMasters && tab === 'masters' && <RadiologyMastersScreen />}
    </div>
  );
}
