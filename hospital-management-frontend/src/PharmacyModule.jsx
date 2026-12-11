import React, { useEffect, useRef } from 'react';
import {
  BarChart3,
  BedDouble,
  Building2,
  ClipboardList,
  LayoutDashboard,
  Package,
  ShoppingBag
} from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import { scrollElementIntoView } from './opUtils';
import PharmacyDashboardScreen from './PharmacyDashboardScreen';
import PharmacyDispenseScreen from './PharmacyDispenseScreen';
import PharmacyIpIssueScreen from './PharmacyIpIssueScreen';
import PharmacyMasterScreen from './PharmacyMasterScreen';
import PharmacyReportsScreen from './PharmacyReportsScreen';
import PharmacyStockScreen from './PharmacyStockScreen';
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
  const canStock = hasAnyPermission('PHARMACY_STOCK', 'PHARMACY_DISPENSE', 'PHARMACY_REPORTS');
  const canMaster = hasAnyPermission(
    'PHARMACY_MASTER',
    'PHARMACY_STOCK',
    'PHARMACY_DISPENSE',
    'PHARMACY_REPORTS'
  );
  const canReports = hasAnyPermission('PHARMACY_REPORTS', 'PHARMACY_DISPENSE', 'PHARMACY_STOCK');

  const firstAllowed = () => {
    if (canDashboard) return 'dashboard';
    if (canDispense) return 'dispense';
    if (canIp) return 'ip';
    if (canStock) return 'stock';
    if (canMaster) return 'masters';
    if (canReports) return 'reports';
    return '';
  };

  const [subTab, setSubTab] = usePersistedTab(
    'hms_pharmacy_tab',
    firstAllowed,
    ['dashboard', 'dispense', 'ip', 'stock', 'store', 'masters', 'reports']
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
      stock: canStock,
      store: canStock,
      masters: canMaster,
      reports: canReports
    };
    if (!allowed[subTab]) {
      setSubTab(firstAllowed());
    }
  }, [canDashboard, canDispense, canIp, canStock, canMaster, canReports]);

  return (
    <div ref={moduleTopRef}>
      <div className="tabs">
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
        {canStock && (
          <>
            <button
              type="button"
              className={subTab === 'stock' ? 'selected' : ''}
              onClick={() => selectTab('stock')}
            >
              <Package size={16} /> {hasPermission('PHARMACY_STOCK') ? 'GRN & Counter Stock' : 'Stock View'}
            </button>
            <button
              type="button"
              className={subTab === 'store' ? 'selected' : ''}
              onClick={() => selectTab('store')}
            >
              <Building2 size={16} /> Pharmacy Store &amp; Sub-Stores
            </button>
          </>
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
      {subTab === 'stock' && canStock && <PharmacyStockScreen />}
      {subTab === 'store' && canStock && <PharmacyStoreScreen />}
      {subTab === 'masters' && canMaster && <PharmacyMasterScreen />}
      {subTab === 'reports' && canReports && <PharmacyReportsScreen />}
    </div>
  );
}
