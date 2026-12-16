import { useEffect, useState } from 'react';
import { api } from '../api';
import { input, primary, plain, small, danger, Message } from './ui';

export default function Brands() {
  const [brands, setBrands] = useState([]);
  const [name, setName] = useState('');
  const [unusedOnly, setUnusedOnly] = useState(false);
  const [message, setMessage] = useState(null);

  async function load(unused = unusedOnly) {
    try {
      setBrands(await api.get(unused ? '/brands/unused' : '/brands/all'));
    } catch (e) {
      setMessage({ type: 'error', text: e.message });
    }
  }

  useEffect(() => {
    load(false);
  }, []);

  async function submit(e) {
    e.preventDefault();
    try {
      const text = await api.post('/brands/save', { name });
      setMessage({ type: 'ok', text });
      setName('');
      load();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  async function rename(b) {
    const newName = window.prompt('New brand name', b.name);
    if (newName === null) return;
    try {
      const text = await api.put(`/brands/update/${b.id}`, { name: newName });
      setMessage({ type: 'ok', text });
      load();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  async function remove(id) {
    if (!window.confirm('Delete this brand?')) return;
    try {
      const text = await api.del(`/brands/delete/${id}`);
      setMessage({ type: 'ok', text });
      load();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  return (
    <section>
      <h2 className="mb-4 text-2xl font-semibold">Brands</h2>
      <Message message={message} />

      <div className="mb-5 rounded-xl bg-white p-5 shadow">
        <h3 className="mb-3 font-semibold">Add a brand</h3>
        <form className="flex flex-wrap gap-2" onSubmit={submit}>
          <input
            className={`${input} max-w-xs`}
            placeholder="Brand name"
            value={name}
            onChange={(e) => setName(e.target.value)}
          />
          <button className={primary} type="submit">Save brand</button>
        </form>
      </div>

      <div className="mb-4 flex gap-2">
        <button
          className={!unusedOnly ? primary : plain}
          onClick={() => {
            setUnusedOnly(false);
            load(false);
          }}
        >
          All brands
        </button>
        <button
          className={unusedOnly ? primary : plain}
          onClick={() => {
            setUnusedOnly(true);
            load(true);
          }}
        >
          Unused brands
        </button>
      </div>

      <div className="overflow-x-auto rounded-xl bg-white shadow">
        <table className="w-full text-left text-sm">
          <thead className="bg-slate-100 text-slate-600">
            <tr>
              <th className="px-4 py-3">Name</th>
              <th className="px-4 py-3"></th>
            </tr>
          </thead>
          <tbody>
            {brands.map((b) => (
              <tr key={b.id} className="border-t border-slate-200">
                <td className="px-4 py-3">{b.name}</td>
                <td className="px-4 py-3">
                  <div className="flex justify-end gap-1">
                    <button className={small} onClick={() => rename(b)}>Rename</button>
                    <button className={danger} onClick={() => remove(b.id)}>Delete</button>
                  </div>
                </td>
              </tr>
            ))}
            {brands.length === 0 && (
              <tr>
                <td className="px-4 py-3 text-slate-500" colSpan="2">No brands found.</td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </section>
  );
}