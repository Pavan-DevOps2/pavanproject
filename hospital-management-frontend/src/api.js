import axios from 'axios';

const AUTH_TOKEN_KEY = 'hms_auth_token';
const AUTH_USER_KEY = 'hms_auth_user_name';
export const AUTH_ACTIVITY_KEY = 'hms_last_activity_at';
let currentUserDisplayName = '';
let lastActivityWriteMs = 0;
let unauthorizedHandler = null;
let forbiddenHandler = null;

export const recordUserActivity = (force = false) => {
  const now = Date.now();
  if (!force && now - lastActivityWriteMs < 3000) return now;
  lastActivityWriteMs = now;
  if (typeof localStorage !== 'undefined' && localStorage.getItem(AUTH_TOKEN_KEY)) {
    localStorage.setItem(AUTH_ACTIVITY_KEY, String(now));
  }
  return now;
};

export const getLastUserActivity = () => {
  if (typeof localStorage === 'undefined') return Date.now();
  const raw = Number(localStorage.getItem(AUTH_ACTIVITY_KEY));
  return Number.isFinite(raw) && raw > 0 ? raw : Date.now();
};

export const getStoredToken = () =>
  typeof localStorage !== 'undefined' ? localStorage.getItem(AUTH_TOKEN_KEY) : null;

export const getStoredUserName = () => {
  if (!getStoredToken()) return '';
  if (currentUserDisplayName) return currentUserDisplayName;
  return typeof localStorage !== 'undefined' ? localStorage.getItem(AUTH_USER_KEY) || '' : '';
};

export const setStoredUser = user => {
  const name = user ? String(user.fullName || user.username || '').trim() : '';
  currentUserDisplayName = name;
  if (typeof localStorage !== 'undefined') {
    if (name) {
      localStorage.setItem(AUTH_USER_KEY, name);
    } else {
      localStorage.removeItem(AUTH_USER_KEY);
    }
  }
};

export const setStoredToken = token => {
  if (typeof localStorage !== 'undefined') {
    if (token) {
      localStorage.setItem(AUTH_TOKEN_KEY, token);
      localStorage.setItem(AUTH_ACTIVITY_KEY, String(Date.now()));
    } else {
      localStorage.removeItem(AUTH_TOKEN_KEY);
      localStorage.removeItem(AUTH_USER_KEY);
      localStorage.removeItem(AUTH_ACTIVITY_KEY);
    }
  }
  if (!token) {
    currentUserDisplayName = '';
  }
};

export const registerUnauthorizedHandler = fn => {
  unauthorizedHandler = fn;
};

export const registerForbiddenHandler = fn => {
  forbiddenHandler = fn;
};

const api = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL || '/api',
  timeout: 30000,
  headers: { 'Content-Type': 'application/json' }
});

api.interceptors.request.use(config => {
  const token = getStoredToken();
  if (token) {
    config.headers.Authorization = `Bearer ${token}`;
    if (!String(config.url || '').includes('/auth/refresh')) {
      recordUserActivity();
    }
  }
  return config;
});

api.interceptors.response.use(
  res => res,
  err => {
    const status = err?.response?.status;
    const url = err?.config?.url || '';
    if (status === 401 && !url.includes('/auth/login')) {
      setStoredToken(null);
      if (unauthorizedHandler) unauthorizedHandler();
    } else if (status === 403 && !url.includes('/auth/login')) {
      const msg =
        err?.response?.data?.message ||
        'Access denied: you do not have permission for this action.';
      if (forbiddenHandler) forbiddenHandler(msg);
    }
    return Promise.reject(err);
  }
);

// Authentication & Role-Based User Administration
export const loginUser = data => api.post('/auth/login', data);
export const fetchCurrentUser = () => api.get('/auth/me');
export const refreshSession = () => api.post('/auth/refresh');
export const changeMyPassword = data => api.post('/auth/change-password', data);

export const getAdminUsers = (params = {}) => api.get('/admin/users', { params });
export const createAdminUser = data => api.post('/admin/users', data);
export const updateAdminUser = (id, data) => api.put(`/admin/users/${id}`, data);
export const toggleAdminUserStatus = id => api.patch(`/admin/users/${id}/status`);
export const unlockAdminUser = id => api.post(`/admin/users/${id}/unlock`);
export const resetAdminUserPassword = (id, newPassword) =>
  api.post(`/admin/users/${id}/reset-password`, { newPassword });
export const getAdminRoles = () => api.get('/admin/roles');
export const createAdminRole = data => api.post('/admin/roles', data);
export const updateAdminRolePermissions = (id, permissionCodes) =>
  api.put(`/admin/roles/${id}/permissions`, { permissionCodes });
export const toggleAdminRoleStatus = id => api.patch(`/admin/roles/${id}/status`);
export const getAdminPermissions = () => api.get('/admin/permissions');
export const getLoginAudits = (params = {}) => api.get('/admin/login-audits', { params });

export const registerPatient = data => api.post('/patients', data);
export const updatePatient = (id, data) => api.put(`/patients/${id}`, data);
export const searchPatients = query => api.get('/patients/search', { params: { query } });
export const getPatients = () => api.get('/patients');
export const getPatientById = id => api.get(`/patients/${id}`);
export const registerOldConsultation = (patientId, data) =>
  api.post(`/patients/${patientId}/consultations`, data);
export const fetchRegistrationReport = params =>
  api.get('/reports/registrations', { params });
export const fetchOpDashboard = params =>
  api.get('/op/dashboard', { params });
export const getOpDepartments = (includeInactive = false) =>
  api.get('/op/departments', { params: { includeInactive } });
export const createOpDepartment = data => api.post('/op/departments', data);
export const updateOpDepartment = (id, data) => api.put(`/op/departments/${id}`, data);
export const toggleOpDepartmentStatus = id => api.patch(`/op/departments/${id}/status`);
export const getOpDoctorSchedules = (params = {}) =>
  api.get('/op/departments/schedules', { params });
export const createOpDoctorSchedule = data => api.post('/op/departments/schedules', data);
export const updateOpDoctorSchedule = (id, data) =>
  api.put(`/op/departments/schedules/${id}`, data);
export const toggleOpDoctorScheduleStatus = id =>
  api.patch(`/op/departments/schedules/${id}/status`);
export const deleteOpDoctorSchedule = id => api.delete(`/op/departments/schedules/${id}`);
export const getAddresses = (includeInactive = false, masterOnly = true) =>
  api.get('/addresses', { params: { includeInactive, masterOnly } });
