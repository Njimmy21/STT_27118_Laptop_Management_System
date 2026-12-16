import { useEffect, useState } from 'react';
import { api } from '../api';
import { input, primary, small, Message } from './ui';

const roles = ['ADMINISTRATOR', 'IT_STAFF', 'MANAGER', 'USER'];
const empty = { username: '', fullName: '', password: '', role: 'USER' };

export default function Users() {
  const [users, setUsers] = useState([]);
  const [form, setForm] = useState(empty);
  const [message, setMessage] = useState(null);

  async function load() {
    try {
      setUsers(await api.get('/users/all'));
    } catch (e) {
      setMessage({ type: 'error', text: e.message });
    }
  }

  useEffect(() => {
    load();
  }, []);

  function change(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  async function submit(e) {
    e.preventDefault();
    try {
      await api.post('/users/save', form);
      setMessage({ type: 'ok', text: 'User created successfully' });
      setForm(empty);
      load();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  async function resetPassword(u) {
    const newPassword = window.prompt(`New password for ${u.username} (8+ characters, letters and digits)`);
    if (!newPassword) return;
    try {
      const data = await api.post(`/users/${u.id}/reset-password`, { newPassword });
      setMessage({ type: 'ok', text: data.message });
      load();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  async function toggleActive(u) {
    try {
      await api.patch(`/users/${u.id}/active?value=${!u.active}`);
      setMessage({ type: 'ok', text: u.active ? 'User deactivated' : 'User reactivated' });
      load();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  return (
    <section>
      <h2 className="mb-4 text-2xl font-semibold">Users</h2>
      <Message message={message} />

      <div className="mb-5 rounded-xl bg-white p-5 shadow">
        <h3 className="mb-3 font-semibold">Create a user</h3>
        <form className="grid gap-3 sm:grid-cols-2 lg:grid-cols-5" onSubmit={submit}>
          <input className={input} name="username" placeholder="Username" value={form.username} onChange={change} />
          <input className={input} name="fullName" placeholder="Full name" value={form.fullName} onChange={change} />
          <input className={input} type="password" name="password" placeholder="Password" value={form.password} onChange={change} />
          <select className={input} name="role" value={form.role} onChange={change}>
            {roles.map((r) => (
              <option key={r} value={r}>{r}</option>
            ))}
          </select>
          <button className={primary} type="submit">Create</button>
        </form>
      </div>

      <div className="overflow-x-auto rounded-xl bg-white shadow">
        <table className="w-full text-left text-sm">
          <thead className="bg-slate-100 text-slate-600">
            <tr>
              <th className="px-4 py-3">Username</th>
              <th className="px-4 py-3">Full name</th>
              <th className="px-4 py-3">Role</th>
              <th className="px-4 py-3">Active</th>
              <th className="px-4 py-3">Failed logins</th>
              <th className="px-4 py-3">Locked until</th>
              <th className="px-4 py-3">Actions</th>
            </tr>
          </thead>
          <tbody>
            {users.map((u) => (
              <tr key={u.id} className="border-t border-slate-200">
                <td className="px-4 py-3">{u.username}</td>
                <td className="px-4 py-3">{u.fullName}</td>
                <td className="px-4 py-3">{u.role}</td>
                <td className="px-4 py-3">{u.active ? 'Yes' : 'No'}</td>
                <td className="px-4 py-3">{u.failedAttempts}</td>
                <td className="px-4 py-3">{u.lockedUntil || '-'}</td>
                <td className="px-4 py-3">
                  <div className="flex gap-1">
                    <button className={small} onClick={() => resetPassword(u)}>Reset password</button>
                    <button className={small} onClick={() => toggleActive(u)}>
                      {u.active ? 'Deactivate' : 'Reactivate'}
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </section>
  );
}