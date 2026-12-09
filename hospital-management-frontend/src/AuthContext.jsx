import React, { createContext, useCallback, useContext, useEffect, useState } from 'react';
import {
  fetchCurrentUser,
  getStoredToken,
  loginUser,
  registerForbiddenHandler,
  registerUnauthorizedHandler,
  setStoredToken,
  setStoredUser
} from './api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [checking, setChecking] = useState(() => Boolean(getStoredToken()));
  const [forbiddenNotice, setForbiddenNotice] = useState('');

  const logout = useCallback(() => {
    setStoredToken(null);
    setStoredUser(null);
    setUser(null);
    setForbiddenNotice('');
  }, []);

  const clearForbiddenNotice = useCallback(() => setForbiddenNotice(''), []);

  const refreshUser = useCallback(async () => {
    if (!getStoredToken()) {
      setStoredUser(null);
      setUser(null);
      setChecking(false);
      return null;
    }
    try {
      const { data } = await fetchCurrentUser();
      setStoredUser(data);
      setUser(data);
      return data;
    } catch {
      setStoredToken(null);
      setStoredUser(null);
      setUser(null);
      return null;
    } finally {
      setChecking(false);
    }
  }, []);

  useEffect(() => {
    registerUnauthorizedHandler(logout);
    registerForbiddenHandler(msg => setForbiddenNotice(msg));
    refreshUser();
  }, [logout, refreshUser]);

  const login = async credentials => {
    const { data } = await loginUser(credentials);
    setStoredToken(data.token);
    setStoredUser(data.user);
    setUser(data.user);
    setForbiddenNotice('');
    return data.user;
  };

  const hasPermission = code => {
    if (!user || !Array.isArray(user.permissions)) return false;
    return user.permissions.includes(code);
  };

  const hasAnyPermission = (...codes) => {
    if (!user || !Array.isArray(user.permissions)) return false;
    return codes.some(c => user.permissions.includes(c));
  };

  return (
    <AuthContext.Provider
      value={{
        user,
        checking,
        forbiddenNotice,
        clearForbiddenNotice,
        login,
        logout,
        refreshUser,
        hasPermission,
        hasAnyPermission
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  return useContext(AuthContext);
}
