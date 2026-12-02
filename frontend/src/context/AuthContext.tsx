import { createContext, useContext, useState, ReactNode } from 'react';
import { apiFetch, setAccessToken } from '../api/client';
import { AuthResponse, Role } from '../types/api';

interface AuthUser {
  userId: number;
  email: string;
  role: Role;
}

interface AuthContextValue {
  user: AuthUser | null;
  login: (email: string, password: string) => Promise<void>;
  register: (fullName: string, email: string, phone: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
}

const AuthContext = createContext<AuthContextValue | null>(null);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(null);
  const [refreshToken, setRefreshToken] = useState<string | null>(null);

  const handleAuthSuccess = (res: AuthResponse) => {
    setAccessToken(res.accessToken);
    setRefreshToken(res.refreshToken);
    setUser({ userId: res.userId, email: res.email, role: res.role });
  };

  const login = async (email: string, password: string) => {
    const res = await apiFetch<AuthResponse>('/auth/login', {
      method: 'POST',
      body: JSON.stringify({ email, password }),
    });
    handleAuthSuccess(res);
  };

  const register = async (fullName: string, email: string, phone: string, password: string) => {
    const res = await apiFetch<AuthResponse>('/auth/register', {
      method: 'POST',
      body: JSON.stringify({ fullName, email, phone, password }),
    });
    handleAuthSuccess(res);
  };

  const logout = async () => {
    if (refreshToken) {
      try {
        await apiFetch<void>('/auth/logout', {
          method: 'POST',
          body: JSON.stringify({ refreshToken }),
        });
      } catch {
        // Clear local session regardless
      }
    }
    setAccessToken(null);
    setRefreshToken(null);
    setUser(null);
  };

  return (
    <AuthContext.Provider value={{ user, login, register, logout }}>
      {children}
    </AuthContext.Provider>
  );
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) throw new Error('useAuth must be used inside AuthProvider');
  return ctx;
}
