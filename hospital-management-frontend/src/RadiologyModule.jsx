import React, { useEffect, useRef, useState } from 'react';
import { BarChart3, BedDouble, LayoutDashboard, Package, Scan, Settings, UserCheck } from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import { scrollElementIntoView } from './opUtils';
import DeptStoreIndentTab from './DeptStoreIndentTab';
import RadiologyDashboardScreen from './RadiologyDashboardScreen';
import RadiologyMastersScreen from './RadiologyMastersScreen';
import RadiologyReportsScreen from './RadiologyReportsScreen';
import RadiologyWorkbenchScreen from './RadiologyWorkbenchScreen';

export default function RadiologyModule() {
  const { hasAnyPermission, hasPermission } = useAuth();

  const canDashboard = hasAnyPermission('RAD_VIEW', 'RAD_WORKBENCH', 'RAD_VERIFY', 'RAD_REPORTS');
  const canWorkbench = hasAnyPermission('RAD_WORKBENCH', 'RAD_VERIFY', 'RAD_VIEW');
  const canReports = hasAnyPermission('RAD_REPORTS', 'RAD_VIEW', 'RAD_VERIFY');
  const canStore = hasAnyPermission('RAD_VIEW', 'RAD_WORKBENCH', 'RAD_MASTERS', 'STORE_INDENT');
  const canMasters = hasPermission('RAD_MASTERS');

  const firstAllowed = () => {
    if (canDashboard) return 'dashboard';
    if (canWorkbench) return 'op';
    if (canStore) return 'store';
    if (canReports) return 'reports';
    if (canMasters) return 'masters';
    return '';
  };

  const [tab, setTab] = usePersistedTab(
    'hms_radiology_tab',
    firstAllowed,
    ['dashboard', 'op', 'ip', 'store', 'reports', 'masters']
  );
  const [jumpOrderId, setJumpOrderId] = useState(null);
  const moduleTopRef = useRef(null);

  const selectTab = nextTab => {
    setTab(nextTab);
    scrollElementIntoView(moduleTopRef.current, 'start');
  };

  useEffect(() => {
    const allowed = {
      dashboard: canDashboard,
      op: canWorkbench,
      ip: canWorkbench,
      store: canStore,
      reports: canReports,
      masters: canMasters
    };
    if (!allowed[tab]) setTab(firstAllowed());
  }, [canDashboard, canWorkbench, canStore, canReports, canMasters]);

  const handleOpenFromDashboard = order => {
    setJumpOrderId(order.id);
    setTab(order.encounterType === 'IP' ? 'ip' : 'op');
  };

  return (
    <div ref={moduleTopRef}>
      <div className="tabs">
        {canDashboard && (
          <button type="button" className={tab === 'dashboard' ? 'selected' : ''} onClick={() => selectTab('dashboard')}>
            <LayoutDashboard size={16} /> Dashboard
          </button>
        )}
        {canWorkbench && (
          <>
            <button type="button" className={tab === 'op' ? 'selected' : ''} onClick={() => { setJumpOrderId(null); selectTab('op'); }}>
              <UserCheck size={16} /> OP Radiology
            </button>
            <button type="button" className={tab === 'ip' ? 'selected' : ''} onClick={() => { setJumpOrderId(null); selectTab('ip'); }}>
              <BedDouble size={16} /> IP Radiology
            </button>
          </>
        )}
        {canStore && (
          <button type="button" className={tab === 'store' ? 'selected' : ''} onClick={() => selectTab('store')}>
            <Package size={16} /> Radiology Store &amp; Indents
          </button>
        )}
        {canReports && (
          <button type="button" className={tab === 'reports' ? 'selected' : ''} onClick={() => selectTab('reports')}>
            <BarChart3 size={16} /> Radiology Reports
          </button>
        )}
        {canMasters && (
          <button type="button" className={tab === 'masters' ? 'selected' : ''} onClick={() => selectTab('masters')}>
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
      {canStore && tab === 'store' && (
        <DeptStoreIndentTab departmentType="RADIOLOGY" sourceModule="RADIOLOGY" allowPharmacy={true} allowCentral={true} />
      )}
      {canReports && tab === 'reports' && <RadiologyReportsScreen />}
      {canMasters && tab === 'masters' && <RadiologyMastersScreen />}
    </div>
  );
}
