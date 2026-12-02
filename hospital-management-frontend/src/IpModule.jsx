import React, { useEffect, useState } from 'react';
import { ArrowRightLeft, BarChart3, BedDouble, UserPlus } from 'lucide-react';
import { useAuth } from './AuthContext';
import IpAdmissionScreen from './IpAdmissionScreen';
import IpBedStatusScreen from './IpBedStatusScreen';
import IpReportsScreen from './IpReportsScreen';
import IpTransferScreen from './IpTransferScreen';

export default function IpModule() {
  const { hasAnyPermission, hasPermission } = useAuth();
  const canAdmit = hasPermission('IP_ADMIT');
  const canBeds = hasAnyPermission('IP_ADMIT', 'IP_VIEW');
  const canReports = hasPermission('IP_REPORTS');

  const firstAllowed = () => {
    if (canAdmit) return 'admit';
    if (canBeds) return 'beds';
    if (canReports) return 'reports';
    return '';
  };

  const [ipTab, setIpTab] = useState(firstAllowed);
  const [preselectedBed, setPreselectedBed] = useState(null);
  const [preselectedIpid, setPreselectedIpid] = useState('');

  useEffect(() => {
    const allowedMap = {
      admit: canAdmit,
      transfer: canAdmit,
      beds: canBeds,
      reports: canReports
    };
    if (!allowedMap[ipTab]) {
      setIpTab(firstAllowed());
    }
  }, [canAdmit, canBeds, canReports]);

  return (
    <div>
      <div className="tabs">
        {canAdmit && (
          <>
            <button className={ipTab === 'admit' ? 'selected' : ''} onClick={() => setIpTab('admit')}>
              <UserPlus size={16} /> Admissions
            </button>
            <button
              className={ipTab === 'transfer' ? 'selected' : ''}
              onClick={() => setIpTab('transfer')}
            >
              <ArrowRightLeft size={16} /> Transfers
            </button>
          </>
        )}
        {canBeds && (
          <button className={ipTab === 'beds' ? 'selected' : ''} onClick={() => setIpTab('beds')}>
            <BedDouble size={16} /> Bed Status
          </button>
        )}
        {canReports && (
          <button
            className={ipTab === 'reports' ? 'selected' : ''}
            onClick={() => setIpTab('reports')}
          >
            <BarChart3 size={16} /> IP Reports
          </button>
        )}
      </div>

      {canAdmit && ipTab === 'admit' && <IpAdmissionScreen preselectedBed={preselectedBed} />}
      {canAdmit && ipTab === 'transfer' && <IpTransferScreen preselectedIpid={preselectedIpid} />}
      {canBeds && ipTab === 'beds' && (
        <IpBedStatusScreen
          onSelectAvailableBed={bed => {
            if (!canAdmit) return;
            setPreselectedBed(bed);
            setIpTab('admit');
          }}
          onSelectTransferIpid={ipid => {
            if (!canAdmit) return;
            setPreselectedIpid(ipid);
            setIpTab('transfer');
          }}
        />
      )}
      {canReports && ipTab === 'reports' && <IpReportsScreen />}
    </div>
  );
}
