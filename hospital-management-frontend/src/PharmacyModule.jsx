import React, { useEffect, useRef } from 'react';
import {
  Activity,
  ArrowRightLeft,
  BarChart3,
  BedDouble,
  ClipboardList,
  LayoutDashboard,
  Package,
  PackagePlus,
  ShoppingBag
} from 'lucide-react';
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
      <div className="tabs" style={{ flexWrap: 'wrap' }}>
        {canDashboard && (
          <button
            type="button"
            className={subTab === 'dashboard' ? 'selected' : ''}
            onClick={() => selectTab('dashboard')}
          >
            <LayoutDashboard size={16} /> Dashboard
          </button>
        )}
        {canDispense && (
          <button
            type="button"
            className={subTab === 'dispense' ? 'selected' : ''}
            onClick={() => selectTab('dispense')}
          >
            <ShoppingBag size={16} /> OP Pharmacy Billing
          </button>
        )}
        {canIp && (
          <button
            type="button"
            className={subTab === 'ip' ? 'selected' : ''}
            onClick={() => selectTab('ip')}
          >
            <BedDouble size={16} /> IP Pharmacy Billing &amp; Advance
          </button>
        )}
        {canProcurement && (
          <button
            type="button"
            className={subTab === 'procurement' ? 'selected' : ''}
            onClick={() => selectTab('procurement')}
          >
            <PackagePlus size={16} /> Purchase &amp; GRN
          </button>
        )}
        {canStock && (
          <button
            type="button"
            className={subTab === 'stock' ? 'selected' : ''}
            onClick={() => selectTab('stock')}
          >
            <Package size={16} /> Total &amp; Sub-Store Stock
          </button>
        )}
        {canIndents && (
          <button
            type="button"
            className={subTab === 'indents' ? 'selected' : ''}
            onClick={() => selectTab('indents')}
          >
            <ArrowRightLeft size={16} /> Dept Indents &amp; FEFO
          </button>
        )}
        {canPar && (
          <button
            type="button"
            className={subTab === 'par' ? 'selected' : ''}
            onClick={() => selectTab('par')}
          >
            <Activity size={16} /> Par Levels &amp; Locations
          </button>
        )}
        {canMaster && (
          <button
            type="button"
            className={subTab === 'masters' ? 'selected' : ''}
            onClick={() => selectTab('masters')}
          >
            <ClipboardList size={16} />{' '}
            {hasPermission('PHARMACY_MASTER') ? 'Medicine & Supplier Masters' : 'Medicine Catalogue'}
          </button>
        )}
        {canReports && (
          <button
            type="button"
            className={subTab === 'reports' ? 'selected' : ''}
            onClick={() => selectTab('reports')}
          >
            <BarChart3 size={16} /> Pharmacy Reports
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