export const createAddress = data => api.post('/addresses', data);
export const updateAddress = (id, data) => api.put(`/addresses/${id}`, data);
export const toggleAddressStatus = id => api.patch(`/addresses/${id}/status`);
export const getBulkPoolSummary = (params = {}) => api.get('/bulk-patients/pool', { params });
export const generateBulkPatients = data => api.post('/bulk-patients/generate', data);
export const getBulkAutoSchedules = () => api.get('/bulk-patients/auto-schedules');
export const createBulkAutoSchedule = data => api.post('/bulk-patients/auto-schedules', data);
export const updateBulkAutoSchedule = (id, data) =>
  api.put(`/bulk-patients/auto-schedules/${id}`, data);
export const toggleBulkAutoSchedule = id =>
  api.patch(`/bulk-patients/auto-schedules/${id}/toggle`);
export const deleteBulkAutoSchedule = id => api.delete(`/bulk-patients/auto-schedules/${id}`);
export const getBulkAutoScheduleProgress = id =>
  api.get(`/bulk-patients/auto-schedules/${id}/progress`);
export const runBulkAutoScheduleNow = id =>
  api.post(`/bulk-patients/auto-schedules/${id}/run-now`);
export const getBulkAutoScheduleLogs = (params = {}) =>
  api.get('/bulk-patients/auto-schedules/logs', { params });

export const lookupOpForIp = query => api.get('/ip/lookup-op', { params: { query } });
export const admitIpPatient = data => api.post('/ip/admissions', data);
export const searchIpAdmissions = (query = '', status = 'ALL') =>
  api.get('/ip/admissions', { params: { query, status } });
export const getIpAdmission = ipid => api.get(`/ip/admissions/${encodeURIComponent(ipid)}`);
export const cancelIpAdmission = ipid =>
  api.post(`/ip/admissions/${encodeURIComponent(ipid)}/cancel`);
export const dischargeIpPatient = (ipid, toBeAvailable = false, nextBedStatus = '') =>
  api.post(`/ip/admissions/${encodeURIComponent(ipid)}/discharge`, null, {
    params: nextBedStatus ? { nextBedStatus } : { toBeAvailable }
  });
export const searchIpDischargeSummaries = (query = '', status = 'ALL') =>
  api.get('/ip/discharge-summary', { params: { query, status } });
export const getIpDischargeWorklist = (params = {}) =>
  api.get('/ip/discharge-summary/worklist', { params });
export const getIpDischargeSummary = ipid =>
  api.get(`/ip/discharge-summary/${encodeURIComponent(ipid)}`);
export const getIpCaseSheetDossier = ipid =>
  api.get(`/ip/admissions/${encodeURIComponent(ipid)}/case-sheet-dossier`);
export const saveIpDischargeSummary = data => api.post('/ip/discharge-summary', data);
export const finalizeIpDischargeSummary = (
  ipid,
  dischargeNow = false,
  bedNextStatus = 'CLEANING'
) =>
  api.post(`/ip/discharge-summary/${encodeURIComponent(ipid)}/finalize`, null, {
    params: { dischargeNow, bedNextStatus }
  });

// IP Daily Rounds, Diet & Ward Services
export const getIpRounds = (params = {}) => api.get('/ip/rounds', { params });
export const createIpRound = data => api.post('/ip/rounds', data);

export const getIpDietOrders = (params = {}) => api.get('/ip/diet-orders', { params });
export const createIpDietOrder = data => api.post('/ip/diet-orders', data);
export const updateIpDietOrderStatus = (id, status) =>
  api.patch(`/ip/diet-orders/${id}/status`, { status });
export const getIpWardMeals = (params = {}) => api.get('/ip/diet-orders/meals', { params });
export const updateIpMealStatus = (mealId, status, notes = '', intakePercent = null, toleranceNotes = null) =>
  api.patch(`/ip/diet-orders/meals/${mealId}/status`, { status, notes, intakePercent, toleranceNotes });

export const getIpServiceOrders = (params = {}) => api.get('/ip/service-orders', { params });
export const createIpServiceOrder = data => api.post('/ip/service-orders', data);
export const updateIpServiceOrderStatus = (id, status) =>
  api.patch(`/ip/service-orders/${id}/status`, { status });

// Nursing Station Management
export const getNursingDashboard = (wardName = '') =>
  api.get('/nursing/dashboard', { params: wardName ? { wardName } : {} });

export const getNursingCarePlans = (params = {}) => api.get('/nursing/care-plans', { params });
export const createNursingCarePlan = data => api.post('/nursing/care-plans', data);
export const updateNursingCarePlanStatus = (id, status) =>
  api.patch(`/nursing/care-plans/${id}/status`, { status });

export const getNursingTasks = (params = {}) => api.get('/nursing/tasks', { params });
export const createNursingTask = data => api.post('/nursing/tasks', data);
export const updateNursingTaskStatus = (id, status, completionNotes = '') =>
  api.patch(`/nursing/tasks/${id}/status`, { status, completionNotes });

export const getMedicationOrders = (params = {}) =>
  api.get('/nursing/medications/orders', { params });
export const createMedicationOrder = data => api.post('/nursing/medications/orders', data);
export const updateMedicationOrderStatus = (id, status) =>
  api.patch(`/nursing/medications/orders/${id}/status`, { status });

export const getMarSchedule = (params = {}) => api.get('/nursing/medications/mar', { params });
export const recordMarAction = (slotId, actionStatus, doseGiven = '', notes = '') =>
  api.post(`/nursing/medications/mar/${slotId}/record`, { actionStatus, doseGiven, notes });
export const recordPrnDose = (orderId, doseGiven = '', notes = '') =>
  api.post(`/nursing/medications/orders/${orderId}/prn`, { doseGiven, notes });

export const getNursingVitals = (params = {}) => api.get('/nursing/vitals', { params });
export const recordNursingVitals = data => api.post('/nursing/vitals', data);

export const getNursingHandovers = (params = {}) => api.get('/nursing/handovers', { params });
export const generateNursingHandover = (shiftDate, shiftType, wardName) =>
  api.post('/nursing/handovers/generate', null, {
    params: { shiftDate, shiftType, wardName }
  });
export const updateNursingHandover = (id, data) => api.put(`/nursing/handovers/${id}`, data);
export const submitNursingHandover = id => api.post(`/nursing/handovers/${id}/submit`);
export const acknowledgeNursingHandover = id => api.post(`/nursing/handovers/${id}/acknowledge`);
export const transferIpBed = data => api.post('/ip/transfers', data);
export const getIpTransfers = (ipid = '') => api.get('/ip/transfers', { params: { ipid } });
export const getIpBedStatus = (params = {}) => api.get('/ip/beds', { params });
export const updateIpBedStatus = (bedId, status) => api.patch(`/ip/beds/${bedId}/status`, { status });
export const fetchIpReport = params => api.get('/ip/reports', { params });
export const fetchIpDashboard = params => api.get('/ip/dashboard', { params });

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

