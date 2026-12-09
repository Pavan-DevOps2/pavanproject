import React, { useEffect, useState } from 'react';
import { Download, FileText, Printer, RefreshCw } from 'lucide-react';
import {
  getBloodBankCollections,
  getBloodBankCrossmatches,
  getBloodBankInventory,
  getBloodBankIssues,
  getBloodBankLabTests,
  getBloodBankReturns,
  getBloodBankTransfusions
} from './api';
import { extractErrorMessage } from './opUtils';
import PaginationBar, { usePagination } from './PaginationBar';
import { buildReportPdfDoc, printPdfDoc } from './pdfReportUtils';

const REPORT_TYPES = [
  { key: 'STOCK', label: 'Blood Stock & Component Inventory' },
  { key: 'COLLECTIONS', label: 'Donor Collection Register' },
  { key: 'TTI', label: 'Laboratory TTI Screening Register' },
  { key: 'CROSSMATCH_ISSUE', label: 'Crossmatch & Blood Issue Register' },
  { key: 'REACTIONS_RETURNS', label: 'Transfusion Monitoring & Returns Register' }
];

function csvEscape(v) {
  const s = v == null ? '' : String(v);
  return `"${s.replace(/"/g, '""')}"`;
}

export default function BloodBankReportsScreen() {
  const [reportType, setReportType] = useState('STOCK');
  const [bloodGroupFilter, setBloodGroupFilter] = useState('');
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState('');
  const [rows, setRows] = useState([]);
  const reportRowsPag = usePagination(rows, 10);

  const loadReport = async () => {
    setLoading(true);
    setNotice('');
    try {
      if (reportType === 'STOCK') {
        const res = await getBloodBankInventory({ bloodGroup: bloodGroupFilter || undefined });
        setRows(res.data || []);
      } else if (reportType === 'COLLECTIONS') {
        const res = await getBloodBankCollections({});
        setRows(
          (res.data || []).filter(r => !bloodGroupFilter || r.bloodGroup === bloodGroupFilter)
        );
      } else if (reportType === 'TTI') {
        const res = await getBloodBankLabTests({});
        setRows(res.data || []);
      } else if (reportType === 'CROSSMATCH_ISSUE') {
        const [issRes, xmRes] = await Promise.all([
          getBloodBankIssues({}),
          getBloodBankCrossmatches({})
        ]);
        const issueByXm = new Map((issRes.data || []).map(i => [i.crossmatchId, i]));
        setRows(
          (xmRes.data || [])
            .filter(x => !bloodGroupFilter || x.patientBloodGroup === bloodGroupFilter)
            .map(x => ({ ...x, issue: issueByXm.get(x.id) || null }))
        );
      } else {
        const [tfRes, retRes] = await Promise.all([
          getBloodBankTransfusions({}),
          getBloodBankReturns({})
        ]);
        const tfRows = (tfRes.data || []).map(t => ({ kind: 'TRANSFUSION', ...t }));
        const retRows = (retRes.data || []).map(r => ({ kind: 'RETURN', ...r }));
        setRows([...tfRows, ...retRows]);
      }
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Failed to load blood centre report.'));
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadReport();
  }, [reportType, bloodGroupFilter]);

  const buildTableShape = () => {
    if (reportType === 'STOCK') {
      return {
        title: 'Blood Centre Stock & Component Inventory Report',
        head: [['Bag No', 'Donation ID', 'Group', 'Component', 'Vol (mL)', 'Expiry', 'Storage', 'Status']],
        body: rows.map(r => [
          r.componentBagNumber,
          r.donationCode || '-',
          r.bloodGroup,
          r.componentType,
          r.volumeMl ?? '-',
          String(r.expiryDateTime || '').replace('T', ' ').slice(0, 16),
          `${r.storageEquipment || '-'} (${r.shelfPosition || '-'})`,
          r.stockStatus
        ])
      };
    }
    if (reportType === 'COLLECTIONS') {
      return {
        title: 'Blood Centre Donor Collection Register',
        head: [['Donation ID', 'Donor', 'Group', 'Bag No', 'Bag Type', 'Vol (mL)', 'Date', 'Lab Status']],
        body: rows.map(r => [
          r.donationCode,
          `${r.donorName} (${r.donorCode})`,
          r.bloodGroup,
          r.collectionBagNumber,
          r.bagType,
          r.collectionVolumeMl ?? '-',
          String(r.collectionDateTime || '').replace('T', ' ').slice(0, 16),
          r.labStatus
        ])
      };
    }
    if (reportType === 'TTI') {
      return {
        title: 'Blood Centre Laboratory TTI Screening Register',
        head: [['Donation ID', 'Sample Barcode', 'ABO/Rh', 'HIV', 'HBsAg', 'HCV', 'Syphilis', 'Malaria', 'Final Status']],
        body: rows.map(r => [
          r.donationCode,
          r.sampleBarcode,
          `${r.aboGroup} ${r.rhTyping === 'NEGATIVE' ? '-' : '+'}`,
          r.hivStatus,
          r.hbsagStatus,
          r.hcvStatus,
          r.syphilisStatus,
          r.malariaStatus,
          r.finalStatus
        ])
      };
    }
    if (reportType === 'CROSSMATCH_ISSUE') {
      return {
        title: 'Blood Centre Crossmatch & Issue Register',
        head: [['Crossmatch ID', 'Request / Patient', 'Bag No', 'Pt/Bag Grp', 'Result', 'Issue ID', 'IP Charge']],
        body: rows.map(r => [
          r.crossmatchCode,
          `${r.requestCode} - ${r.patientName}`,
          r.componentBagNumber,
          `${r.patientBloodGroup} / ${r.donorBloodGroup}`,
          r.status,
          r.issue?.issueCode || '-',
          r.issue?.billedChargeId ? `IpCharge #${r.issue.billedChargeId}` : '-'
        ])
      };
    }
    return {
      title: 'Blood Centre Transfusion Reactions & Returns Register',
      head: [['Entry Type', 'Ref Code', 'Issue / Bag', 'Patient', 'Outcome / Decision', 'Notes / Charge Void']],
      body: rows.map(r =>
        r.kind === 'TRANSFUSION'
          ? [
              'Transfusion',
              r.transfusionCode,
              `${r.issueCode} / ${r.componentBagNumber}`,
              r.patientName,
              r.reactionOccurred ? `Reaction: ${r.reactionSeverity}` : r.status,
              r.reactionNotes || '-'
            ]
          : [
              'Unused Return',
              r.returnCode,
              `${r.issueCode} / ${r.componentBagNumber}`,
              r.patientName,
              r.assessmentDecision,
              r.chargeCancelled ? 'IP Charge Cancelled' : r.returnRemarks || '-'
            ]
      )
    };
  };

  const handleExportCsv = () => {
    const { head, body } = buildTableShape();
    const lines = [head[0].map(csvEscape).join(','), ...body.map(row => row.map(csvEscape).join(','))];
    const blob = new Blob([lines.join('\n')], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `blood-centre-${reportType.toLowerCase()}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  const handlePdf = action => {
    const { title, head, body } = buildTableShape();
    const doc = buildReportPdfDoc({
      title,
      filterSummary: bloodGroupFilter ? `Blood Group: ${bloodGroupFilter}` : 'All Blood Groups',
      summaryLine: `Total Records: ${body.length}`,
      head,
      body
    });
    if (action === 'download') {
      doc.save(`blood-centre-${reportType.toLowerCase()}.pdf`);
    } else {
      printPdfDoc(doc);
    }
  };

  const shape = buildTableShape();

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div
          style={{
            display: 'flex',
            justifyContent: 'space-between',
            alignItems: 'center',
            gap: 12,
            flexWrap: 'wrap',
            marginBottom: 14
          }}
        >
          <div className="section-title" style={{ margin: 0 }}>
            <div className="section-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}>
              <FileText size={18} />
            </div>
            <div>
              <h2>Blood Centre Reports &amp; Statutory Registers</h2>
              <p>Stock inventory, donor collections, TTI screening, crossmatch/issue, reaction &amp; return logs.</p>
            </div>
          </div>

          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <button type="button" className="btn outline btn-sm" onClick={handleExportCsv}>
              <Download size={14} /> CSV
            </button>
            <button type="button" className="btn outline btn-sm" onClick={() => handlePdf('download')}>
              <Download size={14} /> PDF
            </button>
            <button type="button" className="btn outline btn-sm" onClick={() => handlePdf('print')}>
              <Printer size={14} /> Print
            </button>
          </div>
        </div>

        <div className="form-grid" style={{ marginBottom: 12 }}>
          <div className="field" style={{ gridColumn: 'span 2' }}>
            <label>Report Register</label>
            <select value={reportType} onChange={e => setReportType(e.target.value)}>
              {REPORT_TYPES.map(rt => (
                <option key={rt.key} value={rt.key}>
                  {rt.label}
                </option>
              ))}
            </select>
          </div>
          <div className="field">
            <label>Blood Group</label>
            <select value={bloodGroupFilter} onChange={e => setBloodGroupFilter(e.target.value)}>
              <option value="">All Blood Groups</option>
              {['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-', 'Other'].map(bg => (
                <option key={bg} value={bg}>
                  {bg}
                </option>
              ))}
            </select>
          </div>
          <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
            <button type="button" className="btn outline" onClick={loadReport} disabled={loading}>
              <RefreshCw size={14} /> Refresh
            </button>
          </div>
        </div>

        {notice && <div className="notice error" style={{ marginBottom: 12 }}>{notice}</div>}

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                {shape.head[0].map(col => (
                  <th key={col}>{col}</th>
                ))}
              </tr>
            </thead>
            <tbody>
              {shape.body.length === 0 ? (
                <tr>
                  <td colSpan={shape.head[0].length} style={{ textAlign: 'center', color: '#64748b' }}>
                    No records found for this register.
                  </td>
                </tr>
              ) : (
                shape.body.slice((reportRowsPag.page - 1) * reportRowsPag.pageSize, reportRowsPag.page * reportRowsPag.pageSize).map((r, idx) => (
                  <tr key={idx}>
                    {r.map((cell, cidx) => (
                      <td key={cidx}>{cell}</td>
                    ))}
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
        <PaginationBar {...reportRowsPag.paginationProps} />
      </div>
    </div>
  );
}
