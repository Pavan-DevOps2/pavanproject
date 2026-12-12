import React, { useEffect, useRef } from 'react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import { scrollElementIntoView } from './opUtils';
import PharmacyDashboardScreen from './PharmacyDashboardScreen';
import PharmacyDispenseScreen from './PharmacyDispenseScreen';
import PharmacyIpIssueScreen from './PharmacyIpIssueScreen';
import PharmacyMasterScreen from './PharmacyMasterScreen';
import PharmacyProcurementScreen from './PharmacyProcurementScreen';
import PharmacyReportsScreen from './PharmacyReportsScreen';
import PharmacyStoreScreen from './PharmacyStoreScreen';

export default function PharmacyModule() {
  const { hasPermission, hasAnyPermission } = useAuth();

  const canDashboard = hasAnyPermission(
    'PHARMACY_MASTER',
    'PHARMACY_STOCK',
    'PHARMACY_DISPENSE',
    'PHARMACY_REPORTS'
  );
  const canDispense = hasAnyPermission('PHARMACY_DISPENSE', 'PHARMACY_REPORTS');
  const canIp = hasAnyPermission('PHARMACY_DISPENSE', 'PHARMACY_REPORTS');
  const canProcurement = hasAnyPermission('PHARMACY_STOCK', 'PHARMACY_MASTER', 'PHARMACY_REPORTS');
  const canStock = hasAnyPermission('PHARMACY_STOCK', 'PHARMACY_MASTER', 'PHARMACY_DISPENSE', 'PHARMACY_REPORTS');
  const canIndents = hasAnyPermission('PHARMACY_STOCK', 'PHARMACY_MASTER', 'PHARMACY_DISPENSE', 'PHARMACY_REPORTS');
  const canPar = hasAnyPermission('PHARMACY_STOCK', 'PHARMACY_MASTER', 'PHARMACY_REPORTS');
  const canMaster = hasAnyPermission(
    'PHARMACY_MASTER',
    'PHARMACY_STOCK',
    'PHARMACY_DISPENSE',
    'PHARMACY_REPORTS'
  );
  const canReports = hasAnyPermission('PHARMACY_REPORTS', 'PHARMACY_DISPENSE', 'PHARMACY_STOCK', 'PHARMACY_MASTER');

  const firstAllowed = () => {
    if (canDashboard) return 'dashboard';
    if (canDispense) return 'dispense';
    if (canIp) return 'ip';
    if (canProcurement) return 'procurement';
    if (canStock) return 'stock';
    if (canIndents) return 'indents';
    if (canPar) return 'par';
    if (canMaster) return 'masters';
    if (canReports) return 'reports';
    return '';
  };

  const [subTab, setSubTab] = usePersistedTab(
    'hms_pharmacy_tab',
    firstAllowed,
    ['dashboard', 'dispense', 'ip', 'procurement', 'stock', 'indents', 'par', 'masters', 'reports']
  );

  const moduleTopRef = useRef(null);
  const selectTab = nextTab => {
    setSubTab(nextTab);
    scrollElementIntoView(moduleTopRef.current, 'start');
  };

  const tabTitles = {
    dashboard: 'Central Pharmacy Dashboard',
    dispense: 'OP Pharmacy Billing',
    ip: 'IP Pharmacy Billing & Advance',
    procurement: 'Purchase & GRN',
    stock: 'Total & Sub-Store Stock',
    indents: 'Dept Indents & FEFO',
    par: 'Par Levels & Locations',
    masters: hasPermission('PHARMACY_MASTER') ? 'Medicine & Supplier Masters' : 'Medicine Catalogue',
    reports: 'Pharmacy Reports'
  };

  useEffect(() => {
    const allowed = {
      dashboard: canDashboard,
      dispense: canDispense,
      ip: canIp,
      procurement: canProcurement,
      stock: canStock,
      indents: canIndents,
      par: canPar,
      masters: canMaster,
      reports: canReports
    };
    if (!allowed[subTab]) {
      setSubTab(firstAllowed());
    }
  }, [canDashboard, canDispense, canIp, canProcurement, canStock, canIndents, canPar, canMaster, canReports]);

  return (
    <div ref={moduleTopRef}>
      <div className="phm-mod-header">
        <div>
          <div className="eyebrow">CENTRAL PHARMACY &amp; INVENTORY CONTROL</div>
          <h1>{tabTitles[subTab] || 'Central Pharmacy & Inventory Control'}</h1>
        </div>
      </div>

      <div className="tabs phm-mod-tabs">
        {canDashboard && (
          <button
            type="button"
            className={subTab === 'dashboard' ? 'selected' : ''}
            onClick={() => selectTab('dashboard')}
          >
            Dashboard
          </button>
        )}
        {canDispense && (
          <button
            type="button"
            className={subTab === 'dispense' ? 'selected' : ''}
            onClick={() => selectTab('dispense')}
          >
            OP Pharmacy
          </button>
        )}
        {canIp && (
          <button
            type="button"
            className={subTab === 'ip' ? 'selected' : ''}
            onClick={() => selectTab('ip')}
          >
            IP Billing &amp; Advance
          </button>
        )}
        {canProcurement && (
          <button
            type="button"
            className={subTab === 'procurement' ? 'selected' : ''}
            onClick={() => selectTab('procurement')}
          >
            Purchase &amp; GRN
          </button>
        )}
        {canStock && (
          <button
            type="button"
            className={subTab === 'stock' ? 'selected' : ''}
            onClick={() => selectTab('stock')}
          >
            Stock
          </button>
        )}
        {canIndents && (
          <button
            type="button"
            className={subTab === 'indents' ? 'selected' : ''}
            onClick={() => selectTab('indents')}
          >
            Dept Indents
          </button>
        )}
        {canPar && (
          <button
            type="button"
            className={subTab === 'par' ? 'selected' : ''}
            onClick={() => selectTab('par')}
          >
            Par Levels
          </button>
        )}
        {canMaster && (
          <button
            type="button"
            className={subTab === 'masters' ? 'selected' : ''}
            onClick={() => selectTab('masters')}
          >
            Masters
          </button>
        )}
        {canReports && (
          <button
            type="button"
            className={subTab === 'reports' ? 'selected' : ''}
            onClick={() => selectTab('reports')}
          >
            Reports
          </button>
        )}
      </div>

      {subTab === 'dashboard' && canDashboard && (
        <PharmacyDashboardScreen onNavigateTab={selectTab} />
      )}
      {subTab === 'dispense' && canDispense && <PharmacyDispenseScreen />}
      {subTab === 'ip' && canIp && <PharmacyIpIssueScreen />}
      {subTab === 'procurement' && canProcurement && <PharmacyProcurementScreen />}
      {subTab === 'stock' && canStock && <PharmacyStoreScreen section="stock" />}
      {subTab === 'indents' && canIndents && <PharmacyStoreScreen section="indents" />}
      {subTab === 'par' && canPar && <PharmacyStoreScreen section="par" />}
      {subTab === 'masters' && canMaster && <PharmacyMasterScreen />}
      {subTab === 'reports' && canReports && <PharmacyReportsScreen />}
    </div>
  );
}
