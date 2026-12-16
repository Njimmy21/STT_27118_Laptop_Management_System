import { useState } from 'react';
import { api, clearSession, getSession } from './api';
import Login from './components/Login';
import Dashboard from './components/Dashboard';
import Students from './components/Students';
import Custodians from './components/Custodians';
import StoreRooms from './components/StoreRooms';
import Brands from './components/Brands';
import Laptops from './components/Laptops';
import Loans from './components/Loans';
import ConditionReports from './components/ConditionReports';
import Users from './components/Users';
import Account from './components/Account';

const tabs = [
  { id: 'dashboard', label: 'Dashboard' },
  { id: 'laptops', label: 'Laptops' },
  { id: 'students', label: 'Students' },
  { id: 'custodians', label: 'Custodians' },
  { id: 'rooms', label: 'Store rooms' },
  { id: 'brands', label: 'Brands' },
  { id: 'loans', label: 'Loans' },
  { id: 'reports', label: 'Condition reports' },
  { id: 'users', label: 'Users' },
  { id: 'account', label: 'My account' },
];

const userTabs = ['dashboard', 'laptops', 'loans', 'account'];

function allowedTabs(role) {
  if (role === 'ADMINISTRATOR') return tabs;
  if (role === 'USER') return tabs.filter((t) => userTabs.includes(t.id));
  return tabs.filter((t) => t.id !== 'users');
}

export default function App() {
  const [session, setSession] = useState(getSession());
  const [tab, setTab] = useState('dashboard');

  if (!session) {
    return <Login onLogin={setSession} />;
  }

  function logout() {
    api
      .post('/auth/logout', {})
      .catch(() => {})
      .finally(() => {
        clearSession();
        setSession(null);
        setTab('dashboard');
      });
  }

  const visible = allowedTabs(session.role);

  return (
    <div className="min-h-screen bg-slate-100 text-slate-800">
      <header className="bg-slate-800 px-6 py-4 text-white">
        <div className="mb-3 flex flex-wrap items-center justify-between gap-2">
          <h1 className="text-xl font-semibold">Laptop Management System</h1>
          <div className="flex items-center gap-3 text-sm">
            <span>{session.fullName} ({session.role})</span>
            <button
              className="rounded-md border border-slate-400 px-3 py-1.5 hover:bg-slate-700"
              onClick={logout}
            >
              Log out
            </button>
          </div>
        </div>
        <nav className="flex flex-wrap gap-2">
          {visible.map((t) => (
            <button
              key={t.id}
              onClick={() => setTab(t.id)}
              className={`rounded-md border px-4 py-2 text-sm ${
                tab === t.id
                  ? 'border-white bg-white font-semibold text-slate-800'
                  : 'border-slate-500 text-white hover:bg-slate-700'
              }`}
            >
              {t.label}
            </button>
          ))}
        </nav>
      </header>
      <main className="mx-auto max-w-6xl p-6">
        {tab === 'dashboard' && <Dashboard />}
        {tab === 'laptops' && <Laptops />}
        {tab === 'students' && <Students />}
        {tab === 'custodians' && <Custodians />}
        {tab === 'rooms' && <StoreRooms />}
        {tab === 'brands' && <Brands />}
        {tab === 'loans' && <Loans />}
        {tab === 'reports' && <ConditionReports />}
        {tab === 'users' && <Users />}
        {tab === 'account' && <Account session={session} />}
      </main>
    </div>
  );
}