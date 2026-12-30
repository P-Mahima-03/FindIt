import React, { createContext, useContext, useEffect, useState, useCallback, useRef } from 'react';
import { api, getToken, setToken } from '../api';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(null);
  const [loading, setLoading] = useState(true);

  const generation=useRef(0);
  const loadUser = useCallback(async () => {
    const request=++generation.current;
    const token = getToken();
    if (!token) {
      setUser(null);
      setLoading(false);
      return;
    }
    try {
      const me = await api.me();
      if(request===generation.current)setUser(me);
    } catch (error) {
      if(request!==generation.current)return;
      if(error.status===401 || error.status===403)setToken(null);
      setUser(null);
    } finally {
      if(request===generation.current)setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadUser();
    const sync=(event)=>{if(event.key==='findit_token'||event.key===null){setLoading(true);loadUser();}};
    window.addEventListener('storage',sync);
    return()=>{generation.current++;window.removeEventListener('storage',sync);};
  }, [loadUser]);

  const login = async (email, password) => {
    const res = await api.login({ email, password });
    setToken(res.token);
    setUser(res.user);
    return res.user;
  };

  const register = async (payload) => {
    const res = await api.register(payload);
    setToken(res.token);
    setUser(res.user);
    return res.user;
  };

  const logout = () => {
    setToken(null);
    setUser(null);
  };

  const refreshUser = async () => {
    const me = await api.me();
    setUser(me);
    return me;
  };

  return (
    <AuthContext.Provider value={{ user, loading, login, register, logout, refreshUser }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
