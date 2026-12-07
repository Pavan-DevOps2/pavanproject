import React, { useEffect, useState } from 'react';
import { Droplet, RefreshCw, Search, UserCheck, UserPlus, X } from 'lucide-react';
import {
  createBloodBankCollection,
  createBloodBankDonor,
  getBloodBankCollections,
  getBloodBankDonors,
  searchPatients,
  updateBloodBankDonor
} from './api';
import {
  extractErrorMessage,
  formatAgeDisplay,
  formatDateTimePayload,
  formatPatientName,
  formatRecordAddress,
  getCurrentDateTimeLocal,
  getLatestConsultation,
  isValidIndianMobile,
  sanitizeMobileInput
} from './opUtils';

const BLOOD_GROUPS = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-'];

const EMPTY_DONOR = {
  fullName: '',
  dob: '',
  age: '',
  gender: 'Male',
  mobileNumber: '',
  address: '',
  bloodGroup: '',
  idProofType: 'Aadhaar',
  idProofNumber: '',
  donorType: 'VOLUNTARY',
  previousDonation: false,
  lastDonationDate: '',
  weightKg: '',
  hemoglobinGdl: '',
  bpSystolic: '',
  bpDiastolic: '',
  pulseBpm: '',
  deferralStatus: 'FIT',
  deferralReason: '',
  deferralUntilDate: ''
};

const EMPTY_COLLECTION = {
  donorId: '',
  donationType: 'WHOLE_BLOOD',
  collectionDateTime: getCurrentDateTimeLocal(),
  collectionBagNumber: '',
  bagType: 'TRIPLE',
  collectionVolumeMl: '450',
  phlebotomist: '',
  collectionSite: 'Left Antecubital Vein',
  adverseReaction: 'None',
  collectionStatus: 'COMPLETED'
};

