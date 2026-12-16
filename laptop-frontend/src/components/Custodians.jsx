import { useEffect, useState } from 'react';
import { api } from '../api';
import { input, primary, plain, small, danger, Message } from './ui';

const empty = { firstName: '', lastName: '', email: '' };

export default function Custodians() {
  const [custodians, setCustodians] = useState([]);
  const [brands, setBrands] = useState([]);
  const [rooms, setRooms] = useState([]);
  const [form, setForm] = useState(empty);
  const [search, setSearch] = useState('');
  const [brandChoice, setBrandChoice] = useState({});
  const [roomChoice, setRoomChoice] = useState({});
  const [message, setMessage] = useState(null);

  async function load(brandName = '') {
    try {
      const path = brandName.trim()
        ? `/custodians/by-brand?name=${encodeURIComponent(brandName.trim())}`
        : '/custodians/all';
      setCustodians(await api.get(path));
    } catch (e) {
      setMessage({ type: 'error', text: e.message });
    }
  }

  useEffect(() => {
    load();
    api.get('/brands/all').then(setBrands).catch(() => {});
    api.get('/store-rooms/all').then(setRooms).catch(() => {});
  }, []);

  function change(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  async function submit(e) {
    e.preventDefault();
    try {
      const text = await api.post('/custodians/save', form);
      setMessage({ type: 'ok', text });
      setForm(empty);
      load(search);
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  async function addBrand(custodianId) {
    const brandId = brandChoice[custodianId];
    if (!brandId) {
      setMessage({ type: 'error', text: 'Choose a brand first' });
      return;
    }
    try {
      const text = await api.put(`/custodians/${custodianId}/brands/${brandId}`, {});
      setMessage({ type: 'ok', text });
      load(search);
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  async function changeRoom(custodianId) {
    const roomNumber = roomChoice[custodianId];
    if (!roomNumber) {
      setMessage({ type: 'error', text: 'Choose a store room first' });
      return;
    }
    try {
      const text = await api.patch(`/custodians/${custodianId}/store-room?roomNumber=${roomNumber}`);
      setMessage({ type: 'ok', text });
      load(search);
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  async function remove(id) {
    if (!window.confirm('Delete this custodian?')) return;
    try {
      const text = await api.del(`/custodians/delete/${id}`);
      setMessage({ type: 'ok', text });
      load(search);
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  return (
    <section>
      <h2 className="mb-4 text-2xl font-semibold">Custodians</h2>
      <Message message={message} />

      <div className="mb-5 rounded-xl bg-white p-5 shadow">
        <h3 className="mb-3 font-semibold">Add a custodian</h3>
        <form className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4" onSubmit={submit}>
          <input className={input} name="firstName" placeholder="First name" value={form.firstName} onChange={change} />
          <input className={input} name="lastName" placeholder="Last name" value={form.lastName} onChange={change} />
          <input className={input} name="email" placeholder="Email" value={form.email} onChange={change} />
          <button className={primary} type="submit">Save custodian</button>
        </form>
      </div>

      <div className="mb-5 rounded-xl bg-white p-5 shadow">
        <h3 className="mb-3 font-semibold">Search by brand</h3>
        <div className="flex flex-wrap gap-2">
          <input
            className={`${input} max-w-xs`}
            placeholder="e.g. Dell"
            value={search}
            onChange={(e) => setSearch(e.target.value)}
          />
          <button className={primary} onClick={() => load(search)}>Search</button>
          <button
            className={plain}
            onClick={() => {
              setSearch('');
              load('');
            }}
          >
            Show all
          </button>
        </div>
      </div>

      <div className="overflow-x-auto rounded-xl bg-white shadow">
        <table className="w-full text-left text-sm">
          <thead className="bg-slate-100 text-slate-600">
            <tr>
              <th className="px-4 py-3">Name</th>
              <th className="px-4 py-3">Email</th>
              <th className="px-4 py-3">Store room</th>
              <th className="px-4 py-3">Brands</th>
              <th className="px-4 py-3">Actions</th>
            </tr>
          </thead>
          <tbody>
            {custodians.map((c) => (
              <tr key={c.id} className="border-t border-slate-200 align-top">
                <td className="px-4 py-3">{c.firstName} {c.lastName}</td>
                <td className="px-4 py-3">{c.email}</td>
                <td className="px-4 py-3">
                  {c.storeRoom ? `${c.storeRoom.roomNumber} - ${c.storeRoom.name}` : '-'}
                </td>
                <td className="px-4 py-3">
                  {c.brands && c.brands.length > 0 ? c.brands.map((b) => b.name).join(', ') : '-'}
                </td>
                <td className="px-4 py-3">
                  <div className="flex flex-col gap-2">
                    <div className="flex gap-1">
                      <select
                        className="rounded-md border border-slate-300 px-2 py-1 text-xs"
                        value={brandChoice[c.id] || ''}
                        onChange={(e) => setBrandChoice({ ...brandChoice, [c.id]: e.target.value })}
                      >
                        <option value="">Brand...</option>
                        {brands.map((b) => (
                          <option key={b.id} value={b.id}>{b.name}</option>
                        ))}
                      </select>
                      <button className={small} onClick={() => addBrand(c.id)}>Add brand</button>
                    </div>
                    <div className="flex gap-1">
                      <select
                        className="rounded-md border border-slate-300 px-2 py-1 text-xs"
                        value={roomChoice[c.id] || ''}
                        onChange={(e) => setRoomChoice({ ...roomChoice, [c.id]: e.target.value })}
                      >
                        <option value="">Room...</option>
                        {rooms.map((r) => (
                          <option key={r.id} value={r.roomNumber}>{r.roomNumber} - {r.name}</option>
                        ))}
                      </select>
                      <button className={small} onClick={() => changeRoom(c.id)}>Set room</button>
                    </div>
                    <button className={danger} onClick={() => remove(c.id)}>Delete</button>
                  </div>
                </td>
              </tr>
            ))}
            {custodians.length === 0 && (
              <tr>
                <td className="px-4 py-3 text-slate-500" colSpan="5">No custodians found.</td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </section>
  );
}