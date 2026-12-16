import { useState } from 'react';
import { api, saveSession } from '../api';
import { input, primary } from './ui';

export default function Login({ onLogin }) {
  const [mode, setMode] = useState('login');
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [token, setToken] = useState('');
  const [newPassword, setNewPassword] = useState('');
  const [error, setError] = useState(null);
  const [info, setInfo] = useState(null);

  function go(next) {
    setMode(next);
    setError(null);
  }

  async function login(e) {
    e.preventDefault();
    setError(null);
    setInfo(null);
    try {
      const data = await api.post('/auth/login', { username, password });
      saveSession(data);
      onLogin(data);
    } catch (err) {
      setError(err.message);
    }
  }

  async function requestToken(e) {
    e.preventDefault();
    setError(null);
    try {
      const data = await api.post('/auth/forgot-password', { username });
      setInfo(data.message);
      setMode('reset');
    } catch (err) {
      setError(err.message);
    }
  }

  async function resetPassword(e) {
    e.preventDefault();
    setError(null);
    setInfo(null);
    try {
      const data = await api.post('/auth/reset-password', { token, newPassword });
      setInfo(data.message);
      setToken('');
      setNewPassword('');
      setPassword('');
      setMode('login');
    } catch (err) {
      setError(err.message);
    }
  }

  const link = 'text-sm text-blue-700 hover:underline';

  return (
    <div className="flex min-h-screen items-center justify-center bg-slate-100 p-4">
      <div className="w-full max-w-sm rounded-xl bg-white p-6 shadow">
        <h1 className="mb-1 text-xl font-semibold">Laptop Management System</h1>
        <p className="mb-4 text-sm text-slate-500">
          {mode === 'login' && 'Sign in to continue'}
          {mode === 'forgot' && 'Forgot your password?'}
          {mode === 'reset' && 'Enter your reset token'}
        </p>

        {error && (
          <div className="mb-4 rounded-md bg-red-100 px-4 py-3 text-sm text-red-800">{error}</div>
        )}
        {info && (
          <div className="mb-4 rounded-md bg-green-100 px-4 py-3 text-sm text-green-800">{info}</div>
        )}

        {mode === 'login' && (
          <form onSubmit={login}>
            <div className="mb-3">
              <input className={input} placeholder="Username" value={username}
                onChange={(e) => setUsername(e.target.value)} />
            </div>
            <div className="mb-4">
              <input className={input} type="password" placeholder="Password" value={password}
                onChange={(e) => setPassword(e.target.value)} />
            </div>
            <button className={`${primary} w-full`} type="submit">Sign in</button>
            <div className="mt-3 text-center">
              <button type="button" className={link} onClick={() => { go('forgot'); setInfo(null); }}>
                Forgot password?
              </button>
            </div>
          </form>
        )}

        {mode === 'forgot' && (
          <form onSubmit={requestToken}>
            <p className="mb-3 text-sm text-slate-600">
              Enter your username. A reset token will be generated.
            </p>
            <div className="mb-4">
              <input className={input} placeholder="Username" value={username}
                onChange={(e) => setUsername(e.target.value)} />
            </div>
            <button className={`${primary} w-full`} type="submit">Get reset token</button>
            <div className="mt-3 flex justify-between">
              <button type="button" className={link} onClick={() => go('reset')}>I already have a token</button>
              <button type="button" className={link} onClick={() => go('login')}>Back to sign in</button>
            </div>
          </form>
        )}

        {mode === 'reset' && (
          <form onSubmit={resetPassword}>
            <div className="mb-3">
              <input className={input} placeholder="Reset token" value={token}
                onChange={(e) => setToken(e.target.value)} />
            </div>
            <div className="mb-4">
              <input className={input} type="password"
                placeholder="New password (8+ characters, letters and digits)"
                value={newPassword} onChange={(e) => setNewPassword(e.target.value)} />
            </div>
            <button className={`${primary} w-full`} type="submit">Reset password</button>
            <div className="mt-3 text-center">
              <button type="button" className={link} onClick={() => go('login')}>Back to sign in</button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}