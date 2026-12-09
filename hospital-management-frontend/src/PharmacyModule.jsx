import React, { useEffect } from 'react';
import {
  BarChart3,
  BedDouble,
  ClipboardList,
  LayoutDashboard,
  Package,
  ShoppingBag
} from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import PharmacyDashboardScreen from './PharmacyDashboardScreen';
import PharmacyDispenseScreen from './PharmacyDispenseScreen';
import PharmacyIpIssueScreen from './PharmacyIpIssueScreen';
import PharmacyMasterScreen from './PharmacyMasterScreen';
import PharmacyReportsScreen from './PharmacyReportsScreen';
import PharmacyStockScreen from './PharmacyStockScreen';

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
    ['dashboard', 'dispense', 'ip', 'stock', 'masters', 'reports']
  );

  useEffect(() => {
    const allowed = {
      dashboard: canDashboard,
      dispense: canDispense,
      ip: canIp,
      stock: canStock,
      masters: canMaster,
      reports: canReports
    };
    if (!allowed[subTab]) {
      setSubTab(firstAllowed());
    }
  }, [canDashboard, canDispense, canIp, canStock, canMaster, canReports]);

  return (
    <div>
      <div className="tabs">
        {canDashboard && (
          <button
            type="button"
            className={subTab === 'dashboard' ? 'selected' : ''}
            onClick={() => setSubTab('dashboard')}
          >
            <LayoutDashboard size={16} /> Dashboard
          </button>
        )}
        {canDispense && (
          <button
            type="button"
            className={subTab === 'dispense' ? 'selected' : ''}
            onClick={() => setSubTab('dispense')}
          >
            <ShoppingBag size={16} /> OP Pharmacy Billing
          </button>
        )}
        {canIp && (
          <button
            type="button"
            className={subTab === 'ip' ? 'selected' : ''}
            onClick={() => setSubTab('ip')}
          >
            <BedDouble size={16} /> IP Pharmacy Billing &amp; Advance
          </button>
        )}
        {canStock && (
          <button
            type="button"
            className={subTab === 'stock' ? 'selected' : ''}
            onClick={() => setSubTab('stock')}
          >
            <Package size={16} /> {hasPermission('PHARMACY_STOCK') ? 'GRN & Batch Stock' : 'Stock View'}
          </button>
        )}
        {canMaster && (
          <button
            type="button"
            className={subTab === 'masters' ? 'selected' : ''}
            onClick={() => setSubTab('masters')}
          >
            <ClipboardList size={16} />{' '}
            {hasPermission('PHARMACY_MASTER') ? 'Medicine & Supplier Masters' : 'Medicine Catalogue'}
          </button>
        )}
        {canReports && (
          <button
            type="button"
            className={subTab === 'reports' ? 'selected' : ''}
            onClick={() => setSubTab('reports')}
          >
            <BarChart3 size={16} /> Pharmacy Reports
          </button>
        )}
      </div>

      {subTab === 'dashboard' && canDashboard && (
        <PharmacyDashboardScreen onNavigateTab={setSubTab} />
      )}
      {subTab === 'dispense' && canDispense && <PharmacyDispenseScreen />}
      {subTab === 'ip' && canIp && <PharmacyIpIssueScreen />}
      {subTab === 'stock' && canStock && <PharmacyStockScreen />}
      {subTab === 'masters' && canMaster && <PharmacyMasterScreen />}
      {subTab === 'reports' && canReports && <PharmacyReportsScreen />}
    </div>
  );
}
