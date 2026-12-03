import React, { useEffect, useMemo, useState } from 'react';
import { Edit3, MapPin, PlusCircle, Power, RotateCcw } from 'lucide-react';
import {
  createAddress,
  getAddresses,
  toggleAddressStatus,
  updateAddress
} from './api';
import { extractErrorMessage } from './opUtils';

const emptyForm = {
  country: 'India',
  state: 'Telangana',
  district: '',
  mandal: '',
  village: '',
  locality: '',
  pin: '',
  mobileNumber: ''
};

const emptyCustomModes = {
  country: false,
  state: false,
  district: false,
  mandal: false,
  village: false,
  locality: false
};

const sameText = (a, b) =>
  (a || '').trim().toLowerCase() === (b || '').trim().toLowerCase();

function uniqueSorted(values) {
  const seen = new Map();
  for (const v of values) {
    const cleaned = (v || '').trim();
    if (!cleaned) continue;
    const key = cleaned.toLowerCase();
    if (!seen.has(key)) seen.set(key, cleaned);
  }
  return Array.from(seen.values()).sort((a, b) => a.localeCompare(b));
}

function CascadeField({
  label,
  value,
  options,
  isCustom,
  placeholder,
  optional = false,
  onSelectExisting,
  onEnterCustomMode,
  onExitCustomMode,
  onCustomChange
}) {
  const showInput = isCustom || options.length === 0;
  return (
    <div className="field">
      <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', marginBottom: 7 }}>
        <label style={{ marginBottom: 0 }}>{label}</label>
        {options.length > 0 && (
          <button
            type="button"
            onClick={() => (showInput ? onExitCustomMode() : onEnterCustomMode())}
            style={{
              border: 0,
              background: 'none',
              color: '#0d9488',
              fontSize: 11,
              fontWeight: 600,
              cursor: 'pointer',
              padding: 0
            }}
          >
            {showInput ? 'Select existing' : `+ New ${label}`}
          </button>
        )}
      </div>
      {showInput ? (
        <input
          value={value}
          onChange={e => onCustomChange(e.target.value)}
          placeholder={placeholder}
        />
      ) : (
        <select
          value={options.includes(value) ? value : ''}
          onChange={e => {
            if (e.target.value === '__NEW__') {
              onEnterCustomMode();
            } else {
              onSelectExisting(e.target.value);
            }
          }}
        >
          <option value="">
            {optional ? `None / Select ${label.toLowerCase()}` : `Select ${label.toLowerCase()}`}
          </option>
          {options.map(opt => (
            <option key={opt} value={opt}>
              {opt}
            </option>
          ))}
          <option value="__NEW__">+ Add New {label}...</option>
        </select>
      )}
    </div>
  );
}

