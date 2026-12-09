import React, { useEffect } from 'react';
import { Building2, Layers, MapPin, ShieldCheck } from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import AddressManager from './AddressManager';
import IpManagementScreen from './IpManagementScreen';
import OpDepartmentManager from './OpDepartmentManager';
import UserManagementScreen from './UserManagementScreen';

export default function AdminModule({ onOpDepartmentsChanged, onAddressesChanged }) {
  const { hasPermission } = useAuth();
  const canMasters = hasPermission('ADMIN_MASTER');
  const canUsers = hasPermission('ADMIN_USERS');

  const [adminTab, setAdminTab] = usePersistedTab(
    'hms_admin_tab',
    () => (canMasters ? 'specialization' : 'users'),
    ['specialization', 'ipManagement', 'address', 'users']
  );

  useEffect(() => {
    if (!canMasters && canUsers && adminTab !== 'users') {
      setAdminTab('users');
    } else if (!canUsers && canMasters && adminTab === 'users') {
      setAdminTab('specialization');
    }
  }, [canMasters, canUsers, adminTab, setAdminTab]);

  return (
    <div>
      <div className="tabs">
        {canMasters && (
          <>
            <button
              className={adminTab === 'specialization' ? 'selected' : ''}
              onClick={() => setAdminTab('specialization')}
            >
              <Building2 size={16} /> Create Specialization
            </button>
            <button
              className={adminTab === 'ipManagement' ? 'selected' : ''}
              onClick={() => setAdminTab('ipManagement')}
            >
              <Layers size={16} /> IP Management
            </button>
            <button
              className={adminTab === 'address' ? 'selected' : ''}
              onClick={() => setAdminTab('address')}
            >
              <MapPin size={16} /> Address
            </button>
          </>
        )}
        {canUsers && (
          <button
            className={adminTab === 'users' ? 'selected' : ''}
            onClick={() => setAdminTab('users')}
          >
            <ShieldCheck size={16} /> Users &amp; Roles
          </button>
        )}
      </div>

      {canMasters && adminTab === 'specialization' && (
        <OpDepartmentManager onChanged={onOpDepartmentsChanged} />
      )}
      {canMasters && adminTab === 'ipManagement' && <IpManagementScreen />}
      {canMasters && adminTab === 'address' && <AddressManager onChanged={onAddressesChanged} />}
      {canUsers && adminTab === 'users' && <UserManagementScreen />}
    </div>
  );
}