export const getBulkIpSummary = (params = {}) =>
  api.get('/ip/bulk-admissions/summary', { params });
export const generateBulkIpAdmissions = data =>
  api.post('/ip/bulk-admissions/generate', data);
export const getBulkInvestigationSummary = (params = {}) =>
  api.get('/bulk-investigations/summary', { params });
export const generateBulkInvestigations = data =>
  api.post('/bulk-investigations/generate', data);
export const getRecentBulkInvestigations = (params = {}) =>
  api.get('/bulk-investigations/recent', { params });

// Central Laboratory Masters
export const getLabDepartments = (params = {}) => api.get('/lab/departments', { params });
export const createLabDepartment = data => api.post('/lab/departments', data);
export const updateLabDepartment = (id, data) => api.put(`/lab/departments/${id}`, data);
export const toggleLabDepartmentStatus = id => api.patch(`/lab/departments/${id}/status`);
export const deleteLabDepartment = id => api.delete(`/lab/departments/${id}`);

export const getLabSampleTypes = (params = {}) => api.get('/lab/sample-types', { params });
export const createLabSampleType = data => api.post('/lab/sample-types', data);
export const updateLabSampleType = (id, data) => api.put(`/lab/sample-types/${id}`, data);
export const toggleLabSampleTypeStatus = id => api.patch(`/lab/sample-types/${id}/status`);
export const deleteLabSampleType = id => api.delete(`/lab/sample-types/${id}`);

export const getLabTests = (params = {}) => api.get('/lab/tests', { params });
export const getLabTestById = id => api.get(`/lab/tests/${id}`);
export const createLabTest = data => api.post('/lab/tests', data);
export const updateLabTest = (id, data) => api.put(`/lab/tests/${id}`, data);
export const toggleLabTestStatus = id => api.patch(`/lab/tests/${id}/status`);

export const getLabTestSamples = testId => api.get(`/lab/tests/${testId}/samples`);
export const getAllLabSampleMappings = (departmentId = null) =>
  api.get('/lab/test-samples', { params: departmentId ? { departmentId } : {} });
export const addLabTestSampleMapping = data => api.post('/lab/test-samples', data);
export const setDefaultLabTestSampleMapping = id => api.patch(`/lab/test-samples/${id}/default`);
export const toggleLabTestSampleMappingStatus = id => api.patch(`/lab/test-samples/${id}/status`);
export const deleteLabTestSampleMapping = id => api.delete(`/lab/test-samples/${id}`);

export const getLabTestParameters = (testId, includeInactive = true) =>
  api.get(`/lab/tests/${testId}/parameters`, { params: { includeInactive } });
export const createLabTestParameter = (testId, data) =>
  api.post(`/lab/tests/${testId}/parameters`, data);
export const updateLabTestParameter = (id, data) => api.put(`/lab/parameters/${id}`, data);
export const toggleLabParameterStatus = id => api.patch(`/lab/parameters/${id}/status`);
export const reorderLabTestParameters = (testId, orderedParameterIds) =>
  api.put(`/lab/tests/${testId}/parameters/reorder`, { orderedParameterIds });

export const getLabParameterRanges = (parameterId, includeInactive = true) =>
  api.get(`/lab/parameters/${parameterId}/ranges`, { params: { includeInactive } });
export const createLabParameterRange = (parameterId, data) =>
  api.post(`/lab/parameters/${parameterId}/ranges`, data);
export const updateLabParameterRange = (id, data) => api.put(`/lab/ranges/${id}`, data);
export const toggleLabRangeStatus = id => api.patch(`/lab/ranges/${id}/status`);
export const deleteLabParameterRange = id => api.delete(`/lab/ranges/${id}`);

export const getLabReportTemplates = (params = {}) => api.get('/lab/report-templates', { params });
export const createLabReportTemplate = data => api.post('/lab/report-templates', data);
export const updateLabReportTemplate = (id, data) => api.put(`/lab/report-templates/${id}`, data);
export const toggleLabReportTemplateStatus = id =>
  api.patch(`/lab/report-templates/${id}/status`);

export const getLabTestReportMappings = testId =>
  api.get(`/lab/tests/${testId}/report-mappings`);
export const createLabTestReportMapping = data => api.post('/lab/test-report-mappings', data);
export const updateLabTestReportMapping = (id, data) =>
  api.put(`/lab/test-report-mappings/${id}`, data);
export const toggleLabTestReportMappingStatus = id =>
  api.patch(`/lab/test-report-mappings/${id}/status`);

// OP & IP Billing + Service Tariffs
export const getBillingCategories = () => api.get('/billing/services/categories');
export const getBillingFeeTypes = () => api.get('/billing/services/fee-types');
export const getBillingServices = (params = {}) => api.get('/billing/services', { params });
export const createBillingService = data => api.post('/billing/services', data);
export const updateBillingService = (id, data) => api.put(`/billing/services/${id}`, data);
export const toggleBillingServiceStatus = id => api.patch(`/billing/services/${id}/status`);
export const syncLabTestsToBilling = () => api.post('/billing/services/sync-lab-tests');

export const getOpBills = (params = {}) => api.get('/billing/op/bills', { params });
export const getOpBillById = id => api.get(`/billing/op/bills/${id}`);
export const createOpBill = data => api.post('/billing/op/bills', data);
export const collectOpBillPayment = (id, data) =>
  api.post(`/billing/op/bills/${id}/payments`, data);
export const cancelOpBill = id => api.post(`/billing/op/bills/${id}/cancel`);

export const getIpBillingLedger = admissionId =>
  api.get(`/billing/ip/admissions/${admissionId}/ledger`);
export const getIpBillingLedgerByIpid = ipid =>
  api.get('/billing/ip/ledger', { params: { ipid } });
export const postIpCharge = data => api.post('/billing/ip/charges', data);
export const postIpDailyBedRent = admissionId =>
  api.post(`/billing/ip/admissions/${admissionId}/bed-rent`);
export const cancelIpCharge = chargeId => api.post(`/billing/ip/charges/${chargeId}/cancel`);
export const recordIpAdvance = data => api.post('/billing/ip/advances', data);
export const cancelIpAdvance = advanceId => api.post(`/billing/ip/advances/${advanceId}/cancel`);
export const finalizeIpBill = data => api.post('/billing/ip/finalize', data);
export const collectIpFinalBillPayment = (finalBillId, data) =>
  api.post(`/billing/ip/final-bills/${finalBillId}/payments`, data);