export default function AddressManager({ onChanged }) {
  const [addresses, setAddresses] = useState([]);
  const [form, setForm] = useState(emptyForm);
  const [customModes, setCustomModes] = useState(emptyCustomModes);
  const [editingId, setEditingId] = useState(null);
  const [busy, setBusy] = useState(false);
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  const [tableSearch, setTableSearch] = useState('');
  const [filterDistrict, setFilterDistrict] = useState('');
  const [filterMandal, setFilterMandal] = useState('');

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

  const masterPool = useMemo(() => addresses, [addresses]);

  const countryOptions = useMemo(
    () => uniqueSorted(masterPool.map(a => a.country)),
    [masterPool]
  );

  const stateOptions = useMemo(() => {
    const scoped = form.country
      ? masterPool.filter(a => !a.country || sameText(a.country, form.country))
      : masterPool;
    return uniqueSorted(scoped.map(a => a.state));
  }, [masterPool, form.country]);

  const districtOptions = useMemo(() => {
    const scoped = masterPool.filter(
      a =>
        (!form.country || !a.country || sameText(a.country, form.country)) &&
        (!form.state || !a.state || sameText(a.state, form.state))
    );
    return uniqueSorted(scoped.map(a => a.district));
  }, [masterPool, form.country, form.state]);

  const mandalOptions = useMemo(() => {
    const scoped = masterPool.filter(
      a =>
        (!form.country || !a.country || sameText(a.country, form.country)) &&
        (!form.state || !a.state || sameText(a.state, form.state)) &&
        (!form.district || sameText(a.district, form.district))
    );
    return uniqueSorted(scoped.map(a => a.mandal));
  }, [masterPool, form.country, form.state, form.district]);

  const villageOptions = useMemo(() => {
    const scoped = masterPool.filter(
      a =>
        (!form.country || !a.country || sameText(a.country, form.country)) &&
        (!form.state || !a.state || sameText(a.state, form.state)) &&
        (!form.district || sameText(a.district, form.district)) &&
        (!form.mandal || sameText(a.mandal, form.mandal))
    );
    return uniqueSorted(scoped.map(a => a.village));
  }, [masterPool, form.country, form.state, form.district, form.mandal]);

  const localityOptions = useMemo(() => {
    const scoped = masterPool.filter(
      a =>
        (!form.country || !a.country || sameText(a.country, form.country)) &&
        (!form.state || !a.state || sameText(a.state, form.state)) &&
        (!form.district || sameText(a.district, form.district)) &&
        (!form.mandal || sameText(a.mandal, form.mandal)) &&
        (!form.village || sameText(a.village, form.village))
    );
    return uniqueSorted(scoped.map(a => a.locality));
  }, [masterPool, form.country, form.state, form.district, form.mandal, form.village]);

  const findSuggestedPin = (nextState) => {
    const matches = masterPool.filter(
      a =>
        a.pin &&
        (!nextState.country || !a.country || sameText(a.country, nextState.country)) &&
        (!nextState.state || !a.state || sameText(a.state, nextState.state)) &&
        (!nextState.district || sameText(a.district, nextState.district)) &&
        (!nextState.mandal || sameText(a.mandal, nextState.mandal)) &&
        (!nextState.village || sameText(a.village, nextState.village))
    );
    const pins = uniqueSorted(matches.map(m => m.pin));
    return pins.length === 1 ? pins[0] : '';
  };

  const resetForm = (preserveHierarchy = false) => {
    if (preserveHierarchy) {
      setForm(prev => ({
        ...emptyForm,
        country: prev.country || countryOptions[0] || emptyForm.country,
        state: prev.state || stateOptions[0] || emptyForm.state,
        district: prev.district,
        mandal: prev.mandal,
        pin: findSuggestedPin({
          country: prev.country,
          state: prev.state,
          district: prev.district,
          mandal: prev.mandal,
          village: ''
        })
      }));
      setCustomModes({
        country: false,
        state: false,
        district: false,
        mandal: false,
        village: false,
        locality: false
      });
    } else {
      setForm({
        ...emptyForm,
        country: countryOptions.includes('India') ? 'India' : countryOptions[0] || 'India',
        state: stateOptions.includes('Telangana') ? 'Telangana' : stateOptions[0] || 'Telangana'
      });
      setCustomModes(emptyCustomModes);
    }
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
        resetForm(false);
      } else {
        await createAddress(payload);
        setIsSuccess(true);
        setNotice('New address added. Parent Country/State/District/Mandal kept for quick next entry.');
        resetForm(true);
      }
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
      country: addr.country || '',
      state: addr.state || '',
      district: addr.district || '',
      mandal: addr.mandal || '',
      village: addr.village || '',
      locality: addr.locality || '',
      pin: addr.pin || '',
      mobileNumber: addr.mobileNumber || ''
    });
    setCustomModes(emptyCustomModes);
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

  const allTableDistricts = useMemo(
    () => uniqueSorted(addresses.map(a => a.district)),
    [addresses]
  );

  const allTableMandals = useMemo(() => {
    const scoped = filterDistrict
      ? addresses.filter(a => sameText(a.district, filterDistrict))
      : addresses;
    return uniqueSorted(scoped.map(a => a.mandal));
  }, [addresses, filterDistrict]);

  const filteredAddresses = useMemo(() => {
    const q = tableSearch.trim().toLowerCase();
    return addresses.filter(a => {
      if (filterDistrict && !sameText(a.district, filterDistrict)) return false;
      if (filterMandal && !sameText(a.mandal, filterMandal)) return false;
      if (!q) return true;
      const hay = [a.locality, a.village, a.mandal, a.district, a.state, a.country, a.pin]
        .filter(Boolean)
        .join(' ')
        .toLowerCase();
      return hay.includes(q);
    });
  }, [addresses, filterDistrict, filterMandal, tableSearch]);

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
              Select existing Country → State → District → Mandal from dropdowns and add only the
              new Village or Locality to prevent duplicate entries.
            </p>
          </div>
        </div>

        {notice && <div className={`notice ${isSuccess ? 'success' : ''}`}>{notice}</div>}

        <form onSubmit={handleSubmit}>
          <div className="form-grid">
            <CascadeField
              label="Country"
              value={form.country}
              options={countryOptions}
              isCustom={customModes.country}
              placeholder="e.g. India"
              onEnterCustomMode={() => {
                setCustomModes(m => ({ ...m, country: true }));
                setForm(f => ({
                  ...f,
                  country: '',
                  state: '',
                  district: '',
                  mandal: '',
                  village: '',
                  locality: '',
                  pin: ''
                }));
              }}
              onExitCustomMode={() => setCustomModes(m => ({ ...m, country: false }))}
              onSelectExisting={val => {
                setCustomModes(emptyCustomModes);
                setForm(f => ({
                  ...f,
                  country: val,
                  state: '',
                  district: '',
                  mandal: '',
                  village: '',
                  locality: '',
                  pin: ''
                }));
              }}
              onCustomChange={val => setForm(f => ({ ...f, country: val }))}
            />

            <CascadeField
              label="State"
              value={form.state}
              options={stateOptions}
              isCustom={customModes.state}
              placeholder="e.g. Telangana"
              onEnterCustomMode={() => {
                setCustomModes(m => ({ ...m, state: true }));
                setForm(f => ({
                  ...f,
                  state: '',
                  district: '',
                  mandal: '',
                  village: '',
                  locality: '',
                  pin: ''
                }));
              }}
              onExitCustomMode={() => setCustomModes(m => ({ ...m, state: false }))}
              onSelectExisting={val => {
                setCustomModes(m => ({
                  ...m,
                  state: false,
                  district: false,
                  mandal: false,
                  village: false,
                  locality: false
                }));
                setForm(f => ({
                  ...f,
                  state: val,
                  district: '',
                  mandal: '',
                  village: '',
                  locality: '',
                  pin: ''
                }));
              }}
              onCustomChange={val => setForm(f => ({ ...f, state: val }))}
            />

            <CascadeField
              label="District"
              value={form.district}
              options={districtOptions}
              isCustom={customModes.district}
              placeholder="e.g. Rangareddy"
              onEnterCustomMode={() => {
                setCustomModes(m => ({ ...m, district: true }));
                setForm(f => ({ ...f, district: '', mandal: '', village: '', locality: '', pin: '' }));
              }}
              onExitCustomMode={() => setCustomModes(m => ({ ...m, district: false }))}
              onSelectExisting={val => {
                setCustomModes(m => ({
                  ...m,
                  district: false,
                  mandal: false,
                  village: false,
                  locality: false
                }));
                setForm(f => ({
                  ...f,
                  district: val,
                  mandal: '',
                  village: '',
                  locality: '',
                  pin: ''
                }));
              }}
              onCustomChange={val => setForm(f => ({ ...f, district: val }))}
            />

            <CascadeField
              label="Mandal"
              value={form.mandal}
              options={mandalOptions}
              isCustom={customModes.mandal}
              placeholder="e.g. Serilingampally"
              onEnterCustomMode={() => {
                setCustomModes(m => ({ ...m, mandal: true }));
                setForm(f => ({ ...f, mandal: '', village: '', locality: '', pin: '' }));
              }}
              onExitCustomMode={() => setCustomModes(m => ({ ...m, mandal: false }))}
              onSelectExisting={val => {
                setCustomModes(m => ({ ...m, mandal: false, village: false, locality: false }));
                setForm(f => {
                  const next = { ...f, mandal: val, village: '', locality: '' };
                  const suggestedPin = findSuggestedPin(next);
                  return { ...next, pin: suggestedPin || '' };
                });
              }}
              onCustomChange={val => setForm(f => ({ ...f, mandal: val }))}
            />

            <CascadeField
              label="Village"
              value={form.village}
              options={villageOptions}
              isCustom={customModes.village}
              placeholder="e.g. Gopanpally"
              onEnterCustomMode={() => {
                setCustomModes(m => ({ ...m, village: true }));
                setForm(f => ({ ...f, village: '', locality: '' }));
              }}
              onExitCustomMode={() => setCustomModes(m => ({ ...m, village: false }))}
              onSelectExisting={val => {
                setCustomModes(m => ({ ...m, village: false, locality: false }));
                setForm(f => {
                  const next = { ...f, village: val, locality: '' };
                  const suggestedPin = findSuggestedPin(next);
                  return { ...next, pin: suggestedPin || f.pin };
                });
              }}
              onCustomChange={val => setForm(f => ({ ...f, village: val }))}
            />

            <CascadeField
              label="Locality"
              value={form.locality}
              options={localityOptions}
              isCustom={customModes.locality}
              placeholder="e.g. Madhapur (optional)"
              optional
              onEnterCustomMode={() => {
                setCustomModes(m => ({ ...m, locality: true }));
                setForm(f => ({ ...f, locality: '' }));
              }}
              onExitCustomMode={() => setCustomModes(m => ({ ...m, locality: false }))}
              onSelectExisting={val => {
                setCustomModes(m => ({ ...m, locality: false }));
                setForm(f => ({ ...f, locality: val }));
              }}
              onCustomChange={val => setForm(f => ({ ...f, locality: val }))}
            />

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
            <button type="button" className="btn light" onClick={() => resetForm(false)}>
              <RotateCcw size={16} /> {editingId ? 'Cancel edit' : 'Reset'}
            </button>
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
          <div className="section-heading-row">
            <div>
              <h2>Address Records ({filteredAddresses.length})</h2>
              <p>Active addresses are available to select in New Registration.</p>
            </div>
            <div className="row-actions" style={{ flexWrap: 'wrap' }}>
              <select
                value={filterDistrict}
                onChange={e => {
                  setFilterDistrict(e.target.value);
                  setFilterMandal('');
                }}
                style={{ maxWidth: 165 }}
              >
                <option value="">All Districts</option>
                {allTableDistricts.map(d => (
                  <option key={d} value={d}>{d}</option>
                ))}
              </select>
              <select
                value={filterMandal}
                onChange={e => setFilterMandal(e.target.value)}
                style={{ maxWidth: 165 }}
              >
                <option value="">All Mandals</option>
                {allTableMandals.map(m => (
                  <option key={m} value={m}>{m}</option>
                ))}
              </select>
              <div style={{ position: 'relative' }}>
                <input
                  value={tableSearch}
                  onChange={e => setTableSearch(e.target.value)}
                  placeholder="Search village, pin..."
                  style={{ maxWidth: 185 }}
                />
              </div>
            </div>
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
              {filteredAddresses.map((a, idx) => (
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
              {filteredAddresses.length === 0 && (
                <tr>
                  <td colSpan="10">No matching addresses found in address table.</td>
                </tr>
              )}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
}
