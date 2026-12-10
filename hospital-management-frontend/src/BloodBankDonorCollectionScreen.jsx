import React, { useEffect, useState } from 'react';
import { Droplet, ExternalLink, RefreshCw, Search, UserCheck, UserPlus, X } from 'lucide-react';
import AddressFilterInput from './AddressFilterInput';
import AsyncPatientSearchInput from './AsyncPatientSearchInput';
import PaginationBar, { usePagination } from './PaginationBar';
import {
  createBloodBankCollection,
  createBloodBankDonor,
  getAddresses,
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

const BLOOD_GROUPS = ['A+', 'A-', 'B+', 'B-', 'AB+', 'AB-', 'O+', 'O-', 'Other'];

const BAG_TYPE_LABELS = {
  SINGLE: 'Single',
  DOUBLE: 'Double',
  DOUBLE_SAGM: 'Double - SAGM',
  TRIPLE: 'Triple',
  TRIPLE_SAGM: 'Triple - SAGM',
  QUADRUPLE: 'Quadruple',
  QUADRUPLE_SAGM: 'Quadruple - SAGM'
};

const EMPTY_DONOR = {
  fullName: '',
  dob: '',
  age: '',
  gender: '',
  mobileNumber: '',
  address: '',
  bloodGroup: '',
  idProofType: '',
  idProofNumber: '',
  hasAbha: false,
  donorType: '',
  previousDonation: false,
  lastDonationDate: '',
  weightKg: '',
  hemoglobinGdl: '',
  bpSystolic: '',
  bpDiastolic: '',
  pulseBpm: '',
  deferralStatus: '',
  deferralReason: '',
  deferralUntilDate: ''
};

const EMPTY_COLLECTION = {
  donorId: '',
  collectionDateTime: getCurrentDateTimeLocal(),
  collectionBagNumber: '',
  bagType: '',
  collectionVolumeMl: '',
  phlebotomist: '',
  collectionSite: '',
  adverseReaction: '',
  collectionStatus: ''
};

export default function BloodBankDonorCollectionScreen({ canEdit = false, user }) {
  const [donors, setDonors] = useState([]);
  const [collections, setCollections] = useState([]);
  const [loading, setLoading] = useState(false);
  const [notice, setNotice] = useState({ type: '', text: '' });

  const [donorForm, setDonorForm] = useState(EMPTY_DONOR);
  const [editingDonorId, setEditingDonorId] = useState(null);
  const [savingDonor, setSavingDonor] = useState(false);

  const [collectionForm, setCollectionForm] = useState(EMPTY_COLLECTION);
  const [savingCollection, setSavingCollection] = useState(false);

  const [savedAddresses, setSavedAddresses] = useState([]);
  const [donorQuery, setDonorQuery] = useState('');
  const [deferralFilter, setDeferralFilter] = useState('ALL');

  const [opPatientQuery, setOpPatientQuery] = useState('');
  const [opPatientResults, setOpPatientResults] = useState([]);
  const [opSearching, setOpSearching] = useState(false);
  const [opHasSearched, setOpHasSearched] = useState(false);
  const [linkedOpPatient, setLinkedOpPatient] = useState(null);
  const opResultsPag = usePagination(opPatientResults, 10);
  const donorsPag = usePagination(donors, 10);
  const collectionsPag = usePagination(collections, 10);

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

  useEffect(() => {
    getAddresses()
      .then(({ data }) => setSavedAddresses(data || []))
      .catch(() => setSavedAddresses([]));
  }, []);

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
      setOpPatientResults(data || []);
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
      p.gender === 'Female' || p.gender === 'Other' || p.gender === 'Male' ? p.gender : '';

    setLinkedOpPatient(p);
    setOpPatientResults([]);
    setOpHasSearched(false);
    setOpPatientQuery('');
    setDonorForm(prev => ({
      ...prev,
      fullName: fullName || prev.fullName,
      dob: p.dateOfBirth || prev.dob,
      age: p.age ?? prev.age,
      gender: normalizedGender || prev.gender,
      mobileNumber: p.mobileNumber || prev.mobileNumber,
      address: formattedAddr && formattedAddr !== '—' ? formattedAddr : p.address || prev.address,
      idProofType: p.aadharNumber ? 'Aadhaar' : p.abhaId ? 'ABHA' : prev.idProofType,
      idProofNumber: p.aadharNumber || p.abhaId || prev.idProofNumber,
      hasAbha: !p.aadharNumber && Boolean(p.abhaId) ? true : prev.hasAbha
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
    if (!donorForm.age) {
      setNotice({ type: 'error', text: 'Age (yrs) is required.' });
      return;
    }
    const cleanMobile = sanitizeMobileInput(donorForm.mobileNumber);
    if (!isValidIndianMobile(cleanMobile)) {
      setNotice({ type: 'error', text: 'Mobile Number must be 10 digits starting from 6.' });
      return;
    }
    if (!donorForm.idProofType) {
      setNotice({ type: 'error', text: 'ID Proof Type is required.' });
      return;
    }

    let finalIdProofNumber = (donorForm.idProofNumber || '').trim();
    if (donorForm.idProofType === 'Aadhaar') {
      const cleanAadhaar = finalIdProofNumber.replace(/\D/g, '');
      if (cleanAadhaar.length !== 12) {
        setNotice({ type: 'error', text: 'Please enter a valid 12-digit Aadhaar number.' });
        return;
      }
      finalIdProofNumber = cleanAadhaar;
    } else if (donorForm.idProofType === 'ABHA') {
      if (!donorForm.hasAbha || !finalIdProofNumber) {
        setNotice({ type: 'error', text: 'ABHA ID is required when ID Proof Type is ABHA.' });
        return;
      }
      if (!/^[a-zA-Z0-9._@-]{4,32}$/.test(finalIdProofNumber)) {
        setNotice({ type: 'error', text: 'Please enter a valid ABHA ID (4-32 characters).' });
        return;
      }
    } else if (!finalIdProofNumber) {
      setNotice({ type: 'error', text: 'ID Proof Number is required.' });
      return;
    }

    setSavingDonor(true);
    setNotice({ type: '', text: '' });
    try {
      const { hasAbha: _ignoredHasAbha, ...donorFields } = donorForm;
      const payload = {
        ...donorFields,
        idProofNumber: finalIdProofNumber,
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
        collectionDateTime: getCurrentDateTimeLocal()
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
                <p>Search using UHID, OPID, patient name or mobile number.</p>
              </div>
            </div>

            <form className="searchbar" onSubmit={handleSearchOpPatients}>
              <AsyncPatientSearchInput
                value={opPatientQuery}
                onChange={setOpPatientQuery}
                fetchResults={q => searchPatients(q).then(r => r.data || [])}
                getOptionKey={p => p.id}
                renderPrimary={p => `${formatPatientName(p)} (${p.pmrn})`}
                renderSecondary={p => {
                  const latest = getLatestConsultation(p);
                  return `OPID: ${latest?.opid || p.opid || '-'} · ${p.mobileNumber || '-'} · ${formatRecordAddress(p)}`;
                }}
                onSelect={p => applyOpPatientToDonor(p)}
                placeholder="Enter min 3 characters (UHID, OPID, name, or mobile)..."
                emptyText="No matching OP patients found."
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
              <>
              <div className="table-wrap">
                <table>
                  <thead>
                    <tr>
                      <th>UHID / Latest OPID</th>
                      <th>Patient name</th>
                      <th>Age / Gender</th>
                      <th>Address</th>
                      <th></th>
                    </tr>
                  </thead>
                  <tbody>
                    {opResultsPag.pagedItems.map(p => {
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
              <PaginationBar {...opResultsPag.paginationProps} />
              </>
            ) : (
              opHasSearched &&
              !opSearching && (
                <div className="empty">
                  No matching OP patients found. Try searching with another UHID, OPID, name or mobile number.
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
                    UHID: {linkedOpPatient.pmrn || '—'} · OPID: {getLatestConsultation(linkedOpPatient)?.opid || linkedOpPatient.opid || '—'} · Mob: {linkedOpPatient.mobileNumber || '—'}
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
                onChange={e => {
                  const nextDob = e.target.value;
                  let nextAge = donorForm.age;
                  if (nextDob) {
                    const birth = new Date(nextDob);
                    if (!Number.isNaN(birth.getTime())) {
                      const today = new Date();
                      let years = today.getFullYear() - birth.getFullYear();
                      const m = today.getMonth() - birth.getMonth();
                      if (m < 0 || (m === 0 && today.getDate() < birth.getDate())) {
                        years -= 1;
                      }
                      if (years >= 0) nextAge = String(years);
                    }
                  }
                  setDonorForm({ ...donorForm, dob: nextDob, age: nextAge });
                }}
              />
            </div>
            <div className="field">
              <label>Age (yrs) *</label>
              <input
                type="number"
                required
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
                required
                value={donorForm.gender}
                onChange={e => setDonorForm({ ...donorForm, gender: e.target.value })}
              >
                <option value="">-- Select Gender --</option>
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
                <option value="">-- Select Donor Type --</option>
                <option value="VOLUNTARY">Voluntary</option>
                <option value="REPLACEMENT">Replacement</option>
                <option value="CAMP">Camp</option>
                <option value="APHERESIS">Apheresis</option>
                <option value="AUTOLOGOUS">Autologous</option>
              </select>
            </div>
            <div className="field">
              <label>ID Proof Type *</label>
              <select
                required
                value={donorForm.idProofType}
                onChange={e => {
                  const nextType = e.target.value;
                  setDonorForm({
                    ...donorForm,
                    idProofType: nextType,
                    idProofNumber: '',
                    hasAbha: false
                  });
                }}
              >
                <option value="">-- Select ID Proof Type --</option>
                <option value="Aadhaar">Aadhaar</option>
                <option value="ABHA">ABHA</option>
                <option value="PAN">PAN</option>
                <option value="Driving License">Driving License</option>
                <option value="Passport">Passport</option>
              </select>
            </div>
            <div className="field">
              <label>{donorForm.idProofType === 'ABHA' ? 'ABHA ID *' : 'ID Proof Number *'}</label>
              {donorForm.idProofType === 'ABHA' ? (
                <div className="abha-field-wrap">
                  <div className="id-yes-no">
                    {!donorForm.hasAbha && (
                      <button
                        type="button"
                        className="id-choice-btn active"
                        onClick={() =>
                          setDonorForm(prev => ({ ...prev, hasAbha: false, idProofNumber: '' }))
                        }
                      >
                        No
                      </button>
                    )}
                    <button
                      type="button"
                      className={`id-choice-btn ${donorForm.hasAbha ? 'active' : ''}`}
                      title={donorForm.hasAbha ? 'Click to switch back to No' : 'Donor has ABHA ID'}
                      onClick={() =>
                        setDonorForm(prev =>
                          prev.hasAbha
                            ? { ...prev, hasAbha: false, idProofNumber: '' }
                            : { ...prev, hasAbha: true }
                        )
                      }
                    >
                      Yes
                    </button>
                    {!donorForm.hasAbha && (
                      <a
                        href="https://abha.abdm.gov.in/abha/v3/register"
                        target="_blank"
                        rel="noopener noreferrer"
                        className="id-choice-btn"
                        title="Open ABHA ID Creation Portal"
                        style={{
                          textDecoration: 'none',
                          display: 'inline-flex',
                          alignItems: 'center',
                          gap: 4,
                          borderColor: '#0d9488',
                          color: '#0d9488'
                        }}
                        onClick={() => setDonorForm(prev => ({ ...prev, hasAbha: true }))}
                      >
                        Create <ExternalLink size={11} />
                      </a>
                    )}
                  </div>
                  {donorForm.hasAbha && (
                    <input
                      type="text"
                      required
                      maxLength={32}
                      placeholder="Enter ABHA ID"
                      value={donorForm.idProofNumber}
                      onChange={e => setDonorForm({ ...donorForm, idProofNumber: e.target.value })}
                    />
                  )}
                </div>
              ) : donorForm.idProofType === 'Aadhaar' ? (
                <input
                  type="text"
                  required
                  inputMode="numeric"
                  maxLength={12}
                  pattern="\d{12}"
                  title="Enter 12-digit Aadhaar number"
                  value={donorForm.idProofNumber}
                  onChange={e =>
                    setDonorForm({
                      ...donorForm,
                      idProofNumber: e.target.value.replace(/\D/g, '').slice(0, 12)
                    })
                  }
                  placeholder="Enter 12-digit Aadhaar number"
                />
              ) : (
                <input
                  required
                  value={donorForm.idProofNumber}
                  onChange={e => setDonorForm({ ...donorForm, idProofNumber: e.target.value })}
                  placeholder={donorForm.idProofType ? 'Document number' : 'Select ID Proof Type'}
                />
              )}
            </div>
            <div className="field" style={{ gridColumn: 'span 2' }}>
              <label>Address</label>
              <AddressFilterInput
                value={donorForm.address}
                onChange={val => setDonorForm(prev => ({ ...prev, address: val }))}
                onSelect={(_, chosen) => {
                  if (!chosen) return;
                  const formatted =
                    [
                      chosen.locality,
                      chosen.village,
                      chosen.mandal,
                      chosen.district,
                      chosen.state,
                      chosen.country,
                      chosen.pin
                    ]
                      .filter(Boolean)
                      .join(', ') || 'Saved Address';
                  setDonorForm(prev => ({ ...prev, address: formatted }));
                }}
                savedAddresses={savedAddresses}
                placeholder={
                  savedAddresses.length > 0
                    ? 'Enter min 3 characters to search by locality, village, mandal, district, or pin...'
                    : 'Enter residential address'
                }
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
              <label>Fitness / Deferral Decision *</label>
              <select
                required
                value={donorForm.deferralStatus}
                onChange={e => setDonorForm({ ...donorForm, deferralStatus: e.target.value })}
              >
                <option value="">-- Select Fitness / Deferral Decision --</option>
                <option value="FIT">FIT FOR DONATION</option>
                <option value="TEMPORARY_DEFERRED">TEMPORARY DEFERRED</option>
                <option value="PERMANENT_DEFERRED">PERMANENT DEFERRED</option>
              </select>
            </div>
            {donorForm.deferralStatus && donorForm.deferralStatus !== 'FIT' && (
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
              <p>Collect blood units from FIT donors with bag barcode traceability.</p>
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
              <label>Bag Type *</label>
              <select
                required
                value={collectionForm.bagType}
                onChange={e => setCollectionForm({ ...collectionForm, bagType: e.target.value })}
              >
                <option value="">-- Select Bag Type --</option>
                <option value="SINGLE">Single</option>
                <option value="DOUBLE">Double</option>
                <option value="DOUBLE_SAGM">Double - SAGM</option>
                <option value="TRIPLE">Triple</option>
                <option value="TRIPLE_SAGM">Triple - SAGM</option>
                <option value="QUADRUPLE">Quadruple</option>
                <option value="QUADRUPLE_SAGM">Quadruple - SAGM</option>
              </select>
            </div>
            <div className="field">
              <label>Collection Volume (mL)</label>
              <input
                type="number"
                value={collectionForm.collectionVolumeMl}
                onChange={e => setCollectionForm({ ...collectionForm, collectionVolumeMl: e.target.value })}
                placeholder="e.g. 350 or 450"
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
                placeholder="e.g. Left Antecubital Vein"
              />
            </div>
            <div className="field">
              <label>Adverse Reaction</label>
              <input
                value={collectionForm.adverseReaction}
                onChange={e => setCollectionForm({ ...collectionForm, adverseReaction: e.target.value })}
                placeholder="e.g. None or reaction details"
              />
            </div>
            <div className="field">
              <label>Collection Status *</label>
              <select
                required
                value={collectionForm.collectionStatus}
                onChange={e => setCollectionForm({ ...collectionForm, collectionStatus: e.target.value })}
              >
                <option value="">-- Select Collection Status --</option>
                <option value="COMPLETED">COMPLETED</option>
                <option value="LOW_QUANTITY">Low Quantity</option>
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
                donorsPag.pagedItems.map(d => (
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
                              gender: d.gender || '',
                              mobileNumber: d.mobileNumber || '',
                              address: d.address || '',
                              bloodGroup: d.bloodGroup || '',
                              idProofType: d.idProofType || '',
                              idProofNumber: d.idProofNumber || '',
                              hasAbha: d.idProofType === 'ABHA' && Boolean(d.idProofNumber),
                              donorType: d.donorType || '',
                              previousDonation: Boolean(d.previousDonation),
                              lastDonationDate: d.lastDonationDate || '',
                              weightKg: d.weightKg ?? '',
                              hemoglobinGdl: d.hemoglobinGdl ?? '',
                              bpSystolic: d.bpSystolic ?? '',
                              bpDiastolic: d.bpDiastolic ?? '',
                              pulseBpm: d.pulseBpm ?? '',
                              deferralStatus: d.deferralStatus || '',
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
        <PaginationBar {...donorsPag.paginationProps} />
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
                <th>Volume</th>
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
                collectionsPag.pagedItems.map(c => (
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
                      <strong>{c.collectionBagNumber}</strong> ({BAG_TYPE_LABELS[c.bagType] || c.bagType})
                    </td>
                    <td>
                      {c.collectionVolumeMl ?? '—'} mL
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
        <PaginationBar {...collectionsPag.paginationProps} />
      </div>
    </div>
  );
}
