import React, { createContext, useContext, useState } from 'react';
import api from '../api/client';

const AuthContext = createContext(null);

export function AuthProvider({ children }) {
  const [user, setUser] = useState(() => {
    const saved = localStorage.getItem('mess_user');
    return saved ? JSON.parse(saved) : null;
  });

  const login = async (username, password) => {
    const { data } = await api.post('/auth/login', { username, password });
    localStorage.setItem('mess_token', data.token);
    const userObj = {
      userId: data.userId,
      username: data.username,
      fullName: data.fullName,
      role: data.role
    };
    localStorage.setItem('mess_user', JSON.stringify(userObj));
    setUser(userObj);
    return userObj;
  };

  const logout = async () => {
    try {
      await api.post('/auth/logout');
    } catch (_) {
      // Ignore network errors on stateless logout
    }
    localStorage.removeItem('mess_token');
    localStorage.removeItem('mess_user');
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, login, logout, isAuthenticated: !!user }}>
      {children}
    </AuthContext.Provider>
  );
}

export const useAuth = () => useContext(AuthContext);