export const cancelIpFinalBill = finalBillId =>
  api.post(`/billing/ip/final-bills/${finalBillId}/cancel`);
export const getIpFinalBills = (params = {}) => api.get('/billing/ip/final-bills', { params });
export const fetchOpBillingReport = (params = {}) => api.get('/reports/billing/op', { params });
export const fetchIpBillingReport = (params = {}) => api.get('/reports/billing/ip', { params });

// OP & IP Laboratory Operations
export const getLabDashboard = (params = {}) => api.get('/lab/dashboard', { params });
export const getLabOrders = (params = {}) => api.get('/lab/orders', { params });
export const getLabOrderById = id => api.get(`/lab/orders/${id}`);
export const createLabOrder = data => api.post('/lab/orders', data);
export const collectLabSample = orderTestId =>
  api.post(`/lab/orders/tests/${orderTestId}/collect`);
export const rejectLabSample = (orderTestId, data) =>
  api.post(`/lab/orders/tests/${orderTestId}/reject`, data);
export const enterLabResults = (orderTestId, data) =>
  api.post(`/lab/orders/tests/${orderTestId}/results`, data);
export const verifyLabTest = (orderTestId, data) =>
  api.post(`/lab/orders/tests/${orderTestId}/verify`, data);
export const recordLabCriticalNotify = (orderTestId, data) =>
  api.post(`/lab/orders/tests/${orderTestId}/critical-notify`, data);
export const fetchLabReport = (params = {}) => api.get('/reports/lab', { params });

// Central Pharmacy Module
export const getPharmacyDashboard = () => api.get('/pharmacy/dashboard');
export const getPharmacySuppliers = (params = {}) => api.get('/pharmacy/suppliers', { params });
export const createPharmacySupplier = data => api.post('/pharmacy/suppliers', data);
export const updatePharmacySupplier = (id, data) => api.put(`/pharmacy/suppliers/${id}`, data);
export const togglePharmacySupplierStatus = id =>
  api.post(`/pharmacy/suppliers/${id}/toggle-status`);

export const getPharmacyMedicines = (params = {}) => api.get('/pharmacy/medicines', { params });
export const createPharmacyMedicine = data => api.post('/pharmacy/medicines', data);
export const updatePharmacyMedicine = (id, data) => api.put(`/pharmacy/medicines/${id}`, data);
export const togglePharmacyMedicineStatus = id =>
  api.post(`/pharmacy/medicines/${id}/toggle-status`);

export const getPharmacyBatches = (params = {}) => api.get('/pharmacy/stock/batches', { params });
export const receivePharmacyGrn = data => api.post('/pharmacy/stock/grn', data);
export const adjustPharmacyStock = data => api.post('/pharmacy/stock/adjust', data);
export const getPharmacyMovements = (params = {}) => api.get('/pharmacy/stock/movements', { params });

export const createPharmacySale = data => api.post('/pharmacy/sales', data);
export const getPharmacySales = (params = {}) => api.get('/pharmacy/sales', { params });
export const getPharmacySaleById = id => api.get(`/pharmacy/sales/${id}`);
export const collectPharmacyPayment = (id, data) =>
  api.post(`/pharmacy/sales/${id}/collect`, data);
export const returnPharmacyItems = (id, data) => api.post(`/pharmacy/sales/${id}/return`, data);

export const getPharmacyIpContext = ipid => api.get('/pharmacy/ip-context', { params: { ipid } });
export const recordPharmacyIpAdvance = data => api.post('/pharmacy/ip-advances', data);
export const cancelPharmacyIpAdvance = id => api.post(`/pharmacy/ip-advances/${id}/cancel`);
export const getPharmacyIpSummary = ipid => api.get('/pharmacy/ip-summary', { params: { ipid } });
export const settlePharmacyIpSummary = data => api.post('/pharmacy/ip-summary/settle', data);
export const setPharmacyDischargeClearance = (ipid, cleared = true) =>
  api.post('/pharmacy/ip-clearance', null, { params: { ipid, cleared } });

export const fetchPharmacyReport = (params = {}) => api.get('/pharmacy/reports/summary', { params });

// Blood Bank Management
export const getBloodBankDashboard = () => api.get('/blood-bank/dashboard');
export const getBloodBankDonors = (params = {}) => api.get('/blood-bank/donors', { params });
export const createBloodBankDonor = data => api.post('/blood-bank/donors', data);
export const updateBloodBankDonor = (id, data) => api.put(`/blood-bank/donors/${id}`, data);

export const getBloodBankCollections = (params = {}) => api.get('/blood-bank/collections', { params });
export const createBloodBankCollection = data => api.post('/blood-bank/collections', data);

export const getBloodBankLabTests = (params = {}) => api.get('/blood-bank/lab-tests', { params });
export const saveBloodBankLabTest = data => api.post('/blood-bank/lab-tests', data);

export const getBloodBankInventory = (params = {}) => api.get('/blood-bank/inventory', { params });
export const prepareBloodComponents = data => api.post('/blood-bank/components', data);
export const updateBloodBankInventoryStatus = (id, data) =>
  api.patch(`/blood-bank/inventory/${id}/status`, data);

export const getBloodBankRequests = (params = {}) => api.get('/blood-bank/requests', { params });
export const createBloodBankRequest = data => api.post('/blood-bank/requests', data);
export const recordBloodSampleDecision = (id, data) =>
  api.post(`/blood-bank/requests/${id}/sample-decision`, data);

export const getBloodBankCrossmatches = (params = {}) => api.get('/blood-bank/crossmatches', { params });
export const createBloodBankCrossmatch = data => api.post('/blood-bank/crossmatches', data);

export const getBloodBankIssues = (params = {}) => api.get('/blood-bank/issues', { params });
export const createBloodBankIssue = data => api.post('/blood-bank/issues', data);

export const getBloodBankTransfusions = (params = {}) => api.get('/blood-bank/transfusions', { params });
export const saveBloodBankTransfusion = data => api.post('/blood-bank/transfusions', data);

export const getBloodBankReturns = (params = {}) => api.get('/blood-bank/returns', { params });
export const createBloodBankReturn = data => api.post('/blood-bank/returns', data);

