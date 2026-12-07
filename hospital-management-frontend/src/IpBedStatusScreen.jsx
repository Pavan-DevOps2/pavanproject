import React, { useEffect, useRef, useState } from 'react';
import {
  ArrowRightLeft,
  BedDouble,
  CheckCircle2,
  ClipboardCheck,
  Sparkles,
  UserPlus,
  Wrench
} from 'lucide-react';
import { dischargeIpPatient, getIpBedStatus, updateIpBedStatus } from './api';
import { extractErrorMessage, scrollElementIntoView } from './opUtils';

const STATUS_META = {
  AVAILABLE: { symbol: 'A', cls: 'avail', label: 'Available' },
  OCCUPIED: { symbol: 'O', cls: 'occ', label: 'Occupied' },
  TO_BE_AVAILABLE: { symbol: 'T', cls: 'tobe', label: 'To Be Avail' },
  CLEANING: { symbol: 'C', cls: 'clean', label: 'Cleaning' },
  MAINTENANCE: { symbol: 'M', cls: 'maint', label: 'Maintenance' }
};

export default function IpBedStatusScreen({
  onSelectAvailableBed,
  onSelectTransferIpid,
  onSelectDischargeIpid
}) {
  const [statusFilter, setStatusFilter] = useState('ALL');
  const [selectedWard, setSelectedWard] = useState('');
  const [bedData, setBedData] = useState({
    totalBeds: 0,
    availableBeds: 0,
    occupiedBeds: 0,
    toBeAvailableBeds: 0,
    cleaningBeds: 0,
    maintenanceBeds: 0,
    wards: [],
    beds: []
  });
  const [selectedBed, setSelectedBed] = useState(null);
  const bedDetailRef = useRef(null);
  const [notice, setNotice] = useState('');
  const [isError, setIsError] = useState(false);

  useEffect(() => {
    if (selectedBed && bedDetailRef.current) {
      scrollElementIntoView(bedDetailRef.current, 'nearest');
    }
  }, [selectedBed?.id]);

  const loadStatus = async (ward = selectedWard, status = statusFilter) => {
    try {
      const params = {};
      if (ward) params.wardName = ward;
      if (status && status !== 'ALL') params.status = status;
      const { data } = await getIpBedStatus(params);
      setBedData(data);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Failed to load bed status.'));
    }
  };

  useEffect(() => {
    loadStatus(selectedWard, statusFilter);
  }, [selectedWard, statusFilter]);

  const handleDischarge = async (ipid, nextBedStatus = 'AVAILABLE') => {
    try {
      await dischargeIpPatient(ipid, false, nextBedStatus);
      setIsError(false);
      setNotice(
        `Discharged ${ipid}. Bed moved to ${STATUS_META[nextBedStatus]?.label || nextBedStatus}.`
      );
      setSelectedBed(null);
      loadStatus(selectedWard, statusFilter);
    } catch (err) {
      setIsError(true);
      setNotice(extractErrorMessage(err, 'Unable to discharge patient.'));
    }
  };

  const handleChangeBedStatus = async (bedId, nextStatus) => {
    try {
      await updateIpBedStatus(bedId, nextStatus);
      setIsError(false);
      setNotice(`Bed status updated to ${STATUS_META[nextStatus]?.label || nextStatus}.`);
      setSelectedBed(null);
      loadStatus(selectedWard, statusFilter);
    } catch (err) {
      setIsError(true);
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
            <h2>Patient Bed Status &amp; Housekeeping</h2>
            <p>
              <strong>A</strong> Available · <strong>O</strong> Occupied · <strong>T</strong> To Be
              Avail · <strong>C</strong> Cleaning · <strong>M</strong> Maintenance.
            </p>
          </div>
        </div>

        <div className="bed-filter-bar">
          <button
            type="button"
            className={`btn ${statusFilter === 'AVAILABLE' ? 'primary' : 'outline'}`}
            onClick={() => setStatusFilter('AVAILABLE')}
          >
            AVAILABLE ({bedData.availableBeds})
          </button>
          <button
            type="button"
            className={`btn ${statusFilter === 'OCCUPIED' ? 'primary' : 'outline'}`}
            onClick={() => setStatusFilter('OCCUPIED')}
          >
            OCCUPIED ({bedData.occupiedBeds})
          </button>
          <button
            type="button"
            className={`btn ${statusFilter === 'CLEANING' ? 'primary' : 'outline'}`}
            onClick={() => setStatusFilter('CLEANING')}
          >
            CLEANING ({bedData.cleaningBeds || 0})
          </button>
          <button
            type="button"
            className={`btn ${statusFilter === 'MAINTENANCE' ? 'primary' : 'outline'}`}
            onClick={() => setStatusFilter('MAINTENANCE')}
          >
            MAINTENANCE ({bedData.maintenanceBeds || 0})
          </button>
          <button
            type="button"
            className={`btn ${statusFilter === 'TO_BE_AVAILABLE' ? 'primary' : 'outline'}`}
            onClick={() => setStatusFilter('TO_BE_AVAILABLE')}
          >
            TO BE AVAIL ({bedData.toBeAvailableBeds})
          </button>
          <button
            type="button"
            className={`btn ${statusFilter === 'ALL' ? 'primary' : 'outline'}`}
            onClick={() => setStatusFilter('ALL')}
          >
            ALL ({bedData.totalBeds})
          </button>
        </div>

        {notice && <div className={`notice ${isError ? 'error' : 'success'}`}>{notice}</div>}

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
                  {w.cleaning > 0 ? ` · ${w.cleaning}C` : ''}
                  {w.maintenance > 0 ? ` · ${w.maintenance}M` : ''}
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
                <b className="bed-symbol clean">C</b> Cleaning
              </span>
              <span>
                <b className="bed-symbol maint">M</b> Maintenance
              </span>
              <span>
                <b className="bed-symbol tobe">T</b> To Be Avail
              </span>
            </div>

            {bedData.beds?.length > 0 ? (
              <div className="bed-grid">
                {bedData.beds.map(b => {
                  const meta = STATUS_META[b.status] || STATUS_META.AVAILABLE;
                  return (
                    <button
                      key={b.id}
                      type="button"
                      className={`bed-tile ${meta.cls} ${selectedBed?.id === b.id ? 'selected' : ''}`}
                      onClick={() => setSelectedBed(b)}
                    >
                      <span className={`bed-symbol ${meta.cls}`}>{meta.symbol}</span>
                      <b>{b.bedNumber}</b>
                      <small>{b.wardName}</small>
                    </button>
                  );
                })}
              </div>
            ) : (
              <div className="empty">
                No beds match the selected filter. Add wards and bed numbers in IP Management.
              </div>
            )}

            {selectedBed && (
              <div ref={bedDetailRef} className="bed-detail-card">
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
                    <p>Status: {STATUS_META[selectedBed.status]?.label || selectedBed.status}</p>
                  )}
                </div>
                <div className="row-actions" style={{ flexWrap: 'wrap', gap: 6 }}>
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
                      {onSelectDischargeIpid && (
                        <button
                          type="button"
                          className="btn outline btn-sm"
                          onClick={() => onSelectDischargeIpid(selectedBed.currentIpid)}
                        >
                          <ClipboardCheck size={14} /> Discharge Summary
                        </button>
                      )}
                      <button
                        type="button"
                        className="btn outline btn-sm"
                        onClick={() => handleDischarge(selectedBed.currentIpid, 'CLEANING')}
                      >
                        <Sparkles size={14} /> Discharge &amp; Cleaning
                      </button>
                      <button
                        type="button"
                        className="btn primary btn-sm"
                        onClick={() => handleDischarge(selectedBed.currentIpid, 'AVAILABLE')}
                      >
                        <CheckCircle2 size={14} /> Discharge Now
                      </button>
                    </>
                  )}
                  {selectedBed.status !== 'OCCUPIED' && selectedBed.status !== 'AVAILABLE' && (
                    <button
                      type="button"
                      className="btn primary btn-sm"
                      onClick={() => handleChangeBedStatus(selectedBed.id, 'AVAILABLE')}
                    >
                      <CheckCircle2 size={14} /> Mark Available
                    </button>
                  )}
                  {selectedBed.status !== 'OCCUPIED' && selectedBed.status !== 'CLEANING' && (
                    <button
                      type="button"
                      className="btn outline btn-sm"
                      onClick={() => handleChangeBedStatus(selectedBed.id, 'CLEANING')}
                    >
                      <Sparkles size={14} /> Mark Cleaning
                    </button>
                  )}
                  {selectedBed.status !== 'OCCUPIED' && selectedBed.status !== 'MAINTENANCE' && (
                    <button
                      type="button"
                      className="btn outline btn-sm"
                      onClick={() => handleChangeBedStatus(selectedBed.id, 'MAINTENANCE')}
                    >
                      <Wrench size={14} /> Maintenance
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
