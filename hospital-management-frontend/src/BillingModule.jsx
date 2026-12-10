import React, { useEffect } from 'react';
import { BarChart3, BedDouble, Receipt, Tags } from 'lucide-react';
import { useAuth } from './AuthContext';
import { usePersistedTab } from './usePersistedTab';
import BillingReportsScreen from './BillingReportsScreen';
import IpBillingScreen from './IpBillingScreen';
import OpBillingScreen from './OpBillingScreen';
import ServiceTariffMaster from './ServiceTariffMaster';

export default function BillingModule() {
  const { hasPermission } = useAuth();
  const canOp = hasPermission('BILLING_OP');
  const canIp = hasPermission('BILLING_IP');
  const canTariff = hasPermission('BILLING_TARIFF');
  const canReports = hasPermission('BILLING_REPORTS');

  const firstAllowed = () => {
    if (canOp) return 'op';
    if (canIp) return 'ip';
    if (canTariff) return 'tariff';
    if (canReports) return 'op-report';
    return '';
  };

  const [billingTab, setBillingTab] = usePersistedTab(
    'hms_billing_tab',
    firstAllowed,
    ['op', 'ip', 'tariff', 'op-report', 'ip-report']
  );

  useEffect(() => {
    const allowedMap = {
      op: canOp,
      ip: canIp,
      tariff: canTariff,
      'op-report': canReports,
      'ip-report': canReports
    };
    if (!allowedMap[billingTab]) {
      setBillingTab(firstAllowed());
    }
  }, [canOp, canIp, canTariff, canReports]);

  return (
    <div>
      <div className="tabs">
        {canOp && (
          <button
            type="button"
            className={billingTab === 'op' ? 'selected' : ''}
            onClick={() => setBillingTab('op')}
          >
            <Receipt size={16} /> OP Billing
          </button>
        )}
        {canIp && (
          <button
            type="button"
            className={billingTab === 'ip' ? 'selected' : ''}
            onClick={() => setBillingTab('ip')}
          >
            <BedDouble size={16} /> IP Billing
          </button>
        )}
        {canTariff && (
          <button
            type="button"
            className={billingTab === 'tariff' ? 'selected' : ''}
            onClick={() => setBillingTab('tariff')}
          >
            <Tags size={16} /> Service &amp; Tariff Master
          </button>
        )}
        {canReports && (
          <>
            <button
              type="button"
              className={billingTab === 'op-report' ? 'selected' : ''}
              onClick={() => setBillingTab('op-report')}
            >
              <BarChart3 size={16} /> OP Billing Report
            </button>
            <button
              type="button"
              className={billingTab === 'ip-report' ? 'selected' : ''}
              onClick={() => setBillingTab('ip-report')}
            >
              <BarChart3 size={16} /> IP Billing Report
            </button>
          </>
        )}
      </div>

      {canOp && billingTab === 'op' && <OpBillingScreen />}
      {canIp && billingTab === 'ip' && <IpBillingScreen />}
      {canTariff && billingTab === 'tariff' && <ServiceTariffMaster />}
      {canReports && billingTab === 'op-report' && <BillingReportsScreen key="op-report" scope="OP" />}
      {canReports && billingTab === 'ip-report' && <BillingReportsScreen key="ip-report" scope="IP" />}
    </div>
  );
}
