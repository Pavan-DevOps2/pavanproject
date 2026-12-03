import React, { useEffect, useState } from 'react';
import { Edit3, MapPin, PlusCircle, Power, RotateCcw } from 'lucide-react';
import {
  createAddress,
  getAddresses,
  toggleAddressStatus,
  updateAddress
} from './api';
import { extractErrorMessage } from './opUtils';

const emptyForm = {
  locality: '',
  village: '',
  mandal: '',
  district: '',
  state: 'Telangana',
  country: 'India',
  pin: '',
  mobileNumber: ''
};

export default function AddressManager({ onChanged }) {
  const [addresses, setAddresses] = useState([]);
  const [form, setForm] = useState(emptyForm);
  const [editingId, setEditingId] = useState(null);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  const loadAll = () => {
    getAddresses(true, true)
      .then(({ data }) => setAddresses(data || []))
      .catch(err => {
        setIsSuccess(false);
        setNotice(extractErrorMessage(err, 'Failed to load addresses.'));
      });
  };

  useEffect(() => {
    loadAll();
  }, []);

  const resetForm = () => {
    setForm(emptyForm);
    setEditingId(null);
  };

  const handleSubmit = async e => {
    e.preventDefault();
    if (
      !form.locality.trim() &&
      !form.village.trim() &&
      !form.mandal.trim() &&
      !form.district.trim() &&
      !form.pin.trim()
    ) {
      setIsSuccess(false);
      setNotice('Enter at least one of Locality, Village, Mandal, District, or Pin.');
      return;
    }
    setBusy(true);
    setNotice('');
    try {
      const payload = {
        locality: form.locality.trim() || null,
        village: form.village.trim() || null,
        mandal: form.mandal.trim() || null,
        district: form.district.trim() || null,
        state: form.state.trim() || null,
        country: form.country.trim() || null,
        pin: form.pin.trim() || null,
        mobileNumber: form.mobileNumber.trim() || null
      };
      if (editingId) {
        await updateAddress(editingId, payload);
        setIsSuccess(true);
        setNotice('Address updated in address table.');
      } else {
        await createAddress(payload);
        setIsSuccess(true);
        setNotice('New address added to address table.');
      }
      resetForm();
      loadAll();
      if (onChanged) onChanged();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Unable to save address.'));
    } finally {
      setBusy(false);
    }
  };

  const startEdit = addr => {
    setEditingId(addr.id);
    setForm({
      locality: addr.locality || '',
      village: addr.village || '',
      mandal: addr.mandal || '',
      district: addr.district || '',
      state: addr.state || '',
      country: addr.country || '',
      pin: addr.pin || '',
      mobileNumber: addr.mobileNumber || ''
    });
    setNotice('');
  };

  const handleToggleStatus = async addr => {
    try {
      const { data } = await toggleAddressStatus(addr.id);
      setIsSuccess(true);
      setNotice(`Address marked ${data.active ? 'Active' : 'Inactive'}.`);
      loadAll();
      if (onChanged) onChanged();
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Unable to update address status.'));
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <MapPin size={18} />
          </div>
          <div>
            <h2>{editingId ? 'Edit Address' : 'Add New Address'}</h2>
            <p>
              Manage address master entries in the <code>address</code> table for quick selection
              during patient registration.
            </p>
          </div>
        </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`}>{notice}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-grid">
            <div className="field">
              <label>Locality</label>
              <input
                value={form.locality}
                onChange={e => setForm(f => ({ ...f, locality: e.target.value }))}
                placeholder="e.g. Madhapur"
              />
            </div>
            <div className="field">
              <label>Village</label>
              <input
                value={form.village}
                onChange={e => setForm(f => ({ ...f, village: e.target.value }))}
                placeholder="e.g. Madhapur"
              />
            </div>
            <div className="field">
              <label>Mandal</label>
              <input
                value={form.mandal}
                onChange={e => setForm(f => ({ ...f, mandal: e.target.value }))}
                placeholder="e.g. Serilingampally"
              />
            </div>
            <div className="field">
              <label>District</label>
              <input
                value={form.district}
                onChange={e => setForm(f => ({ ...f, district: e.target.value }))}
                placeholder="e.g. Rangareddy"
              />
            </div>
            <div className="field">
              <label>State</label>
              <input
                value={form.state}
                onChange={e => setForm(f => ({ ...f, state: e.target.value }))}
                placeholder="e.g. Telangana"
              />
            </div>
            <div className="field">
              <label>Country</label>
              <input
                value={form.country}
                onChange={e => setForm(f => ({ ...f, country: e.target.value }))}
                placeholder="e.g. India"
              />
            </div>
            <div className="field">
              <label>Pin</label>
              <input
                value={form.pin}
                onChange={e => setForm(f => ({ ...f, pin: e.target.value }))}
                placeholder="e.g. 500081"
              />
            </div>
            <div className="field">
              <label>Mobile Number</label>
              <input
                value={form.mobileNumber}
                onChange={e => setForm(f => ({ ...f, mobileNumber: e.target.value }))}
                placeholder="Optional contact number"
              />
            </div>
          </div>

          <div className="form-actions">
            {editingId && (
              <button type="button" className="btn light" onClick={resetForm}>
                <RotateCcw size={16} /> Cancel edit
              </button>
            )}
            <button type="submit" className="btn primary" disabled={busy}>
              <PlusCircle size={16} />{' '}
              {busy ? 'Saving...' : editingId ? 'Update Address' : 'Add Address'}
            </button>
          </div>
        </form>
      </div>

      <div className="card search-card">
        <div className="section-title">
          <div className="section-icon">
            <MapPin size={18} />
          </div>
          <div>
            <h2>Address Records ({addresses.length})</h2>
            <p>Active addresses are available to select in New Registration.</p>
          </div>
        </div>

        <div className="table-wrap">
          <table>
            <thead>
              <tr>
                <th>#</th>
                <th>Locality</th>
                <th>Village</th>
                <th>Mandal</th>
                <th>District</th>
                <th>State / Country</th>
                <th>Pin</th>
                <th>Mobile Number</th>
                <th>Status</th>
                <th>Actions</th>
              </tr>
            </thead>
            <tbody>
              {addresses.map((a, idx) => (
                <tr key={a.id}>
                  <td>{idx + 1}</td>
                  <td>{a.locality || '—'}</td>
                  <td>{a.village || '—'}</td>
                  <td>{a.mandal || '—'}</td>
                  <td>{a.district || '—'}</td>
                  <td>{[a.state, a.country].filter(Boolean).join(', ') || '—'}</td>
                  <td>{a.pin || '—'}</td>
                  <td>{a.mobileNumber || '—'}</td>
                  <td>
                    <span className={`badge ${a.active ? 'reg-new' : 'locked-badge'}`}>
                      {a.active ? 'Active' : 'Inactive'}
                    </span>
                  </td>
                  <td>
                    <div className="row-actions">
                      <button
                        type="button"
                        className="btn outline btn-sm"
                        onClick={() => startEdit(a)}
                      >
                        <Edit3 size={14} /> Edit
                      </button>
                      <button
                        type="button"
                        className="btn light btn-sm"
                        onClick={() => handleToggleStatus(a)}
                      >
                        <Power size={14} /> {a.active ? 'Disable' : 'Enable'}
                      </button>
                    </div>
                  </td>
                </tr>
              ))}
              {addresses.length === 0 && (
                <tr>
                  <td colSpan="10">No saved addresses yet. Add a new address above.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