// Radiology & Imaging Management
export const getRadiologyDashboard = (params = {}) => api.get('/radiology/dashboard', { params });
export const getRadiologyModalities = (params = {}) => api.get('/radiology/modalities', { params });
export const createRadiologyModality = data => api.post('/radiology/modalities', data);
export const updateRadiologyModality = (id, data) => api.put(`/radiology/modalities/${id}`, data);
export const toggleRadiologyModalityStatus = id => api.post(`/radiology/modalities/${id}/toggle-status`);

export const getRadiologyStudies = (params = {}) => api.get('/radiology/studies', { params });
export const createRadiologyStudy = data => api.post('/radiology/studies', data);
export const updateRadiologyStudy = (id, data) => api.put(`/radiology/studies/${id}`, data);
export const toggleRadiologyStudyStatus = id => api.post(`/radiology/studies/${id}/toggle-status`);
export const syncRadiologyStudiesToServices = () => api.post('/radiology/studies/sync-services');

export const getRadiologyTemplates = (params = {}) => api.get('/radiology/templates', { params });
export const createRadiologyTemplate = data => api.post('/radiology/templates', data);
export const updateRadiologyTemplate = (id, data) => api.put(`/radiology/templates/${id}`, data);
export const toggleRadiologyTemplateStatus = id => api.post(`/radiology/templates/${id}/toggle-status`);

export const getRadiologyOrders = (params = {}) => api.get('/radiology/orders', { params });
export const getRadiologyOrderById = id => api.get(`/radiology/orders/${id}`);
export const createRadiologyOrder = data => api.post('/radiology/orders', data);
export const scheduleRadiologyItem = (itemId, data) => api.post(`/radiology/orders/items/${itemId}/schedule`, data);
export const completeRadiologyScan = (itemId, data) => api.post(`/radiology/orders/items/${itemId}/scan-complete`, data);
export const saveRadiologyReport = (itemId, data) => api.post(`/radiology/orders/items/${itemId}/report`, data);
export const verifyRadiologyReport = (itemId, data) => api.post(`/radiology/orders/items/${itemId}/verify`, data);
export const fetchRadiologyReportSummary = (params = {}) => api.get('/radiology/reports/summary', { params });

// Clinical Model Case Sheets (SYSTEM IP patients only)
export const getModelCaseSheets = (params = {}) => api.get('/ip/model-case-sheets', { params });
export const getModelCaseSheetOptions = () => api.get('/ip/model-case-sheets/options');
export const getModelCaseLabTestTemplate = testId => api.get(`/ip/model-case-sheets/lab-tests/${testId}/template`);
export const previewModelCaseSheetMatch = (params = {}) => api.get('/ip/model-case-sheets/match-preview', { params });
export const createModelCaseSheet = data => api.post('/ip/model-case-sheets', data);
export const updateModelCaseSheet = (id, data) => api.put(`/ip/model-case-sheets/${id}`, data);
export const toggleModelCaseSheet = id => api.patch(`/ip/model-case-sheets/${id}/toggle`);
export const deleteModelCaseSheet = id => api.delete(`/ip/model-case-sheets/${id}`);
export const getModelCaseSystemPatients = id =>
  api.get(`/ip/model-case-sheets/${id}/system-patients`);
export const assignModelCaseToSystemPatients = (id, data) =>
  api.post(`/ip/model-case-sheets/${id}/assign-system-patients`, data);
export const runModelCaseTillDischargeNow = ipid =>
  api.post(`/ip/model-case-sheets/admissions/${encodeURIComponent(ipid)}/run-till-discharge`);

// IP Auto-Schedule Agent (Occupancy & Auto-Discharge)
export const getIpAutoSchedules = () => api.get('/ip/auto-schedules');
export const getIpAutoOccupancySummary = () => api.get('/ip/auto-schedules/occupancy-summary');
export const createIpAutoSchedule = data => api.post('/ip/auto-schedules', data);
export const updateIpAutoSchedule = (id, data) => api.put(`/ip/auto-schedules/${id}`, data);
export const toggleIpAutoSchedule = id => api.patch(`/ip/auto-schedules/${id}/toggle`);
export const deleteIpAutoSchedule = id => api.delete(`/ip/auto-schedules/${id}`);
export const runIpAutoScheduleNow = id => api.post(`/ip/auto-schedules/${id}/run-now`);
export const getIpAutoScheduleLogs = (params = {}) => api.get('/ip/auto-schedules/logs', { params });

// Bulk Radiology (OP & IP)
export const getBulkRadiologySummary = (params = {}) => api.get('/bulk-radiology/summary', { params });
export const generateBulkRadiology = data => api.post('/bulk-radiology/generate', data);
export const getRecentBulkRadiology = (params = {}) => api.get('/bulk-radiology/recent', { params });

// Lab & Radiology Auto-Schedule Agent (OP & IP)
export const getDiagnosticAutoSchedules = (params = {}) => api.get('/diagnostic-auto-schedules', { params });
export const createDiagnosticAutoSchedule = data => api.post('/diagnostic-auto-schedules', data);
export const updateDiagnosticAutoSchedule = (id, data) => api.put(`/diagnostic-auto-schedules/${id}`, data);
export const toggleDiagnosticAutoSchedule = id => api.patch(`/diagnostic-auto-schedules/${id}/toggle`);
export const deleteDiagnosticAutoSchedule = id => api.delete(`/diagnostic-auto-schedules/${id}`);
export const runDiagnosticAutoScheduleNow = id => api.post(`/diagnostic-auto-schedules/${id}/run-now`);
export const getDiagnosticAutoScheduleProgress = id => api.get(`/diagnostic-auto-schedules/${id}/progress`);
export const getDiagnosticAutoScheduleLogs = (params = {}) => api.get('/diagnostic-auto-schedules/logs', { params });

// Doctor Workbench & Closed-Loop Nursing Acknowledgements
export const getDoctorDashboard = (params = {}) => api.get('/doctor/dashboard', { params });
export const getDoctorIpChart = ipid =>
  api.get(`/doctor/ip/${encodeURIComponent(ipid)}/chart`);
export const getNursingPatientKardex = ipid =>
  api.get(`/nursing/patients/${encodeURIComponent(ipid)}/kardex`);
export const saveDoctorRoundWithOrders = (ipid, data) =>
  api.post(`/doctor/ip/${encodeURIComponent(ipid)}/round-with-orders`, data);
export const acknowledgeDoctorRound = (roundId, data = {}) =>
  api.post(`/nursing/rounds/${roundId}/acknowledge`, data);
export const acknowledgeDietOrder = dietId =>
  api.post(`/nursing/diet-orders/${dietId}/acknowledge`);

