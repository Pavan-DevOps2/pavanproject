import React, { Component, useEffect, useRef, useState } from 'react';
import { BarChart3, CalendarPlus, ClipboardList, LayoutDashboard, Package, Settings } from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import { scrollElementIntoView } from './opUtils';
import DeptStoreIndentTab from './DeptStoreIndentTab';
import OtBookingScreen from './OtBookingScreen';
import OtCaseWorkbenchScreen from './OtCaseWorkbenchScreen';
import OtDashboardScreen from './OtDashboardScreen';
import OtMastersScreen from './OtMastersScreen';
import OtReportsScreen from './OtReportsScreen';

class OtErrorBoundary extends Component {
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
            <span>
              OT screen error: {this.state.error?.message || 'Unexpected rendering error'}
            </span>
          </div>
          <button
            type="button"
            className="btn primary btn-sm"
            onClick={() => {
              this.setState({ error: null });
              if (this.props.onReset) this.props.onReset();
            }}
          >
            Reset OT View
          </button>
        </div>
      );
    }
    return this.props.children;
  }
}

export default function OtModule() {
  const { hasAnyPermission, hasPermission } = useAuth();

  const canDashboard = hasAnyPermission(
    'OT_VIEW',
    'OT_SCHEDULE',
    'OT_PREOP_PAC',
    'OT_INTRAOP_NURSE',
    'OT_SURGEON_NOTES',
    'OT_ANESTHESIA',
    'OT_REPORTS'
  );
  const canBooking = hasAnyPermission('OT_SCHEDULE', 'OT_VIEW', 'DOCTOR_WORKBENCH', 'DOCTOR_ORDERS');
  const canWorkbench = hasAnyPermission(
    'OT_PREOP_PAC',
    'OT_INTRAOP_NURSE',
    'OT_SURGEON_NOTES',
    'OT_ANESTHESIA',
    'OT_SCHEDULE',
    'OT_VIEW',
    'NURSING_CARE'
  );
  const canReports = hasAnyPermission('OT_REPORTS', 'OT_VIEW');
  const canStore = hasAnyPermission('OT_VIEW', 'OT_INTRAOP_NURSE', 'OT_PREOP_PAC', 'OT_ANESTHESIA', 'OT_MASTERS', 'STORE_INDENT');
  const canMasters = hasPermission('OT_MASTERS');

  const firstAllowed = () => {
    if (canDashboard) return 'dashboard';
    if (canBooking) return 'booking';
    if (canWorkbench) return 'workbench';
    if (canStore) return 'store';
    if (canReports) return 'reports';
    if (canMasters) return 'masters';
    return '';
  };

  const [tab, setTab] = usePersistedTab(
    'hms_ot_tab',
    firstAllowed,
    ['dashboard', 'booking', 'workbench', 'store', 'reports', 'masters']
  );
  const [jumpCaseId, setJumpCaseId] = useState(null);
  const moduleTopRef = useRef(null);

  const selectTab = nextTab => {
    setTab(nextTab);
    scrollElementIntoView(moduleTopRef.current, 'start');
  };

  useEffect(() => {
    const allowed = {
      dashboard: canDashboard,
      booking: canBooking,
      workbench: canWorkbench,
      store: canStore,
      reports: canReports,
      masters: canMasters
    };
    if (!allowed[tab]) setTab(firstAllowed());
  }, [canDashboard, canBooking, canWorkbench, canStore, canReports, canMasters]);

  const openCaseWorkbench = caseId => {
    setJumpCaseId(caseId);
    setTab('workbench');
    scrollElementIntoView(moduleTopRef.current, 'start');
  };

  return (
    <div ref={moduleTopRef}>
      <div className="tabs">
        {canDashboard && (
          <button type="button" className={tab === 'dashboard' ? 'selected' : ''} onClick={() => selectTab('dashboard')}>
            <LayoutDashboard size={16} /> Live Board &amp; Schedule
          </button>
        )}
        {canBooking && (
          <button type="button" className={tab === 'booking' ? 'selected' : ''} onClick={() => selectTab('booking')}>
            <CalendarPlus size={16} /> Booking &amp; Queue
          </button>
        )}
        {canWorkbench && (
          <button type="button" className={tab === 'workbench' ? 'selected' : ''} onClick={() => selectTab('workbench')}>
            <ClipboardList size={16} /> OT Clinical Workbench
          </button>
        )}
        {canStore && (
          <button type="button" className={tab === 'store' ? 'selected' : ''} onClick={() => selectTab('store')}>
            <Package size={16} /> OT Store &amp; Indents
          </button>
        )}
        {canReports && (
          <button type="button" className={tab === 'reports' ? 'selected' : ''} onClick={() => selectTab('reports')}>
            <BarChart3 size={16} /> OT Reports &amp; NABH
          </button>
        )}
        {canMasters && (
          <button type="button" className={tab === 'masters' ? 'selected' : ''} onClick={() => selectTab('masters')}>
            <Settings size={16} /> OT Masters
          </button>
        )}
      </div>

      <OtErrorBoundary key={tab} onReset={() => setTab(firstAllowed())}>
        {canDashboard && tab === 'dashboard' && (
          <OtDashboardScreen
            onOpenCase={canWorkbench ? openCaseWorkbench : null}
            onGoBooking={canBooking ? () => selectTab('booking') : null}
          />
        )}
        {canBooking && tab === 'booking' && (
          <OtBookingScreen onOpenCase={canWorkbench ? openCaseWorkbench : null} />
        )}
        {canWorkbench && tab === 'workbench' && (
          <OtCaseWorkbenchScreen initialCaseId={jumpCaseId} />
        )}
        {canStore && tab === 'store' && (
          <DeptStoreIndentTab departmentType="OT" sourceModule="OT" allowPharmacy={true} allowCentral={true} />
        )}
        {canReports && tab === 'reports' && (
          <OtReportsScreen onOpenCase={canWorkbench ? openCaseWorkbench : null} />
        )}
        {canMasters && tab === 'masters' && <OtMastersScreen />}
      </OtErrorBoundary>
    </div>
  );
}
