import { useState } from 'react';
import { api } from '../api';
import { input, primary, Message } from './ui';

export default function Account({ session }) {
  const [form, setForm] = useState({ currentPassword: '', newPassword: '' });
  const [message, setMessage] = useState(null);

  async function submit(e) {
    e.preventDefault();
    try {
      const data = await api.post('/auth/change-password', form);
      setMessage({ type: 'ok', text: data.message });
      setForm({ currentPassword: '', newPassword: '' });
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  return (
    <section>
      <h2 className="mb-4 text-2xl font-semibold">My account</h2>
      <Message message={message} />
      <div className="mb-5 rounded-xl bg-white p-5 shadow">
        <p className="mb-3 text-sm text-slate-600">
          Signed in as <strong>{session.fullName}</strong> ({session.username}), role{' '}
          <strong>{session.role}</strong>
        </p>
        <h3 className="mb-3 font-semibold">Change password</h3>
        <form className="grid max-w-md gap-3" onSubmit={submit}>
          <input
            className={input}
            type="password"
            placeholder="Current password"
            value={form.currentPassword}
            onChange={(e) => setForm({ ...form, currentPassword: e.target.value })}
          />
          <input
            className={input}
            type="password"
            placeholder="New password (8+ characters, letters and digits)"
            value={form.newPassword}
            onChange={(e) => setForm({ ...form, newPassword: e.target.value })}
          />
          <button className={primary} type="submit">Change password</button>
        </form>
      </div>
    </section>
  );
}