import React, { Component, useEffect, useState } from 'react';
import { BarChart3, CalendarPlus, ClipboardList, LayoutDashboard, Settings } from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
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
  const canMasters = hasPermission('OT_MASTERS');

  const firstAllowed = () => {
    if (canDashboard) return 'dashboard';
    if (canBooking) return 'booking';
    if (canWorkbench) return 'workbench';
    if (canReports) return 'reports';
    if (canMasters) return 'masters';
    return '';
  };

  const [tab, setTab] = usePersistedTab(
    'hms_ot_tab',
    firstAllowed,
    ['dashboard', 'booking', 'workbench', 'reports', 'masters']
  );
  const [jumpCaseId, setJumpCaseId] = useState(null);

  useEffect(() => {
    const allowed = {
      dashboard: canDashboard,
      booking: canBooking,
      workbench: canWorkbench,
      reports: canReports,
      masters: canMasters
    };
    if (!allowed[tab]) setTab(firstAllowed());
  }, [canDashboard, canBooking, canWorkbench, canReports, canMasters]);

  const openCaseWorkbench = caseId => {
    setJumpCaseId(caseId);
    setTab('workbench');
  };

  return (
    <div>
      <div className="tabs">
        {canDashboard && (
          <button type="button" className={tab === 'dashboard' ? 'selected' : ''} onClick={() => setTab('dashboard')}>
            <LayoutDashboard size={16} /> Live Board &amp; Schedule
          </button>
        )}
        {canBooking && (
          <button type="button" className={tab === 'booking' ? 'selected' : ''} onClick={() => setTab('booking')}>
            <CalendarPlus size={16} /> Booking &amp; Queue
          </button>
        )}
        {canWorkbench && (
          <button type="button" className={tab === 'workbench' ? 'selected' : ''} onClick={() => setTab('workbench')}>
            <ClipboardList size={16} /> OT Clinical Workbench
          </button>
        )}
        {canReports && (
          <button type="button" className={tab === 'reports' ? 'selected' : ''} onClick={() => setTab('reports')}>
            <BarChart3 size={16} /> OT Reports &amp; NABH
          </button>
        )}
        {canMasters && (
          <button type="button" className={tab === 'masters' ? 'selected' : ''} onClick={() => setTab('masters')}>
            <Settings size={16} /> OT Masters
          </button>
        )}
      </div>

      <OtErrorBoundary key={tab} onReset={() => setTab(firstAllowed())}>
        {canDashboard && tab === 'dashboard' && (
          <OtDashboardScreen
            onOpenCase={canWorkbench ? openCaseWorkbench : null}
            onGoBooking={canBooking ? () => setTab('booking') : null}
          />
        )}
        {canBooking && tab === 'booking' && (
          <OtBookingScreen onOpenCase={canWorkbench ? openCaseWorkbench : null} />
        )}
        {canWorkbench && tab === 'workbench' && (
          <OtCaseWorkbenchScreen initialCaseId={jumpCaseId} />
        )}
        {canReports && tab === 'reports' && (
          <OtReportsScreen onOpenCase={canWorkbench ? openCaseWorkbench : null} />
        )}
        {canMasters && tab === 'masters' && <OtMastersScreen />}
      </OtErrorBoundary>
    </div>
  );
}
