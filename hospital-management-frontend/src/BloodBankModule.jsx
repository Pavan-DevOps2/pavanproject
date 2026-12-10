import React, { useEffect } from 'react';
import {
  Activity,
  Archive,
  ClipboardList,
  Droplets,
  FileText,
  FlaskConical,
  LayoutDashboard,
  UserPlus
} from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import BloodBankDashboardInventoryScreen from './BloodBankDashboardInventoryScreen';
import BloodBankDonorCollectionScreen from './BloodBankDonorCollectionScreen';
import BloodBankIssueTransfusionScreen from './BloodBankIssueTransfusionScreen';
import BloodBankLabComponentScreen from './BloodBankLabComponentScreen';
import BloodBankReportsScreen from './BloodBankReportsScreen';
import BloodBankRequestCrossmatchScreen from './BloodBankRequestCrossmatchScreen';

export default function BloodBankModule() {
  const { user, hasAnyPermission, hasPermission } = useAuth();

  const canDashboard = hasAnyPermission(
    'BB_VIEW',
    'BB_DONOR_COLLECTION',
    'BB_LAB_COMPONENT',
    'BB_CROSSMATCH_ISSUE',
    'BB_TRANSFUSION_NURSE',
    'BB_REPORTS'
  );
  const canDonor = hasAnyPermission('BB_DONOR_COLLECTION', 'BB_VIEW');
  const canLab = hasAnyPermission('BB_LAB_COMPONENT', 'BB_VIEW');
  const canInventory = hasAnyPermission('BB_VIEW', 'BB_LAB_COMPONENT', 'BB_CROSSMATCH_ISSUE');
  const canRequests = hasAnyPermission('BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE', 'BB_VIEW');
  const canIssueTransfusion = hasAnyPermission('BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE', 'BB_VIEW');
  const canReports = hasAnyPermission('BB_REPORTS', 'BB_VIEW');

  const firstAllowed = () => {
    if (canDashboard) return 'dashboard';
    if (canDonor) return 'donor';
    if (canLab) return 'lab';
    if (canInventory) return 'inventory';
    if (canRequests) return 'requests';
    if (canIssueTransfusion) return 'issue';
    if (canReports) return 'reports';
    return '';
  };

  const [tab, setTab] = usePersistedTab(
    'hms_bloodbank_tab',
    firstAllowed,
    ['dashboard', 'donor', 'lab', 'inventory', 'requests', 'issue', 'reports']
  );

  useEffect(() => {
    const allowedMap = {
      dashboard: canDashboard,
      donor: canDonor,
      lab: canLab,
      inventory: canInventory,
      requests: canRequests,
      issue: canIssueTransfusion,
      reports: canReports
    };
    if (!allowedMap[tab]) {
      setTab(firstAllowed());
    }
  }, [canDashboard, canDonor, canLab, canInventory, canRequests, canIssueTransfusion, canReports]);

  return (
    <div>
      <div className="tabs">
        {canDashboard && (
          <button
            type="button"
            className={tab === 'dashboard' ? 'selected' : ''}
            onClick={() => setTab('dashboard')}
          >
            <LayoutDashboard size={16} /> Dashboard &amp; Stock
          </button>
        )}
        {canDonor && (
          <button
            type="button"
            className={tab === 'donor' ? 'selected' : ''}
            onClick={() => setTab('donor')}
          >
            <UserPlus size={16} /> Donor &amp; Collection
          </button>
        )}
        {canLab && (
          <button
            type="button"
            className={tab === 'lab' ? 'selected' : ''}
            onClick={() => setTab('lab')}
          >
            <FlaskConical size={16} /> Lab TTI &amp; Components
          </button>
        )}
        {canInventory && (
          <button
            type="button"
            className={tab === 'inventory' ? 'selected' : ''}
            onClick={() => setTab('inventory')}
          >
            <Archive size={16} /> Blood Inventory
          </button>
        )}
        {canRequests && (
          <button
            type="button"
            className={tab === 'requests' ? 'selected' : ''}
            onClick={() => setTab('requests')}
          >
            <ClipboardList size={16} /> Requests &amp; Crossmatch
          </button>
        )}
        {canIssueTransfusion && (
          <button
            type="button"
            className={tab === 'issue' ? 'selected' : ''}
            onClick={() => setTab('issue')}
          >
            <Activity size={16} /> Blood Issue &amp; Return
          </button>
        )}
        {canReports && (
          <button
            type="button"
            className={tab === 'reports' ? 'selected' : ''}
            onClick={() => setTab('reports')}
          >
            <FileText size={16} /> Reports
          </button>
        )}
      </div>

      {canDashboard && tab === 'dashboard' && (
        <BloodBankDashboardInventoryScreen
          mode="dashboard"
          canManageInventory={hasAnyPermission('BB_LAB_COMPONENT', 'BB_DONOR_COLLECTION')}
          onJumpTab={setTab}
        />
      )}
      {canDonor && tab === 'donor' && (
        <BloodBankDonorCollectionScreen
          canEdit={hasPermission('BB_DONOR_COLLECTION')}
          user={user}
        />
      )}
      {canLab && tab === 'lab' && (
        <BloodBankLabComponentScreen
          canEdit={hasPermission('BB_LAB_COMPONENT')}
          user={user}
        />
      )}
      {canInventory && tab === 'inventory' && (
        <BloodBankDashboardInventoryScreen
          mode="inventory"
          canManageInventory={hasAnyPermission('BB_LAB_COMPONENT', 'BB_DONOR_COLLECTION')}
          onJumpTab={setTab}
        />
      )}
      {canRequests && tab === 'requests' && (
        <BloodBankRequestCrossmatchScreen
          canEdit={hasAnyPermission('BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE')}
          user={user}
          onJumpTab={setTab}
        />
      )}
      {canIssueTransfusion && tab === 'issue' && (
        <BloodBankIssueTransfusionScreen
          canIssueReturn={hasAnyPermission('BB_CROSSMATCH_ISSUE', 'BB_TRANSFUSION_NURSE')}
        />
      )}
      {canReports && tab === 'reports' && <BloodBankReportsScreen />}
    </div>
  );
}