// OP Clinical Consultations (Doctor OPD EMR)
export const getDoctorOpQueue = (params = {}) => api.get('/doctor/op/queue', { params });
export const getAdmissionAdvisedOp = () => api.get('/doctor/op/admission-advised');
export const getOpConsultationDetail = opid =>
  api.get(`/doctor/op/${encodeURIComponent(opid)}/consultation`);
export const getOpConsultationHistory = opid =>
  api.get(`/doctor/op/${encodeURIComponent(opid)}/history`);
export const saveOpConsultationDetail = (opid, data) =>
  api.put(`/doctor/op/${encodeURIComponent(opid)}/consultation`, data);
export const completeOpConsultation = opid =>
  api.post(`/doctor/op/${encodeURIComponent(opid)}/complete`);

// Phase 4: Clinical Safety, DAR Notes, Invasive Lines, Nursing Discharge Clearance, Smart Discharge & Specialist Referrals
export const updateDoctorSafetyProfile = (ipid, data) =>
  api.patch(`/doctor/ip/${encodeURIComponent(ipid)}/safety-profile`, data);
export const updateNursingSafetyProfile = (ipid, data) =>
  api.patch(`/nursing/patients/${encodeURIComponent(ipid)}/safety-profile`, data);
export const getNursingFluidBalance24h = ipid =>
  api.get(`/nursing/vitals/fluid-balance/${encodeURIComponent(ipid)}`);
export const getNursingProgressNotes = (params = {}) => api.get('/nursing/progress-notes', { params });
export const createNursingProgressNote = data => api.post('/nursing/progress-notes', data);
export const getNursingLines = (params = {}) => api.get('/nursing/lines', { params });
export const createNursingLine = data => api.post('/nursing/lines', data);
export const removeNursingLine = (id, notes = '') =>
  api.post(`/nursing/lines/${id}/remove`, { notes });
export const completeNursingDischargeClearance = (ipid, data) =>
  api.post(`/nursing/discharge-clearance/${encodeURIComponent(ipid)}`, data);
export const getIpDischargeAutoDraft = ipid =>
  api.get(`/ip/discharge-summary/${encodeURIComponent(ipid)}/auto-draft`);
export const getIpSpecialistReferrals = ipid =>
  api.get(`/doctor/ip/${encodeURIComponent(ipid)}/referrals`);
export const createIpSpecialistReferral = (ipid, data) =>
  api.post(`/doctor/ip/${encodeURIComponent(ipid)}/referrals`, data);
export const replyIpSpecialistReferral = (id, data) =>
  api.post(`/doctor/referrals/${id}/reply`, data);

// OP Prescriptions -> Pharmacy Billing & Doctor Diagnostic Orders -> OP/IP Billing
export const getPharmacyOpPrescriptions = (params = {}) =>
  api.get('/pharmacy/op-prescriptions', { params });
export const getPendingOpDoctorOrders = (params = {}) =>
  api.get('/billing/op/bills/pending-orders', { params });
export const getPendingIpDoctorOrders = admissionId =>
  api.get(`/billing/ip/admissions/${admissionId}/pending-orders`);
export const setIpBillingDischargeClearance = (admissionId, cleared = true) =>
  api.post(`/billing/ip/admissions/${admissionId}/discharge-clearance`, null, { params: { cleared } });

// Medical Records Department (MRD)
export const getMrdDashboard = (params = {}) => api.get('/mrd/dashboard', { params });
export const getMrdAnalytics = (params = {}) => api.get('/mrd/reports/analytics', { params });

export const getMrdRacks = (params = {}) => api.get('/mrd/racks', { params });
export const createMrdRack = data => api.post('/mrd/racks', data);
export const updateMrdRack = (id, data) => api.put(`/mrd/racks/${id}`, data);
export const toggleMrdRackStatus = id => api.post(`/mrd/racks/${id}/toggle-status`);

export const getMrdDeficiencyTemplates = (params = {}) => api.get('/mrd/deficiency-templates', { params });
export const createMrdDeficiencyTemplate = data => api.post('/mrd/deficiency-templates', data);
export const updateMrdDeficiencyTemplate = (id, data) => api.put(`/mrd/deficiency-templates/${id}`, data);
export const toggleMrdDeficiencyTemplateStatus = id => api.post(`/mrd/deficiency-templates/${id}/toggle-status`);

export const searchMrdIcdCodes = (params = {}) => api.get('/mrd/icd-codes', { params });
export const createMrdIcdCode = data => api.post('/mrd/icd-codes', data);
export const updateMrdIcdCode = (id, data) => api.put(`/mrd/icd-codes/${id}`, data);
export const toggleMrdIcdCodeStatus = id => api.post(`/mrd/icd-codes/${id}/toggle-status`);

export const getMrdPendingIpQueue = (params = {}) => api.get('/mrd/files/pending-ip', { params });
export const getMrdFiles = (params = {}) => api.get('/mrd/files', { params });
export const getMrdFileDetail = id => api.get(`/mrd/files/${id}`);
export const receiveMrdFile = data => api.post('/mrd/files/receive', data);
export const updateMrdFileLocation = (id, data) => api.put(`/mrd/files/${id}/location`, data);
export const archiveMrdFile = id => api.post(`/mrd/files/${id}/archive`);

export const seedMrdFileChecklist = fileId => api.post(`/mrd/files/${fileId}/deficiencies/seed-checklist`);
export const addMrdFileDeficiency = (fileId, data) => api.post(`/mrd/files/${fileId}/deficiencies`, data);
export const resolveMrdDeficiency = (deficiencyId, data) => api.post(`/mrd/deficiencies/${deficiencyId}/resolve`, data);

export const getMrdMovements = (params = {}) => api.get('/mrd/movements', { params });
export const checkoutMrdFile = (fileId, data) => api.post(`/mrd/files/${fileId}/checkout`, data);
export const returnMrdFile = (fileId, data = {}) => api.post(`/mrd/files/${fileId}/return`, data);

export const addMrdEncounterDiagnosis = (fileId, data) => api.post(`/mrd/files/${fileId}/diagnoses`, data);
export const verifyMrdEncounterDiagnosis = diagnosisId => api.post(`/mrd/diagnoses/${diagnosisId}/verify`);
export const deleteMrdEncounterDiagnosis = diagnosisId => api.delete(`/mrd/diagnoses/${diagnosisId}`);
export const markMrdFileCoded = fileId => api.post(`/mrd/files/${fileId}/mark-coded`);

export const getMrdMlcList = (params = {}) => api.get('/mrd/mlc', { params });
export const createMrdMlc = data => api.post('/mrd/mlc', data);
export const updateMrdMlc = (id, data) => api.put(`/mrd/mlc/${id}`, data);

