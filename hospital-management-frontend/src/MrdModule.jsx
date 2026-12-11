import React, { useEffect, useRef } from 'react';
import { Archive, ArrowLeftRight, BarChart3, LayoutDashboard, Package, Settings, ShieldAlert, Tag } from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import { scrollElementIntoView } from './opUtils';
import DeptStoreIndentTab from './DeptStoreIndentTab';
import MrdCodingScreen from './MrdCodingScreen';
import MrdDashboardScreen from './MrdDashboardScreen';
import MrdFileMovementScreen from './MrdFileMovementScreen';
import MrdFileTrackingScreen from './MrdFileTrackingScreen';
import MrdMastersScreen from './MrdMastersScreen';
import MrdReportsScreen from './MrdReportsScreen';
import MrdStatutoryScreen from './MrdStatutoryScreen';

export default function MrdModule() {
  const { hasAnyPermission, hasPermission } = useAuth();

  const canDashboard = hasAnyPermission('MRD_VIEW', 'MRD_FILES', 'MRD_CODING', 'MRD_STATUTORY', 'MRD_REPORTS');
  const canFiles = hasAnyPermission('MRD_FILES', 'MRD_VIEW');
  const canCoding = hasAnyPermission('MRD_CODING', 'MRD_VIEW');
  const canStatutory = hasAnyPermission('MRD_STATUTORY', 'MRD_VIEW');
  const canStore = hasAnyPermission('MRD_VIEW', 'MRD_FILES', 'MRD_MASTERS', 'STORE_INDENT');
  const canReports = hasAnyPermission('MRD_REPORTS', 'MRD_VIEW');
  const canMasters = hasPermission('MRD_MASTERS');

  const firstAllowed = () => {
    if (canDashboard) return 'dashboard';
    if (canFiles) return 'files';
    if (canFiles) return 'movement';
    if (canCoding) return 'coding';
    if (canStatutory) return 'statutory';
    if (canStore) return 'store';
    if (canReports) return 'reports';
    if (canMasters) return 'masters';
    return '';
  };

  const [tab, setTab] = usePersistedTab(
    'hms_mrd_tab',
    firstAllowed,
    ['dashboard', 'files', 'movement', 'coding', 'statutory', 'store', 'reports', 'masters']
  );

  useEffect(() => {
    const allowed = {
      dashboard: canDashboard,
      files: canFiles,
      movement: canFiles,
      coding: canCoding,
      statutory: canStatutory,
      store: canStore,
      reports: canReports,
      masters: canMasters
    };
    if (!allowed[tab]) setTab(firstAllowed());
  }, [canDashboard, canFiles, canCoding, canStatutory, canStore, canReports, canMasters]);

  const moduleTopRef = useRef(null);

  const selectTab = nextTab => {
    setTab(nextTab);
    requestAnimationFrame(() => {
      if (moduleTopRef.current) {
        scrollElementIntoView(moduleTopRef.current, 'start');
      }
    });
  };

  return (
    <div ref={moduleTopRef}>
      <div className="tabs">
        {canDashboard && (
          <button type="button" className={tab === 'dashboard' ? 'selected' : ''} onClick={() => selectTab('dashboard')}>
            <LayoutDashboard size={16} /> Dashboard
          </button>
        )}
        {canFiles && (
          <button type="button" className={tab === 'files' ? 'selected' : ''} onClick={() => selectTab('files')}>
            <Archive size={16} /> Case Files &amp; Audit
          </button>
        )}
        {canFiles && (
          <button type="button" className={tab === 'movement' ? 'selected' : ''} onClick={() => selectTab('movement')}>
            <ArrowLeftRight size={16} /> Case Sheet Movement
          </button>
        )}
        {canCoding && (
          <button type="button" className={tab === 'coding' ? 'selected' : ''} onClick={() => selectTab('coding')}>
            <Tag size={16} /> ICD-10 Coding
          </button>
        )}
        {canStatutory && (
          <button type="button" className={tab === 'statutory' ? 'selected' : ''} onClick={() => selectTab('statutory')}>
            <ShieldAlert size={16} /> MLC / Birth / Death / ROI
          </button>
        )}
        {canStore && (
          <button type="button" className={tab === 'store' ? 'selected' : ''} onClick={() => selectTab('store')}>
            <Package size={16} /> Central Store Indents
          </button>
        )}
        {canReports && (
          <button type="button" className={tab === 'reports' ? 'selected' : ''} onClick={() => selectTab('reports')}>
            <BarChart3 size={16} /> MRD Analytics
          </button>
        )}
        {canMasters && (
          <button type="button" className={tab === 'masters' ? 'selected' : ''} onClick={() => selectTab('masters')}>
            <Settings size={16} /> MRD Masters
          </button>
        )}
      </div>

      {canDashboard && tab === 'dashboard' && <MrdDashboardScreen onNavigateTab={selectTab} />}
      {canFiles && tab === 'files' && <MrdFileTrackingScreen />}
      {canFiles && tab === 'movement' && <MrdFileMovementScreen />}
      {canCoding && tab === 'coding' && <MrdCodingScreen />}
      {canStatutory && tab === 'statutory' && <MrdStatutoryScreen />}
      {canStore && tab === 'store' && (
        <DeptStoreIndentTab departmentType="MRD" sourceModule="MRD" allowPharmacy={false} allowCentral={true} />
      )}
      {canReports && tab === 'reports' && <MrdReportsScreen />}
      {canMasters && tab === 'masters' && <MrdMastersScreen />}
    </div>
  );
}
