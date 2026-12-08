import React, { useEffect, useState } from 'react';
import {
  History,
  KeyRound,
  LockOpen,
  PlusCircle,
  Search,
  ShieldCheck,
  UserCheck,
  Users
} from 'lucide-react';
import {
  createAdminRole,
  createAdminUser,
  getAdminPermissions,
  getAdminRoles,
  getAdminUsers,
  getLoginAudits,
  resetAdminUserPassword,
  toggleAdminRoleStatus,
  toggleAdminUserStatus,
  unlockAdminUser,
  updateAdminRolePermissions,
  updateAdminUser
} from './api';
import PaginationBar from './PaginationBar';
import { extractErrorMessage } from './opUtils';

const EMPTY_USER = {
  id: null,
  employeeCode: '',
  username: '',
  password: '',
  fullName: '',
  email: '',
  mobileNumber: '',
  designation: '',
  department: '',
  roleId: '',
  active: true,
  locked: false,
  mustChangePassword: false
};

export default function UserManagementScreen() {
  const [subTab, setSubTab] = useState('users'); // users | roles | audits
  const [notice, setNotice] = useState('');
  const [isSuccess, setIsSuccess] = useState(false);

  // Users state
  const [users, setUsers] = useState([]);
  const [totalUsers, setTotalUsers] = useState(0);
  const [userSearch, setUserSearch] = useState('');
  const [roleFilter, setRoleFilter] = useState('');
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(10);
  const [userForm, setUserForm] = useState(EMPTY_USER);
  const [busy, setBusy] = useState(false);

  // Roles & Permissions state
  const [roles, setRoles] = useState([]);
  const [permissions, setPermissions] = useState([]);
  const [selectedRoleId, setSelectedRoleId] = useState(null);
  const [editedPermCodes, setEditedPermCodes] = useState([]);
  const [newRole, setNewRole] = useState({ code: '', name: '', description: '' });

  // Audit state
  const [audits, setAudits] = useState([]);
  const [totalAudits, setTotalAudits] = useState(0);
  const [auditSearch, setAuditSearch] = useState('');
  const [auditStatus, setAuditStatus] = useState('');
  const [auditPage, setAuditPage] = useState(1);

  const loadRolesAndPerms = async () => {
    try {
      const [rRes, pRes] = await Promise.all([getAdminRoles(), getAdminPermissions()]);
      const roleList = rRes.data || [];
      setRoles(roleList);
      setPermissions(pRes.data || []);
      if (roleList.length > 0 && !selectedRoleId) {
        setSelectedRoleId(roleList[0].id);
        setEditedPermCodes(roleList[0].permissionCodes || []);
      }
      if (!userForm.roleId && roleList.length > 0) {
        setUserForm(prev => ({ ...prev, roleId: String(roleList[0].id) }));
      }
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load roles & permissions.'));
    }
  };

  const loadUsers = async (nextPage = page, nextSize = pageSize) => {
    try {
      const params = { page: nextPage - 1, size: nextSize };
      if (userSearch.trim()) params.search = userSearch.trim();
      if (roleFilter) params.roleId = roleFilter;
      const { data } = await getAdminUsers(params);
      setUsers(data.content || []);
      setTotalUsers(data.totalElements || 0);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load users.'));
    }
  };

  const loadAudits = async (nextPage = auditPage) => {
    try {
      const params = { page: nextPage - 1, size: 15 };
      if (auditSearch.trim()) params.search = auditSearch.trim();
      if (auditStatus) params.status = auditStatus;
      const { data } = await getLoginAudits(params);
      setAudits(data.content || []);
      setTotalAudits(data.totalElements || 0);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to load login audits.'));
    }
  };

  useEffect(() => {
    loadRolesAndPerms();
  }, []);

  useEffect(() => {
    loadUsers(page, pageSize);
  }, [page, pageSize]);

  useEffect(() => {
    if (subTab === 'audits') loadAudits(auditPage);
  }, [subTab, auditPage]);

  const handleSaveUser = async e => {
    e.preventDefault();
    setBusy(true);
    setNotice('');
    try {
      const payload = {
        ...userForm,
        roleId: Number(userForm.roleId)
      };
      if (userForm.id) {
        await updateAdminUser(userForm.id, payload);
        setNotice(`Updated user ${userForm.username}.`);
      } else {
        await createAdminUser(payload);
        setNotice(`Created user ${userForm.username}.`);
      }
      setIsSuccess(true);
      setUserForm({ ...EMPTY_USER, roleId: roles[0]?.id ? String(roles[0].id) : '' });
      loadUsers(1, pageSize);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to save staff user.'));
    } finally {
      setBusy(false);
    }
  };

  const handleResetPassword = async u => {
    const newPassword = window.prompt(`Enter new password (min 6 chars) for ${u.username}:`);
    if (!newPassword) return;
    try {
      await resetAdminUserPassword(u.id, newPassword);
      setIsSuccess(true);
      setNotice(`Password reset for ${u.username}. User will be asked to change password on next login.`);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to reset password.'));
    }
  };

  const handleSaveRolePerms = async () => {
    if (!selectedRoleId) return;
    setBusy(true);
    setNotice('');
    try {
      const { data } = await updateAdminRolePermissions(selectedRoleId, editedPermCodes);
      setRoles(prev => prev.map(r => (r.id === data.id ? data : r)));
      setIsSuccess(true);
      setNotice(`Updated permissions for role ${data.name}.`);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to update role permissions.'));
    } finally {
      setBusy(false);
    }
  };

  const handleCreateRole = async e => {
    e.preventDefault();
    if (!newRole.code.trim() || !newRole.name.trim()) return;
    setBusy(true);
    try {
      const { data } = await createAdminRole({ ...newRole, permissionCodes: [] });
      setRoles(prev => [...prev, data]);
      setSelectedRoleId(data.id);
      setEditedPermCodes([]);
      setNewRole({ code: '', name: '', description: '' });
      setIsSuccess(true);
      setNotice(`Created role ${data.name}. Assign permissions below.`);
    } catch (err) {
      setIsSuccess(false);
      setNotice(extractErrorMessage(err, 'Failed to create role.'));
    } finally {
      setBusy(false);
    }
  };

  const permsByModule = permissions.reduce((acc, p) => {
    if (!acc[p.module]) acc[p.module] = [];
    acc[p.module].push(p);
    return acc;
  }, {});

  return (
    <div className="old-reg-stack">
      <div className="tabs">
        <button
          type="button"
          className={subTab === 'users' ? 'selected' : ''}
          onClick={() => setSubTab('users')}
        >
          <Users size={15} /> Staff Users
        </button>
        <button
          type="button"
          className={subTab === 'roles' ? 'selected' : ''}
          onClick={() => setSubTab('roles')}
        >
          <ShieldCheck size={15} /> Roles &amp; Permissions
        </button>
        <button
          type="button"
          className={subTab === 'audits' ? 'selected' : ''}
          onClick={() => setSubTab('audits')}
        >
          <History size={15} /> Login Audit Log
        </button>
      </div>

      {notice && (
        <div className={`notice ${isSuccess ? 'success' : ''}`}>
          {notice}
        </div>
      )}

      {subTab === 'users' && (
        <>
          <form className="card form-card" onSubmit={handleSaveUser}>
            <div className="section-title">
              <div className="section-icon"><UserCheck size={18} /></div>
              <div>
                <h2>{userForm.id ? `Edit Staff User (${userForm.username})` : 'Create Staff User'}</h2>
                <p>Assign hospital staff login accounts, roles, and access status.</p>
              </div>
            </div>

            <div className="form-grid report-filter-grid">
              <div className="field">
                <label>Username <b>*</b></label>
                <input
                  required
                  disabled={Boolean(userForm.id)}
                  value={userForm.username}
                  onChange={e => setUserForm(prev => ({ ...prev, username: e.target.value }))}
                  placeholder="e.g. priya.billing"
                />
              </div>
              {!userForm.id && (
                <div className="field">
                  <label>Password <b>*</b></label>
                  <input
                    required
                    type="password"
                    minLength={6}
                    value={userForm.password}
                    onChange={e => setUserForm(prev => ({ ...prev, password: e.target.value }))}
                    placeholder="Min 6 characters"
                  />
                </div>
              )}
              <div className="field">
                <label>Full Name <b>*</b></label>
                <input
                  required
                  value={userForm.fullName}
                  onChange={e => setUserForm(prev => ({ ...prev, fullName: e.target.value }))}
                  placeholder="Staff full name"
                />
              </div>
              <div className="field">
                <label>Role <b>*</b></label>
                <select
                  required
                  value={userForm.roleId}
                  onChange={e => setUserForm(prev => ({ ...prev, roleId: e.target.value }))}
                >
                  <option value="">Select Role</option>
                  {roles.map(r => (
                    <option key={r.id} value={r.id}>{r.name} ({r.code})</option>
                  ))}
                </select>
              </div>
              <div className="field">
                <label>Employee Code</label>
                <input
                  value={userForm.employeeCode}
                  onChange={e => setUserForm(prev => ({ ...prev, employeeCode: e.target.value }))}
                  placeholder="EMP-010"
                />
              </div>
              <div className="field">
                <label>Designation</label>
                <input
                  value={userForm.designation}
                  onChange={e => setUserForm(prev => ({ ...prev, designation: e.target.value }))}
                  placeholder="Billing Cashier / Lab Tech"
                />
              </div>
              <div className="field">
                <label>Department</label>
                <input
                  value={userForm.department}
                  onChange={e => setUserForm(prev => ({ ...prev, department: e.target.value }))}
                  placeholder="Laboratory / Billing / OP"
                />
              </div>
              <div className="field">
                <label>Email</label>
                <input
                  type="email"
                  value={userForm.email}
                  onChange={e => setUserForm(prev => ({ ...prev, email: e.target.value }))}
                />
              </div>
              <div className="field">
                <label>Mobile</label>
                <input
                  value={userForm.mobileNumber}
                  onChange={e => setUserForm(prev => ({ ...prev, mobileNumber: e.target.value }))}
                />
              </div>
              <div className="field wide">
                <div style={{ display: 'flex', alignItems: 'center', gap: 24, flexWrap: 'wrap', paddingTop: 4 }}>
                  <label
                    style={{
                      display: 'inline-flex',
                      alignItems: 'center',
                      gap: 8,
                      cursor: 'pointer',
                      marginBottom: 0
                    }}
                  >
                    <input
                      type="checkbox"
                      checked={Boolean(userForm.active)}
                      onChange={e => setUserForm(prev => ({ ...prev, active: e.target.checked }))}
                    />
                    <span>Account Active</span>
                  </label>
                  <label
                    style={{
                      display: 'inline-flex',
                      alignItems: 'center',
                      gap: 8,
                      cursor: 'pointer',
                      marginBottom: 0
                    }}
                  >
                    <input
                      type="checkbox"
                      checked={Boolean(userForm.mustChangePassword)}
                      onChange={e =>
                        setUserForm(prev => ({ ...prev, mustChangePassword: e.target.checked }))
                      }
                    />
                    <span>Force password change on login</span>
                  </label>
                </div>
              </div>
            </div>

            <div className="form-actions">
              {userForm.id && (
                <button
                  type="button"
                  className="btn light"
                  onClick={() => setUserForm({ ...EMPTY_USER, roleId: roles[0]?.id ? String(roles[0].id) : '' })}
                >
                  Cancel Edit
                </button>
              )}
              <button type="submit" className="btn primary" disabled={busy}>
                <PlusCircle size={15} /> {userForm.id ? 'Update User' : 'Create User'}
              </button>
            </div>
          </form>

          <div className="card search-card">
            <div className="section-title">
              <div className="section-icon"><Users size={18} /></div>
              <div className="section-heading-row">
                <div>
                  <h2>Staff User Accounts ({totalUsers})</h2>
                  <p>Manage status, unlock locked logins, or reset passwords.</p>
                </div>
                <form
                  className="row-actions"
                  onSubmit={e => {
                    e.preventDefault();
                    setPage(1);
                    loadUsers(1, pageSize);
                  }}
                >
                  <input
                    value={userSearch}
                    onChange={e => setUserSearch(e.target.value)}
                    placeholder="Search username, name, code..."
                  />
                  <select
                    value={roleFilter}
                    onChange={e => setRoleFilter(e.target.value)}
                    style={{ maxWidth: 180 }}
                  >
                    <option value="">All Roles</option>
                    {roles.map(r => (
                      <option key={r.id} value={r.id}>{r.name}</option>
                    ))}
                  </select>
                  <button type="submit" className="btn primary btn-sm">
                    <Search size={14} /> Search
                  </button>
                </form>
              </div>
            </div>

            <div className="table-wrap">
              <table>
                <thead>
                  <tr>
                    <th>Username / Code</th>
                    <th>Staff Name</th>
                    <th>Role</th>
                    <th>Dept / Designation</th>
                    <th>Status</th>
                    <th>Last Login</th>
                    <th>Actions</th>
                  </tr>
                </thead>
                <tbody>
                  {users.map(u => (
                    <tr key={u.id}>
                      <td>
                        <b>{u.username}</b>
                        <small>{u.employeeCode || '-'}</small>
                      </td>
                      <td>
                        <b>{u.fullName}</b>
                        <small>{u.mobileNumber || u.email || '-'}</small>
                      </td>
                      <td><span className="badge source-actual">{u.roleName}</span></td>
                      <td>
                        {u.department || '-'}
                        <small>{u.designation || '-'}</small>
                      </td>
                      <td>
                        <span className={`badge ${u.active ? 'reg-new' : ''}`}>
                          {u.active ? 'ACTIVE' : 'INACTIVE'}
                        </span>
                        {u.locked && <small style={{ color: '#b91c1c' }}>LOCKED ({u.failedAttempts} fails)</small>}
                      </td>
                      <td>{u.lastLoginAt ? String(u.lastLoginAt).replace('T', ' ').slice(0, 16) : 'Never'}</td>
                      <td>
                        <div className="row-actions" style={{ gap: 6, flexWrap: 'wrap' }}>
                          <button
                            type="button"
                            className="btn light btn-sm"
                            onClick={() =>
                              setUserForm({
                                id: u.id,
                                employeeCode: u.employeeCode || '',
                                username: u.username,
                                password: '',
                                fullName: u.fullName,
                                email: u.email || '',
                                mobileNumber: u.mobileNumber || '',
                                designation: u.designation || '',
                                department: u.department || '',
                                roleId: String(u.roleId),
                                active: u.active,
                                locked: u.locked,
                                mustChangePassword: u.mustChangePassword
                              })
                            }
                          >
                            Edit
                          </button>
                          <button
                            type="button"
                            className="btn outline btn-sm"
                            onClick={() => toggleAdminUserStatus(u.id).then(() => loadUsers())}
                          >
                            {u.active ? 'Deactivate' : 'Activate'}
                          </button>
                          <button
                            type="button"
                            className="btn light btn-sm"
                            onClick={() => handleResetPassword(u)}
                            title="Reset Password"
                          >
                            <KeyRound size={13} /> Reset
                          </button>
                          {u.locked && (
                            <button
                              type="button"
                              className="btn outline btn-sm"
                              onClick={() => unlockAdminUser(u.id).then(() => loadUsers())}
                            >
                              <LockOpen size={13} /> Unlock
                            </button>
                          )}
                        </div>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
            <PaginationBar
              totalItems={totalUsers}
              currentPage={page}
              pageSize={pageSize}
              onPageChange={setPage}
              onPageSizeChange={size => {
                setPageSize(size);
                setPage(1);
              }}
            />
          </div>
        </>
      )}

      {subTab === 'roles' && (
        <div className="old-reg-stack">
          <form className="card form-card" onSubmit={handleCreateRole}>
            <div className="section-title">
              <div className="section-icon"><ShieldCheck size={18} /></div>
              <div>
                <h2>Create Custom Role</h2>
                <p>Define new staff roles and configure exact module permissions below.</p>
              </div>
            </div>
            <div className="form-grid report-filter-grid">
              <div className="field">
                <label>Role Code <b>*</b></label>
                <input
                  required
                  value={newRole.code}
                  onChange={e => setNewRole(p => ({ ...p, code: e.target.value }))}
                  placeholder="e.g. SENIOR_CASHIER"
                />
              </div>
              <div className="field">
                <label>Role Name <b>*</b></label>
                <input
                  required
                  value={newRole.name}
                  onChange={e => setNewRole(p => ({ ...p, name: e.target.value }))}
                  placeholder="Senior Billing Cashier"
                />
              </div>
              <div className="field">
                <label>Description</label>
                <input
                  value={newRole.description}
                  onChange={e => setNewRole(p => ({ ...p, description: e.target.value }))}
                  placeholder="Optional role description"
                />
              </div>
            </div>
            <div className="form-actions">
              <button type="submit" className="btn primary" disabled={busy}>
                <PlusCircle size={15} /> Create Role
              </button>
            </div>
          </form>

          <div className="card search-card">
            <div className="section-title">
              <div className="section-icon"><ShieldCheck size={18} /></div>
              <div className="section-heading-row">
                <div>
                  <h2>Role Permission Matrix</h2>
                  <p>Select a role to view or customize allowed HMIS modules and actions.</p>
                </div>
                <div className="row-actions">
                  <select
                    value={selectedRoleId || ''}
                    onChange={e => {
                      const rid = Number(e.target.value);
                      setSelectedRoleId(rid);
                      const found = roles.find(r => r.id === rid);
                      setEditedPermCodes(found?.permissionCodes || []);
                    }}
                  >
                    {roles.map(r => (
                      <option key={r.id} value={r.id}>
                        {r.name} ({r.code}){r.active === false ? ' [INACTIVE]' : ''}
                      </option>
                    ))}
                  </select>
                  {selectedRoleId &&
                    roles.find(r => r.id === selectedRoleId)?.code !== 'ADMIN' && (
                      <button
                        type="button"
                        className="btn outline"
                        disabled={busy}
                        onClick={async () => {
                          setBusy(true);
                          setNotice('');
                          try {
                            const { data } = await toggleAdminRoleStatus(selectedRoleId);
                            setRoles(prev => prev.map(r => (r.id === data.id ? data : r)));
                            setIsSuccess(true);
                            setNotice(
                              `Role ${data.name} is now ${data.active ? 'ACTIVE' : 'INACTIVE'}.`
                            );
                          } catch (err) {
                            setIsSuccess(false);
                            setNotice(extractErrorMessage(err, 'Failed to toggle role status.'));
                          } finally {
                            setBusy(false);
                          }
                        }}
                      >
                        {roles.find(r => r.id === selectedRoleId)?.active === false
                          ? 'Activate Role'
                          : 'Deactivate Role'}
                      </button>
                    )}
                  <button type="button" className="btn primary" disabled={busy} onClick={handleSaveRolePerms}>
                    Save Permissions
                  </button>
                </div>
              </div>
            </div>

            <div style={{ display: 'grid', gridTemplateColumns: 'repeat(auto-fit, minmax(260px, 1fr))', gap: 14 }}>
              {Object.entries(permsByModule).map(([mod, list]) => (
                <div key={mod} style={{ border: '1px solid #e2e8f0', borderRadius: 10, padding: 12 }}>
                  <div style={{ fontWeight: 700, fontSize: 13, marginBottom: 8, color: '#0f766e' }}>
                    {mod} MODULE
                  </div>
                  {list.map(p => {
                    const checked = editedPermCodes.includes(p.code);
                    return (
                      <label
                        key={p.code}
                        style={{ display: 'flex', alignItems: 'flex-start', gap: 8, marginBottom: 8, cursor: 'pointer', fontSize: 13 }}
                      >
                        <input
                          type="checkbox"
                          checked={checked}
                          onChange={() =>
                            setEditedPermCodes(prev =>
                              checked ? prev.filter(c => c !== p.code) : [...prev, p.code]
                            )
                          }
                        />
                        <span>
                          <b>{p.name}</b>
                          <div style={{ fontSize: 11, color: '#64748b' }}>{p.code}</div>
                        </span>
                      </label>
                    );
                  })}
                </div>
              ))}
            </div>
          </div>
        </div>
      )}

      {subTab === 'audits' && (
        <div className="card search-card">
          <div className="section-title">
            <div className="section-icon"><History size={18} /></div>
            <div className="section-heading-row">
              <div>
                <h2>Login Security Audit Log ({totalAudits})</h2>
                <p>Tracks sign-ins, invalid password attempts, and lockouts.</p>
              </div>
              <form
                className="row-actions"
                onSubmit={e => {
                  e.preventDefault();
                  setAuditPage(1);
                  loadAudits(1);
                }}
              >
                <input
                  value={auditSearch}
                  onChange={e => setAuditSearch(e.target.value)}
                  placeholder="Filter by username..."
                />
                <select value={auditStatus} onChange={e => setAuditStatus(e.target.value)} style={{ maxWidth: 160 }}>
                  <option value="">All Outcomes</option>
                  <option value="SUCCESS">SUCCESS</option>
                  <option value="BAD_CREDENTIALS">BAD_CREDENTIALS</option>
                  <option value="LOCKED">LOCKED</option>
                  <option value="DISABLED">DISABLED</option>
                </select>
                <button type="submit" className="btn primary btn-sm">Filter</button>
              </form>
            </div>
          </div>

          <div className="table-wrap">
            <table>
              <thead>
                <tr>
                  <th>Time</th>
                  <th>Username</th>
                  <th>Status</th>
                  <th>IP Address</th>
                  <th>User Agent</th>
                </tr>
              </thead>
              <tbody>
                {audits.map(a => (
                  <tr key={a.id}>
                    <td>{String(a.eventTime).replace('T', ' ').slice(0, 19)}</td>
                    <td><b>{a.username}</b></td>
                    <td>
                      <span className={`badge ${a.status === 'SUCCESS' ? 'reg-new' : ''}`}>
                        {a.status}
                      </span>
                    </td>
                    <td>{a.ipAddress || '-'}</td>
                    <td style={{ maxWidth: 260, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>
                      {a.userAgent || '-'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
          <PaginationBar
            totalItems={totalAudits}
            currentPage={auditPage}
            pageSize={15}
            onPageChange={setAuditPage}
            onPageSizeChange={() => {}}
          />
        </div>
      )}
    </div>
  );
}
