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
    const request=++generation.current;
    const res = await api.login({ email, password });
    if(request!==generation.current)throw new Error('Sign-in request superseded. Try again.');
    if(!setToken(res.token))throw new Error('Browser storage is unavailable. Enable storage and try again.');
    setUser(res.user);
    setLoading(false);
    return res.user;
  };

  const register = async (payload) => {
    const request=++generation.current;
    const res = await api.register(payload);
    if(request!==generation.current)throw new Error('Account request superseded. Sign in again.');
    if(!setToken(res.token))throw new Error('Account created, but browser storage is unavailable. Enable storage and sign in.');
    setUser(res.user);
    setLoading(false);
    return res.user;
  };

  const logout = () => {
    generation.current++;
    setToken(null);
    setLoading(false);
    setUser(null);
  };

  const refreshUser = async () => {
    const request=generation.current;
    const me = await api.me();
    if(request===generation.current)setUser(me);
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
