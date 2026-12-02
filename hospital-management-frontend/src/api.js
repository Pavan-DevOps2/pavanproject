import axios from 'axios';

const api = axios.create({
  baseURL: 'http://localhost:8080/api',
  headers: { 'Content-Type': 'application/json' }
});

export const registerPatient = data => api.post('/patients', data);
export const searchPatients = query => api.get('/patients/search', { params: { query } });
export const getPatients = () => api.get('/patients');
export const getPatientById = id => api.get(`/patients/${id}`);
export const registerOldConsultation = (patientId, data) =>
  api.post(`/patients/${patientId}/consultations`, data);
export const fetchRegistrationReport = params =>
  api.get('/reports/registrations', { params });
export const getOpDepartments = (includeInactive = false) =>
  api.get('/op/departments', { params: { includeInactive } });
export const createOpDepartment = data => api.post('/op/departments', data);
export const updateOpDepartment = (id, data) => api.put(`/op/departments/${id}`, data);
export const toggleOpDepartmentStatus = id => api.patch(`/op/departments/${id}/status`);
export const getAddresses = (includeInactive = false, masterOnly = true) =>
  api.get('/addresses', { params: { includeInactive, masterOnly } });
export const createAddress = data => api.post('/addresses', data);
export const updateAddress = (id, data) => api.put(`/addresses/${id}`, data);
export const toggleAddressStatus = id => api.patch(`/addresses/${id}/status`);
export const getBulkPoolSummary = () => api.get('/bulk-patients/pool');
export const generateBulkPatients = data => api.post('/bulk-patients/generate', data);

export const lookupOpForIp = query => api.get('/ip/lookup-op', { params: { query } });
export const admitIpPatient = data => api.post('/ip/admissions', data);
export const searchIpAdmissions = (query = '', status = 'ALL') =>
  api.get('/ip/admissions', { params: { query, status } });
export const getIpAdmission = ipid => api.get(`/ip/admissions/${encodeURIComponent(ipid)}`);
export const cancelIpAdmission = ipid =>
  api.post(`/ip/admissions/${encodeURIComponent(ipid)}/cancel`);
export const dischargeIpPatient = (ipid, toBeAvailable = false) =>
  api.post(`/ip/admissions/${encodeURIComponent(ipid)}/discharge`, null, {
    params: { toBeAvailable }
  });
export const transferIpBed = data => api.post('/ip/transfers', data);
export const getIpTransfers = (ipid = '') => api.get('/ip/transfers', { params: { ipid } });
export const getIpBedStatus = (params = {}) => api.get('/ip/beds', { params });
export const updateIpBedStatus = (bedId, status) => api.patch(`/ip/beds/${bedId}/status`, { status });
export const fetchIpReport = params => api.get('/ip/reports', { params });

export const getIpManagementOverview = () => api.get('/ip/management');
export const createIpDepartment = data => api.post('/ip/management/departments', data);
export const updateIpDepartment = (id, data) => api.put(`/ip/management/departments/${id}`, data);
export const toggleIpDepartmentStatus = id => api.patch(`/ip/management/departments/${id}/status`);
export const createIpWard = data => api.post('/ip/management/wards', data);
export const updateIpWard = (id, data) => api.put(`/ip/management/wards/${id}`, data);
export const toggleIpWardStatus = id => api.patch(`/ip/management/wards/${id}/status`);
export const createIpBed = data => api.post('/ip/management/beds', data);
export const updateIpBed = (id, data) => api.put(`/ip/management/beds/${id}`, data);
export const toggleIpBedStatus = id => api.patch(`/ip/management/beds/${id}/status`);
export const deleteIpWard = wardId => api.delete(`/ip/management/wards/${wardId}`);
export const deleteIpBed = bedId => api.delete(`/ip/management/beds/${bedId}`);

export const getBulkIpSummary = () => api.get('/ip/bulk-admissions/summary');
export const generateBulkIpAdmissions = data =>
  api.post('/ip/bulk-admissions/generate', data);
