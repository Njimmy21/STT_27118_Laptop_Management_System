import { useEffect, useState } from 'react';
import { api } from '../api';
import { input, primary, plain, danger, Message } from './ui';

const empty = { roomNumber: '', name: '' };

export default function StoreRooms() {
  const [rooms, setRooms] = useState([]);
  const [form, setForm] = useState(empty);
  const [freeOnly, setFreeOnly] = useState(false);
  const [message, setMessage] = useState(null);

  async function load(free = freeOnly) {
    try {
      setRooms(await api.get(free ? '/store-rooms/free' : '/store-rooms/all'));
    } catch (e) {
      setMessage({ type: 'error', text: e.message });
    }
  }

  useEffect(() => {
    load(false);
  }, []);

  function change(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  async function submit(e) {
    e.preventDefault();
    try {
      const text = await api.post('/store-rooms/save', {
        roomNumber: Number(form.roomNumber),
        name: form.name,
      });
      setMessage({ type: 'ok', text });
      setForm(empty);
      load();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  async function remove(id) {
    if (!window.confirm('Delete this store room?')) return;
    try {
      const text = await api.del(`/store-rooms/delete/${id}`);
      setMessage({ type: 'ok', text });
      load();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  return (
    <section>
      <h2 className="mb-4 text-2xl font-semibold">Store rooms</h2>
      <Message message={message} />

      <div className="mb-5 rounded-xl bg-white p-5 shadow">
        <h3 className="mb-3 font-semibold">Add a store room</h3>
        <form className="grid gap-3 sm:grid-cols-3" onSubmit={submit}>
          <input className={input} type="number" name="roomNumber" placeholder="Room number" value={form.roomNumber} onChange={change} />
          <input className={input} name="name" placeholder="Room name" value={form.name} onChange={change} />
          <button className={primary} type="submit">Save room</button>
        </form>
      </div>

      <div className="mb-4 flex gap-2">
        <button
          className={!freeOnly ? primary : plain}
          onClick={() => {
            setFreeOnly(false);
            load(false);
          }}
        >
          All rooms
        </button>
        <button
          className={freeOnly ? primary : plain}
          onClick={() => {
            setFreeOnly(true);
            load(true);
          }}
        >
          Free rooms only
        </button>
      </div>

      <div className="overflow-x-auto rounded-xl bg-white shadow">
        <table className="w-full text-left text-sm">
          <thead className="bg-slate-100 text-slate-600">
            <tr>
              <th className="px-4 py-3">Room number</th>
              <th className="px-4 py-3">Name</th>
              <th className="px-4 py-3"></th>
            </tr>
          </thead>
          <tbody>
            {rooms.map((r) => (
              <tr key={r.id} className="border-t border-slate-200">
                <td className="px-4 py-3">{r.roomNumber}</td>
                <td className="px-4 py-3">{r.name}</td>
                <td className="px-4 py-3 text-right">
                  <button className={danger} onClick={() => remove(r.id)}>Delete</button>
                </td>
              </tr>
            ))}
            {rooms.length === 0 && (
              <tr>
                <td className="px-4 py-3 text-slate-500" colSpan="3">No store rooms found.</td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </section>
  );
}