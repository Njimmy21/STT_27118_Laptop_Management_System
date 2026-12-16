import { useEffect, useState } from 'react';
import { api, getSession } from '../api';
import { input, primary, small, danger, Message } from './ui';

const nextActions = {
  REQUESTED: ['ISSUED', 'REFUSED'],
  ISSUED: ['RETURNED', 'REFUSED'],
  RETURNED: [],
  REFUSED: [],
};

const badge = {
  REQUESTED: 'bg-yellow-100 text-yellow-800',
  ISSUED: 'bg-blue-100 text-blue-800',
  RETURNED: 'bg-green-100 text-green-800',
  REFUSED: 'bg-red-100 text-red-800',
};

const empty = { loanDate: '', laptopId: '', daysRequested: '', studentId: '', custodianId: '' };

export default function Loans() {
  const [loans, setLoans] = useState([]);
  const [students, setStudents] = useState([]);
  const [custodians, setCustodians] = useState([]);
  const [laptops, setLaptops] = useState([]);
  const [form, setForm] = useState(empty);
  const [filter, setFilter] = useState('');
  const [message, setMessage] = useState(null);

  const role = getSession()?.role;
  const canChange = role !== 'USER';
  const canDelete = role === 'ADMINISTRATOR' || role === 'IT_STAFF';

  async function loadLoans(statusFilter = filter) {
    try {
      const path = statusFilter ? `/loans/by-status?status=${statusFilter}` : '/loans/all';
      setLoans(await api.get(path));
    } catch (e) {
      setMessage({ type: 'error', text: e.message });
    }
  }

  async function loadLaptops() {
    try {
      setLaptops(await api.get('/laptops/all?status=AVAILABLE'));
    } catch {
      // the list stays empty
    }
  }

  useEffect(() => {
    loadLoans('');
    loadLaptops();
    api.get('/students/all').then(setStudents).catch(() => {});
    api.get('/custodians/all').then(setCustodians).catch(() => {});
  }, []);

  function change(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  async function submit(e) {
    e.preventDefault();
    if (!form.laptopId) {
      setMessage({ type: 'error', text: 'Choose an available laptop first' });
      return;
    }
    const body = {
      loanDate: form.loanDate || null,
      laptop: { id: form.laptopId },
      serialNumber: '',
      daysRequested: Number(form.daysRequested),
      student: form.studentId ? { id: form.studentId } : null,
      custodian: form.custodianId ? { id: form.custodianId } : null,
    };
    try {
      const text = await api.post('/loans/save', body);
      setMessage({ type: 'ok', text });
      setForm(empty);
      loadLoans();
      loadLaptops();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  async function changeStatus(id, status) {
    try {
      const text = await api.patch(`/loans/${id}/status?status=${status}`);
      setMessage({ type: 'ok', text });
      loadLoans();
      loadLaptops();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  async function remove(id) {
    if (!window.confirm('Delete this loan?')) return;
    try {
      const text = await api.del(`/loans/delete/${id}`);
      setMessage({ type: 'ok', text });
      loadLoans();
      loadLaptops();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  return (
    <section>
      <h2 className="mb-4 text-2xl font-semibold">Loans</h2>
      <Message message={message} />

      <div className="mb-5 rounded-xl bg-white p-5 shadow">
        <h3 className="mb-3 font-semibold">New loan</h3>
        <form className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3" onSubmit={submit}>
          <input className={input} type="date" name="loanDate" value={form.loanDate} onChange={change} />
          <select className={input} name="laptopId" value={form.laptopId} onChange={change}>
            <option value="">Choose an available laptop</option>
            {laptops.map((l) => (
              <option key={l.id} value={l.id}>
                {l.assetTag} - {l.brand} {l.model} ({l.serialNumber})
              </option>
            ))}
          </select>
          <input className={input} type="number" name="daysRequested" placeholder="Days requested" value={form.daysRequested} onChange={change} />
          <select className={input} name="studentId" value={form.studentId} onChange={change}>
            <option value="">Choose a student</option>
            {students.map((s) => (
              <option key={s.id} value={s.id}>
                {s.studentNumber} - {s.firstName} {s.lastName}
              </option>
            ))}
          </select>
          <select className={input} name="custodianId" value={form.custodianId} onChange={change}>
            <option value="">Choose a custodian</option>
            {custodians.map((c) => (
              <option key={c.id} value={c.id}>
                {c.firstName} {c.lastName}
              </option>
            ))}
          </select>
          <button className={primary} type="submit">Save loan</button>
        </form>
      </div>

      <div className="mb-4 flex flex-wrap items-center gap-2">
        <span className="text-sm text-slate-600">Show:</span>
        {['', 'REQUESTED', 'ISSUED', 'RETURNED', 'REFUSED'].map((s) => (
          <button
            key={s || 'ALL'}
            onClick={() => {
              setFilter(s);
              loadLoans(s);
            }}
            className={`rounded-md border px-3 py-1.5 text-xs ${
              filter === s ? 'border-slate-800 bg-slate-800 text-white' : 'border-slate-300 bg-white'
            }`}
          >
            {s || 'ALL'}
          </button>
        ))}
      </div>

      <div className="overflow-x-auto rounded-xl bg-white shadow">
        <table className="w-full text-left text-sm">
          <thead className="bg-slate-100 text-slate-600">
            <tr>
              <th className="px-4 py-3">Date</th>
              <th className="px-4 py-3">Laptop</th>
              <th className="px-4 py-3">Student</th>
              <th className="px-4 py-3">Custodian</th>
              <th className="px-4 py-3">Days</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3">Actions</th>
            </tr>
          </thead>
          <tbody>
            {loans.map((l) => (
              <tr key={l.id} className="border-t border-slate-200">
                <td className="px-4 py-3">{l.loanDate}</td>
                <td className="px-4 py-3">
                  {l.laptop ? `${l.laptop.assetTag} (${l.serialNumber})` : l.serialNumber}
                </td>
                <td className="px-4 py-3">
                  {l.student ? `${l.student.firstName} ${l.student.lastName}` : '-'}
                </td>
                <td className="px-4 py-3">
                  {l.custodian ? `${l.custodian.firstName} ${l.custodian.lastName}` : '-'}
                </td>
                <td className="px-4 py-3">{l.daysRequested}</td>
                <td className="px-4 py-3">
                  <span className={`rounded-full px-2 py-1 text-xs font-medium ${badge[l.status] || ''}`}>
                    {l.status}
                  </span>
                </td>
                <td className="px-4 py-3">
                  <div className="flex flex-wrap gap-1">
                    {canChange &&
                      (nextActions[l.status] || []).map((s) => (
                        <button key={s} className={small} onClick={() => changeStatus(l.id, s)}>
                          Mark {s}
                        </button>
                      ))}
                    {canDelete && (
                      <button className={danger} onClick={() => remove(l.id)}>Delete</button>
                    )}
                  </div>
                </td>
              </tr>
            ))}
            {loans.length === 0 && (
              <tr>
                <td className="px-4 py-3 text-slate-500" colSpan="7">No loans found.</td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </section>
  );
}