export const getMrdBirthList = (params = {}) => api.get('/mrd/births', { params });
export const createMrdBirth = data => api.post('/mrd/births', data);
export const updateMrdBirth = (id, data) => api.put(`/mrd/births/${id}`, data);

export const getMrdDeathList = (params = {}) => api.get('/mrd/deaths', { params });
export const createMrdDeath = data => api.post('/mrd/deaths', data);
export const updateMrdDeath = (id, data) => api.put(`/mrd/deaths/${id}`, data);

export const getMrdReleaseRequests = (params = {}) => api.get('/mrd/release-requests', { params });
export const createMrdReleaseRequest = data => api.post('/mrd/release-requests', data);
export const updateMrdReleaseRequestStatus = (id, data) => api.patch(`/mrd/release-requests/${id}/status`, data);

// Operation Theater (OT) Management
export const getOtDashboard = (params = {}) => api.get('/ot/dashboard', { params });
export const getOtReports = (params = {}) => api.get('/ot/reports', { params });

export const getOtRooms = (params = {}) => api.get('/ot/masters/rooms', { params });
export const createOtRoom = data => api.post('/ot/masters/rooms', data);
export const updateOtRoom = (id, data) => api.put(`/ot/masters/rooms/${id}`, data);
export const updateOtRoomStatus = (id, status) => api.patch(`/ot/masters/rooms/${id}/status`, { status });
export const toggleOtRoomActive = id => api.post(`/ot/masters/rooms/${id}/toggle-active`);

export const getOtProcedures = (params = {}) => api.get('/ot/masters/procedures', { params });
export const createOtProcedure = data => api.post('/ot/masters/procedures', data);
export const updateOtProcedure = (id, data) => api.put(`/ot/masters/procedures/${id}`, data);
export const toggleOtProcedureActive = id => api.post(`/ot/masters/procedures/${id}/toggle-active`);
export const syncOtProceduresToServices = () => api.post('/ot/masters/procedures/sync-services');

export const getOtEquipment = (params = {}) => api.get('/ot/masters/equipment', { params });
export const createOtEquipment = data => api.post('/ot/masters/equipment', data);
export const updateOtEquipment = (id, data) => api.put(`/ot/masters/equipment/${id}`, data);
export const toggleOtEquipmentActive = id => api.post(`/ot/masters/equipment/${id}/toggle-active`);

export const getOtCases = (params = {}) => api.get('/ot/cases', { params });
export const getOtCasesByIpid = ipid => api.get(`/ot/cases/by-ipid/${encodeURIComponent(ipid)}`);
export const getOtCaseDetail = id => api.get(`/ot/cases/${id}`);
export const createOtCase = data => api.post('/ot/cases', data);
export const scheduleOtCase = (id, data) => api.patch(`/ot/cases/${id}/schedule`, data);
export const cancelOrPostponeOtCase = (id, data) => api.post(`/ot/cases/${id}/cancel`, data);
export const updateOtCaseStatus = (id, data) => api.patch(`/ot/cases/${id}/status`, data);

export const saveOtPacAssessment = (id, data) => api.put(`/ot/cases/${id}/pac`, data);
export const saveOtPreopClearance = (id, data) => api.put(`/ot/cases/${id}/preop-clearance`, data);
export const saveOtWhoChecklist = (id, data) => api.put(`/ot/cases/${id}/who-checklist`, data);
export const saveOtAnesthesiaRecord = (id, data) => api.put(`/ot/cases/${id}/anesthesia`, data);
export const saveOtOperativeNote = (id, data) => api.put(`/ot/cases/${id}/operative-note`, data);
export const saveOtPacuRecovery = (id, data) => api.put(`/ot/cases/${id}/pacu`, data);
export const addOtConsumable = (id, data) => api.post(`/ot/cases/${id}/consumables`, data);
export const postOtBilling = (id, data = {}) => api.post(`/ot/cases/${id}/post-billing`, data);

// Central Store & Ward-Wise Inventory
export const getCentralStoreDashboard = () => api.get('/central-store/dashboard');

export const getStoreSuppliers = (params = {}) => api.get('/central-store/suppliers', { params });
export const createStoreSupplier = data => api.post('/central-store/suppliers', data);
export const updateStoreSupplier = (id, data) => api.put(`/central-store/suppliers/${id}`, data);
export const toggleStoreSupplierStatus = id => api.post(`/central-store/suppliers/${id}/toggle-status`);

export const getStoreLocations = (params = {}) => api.get('/central-store/locations', { params });
export const createStoreLocation = data => api.post('/central-store/locations', data);
export const updateStoreLocation = (id, data) => api.put(`/central-store/locations/${id}`, data);
export const toggleStoreLocationStatus = id => api.post(`/central-store/locations/${id}/toggle-status`);
export const syncWardStoreLocations = () => api.post('/central-store/locations/sync-wards');

export const getStoreItems = (params = {}) => api.get('/central-store/items', { params });
export const getStoreItemOptions = (params = {}) => api.get('/central-store/items/options', { params });
export const createStoreItem = data => api.post('/central-store/items', data);
export const createCustomStoreItem = data => api.post('/central-store/items/custom', data);
export const updateStoreItem = (id, data) => api.put(`/central-store/items/${id}`, data);
export const toggleStoreItemStatus = id => api.post(`/central-store/items/${id}/toggle-status`);
export const syncMedicinesToStore = () => api.post('/central-store/items/sync-medicines');

export const convertCustomIndentItem = (indentId, indentItemId, data = {}) =>
  api.post(`/central-store/indents/${indentId}/items/${indentItemId}/convert`, data);

export const getStorePurchaseOrders = (params = {}) => api.get('/central-store/purchase-orders', { params });
export const getStorePurchaseOrder = id => api.get(`/central-store/purchase-orders/${id}`);
export const createStorePurchaseOrder = data => api.post('/central-store/purchase-orders', data);
export const updateStorePoStatus = (id, action) =>
  api.post(`/central-store/purchase-orders/${id}/status`, null, { params: { action } });

export const getStoreGrns = (params = {}) => api.get('/central-store/grns', { params });
export const getStoreGrn = id => api.get(`/central-store/grns/${id}`);
export const getStoreGrnInvoiceFile = id => api.get(`/central-store/grns/${id}/invoice`);
export const receiveStoreGrn = data => api.post('/central-store/grns', data);

