import React, { useEffect, useMemo, useState } from 'react';
import { ArrowRightLeft, History, RotateCcw, Search } from 'lucide-react';
import {
  getIpAdmission,
  getIpBedStatus,
  getIpTransfers,
  searchIpAdmissions,
  transferIpBed
} from './api';
import IpPatientPicker from './IpPatientPicker';
import PaginationBar, { usePagination } from './PaginationBar';
import { extractErrorMessage } from './opUtils';

const BED_TYPES = ['GENERAL BED', 'SEMI-PRIVATE', 'PRIVATE', 'ICU', 'NICU'];
const TARIFF_OPTIONS = [
  'Requested Bed Tariff',
  'Allotted Bed Tariff',
  'General Bed Tariff',
  'Semi-Private Tariff',
  'Private Bed Tariff',
  'ICU Tariff'
];

export default function IpTransferScreen({ preselectedIpid = '', onTransferred }) {
  const [ipidQuery, setIpidQuery] = useState(preselectedIpid || '');
  const [admittedList, setAdmittedList] = useState([]);
  const [admission, setAdmission] = useState(null);
  const [bedData, setBedData] = useState({ wards: [], beds: [] });
  const [transfers, setTransfers] = useState([]);

  const [form, setForm] = useState({
    requestedBedType: 'GENERAL BED',
    allottedBedType: 'GENERAL BED',
    tariffToBill: 'Allotted Bed Tariff',
    toWardName: '',
    toBedNumber: ''
  });
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const transfersPag = usePagination(transfers, 10);

  const loadReferenceData = () => {
    searchIpAdmissions('', 'ADMITTED')
      .then(({ data }) => setAdmittedList(data))
      .catch(() => {});
    getIpBedStatus({ status: 'AVAILABLE' })
      .then(({ data }) => setBedData(data))
      .catch(() => {});
  };

  useEffect(() => {
    loadReferenceData();
  }, []);

  useEffect(() => {
    if (preselectedIpid) {
      setIpidQuery(preselectedIpid);
      loadPatientByIpid(preselectedIpid);
    }
  }, [preselectedIpid]);

  const loadPatientByIpid = async ipid => {
    if (!ipid) return;
    setNotice('');
    try {
      const { data } = await getIpAdmission(ipid.trim());
      setAdmission(data);
      const { data: hist } = await getIpTransfers(data.ipid);
      setTransfers(hist);
    } catch (err) {
      setAdmission(null);
      setTransfers([]);
      setNotice(extractErrorMessage(err, 'IP admission not found.'));
    }
  };

  const handleLookup = async e => {
    e.preventDefault();
    const q = (ipidQuery || '').trim();
    if (!q) return;
    const exactMatch = admittedList.find(a => a.ipid.toUpperCase() === q.toUpperCase());
    if (exactMatch) {
      loadPatientByIpid(exactMatch.ipid);
      return;
    }
    const nameMatches = admittedList.filter(
      a =>
        (a.patientName || '').toLowerCase().includes(q.toLowerCase()) ||
        (a.ipid || '').toLowerCase().includes(q.toLowerCase())
    );
    if (nameMatches.length === 1) {
      setIpidQuery(nameMatches[0].ipid);
      loadPatientByIpid(nameMatches[0].ipid);
      return;
    }
    loadPatientByIpid(q);
  };

  const wardNames = useMemo(() => (bedData.wards || []).map(w => w.wardName), [bedData.wards]);

  const availableTargetBeds = useMemo(() => {
    const inWard = (bedData.beds || []).filter(
      b => !form.toWardName || b.wardName === form.toWardName
    );
    const matching = inWard.filter(
      b => !form.allottedBedType || b.bedType === form.allottedBedType
    );
    return matching.length > 0 ? matching : inWard;
  }, [bedData.beds, form.toWardName, form.allottedBedType]);

  const handleTransfer = async e => {
    e.preventDefault();
    if (!admission) {
      setNotice('Please fetch an admitted patient by IPID first.');
      return;
    }
    if (
      !form.requestedBedType ||
      !form.allottedBedType ||
      !form.tariffToBill ||
      !form.toWardName ||
      !form.toBedNumber
    ) {
      setNotice('Requested Bed, Allotted Bed, Tariff to Bill, Select Ward, and Bed Number are mandatory.');
      return;
    }

    setBusy(true);
    setNotice('');
    try {
      const { data } = await transferIpBed({
        ipid: admission.ipid,
        ...form
      });
      setAdmission(data.admission);
      setNotice(
        `Patient ${admission.ipid} transferred from ${data.fromWardName} (${data.fromBedNumber}) to ${data.toWardName} (${data.toBedNumber}).`
      );
      setForm(prev => ({ ...prev, toWardName: '', toBedNumber: '' }));
      loadReferenceData();
      const { data: hist } = await getIpTransfers(admission.ipid);
      setTransfers(hist);
      if (onTransferred) onTransferred(data);
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Unable to transfer bed.'));
    } finally {
      setBusy(false);
    }
  };

  const handleClear = () => {
    setAdmission(null);
    setIpidQuery('');
    setTransfers([]);
    setNotice('Transfer form cleared.');
    setForm({
      requestedBedType: 'GENERAL BED',
      allottedBedType: 'GENERAL BED',
      tariffToBill: 'Allotted Bed Tariff',
      toWardName: '',
      toBedNumber: ''
    });
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <ArrowRightLeft size={18} />
          </div>
          <div>
            <h2>Transfer Patients</h2>
            <p>
              Search by Patient Name or IPID to transfer an admitted patient from one bed to
              another.
            </p>
          </div>
        </div>

        <form className="searchbar" onSubmit={handleLookup}>
          <div style={{ flex: 1, minWidth: 0 }}>
            <IpPatientPicker
              patients={admittedList}
              selectedIpid={admission?.ipid || ''}
              showDepartmentFilter={false}
              placeholder="Click to browse or search admitted patient by Name or IPID..."
              onSelect={patient => {
                if (patient) {
                  setIpidQuery(patient.ipid);
                  loadPatientByIpid(patient.ipid);
                } else {
                  setAdmission(null);
                  setIpidQuery('');
                  setTransfers([]);
                }
              }}
            />
          </div>
          <button type="submit" className="btn primary">
            <Search size={16} /> Fetch
          </button>
        </form>

        {notice && <div className={`notice ${transfers.length > 0 && !notice.toLowerCase().includes('unable') && !notice.toLowerCase().includes('not found') ? 'success' : ''}`}>{notice}</div>}

        {admission && (
          <>
            <div className="id-row">
              <div>
                <small>IPID</small>
                <strong>{admission.ipid}</strong>
              </div>
              <div>
                <small>UHID</small>
                <strong>{admission.pmrn}</strong>
              </div>
              <div>
                <small>DATE & TIME OF ADMISSION</small>
                <strong>{admission.admitDateTime?.replace('T', ' ').slice(0, 16)}</strong>
              </div>
            </div>

            <div className="form-grid readonly-grid">
              <div className="field readonly-field">
                <label>Title</label>
                <input value={admission.title || '—'} readOnly disabled />
              </div>
              <div className="field readonly-field">
                <label>Patient Name</label>
                <input value={admission.patientName} readOnly disabled />
              </div>
              <div className="field readonly-field">
                <label>Age / Sex</label>
                <input value={`${admission.age} / ${admission.gender}`} readOnly disabled />
              </div>
              <div className="field readonly-field">
                <label>Current Bed Type</label>
                <input value={admission.bedType} readOnly disabled />
              </div>
              <div className="field readonly-field">
                <label>Current Ward</label>
                <input value={admission.wardName} readOnly disabled />
              </div>
              <div className="field readonly-field">
                <label>Current Bed</label>
                <input value={admission.bedNumber} readOnly disabled />
              </div>
            </div>

            <form onSubmit={handleTransfer} style={{ marginTop: 20 }}>
              <div className="section-title">
                <div className="section-icon">
                  <ArrowRightLeft size={18} />
                </div>
                <div>
                  <h2>Target Bed Details</h2>
                  <p>All 5 fields are mandatory to complete a bed transfer.</p>
                </div>
              </div>

              <div className="form-grid">
                <div className="field">
                  <label>Requested Bed<b> *</b></label>
                  <select
                    value={form.requestedBedType}
                    onChange={e => setForm(f => ({ ...f, requestedBedType: e.target.value }))}
                    required
                  >
                    {BED_TYPES.map(b => (
                      <option key={b}>{b}</option>
                    ))}
                  </select>
                </div>

                <div className="field">
                  <label>Allotted Bed<b> *</b></label>
                  <select
                    value={form.allottedBedType}
                    onChange={e =>
                      setForm(f => ({ ...f, allottedBedType: e.target.value, toBedNumber: '' }))
                    }
                    required
                  >
                    {BED_TYPES.map(b => (
                      <option key={b}>{b}</option>
                    ))}
                  </select>
                </div>

                <div className="field">
                  <label>Tariff to Bill<b> *</b></label>
                  <select
                    value={form.tariffToBill}
                    onChange={e => setForm(f => ({ ...f, tariffToBill: e.target.value }))}
                    required
                  >
                    {TARIFF_OPTIONS.map(t => (
                      <option key={t}>{t}</option>
                    ))}
                  </select>
                </div>

                <div className="field">
                  <label>Select Ward<b> *</b></label>
                  <select
                    value={form.toWardName}
                    onChange={e =>
                      setForm(f => ({ ...f, toWardName: e.target.value, toBedNumber: '' }))
                    }
                    required
                  >
                    <option value="">Select Ward</option>
                    {wardNames.map(w => (
                      <option key={w} value={w}>
                        {w}
                      </option>
                    ))}
                  </select>
                </div>

                <div className="field">
                  <label>Bed Number<b> *</b></label>
                  <select
                    value={form.toBedNumber}
                    onChange={e => setForm(f => ({ ...f, toBedNumber: e.target.value }))}
                    required
                  >
                    <option value="">Select Bed Number</option>
                    {availableTargetBeds.map(b => (
                      <option key={b.id} value={b.bedNumber}>
                        {b.bedNumber} ({b.bedType})
                      </option>
                    ))}
                  </select>
                </div>
              </div>

              <div className="form-actions">
                <button type="button" className="btn light" onClick={handleClear}>
                  <RotateCcw size={16} /> Clear
                </button>
                <button type="submit" className="btn primary" disabled={busy}>
                  <ArrowRightLeft size={16} /> {busy ? 'Transferring...' : 'Transfer'}
                </button>
              </div>
            </form>
          </>
        )}
      </div>

      {transfers.length > 0 && (
        <div className="card search-card">
          <div className="section-title">
            <div className="section-icon">
              <History size={18} />
            </div>
            <div>
              <h2>Bed Transfer History ({transfers.length})</h2>
              <p>Previous bed transfers recorded for {admission?.ipid}.</p>
            </div>
          </div>
          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Date & Time</th>
                  <th>From Ward / Bed</th>
                  <th>To Ward / Bed</th>
                  <th>Requested / Allotted</th>
                  <th>Tariff to Bill</th>
                </tr>
              </thead>
              <tbody>
                {transfersPag.pagedItems.map(t => (
                  <tr key={t.id}>
                    <td>{t.transferredAt?.replace('T', ' ').slice(0, 16)}</td>
                    <td>
                      {t.fromWardName} · <b>{t.fromBedNumber}</b>
                      <small>{t.fromBedType}</small>
                    </td>
                    <td>
                      {t.toWardName} · <b>{t.toBedNumber}</b>
                      <small>{t.allottedBedType}</small>
                    </td>
                    <td>
                      {t.requestedBedType} → {t.allottedBedType}
                    </td>
                    <td>{t.tariffToBill}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <PaginationBar {...transfersPag.paginationProps} />
        </div>
      )}
    </div>
  );
}
