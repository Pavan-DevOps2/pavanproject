import React, { useEffect, useState } from 'react';
import { ArrowRightLeft, BedDouble, CheckCircle2, UserPlus } from 'lucide-react';
import { dischargeIpPatient, getIpBedStatus, updateIpBedStatus } from './api';
import { extractErrorMessage } from './opUtils';

export default function IpBedStatusScreen({ onSelectAvailableBed, onSelectTransferIpid }) {
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [selectedWard, setSelectedWard] = useState('');
  const [bedData, setBedData] = useState({
    totalBeds: 0,
    availableBeds: 0,
    occupiedBeds: 0,
    toBeAvailableBeds: 0,
    wards: [],
    beds: []
  });
  const [selectedBed, setSelectedBed] = useState(null);
  const [notice, setNotice] = useState('');

  const loadStatus = async (ward = selectedWard, status = statusFilter) => {
    try {
      const params = {};
      if (ward) params.wardName = ward;
      if (status && status !== 'ALL') params.status = status;
      const { data } = await getIpBedStatus(params);
      setBedData(data);
      if (!ward && data.wards?.length > 0 && selectedWard === '') {
        // Keep ALL wards or let user pick a ward from left list
      }
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Failed to load bed status.'));
    }
  };

  useEffect(() => {
    loadStatus(selectedWard, statusFilter);
  }, [selectedWard, statusFilter]);

  const handleDischarge = async ipid => {
    try {
      await dischargeIpPatient(ipid, false);
      setNotice(`Discharged ${ipid}. Bed is now Available (A).`);
      setSelectedBed(null);
      loadStatus(selectedWard, statusFilter);
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Unable to discharge patient.'));
    }
  };

  const handleMarkAvailable = async bedId => {
    try {
      await updateIpBedStatus(bedId, 'AVAILABLE');
      setNotice('Bed marked Available (A).');
      setSelectedBed(null);
      loadStatus(selectedWard, statusFilter);
    } catch (err) {
      setNotice(extractErrorMessage(err, 'Unable to update bed status.'));
    }
  };

  return (
    <div className="old-reg-stack">
      <div className="card form-card">
        <div className="section-title">
          <div className="section-icon">
            <BedDouble size={18} />
          </div>
          <div>
            <h2>Patient Bed Status Form</h2>
            <p>
              <strong>A</strong> denotes Available bed and <strong>O</strong> denotes Occupied bed.
            </p>
          </div>
        </div>

        <div className="bed-filter-bar">
          <button
            type="button"
            className={`btn ${statusFilter === 'AVAILABLE' ? 'primary' : 'outline'}`}
            onClick={() => setStatusFilter('AVAILABLE')}
          >
            AVAILABLE BEDS ({bedData.availableBeds})
          </button>
          <button
            type="button"
            className={`btn ${statusFilter === 'OCCUPIED' ? 'primary' : 'outline'}`}
            onClick={() => setStatusFilter('OCCUPIED')}
          >
            OCCUPIED BEDS ({bedData.occupiedBeds})
          </button>
          <button
            type="button"
            className={`btn ${statusFilter === 'TO_BE_AVAILABLE' ? 'primary' : 'outline'}`}
            onClick={() => setStatusFilter('TO_BE_AVAILABLE')}
          >
            TO BE AVAIL BEDS ({bedData.toBeAvailableBeds})
          </button>
          <button
            type="button"
            className={`btn ${statusFilter === 'ALL' ? 'primary' : 'outline'}`}
            onClick={() => setStatusFilter('ALL')}
          >
            ALL BEDS ({bedData.totalBeds})
          </button>
        </div>

        {notice && <div className="notice success">{notice}</div>}

        <div className="bed-status-layout">
          <div className="ward-tree">
            <div className="ward-tree-title">Wards</div>
            <button
              type="button"
              className={`ward-item ${selectedWard === '' ? 'active' : ''}`}
              onClick={() => {
                setSelectedWard('');
                setSelectedBed(null);
              }}
            >
              <span>All Wards</span>
              <small>
                {bedData.availableBeds}/{bedData.totalBeds} A
              </small>
            </button>
            {(bedData.wards || []).map(w => (
              <button
                key={w.wardName}
                type="button"
                className={`ward-item ${selectedWard === w.wardName ? 'active' : ''}`}
                onClick={() => {
                  setSelectedWard(w.wardName);
                  setSelectedBed(null);
                }}
              >
                <span>{w.wardName}</span>
                <small>
                  {w.available}A · {w.occupied}O
                </small>
              </button>
            ))}
          </div>

          <div className="bed-grid-panel">
            <div className="bed-legend">
              <span>
                <b className="bed-symbol avail">A</b> Available
              </span>
              <span>
                <b className="bed-symbol occ">O</b> Occupied
              </span>
              <span>
                <b className="bed-symbol tobe">T</b> To Be Avail
              </span>
            </div>

            {bedData.beds?.length > 0 ? (
              <div className="bed-grid">
                {bedData.beds.map(b => {
                  const sym = b.status === 'OCCUPIED' ? 'O' : b.status === 'TO_BE_AVAILABLE' ? 'T' : 'A';
                  const cls = b.status === 'OCCUPIED' ? 'occ' : b.status === 'TO_BE_AVAILABLE' ? 'tobe' : 'avail';
                  return (
                    <button
                      key={b.id}
                      type="button"
                      className={`bed-tile ${cls} ${selectedBed?.id === b.id ? 'selected' : ''}`}
                      onClick={() => setSelectedBed(b)}
                    >
                      <span className={`bed-symbol ${cls}`}>{sym}</span>
                      <b>{b.bedNumber}</b>
                      <small>{b.wardName}</small>
                    </button>
                  );
                })}
              </div>
            ) : (
              <div className="empty">
                No wards or beds available yet. Add wards and bed numbers manually in IP Management.
              </div>
            )}

            {selectedBed && (
              <div className="bed-detail-card">
                <div>
                  <strong>
                    {selectedBed.wardName} · {selectedBed.bedNumber} ({selectedBed.bedType})
                  </strong>
                  {selectedBed.status === 'OCCUPIED' ? (
                    <p>
                      Occupied by <b>{selectedBed.patientName}</b> · IPID:{' '}
                      <b>{selectedBed.currentIpid}</b> · PMRN: {selectedBed.pmrn} · Doctor:{' '}
                      {selectedBed.doctor}
                    </p>
                  ) : (
                    <p>Status: {selectedBed.status}</p>
                  )}
                </div>
                <div className="row-actions">
                  {selectedBed.status === 'AVAILABLE' && onSelectAvailableBed && (
                    <button
                      type="button"
                      className="btn primary btn-sm"
                      onClick={() => onSelectAvailableBed(selectedBed)}
                    >
                      <UserPlus size={14} /> Admit to this Bed
                    </button>
                  )}
                  {selectedBed.status === 'OCCUPIED' && (
                    <>
                      {onSelectTransferIpid && (
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => onSelectTransferIpid(selectedBed.currentIpid)}
                        >
                          <ArrowRightLeft size={14} /> Transfer Bed
                        </button>
                      )}
                      <button
                        type="button"
                        className="btn primary btn-sm"
                        onClick={() => handleDischarge(selectedBed.currentIpid)}
                      >
                        <CheckCircle2 size={14} /> Discharge
                      </button>
                    </>
                  )}
                  {selectedBed.status === 'TO_BE_AVAILABLE' && (
                    <button
                      type="button"
                      className="btn primary btn-sm"
                      onClick={() => handleMarkAvailable(selectedBed.id)}
                    >
                      <CheckCircle2 size={14} /> Mark Available
                    </button>
                  )}
                </div>
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
}
