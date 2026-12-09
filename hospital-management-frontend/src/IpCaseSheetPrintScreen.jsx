import React, { useCallback, useEffect, useRef, useState } from 'react';
import {
  Activity,
  BedDouble,
  ClipboardList,
  Download,
  FileText,
  FlaskConical,
  Layers,
  Printer,
  RotateCcw,
  Search,
  Stethoscope,
  UserCheck
} from 'lucide-react';
import { getIpCaseSheetDossier, getIpDischargeWorklist } from './api';
import DateInput from './DateInput';
import PaginationBar from './PaginationBar';
import { extractErrorMessage } from './opUtils';
import { exportCompleteCaseSheetPdf } from './pdfReportUtils';

function fmtDt(dt) {
  if (!dt) return '-';
  return String(dt).replace('T', ' ').slice(0, 16);
}

function fmtDate(d) {
  if (!d) return '-';
  return String(d).slice(0, 10);
}

function shiftLabel(val) {
  const up = String(val || '').toUpperCase();
  if (up === 'EVENING') return 'AFTERNOON / EVENING';
  return up || '-';
}

function flagPillClass(flag) {
  const up = String(flag || '').toUpperCase();
  if (up === 'CRITICAL' || up === 'CRITICAL_HIGH' || up === 'CRITICAL_LOW' || up === 'URGENT') {
    return 'pill red';
  }
  if (up === 'HIGH' || up === 'LOW' || up === 'ABNORMAL' || up === 'MONITOR' || up === 'STAT') {
    return 'pill amber';
  }
  if (up === 'NORMAL' || up === 'STABLE' || up === 'VERIFIED' || up === 'COMPLETED' || up === 'GIVEN' || up === 'FINALIZED' || up === 'ADMITTED') {
    return 'pill green';
  }
  return 'pill';
}

function KvItem({ label, value }) {
  return (
    <div className="dossier-kv-item">
      <small>{label}</small>
      <strong>{value || '-'}</strong>
    </div>
  );
}

