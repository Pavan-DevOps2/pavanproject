import React, { Component, useEffect, useRef } from 'react';
import {
  Activity,
  ArrowRightLeft,
  BarChart3,
  LayoutDashboard,
  Package,
  PackagePlus,
  Settings
} from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import { scrollElementIntoView } from './opUtils';
import CentralStoreDashboardScreen from './CentralStoreDashboardScreen';
import CentralStoreStockScreen from './CentralStoreStockScreen';
import CentralStoreIndentsScreen from './CentralStoreIndentsScreen';
import CentralStoreProcurementScreen from './CentralStoreProcurementScreen';
import CentralStoreParConsumptionScreen from './CentralStoreParConsumptionScreen';
import { CentralStoreMastersScreen, CentralStoreReportsScreen } from './CentralStoreMastersReportsScreen';

class StoreErrorBoundary extends Component {
  constructor(props) {
    super(props);
    this.state = { error: null };
  }
  static getDerivedStateFromError(error) {
    return { error };
  }
  render() {
    if (this.state.error) {
      return (
        <div className="card form-card">
          <div className="notice error" style={{ marginBottom: 12 }}>
            Central Store error: {this.state.error?.message || 'Unexpected rendering error'}
          </div>
          <button
            type="button"
            className="btn primary btn-sm"
            onClick={() => {
              this.setState({ error: null });
              this.props.onReset?.();
            }}
          >
            Reset Central Store View
          </button>
        </div>
      );
    }
    return this.props.children;
  }
}

export default function CentralStoreModule() {
  const { hasAnyPermission, hasPermission } = useAuth();

  const canDashboard = hasAnyPermission(
    'STORE_VIEW', 'STORE_MASTER', 'STORE_PROCUREMENT', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS'
  );
  const canStock = hasAnyPermission(
    'STORE_VIEW', 'STORE_MASTER', 'STORE_PROCUREMENT', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_REPORTS'
  );
  const canIndents = hasAnyPermission('STORE_ISSUE', 'STORE_INDENT', 'STORE_VIEW');
  const canProcurement = hasAnyPermission('STORE_PROCUREMENT', 'STORE_VIEW', 'STORE_MASTER');
  const canPar = hasAnyPermission('STORE_MASTER', 'STORE_ISSUE', 'STORE_INDENT', 'STORE_VIEW');
  const canMasters = hasAnyPermission('STORE_MASTER', 'STORE_VIEW');
  const canReports = hasAnyPermission('STORE_REPORTS', 'STORE_VIEW', 'STORE_PROCUREMENT');

  const firstAllowed = () => {
    if (canDashboard) return 'dashboard';
    if (canStock) return 'stock';
    if (canIndents) return 'indents';
    if (canProcurement) return 'procurement';
    if (canPar) return 'par';
    if (canMasters) return 'masters';
    if (canReports) return 'reports';
    return '';
  };

  const [tab, setTab] = usePersistedTab(
    'hms_central_store_tab',
    firstAllowed,
    ['dashboard', 'stock', 'indents', 'procurement', 'par', 'masters', 'reports']
  );
  const moduleTopRef = useRef(null);
  const selectTab = nextTab => {
    setTab(nextTab);
    scrollElementIntoView(moduleTopRef.current, 'start');
  };

  useEffect(() => {
    const allowed = {
      dashboard: canDashboard,
      stock: canStock,
      indents: canIndents,
      procurement: canProcurement,
      par: canPar,
      masters: canMasters,
      reports: canReports
    };
    if (!allowed[tab]) {
      setTab(firstAllowed());
    }
  }, [canDashboard, canStock, canIndents, canProcurement, canPar, canMasters, canReports]);

  return (
    <div ref={moduleTopRef}>
      <div className="tabs" style={{ flexWrap: 'wrap' }}>
        {canDashboard && (
          <button type="button" className={tab === 'dashboard' ? 'selected' : ''} onClick={() => selectTab('dashboard')}>
            <LayoutDashboard size={16} /> Store Dashboard
          </button>
        )}
        {canStock && (
          <button type="button" className={tab === 'stock' ? 'selected' : ''} onClick={() => selectTab('stock')}>
            <Package size={16} /> Total &amp; Ward-Wise Stock
          </button>
        )}
        {canIndents && (
          <button type="button" className={tab === 'indents' ? 'selected' : ''} onClick={() => selectTab('indents')}>
            <ArrowRightLeft size={16} /> Indents &amp; FEFO Issues
          </button>
        )}
        {canProcurement && (
          <button type="button" className={tab === 'procurement' ? 'selected' : ''} onClick={() => selectTab('procurement')}>
            <PackagePlus size={16} /> Purchase &amp; GRN
          </button>
        )}
        {canPar && (
          <button type="button" className={tab === 'par' ? 'selected' : ''} onClick={() => selectTab('par')}>
            <Activity size={16} /> Ward &amp; Dept Par Levels
          </button>
        )}
        {canMasters && (
          <button type="button" className={tab === 'masters' ? 'selected' : ''} onClick={() => selectTab('masters')}>
            <Settings size={16} /> {hasPermission('STORE_MASTER') ? 'Store Masters' : 'Item Catalogue'}
          </button>
        )}
        {canReports && (
          <button type="button" className={tab === 'reports' ? 'selected' : ''} onClick={() => selectTab('reports')}>
            <BarChart3 size={16} /> Store Reports
          </button>
        )}
      </div>

      <StoreErrorBoundary key={tab} onReset={() => selectTab(firstAllowed())}>
        {tab === 'dashboard' && canDashboard && <CentralStoreDashboardScreen onNavigateTab={selectTab} />}
        {tab === 'stock' && canStock && <CentralStoreStockScreen />}
        {tab === 'indents' && canIndents && <CentralStoreIndentsScreen mode="central" />}
        {tab === 'procurement' && canProcurement && <CentralStoreProcurementScreen />}
        {tab === 'par' && canPar && <CentralStoreParConsumptionScreen />}
        {tab === 'masters' && canMasters && <CentralStoreMastersScreen />}
        {tab === 'reports' && canReports && <CentralStoreReportsScreen />}
      </StoreErrorBoundary>
    </div>
  );
}
