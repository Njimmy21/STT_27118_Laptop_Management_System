import { useEffect, useState } from 'react';
import { api } from '../api';
import { input, primary, plain, small, danger, Message } from './ui';

const empty = {
  assetTag: '', serialNumber: '', brand: '', model: '', processor: '',
  ramGb: '', storageGb: '', operatingSystem: '', purchaseDate: '',
  supplier: '', price: '', warrantyEndDate: '', location: '',
};

const nextStatus = {
  AVAILABLE: ['ASSIGNED', 'UNDER_REPAIR', 'LOST'],
  ASSIGNED: ['AVAILABLE', 'UNDER_REPAIR', 'LOST'],
  UNDER_REPAIR: ['AVAILABLE'],
  LOST: ['AVAILABLE'],
  RETIRED: [],
};

const badge = {
  AVAILABLE: 'bg-green-100 text-green-800',
  ASSIGNED: 'bg-blue-100 text-blue-800',
  UNDER_REPAIR: 'bg-yellow-100 text-yellow-800',
  LOST: 'bg-red-100 text-red-800',
  RETIRED: 'bg-slate-200 text-slate-700',
};

export default function Laptops() {
  const [laptops, setLaptops] = useState([]);
  const [form, setForm] = useState(empty);
  const [q, setQ] = useState('');
  const [status, setStatus] = useState('');
  const [brand, setBrand] = useState('');
  const [message, setMessage] = useState(null);

  async function load(search = { q, status, brand }) {
    const params = new URLSearchParams();
    if (search.q.trim()) params.set('q', search.q.trim());
    if (search.status) params.set('status', search.status);
    if (search.brand.trim()) params.set('brand', search.brand.trim());
    const text = params.toString();
    try {
      setLaptops(await api.get(`/laptops/all${text ? `?${text}` : ''}`));
    } catch (e) {
      setMessage({ type: 'error', text: e.message });
    }
  }

  useEffect(() => {
    load({ q: '', status: '', brand: '' });
  }, []);

  function change(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  async function submit(e) {
    e.preventDefault();
    const body = {
      ...form,
      ramGb: form.ramGb ? Number(form.ramGb) : null,
      storageGb: form.storageGb ? Number(form.storageGb) : null,
      price: form.price ? Number(form.price) : null,
      purchaseDate: form.purchaseDate || null,
      warrantyEndDate: form.warrantyEndDate || null,
    };
    try {
      await api.post('/laptops/save', body);
      setMessage({ type: 'ok', text: 'Laptop saved successfully' });
      setForm(empty);
      load();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  async function changeStatus(id, next) {
    if (!next) return;
    try {
      await api.patch(`/laptops/${id}/status?status=${next}`);
      setMessage({ type: 'ok', text: `Status changed to ${next}` });
      load();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  async function retire(id) {
    if (!window.confirm('Retire this laptop? A retired laptop cannot be used again.')) return;
    try {
      await api.post(`/laptops/${id}/retire?confirm=true`, {});
      setMessage({ type: 'ok', text: 'Laptop retired' });
      load();
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  const field = (name, placeholder, type = 'text') => (
    <input className={input} type={type} name={name} placeholder={placeholder} value={form[name]} onChange={change} />
  );

  return (
    <section>
      <h2 className="mb-4 text-2xl font-semibold">Laptop inventory</h2>
      <Message message={message} />

      <div className="mb-5 rounded-xl bg-white p-5 shadow">
        <h3 className="mb-3 font-semibold">Add a laptop</h3>
        <form className="grid gap-3 sm:grid-cols-2 lg:grid-cols-4" onSubmit={submit}>
          {field('assetTag', 'Asset tag')}
          {field('serialNumber', 'Serial number')}
          {field('brand', 'Brand')}
          {field('model', 'Model')}
          {field('processor', 'Processor')}
          {field('ramGb', 'RAM (GB)', 'number')}
          {field('storageGb', 'Storage (GB)', 'number')}
          {field('operatingSystem', 'Operating system')}
          <label className="text-xs text-slate-500">
            Purchase date
            {field('purchaseDate', '', 'date')}
          </label>
          {field('supplier', 'Supplier')}
          {field('price', 'Price', 'number')}
          <label className="text-xs text-slate-500">
            Warranty end date
            {field('warrantyEndDate', '', 'date')}
          </label>
          {field('location', 'Location')}
          <button className={`${primary} self-end`} type="submit">Save laptop</button>
        </form>
      </div>

      <div className="mb-5 rounded-xl bg-white p-5 shadow">
        <h3 className="mb-3 font-semibold">Search and filter</h3>
        <div className="flex flex-wrap gap-2">
          <input
            className={`${input} max-w-xs`}
            placeholder="Serial, asset tag, brand or model"
            value={q}
            onChange={(e) => setQ(e.target.value)}
          />
          <select className={`${input} max-w-xs`} value={status} onChange={(e) => setStatus(e.target.value)}>
            <option value="">Any status</option>
            {Object.keys(badge).map((s) => (
              <option key={s} value={s}>{s}</option>
            ))}
          </select>
          <input
            className={`${input} max-w-[10rem]`}
            placeholder="Brand"
            value={brand}
            onChange={(e) => setBrand(e.target.value)}
          />
          <button className={primary} onClick={() => load({ q, status, brand })}>Search</button>
          <button
            className={plain}
            onClick={() => {
              setQ('');
              setStatus('');
              setBrand('');
              load({ q: '', status: '', brand: '' });
            }}
          >
            Clear
          </button>
        </div>
      </div>

      <div className="overflow-x-auto rounded-xl bg-white shadow">
        <table className="w-full text-left text-sm">
          <thead className="bg-slate-100 text-slate-600">
            <tr>
              <th className="px-4 py-3">Asset tag</th>
              <th className="px-4 py-3">Serial</th>
              <th className="px-4 py-3">Laptop</th>
              <th className="px-4 py-3">Specs</th>
              <th className="px-4 py-3">Warranty</th>
              <th className="px-4 py-3">Location</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3">Actions</th>
            </tr>
          </thead>
          <tbody>
            {laptops.map((l) => (
              <tr key={l.id} className="border-t border-slate-200">
                <td className="px-4 py-3">{l.assetTag}</td>
                <td className="px-4 py-3">{l.serialNumber}</td>
                <td className="px-4 py-3">{l.brand} {l.model}</td>
                <td className="px-4 py-3">
                  {[l.processor, l.ramGb && `${l.ramGb} GB RAM`, l.storageGb && `${l.storageGb} GB`]
                    .filter(Boolean)
                    .join(', ') || '-'}
                </td>
                <td className="px-4 py-3">{l.warrantyEndDate || '-'}</td>
                <td className="px-4 py-3">{l.location}</td>
                <td className="px-4 py-3">
                  <span className={`rounded-full px-2 py-1 text-xs font-medium ${badge[l.status] || ''}`}>
                    {l.status}
                  </span>
                </td>
                <td className="px-4 py-3">
                  <div className="flex flex-wrap items-center gap-1">
                    {(nextStatus[l.status] || []).length > 0 && (
                      <select
                        className="rounded-md border border-slate-300 px-2 py-1 text-xs"
                        value=""
                        onChange={(e) => changeStatus(l.id, e.target.value)}
                      >
                        <option value="">Change status...</option>
                        {nextStatus[l.status].map((s) => (
                          <option key={s} value={s}>{s}</option>
                        ))}
                      </select>
                    )}
                    {l.status !== 'RETIRED' && l.status !== 'ASSIGNED' && (
                      <button className={danger} onClick={() => retire(l.id)}>Retire</button>
                    )}
                  </div>
                </td>
              </tr>
            ))}
            {laptops.length === 0 && (
              <tr>
                <td className="px-4 py-3 text-slate-500" colSpan="8">No laptops found.</td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </section>
  );
}