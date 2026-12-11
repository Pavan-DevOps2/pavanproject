import React, { useEffect, useState } from 'react';
import {
  AlertTriangle,
  Archive,
  Baby,
  BookOpenCheck,
  CheckCircle2,
  ClipboardCheck,
  FileText,
  FolderOpen,
  RefreshCw,
  ShieldAlert,
  Tag
} from 'lucide-react';
import { getMrdDashboard } from './api';
import { useAuth } from './AuthContext';
import { extractErrorMessage } from './opUtils';

export default function MrdDashboardScreen({ onNavigateTab }) {
  const { hasPermission } = useAuth();
  const canFilterSource = hasPermission('REPORT_PATIENT_SOURCE');

  const [patientSource, setPatientSource] = useState('ALL');
  const [dashboard, setDashboard] = useState(null);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');

  const load = async (src = patientSource) => {
    setLoading(true);
    setError('');
    try {
      const res = await getMrdDashboard({ patientSource: canFilterSource ? src : 'ALL' });
      setDashboard(res.data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load MRD dashboard.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    load();
  }, []);

  const kpis = dashboard
    ? [
        {
          key: 'pending',
          label: 'Pending Receipt (Wards)',
          value: dashboard.pendingReceiptCount,
          icon: <FolderOpen />,
          bg: '#fef3c7',
          color: '#b45309',
          tab: 'files'
        },
        {
          key: 'total',
          label: 'Total MRD Files',
          value: dashboard.totalFilesCount,
          icon: <Archive />,
          bg: '#e0f2fe',
          color: '#0369a1',
          tab: 'files'
        },
        {
          key: 'deficient',
          label: 'Deficient Case Sheets',
          value: dashboard.deficientFilesCount,
          icon: <AlertTriangle />,
          bg: '#fee2e2',
          color: '#b91c1c',
          tab: 'files'
        },
        {
          key: 'coding',
          label: 'Ready for ICD-10 Coding',
          value: dashboard.readyForCodingCount,
          icon: <Tag />,
          bg: '#ede9fe',
          color: '#6d28d9',
          tab: 'coding'
        },
        {
          key: 'coded',
          label: 'Coded & Archived',
          value: dashboard.codedOrArchivedCount,
          icon: <CheckCircle2 />,
          bg: '#dcfce7',
          color: '#15803d',
          tab: 'coding'
        },
        {
          key: 'movement',
          label: 'Checked Out / Overdue',
          value: `${dashboard.checkedOutFilesCount} / ${dashboard.overdueMovementsCount}`,
          icon: <ClipboardCheck />,
          bg: '#ffedd5',
          color: '#c2410c',
          tab: 'movement'
        },
        {
          key: 'mlc',
          label: 'Open MLC Registers',
          value: dashboard.openMlcCount,
          icon: <ShieldAlert />,
          bg: '#fee2e2',
          color: '#991b1b',
          tab: 'statutory'
        },
        {
          key: 'birthDeath',
          label: 'Births / Deaths Recorded',
          value: `${dashboard.birthRecordsCount} / ${dashboard.deathRecordsCount}`,
          icon: <Baby />,
          bg: '#f1f5f9',
          color: '#334155',
          tab: 'statutory'
        },
        {
          key: 'roi',
          label: 'Pending ROI / Certificates',
          value: dashboard.pendingRoiCount,
          icon: <FileText />,
          bg: '#e0f2fe',
          color: '#0f766e',
          tab: 'statutory'
        }
      ]
    : [];

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><BookOpenCheck size={18} /></div>
          <div className="section-heading-row" style={{ flex: 1 }}>
            <div>
              <h2>MRD Operations Overview</h2>
              <p>Live status of discharged chart receipt, NABH deficiencies, file borrowing, ICD-10 coding, and statutory registers.</p>
            </div>
            <div className="searchbar" style={{ margin: 0, alignItems: 'center' }}>
              {canFilterSource && (
                <select
                  value={patientSource}
                  onChange={e => {
                    const next = e.target.value;
                    setPatientSource(next);
                    load(next);
                  }}
                >
                  <option value="ALL">All Records</option>
                  <option value="ACTUAL">Actual Patients Only</option>
                </select>
              )}
              <button type="button" className="btn light btn-sm" onClick={() => load()} disabled={loading}>
                <RefreshCw size={14} /> {loading ? 'Refreshing...' : 'Refresh'}
              </button>
            </div>
          </div>
        </div>

        {error && <div className="notice error">{error}</div>}

        {dashboard && (
          <div className="stats" style={{ marginTop: 8 }}>
            {kpis.map(item => (
              <button
                key={item.key}
                type="button"
                className="stat stat-clickable"
                onClick={() => onNavigateTab && onNavigateTab(item.tab)}
              >
                <div className="stat-icon" style={{ background: item.bg, color: item.color }}>
                  {item.icon}
                </div>
                <div>
                  <small>{item.label}</small>
                  <strong>{item.value}</strong>
                </div>
              </button>
            ))}
          </div>
        )}
      </div>

      <div className="card search-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon"><ClipboardCheck size={18} /></div>
          <div>
            <h2>MRD Workflow Quick Guide</h2>
            <p>Standard hospital case-sheet lifecycle from ward discharge to statutory archival.</p>
          </div>
        </div>
        <div className="form-grid" style={{ marginBottom: 0 }}>
          <div className="card" style={{ padding: 14, margin: 0 }}>
            <strong>1. Receive &amp; Audit</strong>
            <p style={{ margin: '6px 0 0', fontSize: 13, color: '#475569' }}>
              Pull discharged IP files from the Pending Queue, assign a physical Rack/Shelf, and run the NABH 10-point Deficiency Checklist.
            </p>
          </div>
          <div className="card" style={{ padding: 14, margin: 0 }}>
            <strong>2. ICD-10 Coding &amp; Track</strong>
            <p style={{ margin: '6px 0 0', fontSize: 13, color: '#475569' }}>
              Assign Primary/Secondary/Procedure ICD-10 codes using the Discharge Summary, and log any physical chart check-out or return.
            </p>
          </div>
          <div className="card" style={{ padding: 14, margin: 0 }}>
            <strong>3. Statutory &amp; NABH Reports</strong>
            <p style={{ margin: '6px 0 0', fontSize: 13, color: '#475569' }}>
              Maintain MLC, Birth, Death/MCCD (Form 4) registers, issue Release-of-Information slips, and monitor ALOS, BOR &amp; morbidity.
            </p>
          </div>
        </div>
      </div>
    </div>
  );
}