export default function IpCaseSheetPrintScreen({ preselectedIpid = '' }) {
  const [searchInput, setSearchInput] = useState('');
  const [debouncedQuery, setDebouncedQuery] = useState('');
  const [admissionStatus, setAdmissionStatus] = useState('ALL');
  const [fromDate, setFromDate] = useState('');
  const [toDate, setToDate] = useState('');
  const [page, setPage] = useState(1);
  const [size, setSize] = useState(15);
  const [worklist, setWorklist] = useState([]);
  const [totalElements, setTotalElements] = useState(0);
  const [listLoading, setListLoading] = useState(false);

  const [selectedIpid, setSelectedIpid] = useState(preselectedIpid || '');
  const [dossier, setDossier] = useState(null);
  const [loadingDossier, setLoadingDossier] = useState(false);
  const [activeSection, setActiveSection] = useState('all');
  const [notice, setNotice] = useState({ type: '', text: '' });

  const dossierRef = useRef(null);

  useEffect(() => {
    const timer = setTimeout(() => {
      setDebouncedQuery(prev => {
        if (prev !== searchInput) setPage(1);
        return searchInput;
      });
    }, 300);
    return () => clearTimeout(timer);
  }, [searchInput]);

  const loadWorklist = useCallback(async () => {
    if (fromDate && toDate && fromDate > toDate) {
      setNotice({ type: 'error', text: 'Date From cannot be after Date To.' });
      setWorklist([]);
      setTotalElements(0);
      return;
    }
    setListLoading(true);
    try {
      const params = {
        query: debouncedQuery.trim(),
        admissionStatus,
        summaryStatus: 'ALL',
        page: page - 1,
        size
      };
      if (fromDate) params.fromDate = fromDate;
      if (toDate) params.toDate = toDate;
      const { data } = await getIpDischargeWorklist(params);
      setWorklist(data?.items || []);
      setTotalElements(data?.totalElements ?? 0);
    } catch (err) {
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load IP patients.') });
      setWorklist([]);
      setTotalElements(0);
    } finally {
      setListLoading(false);
    }
  }, [debouncedQuery, admissionStatus, fromDate, toDate, page, size]);

  useEffect(() => {
    loadWorklist();
  }, [loadWorklist]);

  const loadDossier = useCallback(async ipid => {
    if (!ipid) return;
    setSelectedIpid(ipid);
    setLoadingDossier(true);
    setNotice({ type: '', text: '' });
    try {
      const { data } = await getIpCaseSheetDossier(ipid);
      setDossier(data);
      setActiveSection('all');
      requestAnimationFrame(() => {
        dossierRef.current?.scrollIntoView({ behavior: 'smooth', block: 'start' });
      });
    } catch (err) {
      setDossier(null);
      setNotice({ type: 'error', text: extractErrorMessage(err, 'Failed to load case sheet dossier.') });
    } finally {
      setLoadingDossier(false);
    }
  }, []);

  useEffect(() => {
    if (preselectedIpid) {
      loadDossier(preselectedIpid);
    }
  }, [preselectedIpid, loadDossier]);

  const handleReset = () => {
    setSearchInput('');
    setDebouncedQuery('');
    setAdmissionStatus('ALL');
    setFromDate('');
    setToDate('');
    setPage(1);
    setNotice({ type: '', text: '' });
  };

  const handlePrint = () => {
    if (!dossier) return;
    exportCompleteCaseSheetPdf({
      dossier,
      action: 'print',
      onPopupBlocked: () =>
        setNotice({ type: 'error', text: 'Pop-up blocked. Please allow pop-ups or use Download Complete PDF.' })
    });
  };

  const handleDownload = () => {
    if (!dossier) return;
    exportCompleteCaseSheetPdf({ dossier, action: 'download' });
  };

  const adm = dossier?.admission;
  const ds = dossier?.dischargeSummary;
  const bb = dossier?.bloodBankReports || {};
  const doctorDaysCount = dossier?.doctorNotesByDate?.length || 0;
  const totalDoctorNotes = (dossier?.doctorNotesByDate || []).reduce(
    (sum, d) => sum + (d.notes?.length || 0),
    0
  );
  const nursingDaysCount = dossier?.nursingNotesByDate?.length || 0;
  const totalInvestigations = dossier?.investigationsOrdered?.length || 0;
  const totalLabRadReports =
    (dossier?.labReports?.length || 0) + (dossier?.radiologyReports?.length || 0);
  const showSection = key => activeSection === 'all' || activeSection === key;

  return (
    <div className="old-reg-stack">
      <div className="card search-card">
        <div className="section-title" style={{ marginTop: 0 }}>
          <div className="section-icon">
            <FileText size={18} />
          </div>
          <div>
            <h2>Complete Case Sheet Print &amp; PDF</h2>
            <p>
              Select any admitted or discharged patient to preview, print, or download the complete
              inpatient dossier: Admission Card, Doctor Notes, Nursing &amp; MAR, Investigations, and
              Discharge Summary.
            </p>
          </div>
        </div>

        <form
          onSubmit={e => {
            e.preventDefault();
            setPage(1);
            loadWorklist();
          }}
        >
          <div className="searchbar" style={{ marginBottom: 12 }}>
            <input
              value={searchInput}
              onChange={e => setSearchInput(e.target.value)}
              placeholder="Search by IPID, UHID, Patient Name, Doctor, or Mobile..."
            />
            <select
              aria-label="Admission Status"
              value={admissionStatus}
              onChange={e => {
                setAdmissionStatus(e.target.value);
                setPage(1);
              }}
              style={{ maxWidth: 195 }}
            >
              <option value="ALL">All Admissions</option>
              <option value="DISCHARGED">Discharged</option>
              <option value="ADMITTED">Currently Admitted</option>
            </select>
            <button type="submit" className="btn primary">
              <Search size={15} /> Search
            </button>
            <button type="button" className="btn outline" onClick={handleReset}>
              <RotateCcw size={15} /> Reset
            </button>
          </div>

          <div
            style={{
              display: 'grid',
              gridTemplateColumns: 'repeat(auto-fit, minmax(180px, 220px))',
              gap: 12,
              alignItems: 'end'
            }}
          >
            <div className="field">
              <label>Admitted From</label>
              <DateInput value={fromDate} onChange={next => { setFromDate(next); setPage(1); }} />
            </div>
            <div className="field">
              <label>Admitted To</label>
              <DateInput value={toDate} onChange={next => { setToDate(next); setPage(1); }} />
            </div>
          </div>
        </form>

        {notice.text && (
          <div className={`notice ${notice.type === 'error' ? 'error' : 'success'}`} style={{ marginTop: 14, marginBottom: 0 }}>
            <span>{notice.text}</span>
            <button
              type="button"
              className="notice-close"
              onClick={() => setNotice({ type: '', text: '' })}
              aria-label="Dismiss notice"
            >
              ×
            </button>
          </div>
        )}

        <div className="table-wrap" style={{ marginTop: 16 }}>
          <table className="fit-page-table">
            <thead>
              <tr>
                <th style={{ width: '13%' }}>IPID</th>
                <th style={{ width: '21%' }}>Patient</th>
                <th style={{ width: '17%' }}>Ward / Bed</th>
                <th style={{ width: '15%' }}>Doctor</th>
                <th style={{ width: '14%' }}>Admit / Discharge</th>
                <th style={{ width: '10%' }}>Status</th>
                <th style={{ width: '10%' }}>Action</th>
              </tr>
            </thead>
            <tbody>
              {listLoading ? (
                <tr>
                  <td colSpan={7} className="empty">Loading admissions...</td>
                </tr>
              ) : worklist.length === 0 ? (
                <tr>
                  <td colSpan={7} className="empty">No matching admissions found.</td>
                </tr>
              ) : (
                worklist.map(row => {
                  const isSelected = selectedIpid === row.ipid;
                  return (
                    <tr key={row.admissionId} className={isSelected ? 'row-selected' : ''}>
                      <td>
                        <b>{row.ipid}</b>
                        {row.summaryCode && <small>{row.summaryCode}</small>}
                      </td>
                      <td>
                        <b>{row.patientName}</b>
                        <small>{row.pmrn}</small>
                      </td>
                      <td>
                        {row.wardName}
                        <small>Bed {row.bedNumber}</small>
                      </td>
                      <td>{row.doctor}</td>
                      <td>
                        <div>{fmtDt(row.admitDateTime)}</div>
                        {row.dischargeDateTime && <small>Disch: {fmtDt(row.dischargeDateTime)}</small>}
                      </td>
                      <td>
                        <span className={`pill ${row.admissionStatus === 'ADMITTED' ? 'green' : ''}`}>
                          {row.admissionStatus}
                        </span>
                        <small>{row.summaryStatus || 'NOT_STARTED'}</small>
                      </td>
                      <td>
                        <button
                          type="button"
                          className={`btn btn-sm ${isSelected ? 'primary' : 'outline'}`}
                          onClick={() => loadDossier(row.ipid)}
                        >
                          {isSelected ? 'Viewing' : 'Load Sheet'}
                        </button>
                      </td>
                    </tr>
                  );
                })
              )}
            </tbody>
          </table>
        </div>

        <PaginationBar
          totalItems={totalElements}
          currentPage={page}
          pageSize={size}
          onPageChange={setPage}
          onPageSizeChange={next => { setSize(next); setPage(1); }}
          pageSizeOptions={[10, 15, 25]}
        />
      </div>

      {loadingDossier && (
        <div ref={dossierRef} className="card search-card">
          <div className="empty">Loading complete case sheet dossier for {selectedIpid}...</div>
        </div>
      )}

      {!loadingDossier && dossier && adm && (
        <div ref={dossierRef} className="card form-card">
          <div className="dossier-banner">
            <div style={{ minWidth: 0 }}>
              <h3 className="dossier-banner-title">
                <span>{adm.patientName}</span>
                <span className="badge">{adm.ipid}</span>
                <span className={flagPillClass(adm.status)}>{adm.status}</span>
              </h3>
              <div className="dossier-banner-meta">
                <span><b>UHID:</b> {adm.pmrn}</span>
                <span><b>Age / Gender:</b> {adm.age ?? '-'} / {adm.gender || '-'}</span>
                <span><b>Dept:</b> {adm.specialization}</span>
                <span><b>Consultant:</b> {adm.doctor}</span>
                <span><b>Ward / Bed:</b> {adm.wardName} / {adm.bedNumber}</span>
              </div>
            </div>
            <div className="row-actions">
              <button type="button" className="btn outline" onClick={handlePrint}>
                <Printer size={15} /> Print Case Sheet
              </button>
              <button type="button" className="btn primary" onClick={handleDownload}>
                <Download size={15} /> Download Complete PDF
              </button>
            </div>
          </div>

          <div className="dossier-kpi-row">
            <button
              type="button"
              className={`dossier-kpi ${activeSection === 'admission' ? 'active' : ''}`}
              onClick={() => setActiveSection('admission')}
            >
              <small>Admission Card</small>
              <strong>{adm.admissionType || 'NORMAL'}</strong>
              <span>{dossier.plannedStayDays ? `Planned: ${dossier.plannedStayDays} day(s)` : fmtDt(adm.admitDateTime)}</span>
            </button>
            <button
              type="button"
              className={`dossier-kpi ${activeSection === 'doctor' ? 'active' : ''}`}
              onClick={() => setActiveSection('doctor')}
            >
              <small>Doctor Progress</small>
              <strong>{doctorDaysCount} Day(s)</strong>
              <span>{totalDoctorNotes} round note(s)</span>
            </button>
            <button
              type="button"
              className={`dossier-kpi ${activeSection === 'nursing' ? 'active' : ''}`}
              onClick={() => setActiveSection('nursing')}
            >
              <small>Nursing &amp; MAR</small>
              <strong>{nursingDaysCount} Day(s)</strong>
              <span>{(dossier.nursingCarePlans?.length || 0)} care plan(s) · {(dossier.dietOrders?.length || 0)} diet</span>
            </button>
            <button
              type="button"
              className={`dossier-kpi ${activeSection === 'investigations' ? 'active' : ''}`}
              onClick={() => setActiveSection('investigations')}
            >
              <small>Orders &amp; Reports</small>
              <strong>{totalInvestigations} Order(s)</strong>
              <span>{totalLabRadReports} lab/rad · {(bb.requests?.length || 0)} blood bank</span>
            </button>
          </div>

          <div className="tabs">
            <button type="button" className={activeSection === 'all' ? 'selected' : ''} onClick={() => setActiveSection('all')}>
              <Layers size={14} /> Complete Case Sheet
            </button>
            <button type="button" className={activeSection === 'admission' ? 'selected' : ''} onClick={() => setActiveSection('admission')}>
              <UserCheck size={14} /> Page 1: Admission Card
            </button>
            <button type="button" className={activeSection === 'doctor' ? 'selected' : ''} onClick={() => setActiveSection('doctor')}>
              <Stethoscope size={14} /> Doctor Notes ({doctorDaysCount})
            </button>
            <button type="button" className={activeSection === 'nursing' ? 'selected' : ''} onClick={() => setActiveSection('nursing')}>
              <ClipboardList size={14} /> Nursing, Diet &amp; MAR ({nursingDaysCount})
            </button>
            <button type="button" className={activeSection === 'investigations' ? 'selected' : ''} onClick={() => setActiveSection('investigations')}>
              <FlaskConical size={14} /> Investigations &amp; Reports ({totalInvestigations})
            </button>
            <button type="button" className={activeSection === 'discharge' ? 'selected' : ''} onClick={() => setActiveSection('discharge')}>
              <FileText size={14} /> Discharge Summary
            </button>
          </div>

          <div style={{ display: 'grid', gap: 24 }}>
            {showSection('admission') && (
              <div className="dossier-section-block">
                <div className="dossier-section-head">
                  <h3><UserCheck size={16} color="#0f766e" /> Page 1: Admission Card</h3>
                  <span className={flagPillClass(adm.status)}>{adm.status}</span>
                </div>

                <div className="dossier-kv-grid">
                  <KvItem label="IPID" value={adm.ipid} />
                  <KvItem label="UHID (PMRN)" value={adm.pmrn} />
                  <KvItem label="OPID" value={adm.opid} />
                  <KvItem label="Patient" value={`${adm.patientName || '-'} (${adm.age ?? '-'} / ${adm.gender || '-'})`} />
                  <KvItem label="Department / Unit" value={`${adm.specialization || '-'}${adm.unitName ? ` · ${adm.unitName}` : ''}`} />
                  <KvItem label="Consultant Doctor" value={adm.doctor} />
                  <KvItem label="Ward / Bed" value={`${adm.wardName || '-'} / ${adm.bedNumber || '-'} (${adm.bedType || '-'})`} />
                  <KvItem label="Admitted On" value={fmtDt(adm.admitDateTime)} />
                  <KvItem label="Discharged On" value={adm.dischargeDateTime ? fmtDt(adm.dischargeDateTime) : 'Active Inpatient'} />
                  <KvItem label="Father / Husband" value={adm.fatherName || adm.husbandName} />
                  <KvItem label="Mobile / Emergency" value={`${adm.mobileNumber || '-'} / ${adm.emergencyContact || '-'}`} />
                  <KvItem label="MLC Status" value={adm.mlc ? `YES (${adm.mlcNumber || '-'})` : 'NO'} />
                </div>

                <div className="dossier-callout">
                  <small>Address</small>
                  <p>{[adm.address, adm.area, adm.city, adm.state, adm.country].filter(Boolean).join(', ') || '-'}</p>
                </div>

                <div className="dossier-callout">
                  <small>Provisional / Admission Diagnosis</small>
                  <p>{dossier.provisionalDiagnosis || ds?.admissionDiagnosis || adm.remarks || '-'}</p>
                </div>

                {dossier.bedTransfers?.length > 0 && (
                  <div className="table-wrap">
                    <div className="dossier-sublabel"><BedDouble size={14} color="#0f766e" /> Ward &amp; Bed Transfer History</div>
                    <table className="dossier-table">
                      <thead>
                        <tr><th>Transferred At</th><th>From</th><th>To</th><th>Allotted Type</th></tr>
                      </thead>
                      <tbody>
                        {dossier.bedTransfers.map(t => (
                          <tr key={t.id}>
                            <td>{fmtDt(t.transferredAt)}</td>
                            <td>{t.fromWardName} / {t.fromBedNumber}</td>
                            <td>{t.toWardName} / {t.toBedNumber}</td>
                            <td>{t.allottedBedType || t.requestedBedType || '-'}</td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}
              </div>
            )}

            {showSection('doctor') && (
              <div className="dossier-section-block">
                <div className="dossier-section-head">
                  <h3><Stethoscope size={16} color="#0f766e" /> Doctor Progress Notes (Date-Wise)</h3>
                  <span className="badge">{doctorDaysCount} Day(s) · {totalDoctorNotes} Note(s)</span>
                </div>

                {(!dossier.doctorNotesByDate || dossier.doctorNotesByDate.length === 0) ? (
                  <div className="empty">No doctor notes recorded for this admission.</div>
                ) : (
                  dossier.doctorNotesByDate.map(day => (
                    <div key={day.date} className="dossier-day-card">
                      <div className="dossier-day-header">
                        <h4>Date: {fmtDate(day.date)}</h4>
                        <span className="badge">{day.notes?.length || 0} Round(s)</span>
                      </div>
                      <div className="table-wrap" style={{ padding: 0, border: 0, borderRadius: 0 }}>
                        <table className="dossier-table">
                          <thead>
                            <tr>
                              <th style={{ width: '16%' }}>Time / Round</th>
                              <th style={{ width: '16%' }}>Doctor / Flag</th>
                              <th style={{ width: '32%' }}>Subjective &amp; Objective</th>
                              <th style={{ width: '36%' }}>Assessment, Plan &amp; Rx</th>
                            </tr>
                          </thead>
                          <tbody>
                            {(day.notes || []).map(n => (
                              <tr key={n.id}>
                                <td>
                                  <b>{shiftLabel(n.roundType)}</b>
                                  <small>{fmtDt(n.roundDateTime)}</small>
                                  {n.roundCode && <small>{n.roundCode}</small>}
                                </td>
                                <td>
                                  <div><b>{n.doctorName || '-'}</b></div>
                                  <div style={{ marginTop: 4 }}>
                                    <span className={flagPillClass(n.severityFlag)}>{n.severityFlag || 'STABLE'}</span>
                                  </div>
                                </td>
                                <td>
                                  <div><b>S:</b> {n.subjectiveFindings || '-'}</div>
                                  <div style={{ marginTop: 4 }}><b>O:</b> {n.objectiveFindings || '-'}</div>
                                </td>
                                <td>
                                  <div><b>A:</b> {n.assessment || '-'}</div>
                                  <div style={{ marginTop: 4 }}><b>P:</b> {n.planAndAdvice || '-'}</div>
                                  {n.medications && <div style={{ marginTop: 4 }}><b>Rx:</b> {n.medications}</div>}
                                </td>
                              </tr>
                            ))}
                          </tbody>
                        </table>
                      </div>
                    </div>
                  ))
                )}
              </div>
            )}

            {showSection('nursing') && (
              <div className="dossier-section-block">
                <div className="dossier-section-head">
                  <h3><ClipboardList size={16} color="#0f766e" /> Nursing Care Plans, Diet, Vitals &amp; MAR</h3>
                  <span className="badge">{nursingDaysCount} Day(s)</span>
                </div>

                {dossier.nursingCarePlans?.length > 0 && (
                  <div className="table-wrap">
                    <div className="dossier-sublabel">Nursing Care Plans</div>
                    <table className="dossier-table">
                      <thead>
                        <tr>
                          <th style={{ width: '13%' }}>Plan #</th>
                          <th style={{ width: '22%' }}>Diagnosis</th>
                          <th style={{ width: '25%' }}>Expected Goal</th>
                          <th style={{ width: '30%' }}>Interventions</th>
                          <th style={{ width: '10%' }}>Status</th>
                        </tr>
                      </thead>
                      <tbody>
                        {dossier.nursingCarePlans.map(cp => (
                          <tr key={cp.id}>
                            <td><b>{cp.planCode}</b></td>
                            <td>{cp.nursingDiagnosis}</td>
                            <td>{cp.expectedGoal}</td>
                            <td>{cp.interventions}</td>
                            <td><span className={flagPillClass(cp.status)}>{cp.status}</span></td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}

                {dossier.dietOrders?.length > 0 && (
                  <div className="table-wrap">
                    <div className="dossier-sublabel">Diet Orders</div>
                    <table className="dossier-table">
                      <thead>
                        <tr>
                          <th style={{ width: '15%' }}>Diet Code</th>
                          <th style={{ width: '14%' }}>Diet Type</th>
                          <th style={{ width: '8%' }}>NPO</th>
                          <th style={{ width: '24%' }}>Start / End</th>
                          <th style={{ width: '29%' }}>Instructions</th>
                          <th style={{ width: '10%' }}>Status</th>
                        </tr>
                      </thead>
                      <tbody>
                        {dossier.dietOrders.map(d => (
                          <tr key={d.id}>
                            <td><b>{d.dietCode}</b></td>
                            <td>{d.dietType}</td>
                            <td>{d.npo ? 'YES' : 'NO'}</td>
                            <td>{fmtDt(d.startDateTime)} → {d.endDateTime ? fmtDt(d.endDateTime) : 'Active'}</td>
                            <td>{d.instructions || '-'}</td>
                            <td><span className={flagPillClass(d.status)}>{d.status}</span></td>
                          </tr>
                        ))}
                      </tbody>
                    </table>
                  </div>
                )}

                {(!dossier.nursingNotesByDate || dossier.nursingNotesByDate.length === 0) ? (
                  <div className="empty">No nursing vitals, tasks, or MAR records found.</div>
                ) : (
                  dossier.nursingNotesByDate.map(day => (
                    <div key={day.date} className="dossier-day-card">
                      <div className="dossier-day-header">
                        <h4>Nursing Date: {fmtDate(day.date)}</h4>
                        <span className="badge">
                          {(day.vitalsAndShiftNotes?.length || 0)} Vitals · {(day.careTasks?.length || 0)} Tasks · {(day.marLogs?.length || 0)} MAR
                        </span>
                      </div>
                      <div className="dossier-day-body">
                        {day.vitalsAndShiftNotes?.length > 0 && (
                          <div className="table-wrap">
                            <div className="dossier-sublabel"><Activity size={14} color="#0f766e" /> Vitals &amp; Shift Notes</div>
                            <table className="dossier-table">
                              <thead>
                                <tr>
                                  <th style={{ width: '16%' }}>Shift / Time</th>
                                  <th style={{ width: '8%' }}>Temp</th>
                                  <th style={{ width: '7%' }}>Pulse</th>
                                  <th style={{ width: '9%' }}>BP</th>
                                  <th style={{ width: '6%' }}>RR</th>
                                  <th style={{ width: '7%' }}>SpO2</th>
                                  <th style={{ width: '13%' }}>Nurse</th>
                                  <th style={{ width: '34%' }}>Shift Note</th>
                                </tr>
                              </thead>
                              <tbody>
                                {day.vitalsAndShiftNotes.map(v => (
                                  <tr key={v.id}>
                                    <td><b>{shiftLabel(v.shift)}</b><small>{fmtDt(v.recordedAt)}</small></td>
                                    <td>{v.tempF != null ? `${v.tempF} °F` : '-'}</td>
                                    <td>{v.pulseBpm ?? '-'}</td>
                                    <td>{v.bpSystolic != null ? `${v.bpSystolic}/${v.bpDiastolic ?? '-'}` : '-'}</td>
                                    <td>{v.respRate ?? '-'}</td>
                                    <td>{v.spo2Pct != null ? `${v.spo2Pct}%` : '-'}</td>
                                    <td>{v.recordedByNurse || '-'}</td>
                                    <td>{v.notes || '-'}</td>
                                  </tr>
                                ))}
                              </tbody>
                            </table>
                          </div>
                        )}

                        {day.careTasks?.length > 0 && (
                          <div className="table-wrap">
                            <div className="dossier-sublabel">Nursing Care Tasks</div>
                            <table className="dossier-table">
                              <thead>
                                <tr>
                                  <th style={{ width: '14%' }}>Category</th>
                                  <th style={{ width: '32%' }}>Care Task</th>
                                  <th style={{ width: '12%' }}>Status</th>
                                  <th style={{ width: '42%' }}>Completion Notes</th>
                                </tr>
                              </thead>
                              <tbody>
                                {day.careTasks.map(t => (
                                  <tr key={t.id}>
                                    <td><span className="pill">{t.taskCategory}</span></td>
                                    <td>
                                      <b>{t.title}</b>
                                      {t.instructions && <small>{t.instructions}</small>}
                                    </td>
                                    <td><span className={flagPillClass(t.status)}>{t.status}</span></td>
                                    <td>{t.completionNotes || '-'}</td>
                                  </tr>
                                ))}
                              </tbody>
                            </table>
                          </div>
                        )}

                        {day.marLogs?.length > 0 && (
                          <div className="table-wrap">
                            <div className="dossier-sublabel">Medication Administration Record (MAR)</div>
                            <table className="dossier-table">
                              <thead>
                                <tr>
                                  <th style={{ width: '10%' }}>Slot</th>
                                  <th style={{ width: '25%' }}>Medication</th>
                                  <th style={{ width: '24%' }}>Dose / Route / Freq</th>
                                  <th style={{ width: '12%' }}>Status</th>
                                  <th style={{ width: '29%' }}>Administered By</th>
                                </tr>
                              </thead>
                              <tbody>
                                {day.marLogs.map(m => (
                                  <tr key={m.id}>
                                    <td><b>{m.scheduledTimeLabel}</b></td>
                                    <td><b>{m.drugName}</b></td>
                                    <td>{m.doseGiven || m.dose} ({m.route}, {m.frequency})</td>
                                    <td><span className={flagPillClass(m.actionStatus)}>{m.actionStatus}</span></td>
                                    <td>{m.administeredBy || '-'}<small>{fmtDt(m.administeredAt)}</small></td>
                                  </tr>
                                ))}
                              </tbody>
                            </table>
                          </div>
                        )}
                      </div>
                    </div>
                  ))
                )}
              </div>
            )}

            {showSection('investigations') && (
              <div className="dossier-section-block">
                <div className="dossier-section-head">
                  <h3><FlaskConical size={16} color="#0f766e" /> Investigations Ordered &amp; Diagnostic Reports</h3>
                  <span className="badge">{totalInvestigations} Ordered · {totalLabRadReports} Report(s)</span>
                </div>

                <div>
                  <div className="dossier-sublabel">1. Investigations &amp; Procedures Ordered ({totalInvestigations})</div>
                  {totalInvestigations === 0 ? (
                    <div className="empty">No investigations ordered.</div>
                  ) : (
                    <div className="table-wrap">
                      <table className="dossier-table">
                        <thead>
                          <tr>
                            <th style={{ width: '16%' }}>Ordered At</th>
                            <th style={{ width: '13%' }}>Category</th>
                            <th style={{ width: '17%' }}>Order #</th>
                            <th style={{ width: '32%' }}>Name</th>
                            <th style={{ width: '10%' }}>Priority</th>
                            <th style={{ width: '12%' }}>Status</th>
                          </tr>
                        </thead>
                        <tbody>
                          {dossier.investigationsOrdered.map((o, idx) => (
                            <tr key={idx}>
                              <td>{fmtDt(o.orderedAt)}</td>
                              <td><span className="pill blue">{o.category}</span></td>
                              <td><b>{o.orderCode}</b></td>
                              <td>
                                <b>{o.itemName}</b>
                                {o.clinicalIndication && <small>{o.clinicalIndication}</small>}
                              </td>
                              <td><span className={flagPillClass(o.priority)}>{o.priority}</span></td>
                              <td><span className={flagPillClass(o.status)}>{o.status}</span></td>
                            </tr>
                          ))}
                        </tbody>
                      </table>
                    </div>
                  )}
                </div>

                <div>
                  <div className="dossier-sublabel">2. Laboratory Reports ({dossier.labReports?.length || 0})</div>
                  {(!dossier.labReports || dossier.labReports.length === 0) ? (
                    <div className="empty">No lab reports available.</div>
                  ) : (
                    <div style={{ display: 'grid', gap: 12 }}>
                      {dossier.labReports.map(lo => (
                        <div key={lo.id} className="dossier-subcard">
                          <div className="dossier-subcard-head">
                            <div>
                              <strong>{lo.labOrderNo}</strong>
                              <span className="muted" style={{ marginLeft: 8 }}>{fmtDt(lo.orderDateTime)}</span>
                            </div>
                            <span className={flagPillClass(lo.status)}>{lo.status}</span>
                          </div>
                          {(lo.tests || []).map(t => (
                            <div key={t.id} style={{ display: 'grid', gap: 8 }}>
                              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
                                <div>
                                  <b>{t.testName}</b> <span className="muted">({t.testCode})</span>
                                </div>
                                <div className="muted">
                                  <span className={flagPillClass(t.status)}>{t.status}</span>
                                  {t.verifiedBy ? ` · Verified by ${t.verifiedBy}` : ''}
                                </div>
                              </div>
                              {t.values?.length > 0 && (
                                <div className="table-wrap">
                                  <table className="dossier-table">
                                    <thead>
                                      <tr>
                                        <th style={{ width: '30%' }}>Parameter</th>
                                        <th style={{ width: '18%' }}>Result</th>
                                        <th style={{ width: '14%' }}>Unit</th>
                                        <th style={{ width: '24%' }}>Ref Range</th>
                                        <th style={{ width: '14%' }}>Flag</th>
                                      </tr>
                                    </thead>
                                    <tbody>
                                      {t.values.map(v => (
                                        <tr key={v.id}>
                                          <td>{v.parameterName}</td>
                                          <td><b>{v.resultValue}</b></td>
                                          <td>{v.unit || '-'}</td>
                                          <td>{v.referenceRange || '-'}</td>
                                          <td><span className={flagPillClass(v.abnormalFlag || 'NORMAL')}>{v.abnormalFlag || 'NORMAL'}</span></td>
                                        </tr>
                                      ))}
                                    </tbody>
                                  </table>
                                </div>
                              )}
                              {(t.cultureOrganism || t.cultureColonyCount) && (
                                <div className="dossier-callout">
                                  <small>Culture Report</small>
                                  <p>{t.cultureOrganism || '-'} ({t.cultureColonyCount || '-'})</p>
                                </div>
                              )}
                              {(t.descriptiveFindings || t.descriptiveImpression) && (
                                <div className="dossier-callout">
                                  <small>Findings &amp; Impression</small>
                                  <p>{`Findings: ${t.descriptiveFindings || '-'}\nImpression: ${t.descriptiveImpression || '-'}`}</p>
                                </div>
                              )}
                              {t.pathologistNote && (
                                <div className="dossier-callout">
                                  <small>Pathologist Note</small>
                                  <p>{t.pathologistNote}</p>
                                </div>
                              )}
                            </div>
                          ))}
                        </div>
                      ))}
                    </div>
                  )}
                </div>

                <div>
                  <div className="dossier-sublabel">3. Radiology Reports ({dossier.radiologyReports?.length || 0})</div>
                  {(!dossier.radiologyReports || dossier.radiologyReports.length === 0) ? (
                    <div className="empty">No radiology reports available.</div>
                  ) : (
                    <div style={{ display: 'grid', gap: 12 }}>
                      {dossier.radiologyReports.map(ro => (
                        <div key={ro.id} className="dossier-subcard">
                          <div className="dossier-subcard-head">
                            <div>
                              <strong>{ro.radOrderNo}</strong>
                              <span className="muted" style={{ marginLeft: 8 }}>{fmtDt(ro.orderDateTime)}</span>
                            </div>
                            <span className={flagPillClass(ro.status)}>{ro.status}</span>
                          </div>
                          {(ro.items || []).map(it => (
                            <div key={it.id} style={{ display: 'grid', gap: 8 }}>
                              <div style={{ display: 'flex', justifyContent: 'space-between', alignItems: 'center', flexWrap: 'wrap', gap: 8 }}>
                                <div><b>{it.studyName}</b> <span className="muted">({it.modalityName || it.modalityType})</span></div>
                                <span className={flagPillClass(it.itemStatus)}>{it.itemStatus}</span>
                              </div>
                              {it.technique && <div className="dossier-callout"><small>Technique</small><p>{it.technique}</p></div>}
                              {it.findings && <div className="dossier-callout"><small>Findings</small><p>{it.findings}</p></div>}
                              {it.impression && <div className="dossier-callout"><small>Impression</small><p>{it.impression}</p></div>}
                              {it.recommendation && <div className="dossier-callout"><small>Recommendation</small><p>{it.recommendation}</p></div>}
                            </div>
                          ))}
                        </div>
                      ))}
                    </div>
                  )}
                </div>

                <div>
                  <div className="dossier-sublabel">4. Blood Bank Reports</div>
                  {(!bb.requests?.length && !bb.crossmatches?.length && !bb.issues?.length && !bb.transfusions?.length) ? (
                    <div className="empty">No blood bank requests or issues for this admission.</div>
                  ) : (
                    <div style={{ display: 'grid', gap: 12 }}>
                      {bb.requests?.length > 0 && (
                        <div className="table-wrap">
                          <table className="dossier-table">
                            <thead><tr><th>Request #</th><th>Date</th><th>Group</th><th>Component</th><th>Units (Req/Iss)</th><th>Status</th></tr></thead>
                            <tbody>
                              {bb.requests.map(r => (
                                <tr key={r.id}>
                                  <td><b>{r.requestCode}</b></td>
                                  <td>{fmtDt(r.requestDateTime)}</td>
                                  <td>{r.patientBloodGroup}</td>
                                  <td>{r.componentRequired}</td>
                                  <td>{r.unitsRequested} / {r.unitsIssued}</td>
                                  <td><span className={flagPillClass(r.status)}>{r.status}</span></td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                        </div>
                      )}
                      {bb.crossmatches?.length > 0 && (
                        <div className="table-wrap">
                          <table className="dossier-table">
                            <thead><tr><th>Crossmatch #</th><th>Bag #</th><th>Group (Pt / Donor)</th><th>Method</th><th>Result</th><th>Verified By</th></tr></thead>
                            <tbody>
                              {bb.crossmatches.map(x => (
                                <tr key={x.id}>
                                  <td><b>{x.crossmatchCode}</b></td>
                                  <td>{x.componentBagNumber}</td>
                                  <td>{x.patientBloodGroup || '-'} / {x.donorBloodGroup || '-'}</td>
                                  <td>{x.compatibilityMethod || '-'}</td>
                                  <td><span className={flagPillClass(x.crossmatchResult)}>{x.crossmatchResult}</span></td>
                                  <td>{x.verifiedBy || '-'}</td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                        </div>
                      )}
                      {bb.issues?.length > 0 && (
                        <div className="table-wrap">
                          <table className="dossier-table">
                            <thead><tr><th>Issue #</th><th>Bag #</th><th>Component (Group)</th><th>Issued At</th><th>Issued By</th><th>Status</th></tr></thead>
                            <tbody>
                              {bb.issues.map(i => (
                                <tr key={i.id}>
                                  <td><b>{i.issueCode}</b></td>
                                  <td>{i.componentBagNumber}</td>
                                  <td>{i.componentType} ({i.bloodGroup})</td>
                                  <td>{fmtDt(i.issueDateTime)}</td>
                                  <td>{i.issuedBy}</td>
                                  <td><span className={flagPillClass(i.issueStatus)}>{i.issueStatus}</span></td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                        </div>
                      )}
                      {bb.transfusions?.length > 0 && (
                        <div className="table-wrap">
                          <table className="dossier-table">
                            <thead><tr><th>Transfusion #</th><th>Bag #</th><th>Start → End</th><th>Staff</th><th>Reaction</th><th>Status</th></tr></thead>
                            <tbody>
                              {bb.transfusions.map(t => (
                                <tr key={t.id}>
                                  <td><b>{t.transfusionCode}</b></td>
                                  <td>{t.componentBagNumber}</td>
                                  <td>{fmtDt(t.transfusionStartTime)} → {fmtDt(t.transfusionEndTime)}</td>
                                  <td>{t.nurseName || '-'} / {t.doctorName || '-'}</td>
                                  <td>{t.reactionOccurred ? `YES (${t.reactionSeverity || '-'})` : 'None'}</td>
                                  <td><span className={flagPillClass(t.status)}>{t.status}</span></td>
                                </tr>
                              ))}
                            </tbody>
                          </table>
                        </div>
                      )}
                    </div>
                  )}
                </div>
              </div>
            )}

            {showSection('discharge') && (
              <div className="dossier-section-block">
                <div className="dossier-section-head">
                  <h3><FileText size={16} color="#0f766e" /> Last Page: Discharge Summary</h3>
                  <span className={flagPillClass(ds?.status || 'NOT_STARTED')}>{ds?.status || 'NOT_STARTED'}</span>
                </div>

                <div className="dossier-kv-grid">
                  <KvItem label="Summary Code" value={ds?.summaryCode || 'PENDING'} />
                  <KvItem label="Summary Status" value={ds?.status || 'NOT_STARTED'} />
                  <KvItem label="Condition / Type" value={`${ds?.conditionOnDischarge || '-'} (${ds?.dischargeType || '-'})`} />
                </div>

                <div className="dossier-callout">
                  <small>Admission Diagnosis</small>
                  <p>{ds?.admissionDiagnosis || dossier.provisionalDiagnosis || '-'}</p>
                </div>

                <div className="dossier-callout">
                  <small>Final Diagnosis</small>
                  <p>{ds?.finalDiagnosis || '-'}</p>
                </div>

                <div className="dossier-callout">
                  <small>Hospital Course &amp; Clinical Findings</small>
                  <p>{ds?.hospitalCourse || 'Discharge summary not created yet.'}</p>
                </div>

                {ds?.proceduresPerformed && (
                  <div className="dossier-callout">
                    <small>Procedures Performed</small>
                    <p>{ds.proceduresPerformed}</p>
                  </div>
                )}

                {ds?.dischargeMedications && (
                  <div className="dossier-callout">
                    <small>Discharge Medications</small>
                    <p>{ds.dischargeMedications}</p>
                  </div>
                )}

                {ds?.dietAndActivityAdvice && (
                  <div className="dossier-callout">
                    <small>Diet &amp; Activity Advice</small>
                    <p>{ds.dietAndActivityAdvice}</p>
                  </div>
                )}

                {(ds?.followUpDate || ds?.followUpInstructions) && (
                  <div className="dossier-callout">
                    <small>Follow-Up Instructions</small>
                    <p>{ds?.followUpDate ? `${ds.followUpDate} — ` : ''}{ds?.followUpInstructions || ''}</p>
                  </div>
                )}

                <div className="dossier-kv-grid">
                  <KvItem label="Nursing Clearance" value={ds?.nursingCleared ? `Cleared${ds.nursingClearedBy ? ` (${ds.nursingClearedBy})` : ''}` : 'Pending'} />
                  <KvItem label="Billing Clearance" value={ds?.billingCleared ? `Cleared${ds.billingClearedBy ? ` (${ds.billingClearedBy})` : ''}` : 'Pending'} />
                  <KvItem label="Pharmacy Clearance" value={ds?.pharmacyCleared ? 'Cleared' : 'Pending'} />
                </div>
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  );
}
