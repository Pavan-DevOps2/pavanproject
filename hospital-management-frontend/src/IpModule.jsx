import React, { useState } from 'react';
import { ArrowRightLeft, BarChart3, BedDouble, Layers, Sparkles, UserPlus } from 'lucide-react';
import BulkIpRegistrationScreen from './BulkIpRegistrationScreen';
import IpAdmissionScreen from './IpAdmissionScreen';
import IpBedStatusScreen from './IpBedStatusScreen';
import IpManagementScreen from './IpManagementScreen';
import IpReportsScreen from './IpReportsScreen';
import IpTransferScreen from './IpTransferScreen';

export default function IpModule() {
  const [ipTab, setIpTab] = useState('admit');
  const [preselectedBed, setPreselectedBed] = useState(null);
  const [preselectedIpid, setPreselectedIpid] = useState('');

  return (
    <div>
      <div className="tabs">
        <button className={ipTab === 'admit' ? 'selected' : ''} onClick={() => setIpTab('admit')}>
          <UserPlus size={16} /> Admissions
        </button>
        <button
          className={ipTab === 'transfer' ? 'selected' : ''}
          onClick={() => setIpTab('transfer')}
        >
          <ArrowRightLeft size={16} /> Transfers
        </button>
        <button className={ipTab === 'beds' ? 'selected' : ''} onClick={() => setIpTab('beds')}>
          <BedDouble size={16} /> Bed Status
        </button>
        <button
          className={ipTab === 'management' ? 'selected' : ''}
          onClick={() => setIpTab('management')}
        >
          <Layers size={16} /> IP Management
        </button>
        <button
          className={ipTab === 'bulkIp' ? 'selected' : ''}
          onClick={() => setIpTab('bulkIp')}
        >
          <Sparkles size={16} /> Bulk IP Registration
        </button>
        <button
          className={ipTab === 'reports' ? 'selected' : ''}
          onClick={() => setIpTab('reports')}
        >
          <BarChart3 size={16} /> IP Reports
        </button>
      </div>

      {ipTab === 'admit' && <IpAdmissionScreen preselectedBed={preselectedBed} />}
      {ipTab === 'transfer' && <IpTransferScreen preselectedIpid={preselectedIpid} />}
      {ipTab === 'beds' && (
        <IpBedStatusScreen
          onSelectAvailableBed={bed => {
            setPreselectedBed(bed);
            setIpTab('admit');
          }}
          onSelectTransferIpid={ipid => {
            setPreselectedIpid(ipid);
            setIpTab('transfer');
          }}
        />
      )}
      {ipTab === 'management' && <IpManagementScreen />}
      {ipTab === 'bulkIp' && <BulkIpRegistrationScreen />}
      {ipTab === 'reports' && <IpReportsScreen />}
    </div>
  );
}