export default function BloodBankDonorCollectionScreen({ canEdit = false, user }) {
  const [donors, setDonors] = useState([]);
  const [collections, setCollections] = useState([]);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState({ type: '', text: '' });

  const [donorForm, setDonorForm] = useState(EMPTY_DONOR);
  const [editingDonorId, setEditingDonorId] = useState(null);
  const [savingDonor, setSavingDonor] = useState(false);

  const [collectionForm, setCollectionForm] = useState(() => ({
    ...EMPTY_COLLECTION,
    phlebotomist: user?.fullName || ''
  }));
  const [savingCollection, setSavingCollection] = useState(false);

  const [donorQuery, setDonorQuery] = useState('');
  const [deferralFilter, setDeferralFilter] = useState('ALL');

  const [opPatientQuery, setOpPatientQuery] = useState('');
  const [opPatientResults, setOpPatientResults] = useState([]);
  const [opSearching, setOpSearching] = useState(false);
  const [opHasSearched, setOpHasSearched] = useState(false);
  const [linkedOpPatient, setLinkedOpPatient] = useState(null);

  const loadAll = async () => {
    setLoading(true);
    try {
      const [dRes, cRes] = await Promise.all([
        getBloodBankDonors({ query: donorQuery.trim() || undefined, deferralStatus: deferralFilter }),
        getBloodBankCollections({})
      ]);
      setDonors(dRes.data || []);
      setCollections(cRes.data || []);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load donors and collections.') });
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    loadAll();
  }, [deferralFilter]);

  const handleSearchOpPatients = async e => {
    if (e) e.preventDefault();
    const trimmed = opPatientQuery.trim();
    if (!trimmed) {
      setOpPatientResults([]);
      setOpHasSearched(false);
      return;
    }
    setOpSearching(true);
    setOpHasSearched(true);
    try {
      const { data } = await searchPatients(trimmed);
      setOpPatientResults((data || []).slice(0, 15));
    } catch (err) {
      setOpPatientResults([]);
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to search OP patients.') });
    } finally {
      setOpSearching(false);
    }
  };

  const applyOpPatientToDonor = p => {
    const fullName = [p.firstName, p.middleName, p.lastName]
      .filter(Boolean)
      .join(' ')
      .trim();
    const formattedAddr = formatRecordAddress(p);
    const normalizedGender =
      p.gender === 'Female' || p.gender === 'Other' || p.gender === 'Male' ? p.gender : 'Male';

    setLinkedOpPatient(p);
    setOpPatientResults([]);
    setOpHasSearched(false);
    setOpPatientQuery('');
    setDonorForm(prev => ({
      ...prev,
      fullName: fullName || prev.fullName,
      dob: p.dateOfBirth || prev.dob,
      age: p.age ?? prev.age,
      gender: normalizedGender,
      mobileNumber: p.mobileNumber || prev.mobileNumber,
      address: formattedAddr && formattedAddr !== '—' ? formattedAddr : p.address || prev.address,
      idProofType: p.aadharNumber ? 'Aadhaar' : prev.idProofType,
      idProofNumber: p.aadharNumber || prev.idProofNumber
    }));
  };

  const clearLinkedOpPatient = () => {
    setLinkedOpPatient(null);
    setOpPatientQuery('');
    setOpPatientResults([]);
    setOpHasSearched(false);
  };

  const handleSaveDonor = async e => {
    e.preventDefault();
    const cleanMobile = sanitizeMobileInput(donorForm.mobileNumber);
    if (!isValidIndianMobile(cleanMobile)) {
      setNotice({ type: 'error', text: 'Mobile Number must be 10 digits starting from 6.' });
      return;
    }
    setSavingDonor(true);
    setNotice({ type: '', text: '' });
    try {
      const payload = {
        ...donorForm,
        mobileNumber: cleanMobile,
        dob: donorForm.dob || null,
        age: donorForm.age ? Number(donorForm.age) : null,
        lastDonationDate: donorForm.lastDonationDate || null,
        weightKg: donorForm.weightKg ? Number(donorForm.weightKg) : null,
        hemoglobinGdl: donorForm.hemoglobinGdl ? Number(donorForm.hemoglobinGdl) : null,
        bpSystolic: donorForm.bpSystolic ? Number(donorForm.bpSystolic) : null,
        bpDiastolic: donorForm.bpDiastolic ? Number(donorForm.bpDiastolic) : null,
        pulseBpm: donorForm.pulseBpm ? Number(donorForm.pulseBpm) : null,
        deferralUntilDate: donorForm.deferralUntilDate || null
      };

      const res = editingDonorId
        ? await updateBloodBankDonor(editingDonorId, payload)
        : await createBloodBankDonor(payload);

      setNotice({
        type: 'success',
        text: editingDonorId
          ? `Donor ${res.data.donorCode} updated.`
          : `Donor ${res.data.donorCode} (${res.data.fullName}) registered.`
      });
      setDonorForm(EMPTY_DONOR);
      setEditingDonorId(null);
      clearLinkedOpPatient();
      if (res.data?.deferralStatus === 'FIT') {
        setCollectionForm(prev => ({ ...prev, donorId: String(res.data.id) }));
      }
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to save donor.') });
    } finally {
      setSavingDonor(false);
    }
  };

  const handleRecordCollection = async e => {
    e.preventDefault();
    setSavingCollection(true);
    setNotice({ type: '', text: '' });
    try {
      const res = await createBloodBankCollection({
        ...collectionForm,
        donorId: Number(collectionForm.donorId),
        collectionDateTime: formatDateTimePayload(collectionForm.collectionDateTime),
        collectionVolumeMl: collectionForm.collectionVolumeMl
          ? Number(collectionForm.collectionVolumeMl)
          : null
      });
      setNotice({
        type: 'success',
        text: `Collection ${res.data.donationCode} (Bag ${res.data.collectionBagNumber}) saved.`
      });
      setCollectionForm({
        ...EMPTY_COLLECTION,
        collectionDateTime: getCurrentDateTimeLocal(),
        phlebotomist: user?.fullName || ''
      });
      await loadAll();
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to record blood collection.') });
    } finally {
      setSavingCollection(false);
    }
  };

  const fitDonors = donors.filter(d => d.deferralStatus === 'FIT');

  return (
    <div className="old-reg-stack">
      {notice.text && (
        <div className={`notice ${notice.type === 'error' ? 'error' : 'success'}`}>{notice.text}</div>
      )}

      {canEdit && (
        <>
          <div className="card search-card">
            <div className="section-title">
              <div className="section-icon">
                <UserCheck size={18} />
              </div>
              <div>
                <h2>Select Existing OP Registered Patient</h2>
                <p>Search using PMRN, OPID, patient name or mobile number.</p>
              </div>
            </div>

            <form className="searchbar" onSubmit={handleSearchOpPatients}>
              <input
                value={opPatientQuery}
                onChange={e => setOpPatientQuery(e.target.value)}
                placeholder="Enter PMRN, OPID, name or mobile number"
              />
              <button type="submit" className="btn primary" disabled={opSearching}>
                <Search size={16} /> {opSearching ? 'Searching...' : 'Search'}
              </button>
              {(opPatientQuery || opHasSearched) && (
                <button
                  type="button"
                  className="btn outline"
                  onClick={() => {
                    setOpPatientQuery('');
                    setOpPatientResults([]);
                    setOpHasSearched(false);
                  }}
                >
                  Clear
                </button>
              )}
            </form>

            {opPatientResults.length > 0 ? (
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>PMRN / Latest OPID</th>
                      <th>Patient name</th>
                      <th>Age / Gender</th>
                      <th>Address</th>
                      <th></th>
                    </tr>
                  </thead>
                  <tbody>
                    {opPatientResults.map(p => {
                      const latest = getLatestConsultation(p);
                      return (
                        <tr key={p.id}>
                          <td>
                            <b>{p.pmrn}</b>
                            <small>{latest?.opid || p.opid || '—'}</small>
                          </td>
                          <td>
                            <b>{formatPatientName(p)}</b>
                            <small>{p.mobileNumber || 'No mobile'}</small>
                          </td>
                          <td>
                            {formatAgeDisplay(p.age, p.ageUnit)} / {p.gender || '—'}
                          </td>
                          <td style={{ fontSize: 12 }}>{formatRecordAddress(p)}</td>
                          <td>
                            <button
                              type="button"
                              className="btn primary btn-sm"
                              onClick={() => applyOpPatientToDonor(p)}
                            >
                              <UserCheck size={14} /> Select patient
                            </button>
                          </td>
                        </tr>
                      );
                    })}
                  </tbody>
                </table>
              </div>
            ) : (
              opHasSearched &&
              !opSearching && (
                <div className="empty">
                  No matching OP patients found. Try searching with another PMRN, OPID, name or mobile number.
                </div>
              )
            )}
          </div>

          <div className="card form-card">
            <div className="section-title">
              <div className="section-icon" style={{ background: '#fee2e2', color: '#b91c1c' }}>
                <UserPlus size={18} />
              </div>
              <div>
                <h2>1. Donor Registration &amp; Medical Screening</h2>
                <p>Register donors, record hemoglobin/vitals, and certify FIT or DEFERRED status.</p>
              </div>
            </div>

            {linkedOpPatient && (
              <div className="saved-ticket" style={{ marginBottom: 14 }}>
                <div>
                  <b>Selected OP Patient: {formatPatientName(linkedOpPatient)}</b>
                  <span>
                    PMRN: {linkedOpPatient.pmrn || '—'} · OPID: {getLatestConsultation(linkedOpPatient)?.opid || linkedOpPatient.opid || '—'} · Mob: {linkedOpPatient.mobileNumber || '—'}
                  </span>
                </div>
                <button type="button" className="btn outline btn-sm" onClick={clearLinkedOpPatient}>
                  <X size={14} /> Clear Selection
                </button>
              </div>
            )}

            <form onSubmit={handleSaveDonor} className="form-grid">
            <div className="field">
              <label>Donor Full Name *</label>
              <input
                required
                value={donorForm.fullName}
                onChange={e => setDonorForm({ ...donorForm, fullName: e.target.value })}
                placeholder="Full name"
              />
            </div>
            <div className="field">
              <label>Date of Birth</label>
              <input
                type="date"
                value={donorForm.dob}
                onChange={e => setDonorForm({ ...donorForm, dob: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Age (yrs)</label>
              <input
                type="number"
                min="18"
                max="65"
                value={donorForm.age}
                onChange={e => setDonorForm({ ...donorForm, age: e.target.value })}
                placeholder="Auto from DOB or enter"
              />
            </div>
            <div className="field">
              <label>Gender *</label>
              <select
                value={donorForm.gender}
                onChange={e => setDonorForm({ ...donorForm, gender: e.target.value })}
              >
                <option value="Male">Male</option>
                <option value="Female">Female</option>
                <option value="Other">Other</option>
              </select>
            </div>
            <div className="field">
              <label>Mobile Number *</label>
              <input
                type="text"
                required
                inputMode="numeric"
                maxLength={10}
                pattern="[6-9][0-9]{9}"
                title="10-digit mobile number starting from 6"
                value={donorForm.mobileNumber}
                onChange={e =>
                  setDonorForm({
                    ...donorForm,
                    mobileNumber: sanitizeMobileInput(e.target.value)
                  })
                }
                placeholder="Enter 10-digit Mobile number"
              />
            </div>
            <div className="field">
              <label>Blood Group *</label>
              <select
                required
                value={donorForm.bloodGroup}
                onChange={e => setDonorForm({ ...donorForm, bloodGroup: e.target.value })}
              >
                <option value="">-- Select Blood Group --</option>
                {BLOOD_GROUPS.map(bg => (
                  <option key={bg} value={bg}>
                    {bg}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Donor Type</label>
              <select
                value={donorForm.donorType}
                onChange={e => setDonorForm({ ...donorForm, donorType: e.target.value })}
              >
                <option value="VOLUNTARY">Voluntary</option>
                <option value="REPLACEMENT">Replacement</option>
                <option value="CAMP">Camp</option>
                <option value="APHERESIS">Apheresis</option>
              </select>
            </div>
            <div className="field">
              <label>ID Proof Type</label>
              <select
                value={donorForm.idProofType}
                onChange={e => setDonorForm({ ...donorForm, idProofType: e.target.value })}
              >
                <option value="Aadhaar">Aadhaar</option>
                <option value="PAN">PAN</option>
                <option value="Driving License">Driving License</option>
                <option value="Passport">Passport</option>
              </select>
            </div>
            <div className="field">
              <label>ID Proof Number</label>
              <input
                value={donorForm.idProofNumber}
                onChange={e => setDonorForm({ ...donorForm, idProofNumber: e.target.value })}
                placeholder="Document number"
              />
            </div>
            <div className="field" style={{ gridColumn: 'span 2' }}>
              <label>Address</label>
              <input
                value={donorForm.address}
                onChange={e => setDonorForm({ ...donorForm, address: e.target.value })}
                placeholder="Residential address"
              />
            </div>
            <div className="field">
              <label style={{ display: 'flex', alignItems: 'center', gap: 6 }}>
                <input
                  type="checkbox"
                  checked={donorForm.previousDonation}
                  onChange={e => setDonorForm({ ...donorForm, previousDonation: e.target.checked })}
                  style={{ width: 'auto' }}
                />
                Previous Donation
              </label>
              <input
                type="date"
                value={donorForm.lastDonationDate}
                onChange={e => setDonorForm({ ...donorForm, lastDonationDate: e.target.value })}
                disabled={!donorForm.previousDonation}
              />
            </div>

            <div className="field">
              <label>Weight (kg)</label>
              <input
                type="number"
                step="0.1"
                value={donorForm.weightKg}
                onChange={e => setDonorForm({ ...donorForm, weightKg: e.target.value })}
                placeholder=">= 45 kg"
              />
            </div>
            <div className="field">
              <label>Hemoglobin (g/dL)</label>
              <input
                type="number"
                step="0.1"
                value={donorForm.hemoglobinGdl}
                onChange={e => setDonorForm({ ...donorForm, hemoglobinGdl: e.target.value })}
                placeholder=">= 12.5 g/dL"
              />
            </div>
            <div className="field">
              <label>BP (Systolic / Diastolic)</label>
              <div style={{ display: 'flex', gap: 6 }}>
                <input
                  type="number"
                  value={donorForm.bpSystolic}
                  onChange={e => setDonorForm({ ...donorForm, bpSystolic: e.target.value })}
                  placeholder="120"
                />
                <input
                  type="number"
                  value={donorForm.bpDiastolic}
                  onChange={e => setDonorForm({ ...donorForm, bpDiastolic: e.target.value })}
                  placeholder="80"
                />
              </div>
            </div>
            <div className="field">
              <label>Pulse (bpm)</label>
              <input
                type="number"
                value={donorForm.pulseBpm}
                onChange={e => setDonorForm({ ...donorForm, pulseBpm: e.target.value })}
                placeholder="72"
              />
            </div>
            <div className="field">
              <label>Fitness / Deferral Decision</label>
              <select
                value={donorForm.deferralStatus}
                onChange={e => setDonorForm({ ...donorForm, deferralStatus: e.target.value })}
              >
                <option value="FIT">FIT FOR DONATION</option>
                <option value="TEMPORARY_DEFERRED">TEMPORARY DEFERRED</option>
                <option value="PERMANENT_DEFERRED">PERMANENT DEFERRED</option>
              </select>
            </div>
            {donorForm.deferralStatus !== 'FIT' && (
              <>
                <div className="field">
                  <label>Deferral Reason</label>
                  <input
                    value={donorForm.deferralReason}
                    onChange={e => setDonorForm({ ...donorForm, deferralReason: e.target.value })}
                    placeholder="Low Hb, recent medication..."
                  />
                </div>
                <div className="field">
                  <label>Deferral Until Date</label>
                  <input
                    type="date"
                    value={donorForm.deferralUntilDate}
                    onChange={e => setDonorForm({ ...donorForm, deferralUntilDate: e.target.value })}
                  />
                </div>
              </>
            )}

            <div className="field" style={{ display: 'flex', alignItems: 'flex-end', gap: 8 }}>
              <button type="submit" className="btn primary" disabled={savingDonor}>
                {savingDonor ? 'Saving...' : editingDonorId ? 'Update Donor' : 'Register Donor'}
              </button>
              {editingDonorId && (
                <button
                  type="button"
                  className="btn outline"
                  onClick={() => {
                    setEditingDonorId(null);
                    setDonorForm(EMPTY_DONOR);
                  }}
                >
                  Cancel
                </button>
              )}
            </div>
          </form>
        </div>
        </>
      )}

      {canEdit && (
        <div className="card form-card">
          <div className="section-title">
            <div className="section-icon" style={{ background: '#ffe4e6', color: '#be123c' }}>
              <Droplet size={18} />
            </div>
            <div>
              <h2>2. Blood Collection</h2>
              <p>Collect whole blood or apheresis units from FIT donors with bag barcode traceability.</p>
            </div>
          </div>

          <form onSubmit={handleRecordCollection} className="form-grid">
            <div className="field" style={{ gridColumn: 'span 2' }}>
              <label>Select FIT Donor *</label>
              <select
                required
                value={collectionForm.donorId}
                onChange={e => setCollectionForm({ ...collectionForm, donorId: e.target.value })}
              >
                <option value="">-- Select Registered FIT Donor --</option>
                {fitDonors.map(d => (
                  <option key={d.id} value={d.id}>
                    {d.donorCode} · {d.fullName} ({d.bloodGroup}) · {d.mobileNumber}
                  </option>
                ))}
              </select>
            </div>
            <div className="field">
              <label>Donation Type</label>
              <select
                value={collectionForm.donationType}
                onChange={e => setCollectionForm({ ...collectionForm, donationType: e.target.value })}
              >
                <option value="WHOLE_BLOOD">Whole Blood</option>
                <option value="APHERESIS">Apheresis</option>
              </select>
            </div>
            <div className="field">
              <label>Collection Date &amp; Time</label>
              <input
                type="datetime-local"
                value={collectionForm.collectionDateTime}
                onChange={e => setCollectionForm({ ...collectionForm, collectionDateTime: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Collection Bag Number *</label>
              <input
                required
                value={collectionForm.collectionBagNumber}
                onChange={e => setCollectionForm({ ...collectionForm, collectionBagNumber: e.target.value })}
                placeholder="Unique bag barcode (e.g. BAG-2026-001)"
              />
            </div>
            <div className="field">
              <label>Bag Type</label>
              <select
                value={collectionForm.bagType}
                onChange={e => setCollectionForm({ ...collectionForm, bagType: e.target.value })}
              >
                <option value="SINGLE">Single</option>
                <option value="DOUBLE">Double</option>
                <option value="TRIPLE">Triple</option>
                <option value="QUADRUPLE">Quadruple</option>
              </select>
            </div>
            <div className="field">
              <label>Collection Volume (mL)</label>
              <input
                type="number"
                value={collectionForm.collectionVolumeMl}
                onChange={e => setCollectionForm({ ...collectionForm, collectionVolumeMl: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Phlebotomist</label>
              <input
                value={collectionForm.phlebotomist}
                onChange={e => setCollectionForm({ ...collectionForm, phlebotomist: e.target.value })}
                placeholder="Staff name"
              />
            </div>
            <div className="field">
              <label>Collection Site</label>
              <input
                value={collectionForm.collectionSite}
                onChange={e => setCollectionForm({ ...collectionForm, collectionSite: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Adverse Reaction</label>
              <input
                value={collectionForm.adverseReaction}
                onChange={e => setCollectionForm({ ...collectionForm, adverseReaction: e.target.value })}
              />
            </div>
            <div className="field">
              <label>Collection Status</label>
              <select
                value={collectionForm.collectionStatus}
                onChange={e => setCollectionForm({ ...collectionForm, collectionStatus: e.target.value })}
              >
                <option value="COMPLETED">COMPLETED</option>
                <option value="FAILED">FAILED</option>
              </select>
            </div>
            <div className="field" style={{ display: 'flex', alignItems: 'flex-end' }}>
              <button type="submit" className="btn primary" disabled={savingCollection}>
                {savingCollection ? 'Saving...' : 'Save Blood Collection'}
              </button>
            </div>
          </form>
        </div>
      )}

      <div className="card search-card">
        <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', gap: 10, flexWrap: 'wrap', marginBottom: 12 }}>
          <h2 style={{ margin: 0 }}>Registered Donors &amp; Screening ({donors.length})</h2>
          <div style={{ display: 'flex', gap: 8, flexWrap: 'wrap' }}>
            <input
              value={donorQuery}
              onChange={e => setDonorQuery(e.target.value)}
              placeholder="Search Donor Code / Name / Mobile..."
              style={{ minWidth: 220 }}
            />
            <select value={deferralFilter} onChange={e => setDeferralFilter(e.target.value)}>
              <option value="ALL">All Statuses</option>
              <option value="FIT">FIT</option>
              <option value="TEMPORARY_DEFERRED">TEMPORARY DEFERRED</option>
              <option value="PERMANENT_DEFERRED">PERMANENT DEFERRED</option>
            </select>
            <button type="button" className="btn outline btn-sm" onClick={loadAll} disabled={loading}>
              <RefreshCw size={14} /> Search
            </button>
          </div>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Donor ID</th>
                <th>Name / Mobile</th>
                <th>Group</th>
                <th>Type</th>
                <th>Vitals (Wt / Hb / BP)</th>
                <th>Screening Status</th>
                {canEdit && <th>Action</th>}
              </tr>
            </thead>
            <tbody>
              {donors.length === 0 ? (
                <tr>
                  <td colSpan={canEdit ? 7 : 6} style={{ textAlign: 'center', color: '#64748b' }}>
                    No donors found.
                  </td>
                </tr>
              ) : (
                donors.map(d => (
                  <tr key={d.id}>
                    <td><strong>{d.donorCode}</strong></td>
                    <td>
                      <div>{d.fullName} ({d.gender}, {d.age ?? '—'}y)</div>
                      <div style={{ fontSize: 12, color: '#64748b' }}>{d.mobileNumber}</div>
                    </td>
                    <td>
                      <span className="pill" style={{ background: '#fee2e2', color: '#991b1b', fontWeight: 700 }}>
                        {d.bloodGroup}
                      </span>
                    </td>
                    <td>{d.donorType}</td>
                    <td style={{ fontSize: 12 }}>
                      Wt: {d.weightKg ?? '—'} kg · Hb: {d.hemoglobinGdl ?? '—'} · BP: {d.bpSystolic ?? '—'}/{d.bpDiastolic ?? '—'}
                    </td>
                    <td>
                      <span
                        className="pill"
                        style={
                          d.deferralStatus === 'FIT'
                            ? { background: '#dcfce7', color: '#166534' }
                            : { background: '#fee2e2', color: '#991b1b' }
                        }
                      >
                        {d.deferralStatus}
                      </span>
                      {d.deferralReason && <div style={{ fontSize: 11, color: '#64748b' }}>{d.deferralReason}</div>}
                    </td>
                    {canEdit && (
                      <td style={{ display: 'flex', gap: 6 }}>
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => {
                            setEditingDonorId(d.id);
                            setDonorForm({
                              fullName: d.fullName || '',
                              dob: d.dob || '',
                              age: d.age ?? '',
                              gender: d.gender || 'Male',
                              mobileNumber: d.mobileNumber || '',
                              address: d.address || '',
                              bloodGroup: d.bloodGroup || '',
                              idProofType: d.idProofType || 'Aadhaar',
                              idProofNumber: d.idProofNumber || '',
                              donorType: d.donorType || 'VOLUNTARY',
                              previousDonation: Boolean(d.previousDonation),
                              lastDonationDate: d.lastDonationDate || '',
                              weightKg: d.weightKg ?? '',
                              hemoglobinGdl: d.hemoglobinGdl ?? '',
                              bpSystolic: d.bpSystolic ?? '',
                              bpDiastolic: d.bpDiastolic ?? '',
                              pulseBpm: d.pulseBpm ?? '',
                              deferralStatus: d.deferralStatus || 'FIT',
                              deferralReason: d.deferralReason || '',
                              deferralUntilDate: d.deferralUntilDate || ''
                            });
                          }}
                        >
                          Edit
                        </button>
                        {d.deferralStatus === 'FIT' && (
                          <button
                            type="button"
                            className="btn outline btn-sm"
                            onClick={() => setCollectionForm(prev => ({ ...prev, donorId: String(d.id) }))}
                          >
                            Collect
                          </button>
                        )}
                      </td>
                    )}
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>

      <div className="card search-card">
        <h2 style={{ marginBottom: 12 }}>Recent Blood Collections ({collections.length})</h2>
        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>Donation ID</th>
                <th>Donor</th>
                <th>Blood Group</th>
                <th>Bag No &amp; Type</th>
                <th>Type / Volume</th>
                <th>Collection Date</th>
                <th>Collection Status</th>
                <th>Lab TTI Status</th>
              </tr>
            </thead>
            <tbody>
              {collections.length === 0 ? (
                <tr>
                  <td colSpan={8} style={{ textAlign: 'center', color: '#64748b' }}>
                    No blood collections recorded yet.
                  </td>
                </tr>
              ) : (
                collections.map(c => (
                  <tr key={c.id}>
                    <td><strong>{c.donationCode}</strong></td>
                    <td>
                      <div>{c.donorName}</div>
                      <div style={{ fontSize: 12, color: '#64748b' }}>{c.donorCode}</div>
                    </td>
                    <td>
                      <span className="pill" style={{ background: '#fee2e2', color: '#991b1b', fontWeight: 700 }}>
                        {c.bloodGroup}
                      </span>
                    </td>
                    <td>
                      <strong>{c.collectionBagNumber}</strong> ({c.bagType})
                    </td>
                    <td>
                      {c.donationType} · {c.collectionVolumeMl ?? '—'} mL
                    </td>
                    <td>{String(c.collectionDateTime || '').replace('T', ' ').slice(0, 16)}</td>
                    <td>{c.collectionStatus}</td>
                    <td>
                      <span
                        className="pill"
                        style={
                          c.labStatus === 'SUITABLE'
                            ? { background: '#dcfce7', color: '#166534' }
                            : c.labStatus === 'REACTIVE'
                              ? { background: '#fee2e2', color: '#991b1b' }
                              : { background: '#fef3c7', color: '#92400e' }
                        }
                      >
                        {c.labStatus}
                      </span>
                    </td>
                  </tr>
                ))
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