export const getTotalHospitalStock = (params = {}) => api.get('/central-store/stock/total', { params });
export const getStoreWiseStock = (params = {}) => api.get('/central-store/stock/store-wise', { params });
export const getItemStoreMatrix = (params = {}) => api.get('/central-store/stock/matrix', { params });
export const getStoreBatches = (params = {}) => api.get('/central-store/stock/batches', { params });
export const adjustCentralStoreStock = data => api.post('/central-store/stock/adjust', data);
export const getStoreMovements = (params = {}) => api.get('/central-store/movements', { params });

export const getStoreParLevels = (params = {}) => api.get('/central-store/par-levels', { params });
export const upsertStoreParLevel = data => api.post('/central-store/par-levels', data);

export const getStoreIndents = (params = {}) => api.get('/central-store/indents', { params });
export const getStoreIndent = id => api.get(`/central-store/indents/${id}`);
export const createStoreIndent = data => api.post('/central-store/indents', data);
export const generateBelowParIndent = (storeId, remarks = '') =>
  api.post('/central-store/indents/below-par', null, { params: { storeId, remarks } });
export const decideStoreIndent = (id, data) => api.post(`/central-store/indents/${id}/decide`, data);

export const getStoreIssues = (params = {}) => api.get('/central-store/issues', { params });
export const getStoreIssue = id => api.get(`/central-store/issues/${id}`);
export const issueCentralStoreStock = data => api.post('/central-store/issues', data);
export const receiveStoreIssue = (id, data = {}) => api.post(`/central-store/issues/${id}/receive`, data);

export const getWardConsumptions = (params = {}) => api.get('/central-store/consumptions', { params });
export const recordWardConsumption = data => api.post('/central-store/consumptions', data);

export const getStoreExpiryReport = (params = {}) => api.get('/central-store/reports/expiry', { params });
export const getStoreWardConsumptionReport = (params = {}) =>
  api.get('/central-store/reports/ward-consumption', { params });
export const getStoreAbcReport = (params = {}) => api.get('/central-store/reports/abc', { params });
export const getStorePurchaseRegister = (params = {}) =>
  api.get('/central-store/reports/purchase-register', { params });

// Pharmacy Store & Sub-Stores (Maintained separately under Pharmacy Module)
export const getPharmacyStoreDashboard = () => api.get('/pharmacy/store/dashboard');
export const getPharmacyStoreMedicineOptions = (params = {}) => api.get('/pharmacy/store/medicines/options', { params });
export const createQuickPharmacyMedicine = data => api.post('/pharmacy/store/medicines/quick', data);

export const getPharmacyStorePurchaseOrders = (params = {}) => api.get('/pharmacy/store/purchase-orders', { params });
export const getPharmacyStorePurchaseOrder = id => api.get(`/pharmacy/store/purchase-orders/${id}`);
export const createPharmacyStorePurchaseOrder = data => api.post('/pharmacy/store/purchase-orders', data);
export const updatePharmacyStorePoStatus = (id, action) =>
  api.post(`/pharmacy/store/purchase-orders/${id}/status`, null, { params: { action } });

export const getPharmacyStoreGrns = (params = {}) => api.get('/pharmacy/store/grns', { params });
export const getPharmacyStoreGrn = id => api.get(`/pharmacy/store/grns/${id}`);
export const getPharmacyStoreGrnInvoiceFile = id => api.get(`/pharmacy/store/grns/${id}/invoice`);
export const receivePharmacyStoreGrn = data => api.post('/pharmacy/store/grns', data);

export const getPharmacyStoreMovements = (params = {}) => api.get('/pharmacy/store/stock/movements', { params });
export const getPharmacyStoreLocations = (params = {}) => api.get('/pharmacy/store/locations', { params });
export const createPharmacyStoreLocation = data => api.post('/pharmacy/store/locations', data);
export const updatePharmacyStoreLocation = (id, data) => api.put(`/pharmacy/store/locations/${id}`, data);
export const togglePharmacyStoreLocationStatus = id => api.post(`/pharmacy/store/locations/${id}/toggle-status`);
export const syncPharmacyWardLocations = () => api.post('/pharmacy/store/locations/sync-wards');

export const getPharmacyStoreTotalStock = (params = {}) => api.get('/pharmacy/store/stock/total', { params });
export const getPharmacyStoreWiseStock = (params = {}) => api.get('/pharmacy/store/stock/store-wise', { params });
export const getPharmacyStoreMatrix = (params = {}) => api.get('/pharmacy/store/stock/matrix', { params });
export const getPharmacyStoreBatches = (params = {}) => api.get('/pharmacy/store/stock/batches', { params });
export const adjustPharmacyStoreBatchStock = data => api.post('/pharmacy/store/stock/adjust', data);

export const getPharmacyStoreParLevels = (params = {}) => api.get('/pharmacy/store/par-levels', { params });
export const upsertPharmacyStoreParLevel = data => api.post('/pharmacy/store/par-levels', data);

export const getPharmacyStoreIndents = (params = {}) => api.get('/pharmacy/store/indents', { params });
export const getPharmacyStoreIndent = id => api.get(`/pharmacy/store/indents/${id}`);
export const createPharmacyStoreIndent = data => api.post('/pharmacy/store/indents', data);
export const generatePharmacyBelowParIndent = (storeId, remarks = '') =>
  api.post('/pharmacy/store/indents/below-par', null, { params: { storeId, remarks } });
export const decidePharmacyStoreIndent = (id, data) => api.post(`/pharmacy/store/indents/${id}/decide`, data);

export const getPharmacyStoreIssues = (params = {}) => api.get('/pharmacy/store/issues', { params });
export const getPharmacyStoreIssue = id => api.get(`/pharmacy/store/issues/${id}`);
export const issuePharmacyStoreStock = data => api.post('/pharmacy/store/issues', data);
export const receivePharmacyStoreIssue = (id, data = {}) => api.post(`/pharmacy/store/issues/${id}/receive`, data);

export const getPharmacyStoreConsumptions = (params = {}) => api.get('/pharmacy/store/consumptions', { params });
export const recordPharmacyStoreConsumption = data => api.post('/pharmacy/store/consumptions', data);

export const getPharmacyStoreExpiryReport = (params = {}) => api.get('/pharmacy/store/reports/expiry', { params });
export const getPharmacyStoreConsumptionReport = (params = {}) =>
  api.get('/pharmacy/store/reports/consumption-summary', { params });
export const getPharmacyStoreAbcReport = (params = {}) => api.get('/pharmacy/store/reports/abc', { params });
export const getPharmacyStorePurchaseRegister = (params = {}) =>
  api.get('/pharmacy/store/reports/purchase-register', { params });





