import { useEffect, useState } from 'react';
import { api } from '../api';

const labels = {
  students: 'Students',
  custodians: 'Custodians',
  freeStoreRooms: 'Free store rooms',
  loansToday: 'Loans today',
  requested: 'Requested loans',
  conditionReports: 'Condition reports',
};

export default function Dashboard() {
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);

  useEffect(() => {
    api.get('/dashboard/summary').then(setData).catch((e) => setError(e.message));
  }, []);

  return (
    <section>
      <h2 className="mb-4 text-2xl font-semibold">Dashboard</h2>
      {error && (
        <div className="mb-4 rounded-md bg-red-100 px-4 py-3 text-red-800">{error}</div>
      )}
      {!data && !error && <p className="text-slate-500">Loading...</p>}
      {data && (
        <div className="grid grid-cols-2 gap-4 md:grid-cols-3">
          {Object.entries(data).map(([key, value]) => (
            <div key={key} className="rounded-xl bg-white p-5 shadow">
              <div className="text-3xl font-bold text-slate-800">{value}</div>
              <div className="mt-1 text-sm text-slate-500">{labels[key] || key}</div>
            </div>
          ))}
        </div>
      )}
    </section>
  );
}