import { useEffect, useState } from 'react';
import { api } from '../api';

const empty = { firstName: '', lastName: '', studentNumber: '', faculty: '', phone: '' };

const input =
  'w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500';
const primary =
  'rounded-md bg-slate-800 px-4 py-2 text-sm font-medium text-white hover:bg-slate-700';
const plain =
  'rounded-md border border-slate-300 bg-white px-4 py-2 text-sm hover:bg-slate-50';
const danger =
  'rounded-md bg-red-600 px-3 py-1.5 text-sm text-white hover:bg-red-700';

export default function Students() {
  const [students, setStudents] = useState([]);
  const [form, setForm] = useState(empty);
  const [faculty, setFaculty] = useState('');
  const [message, setMessage] = useState(null);

  async function load(facultyFilter = '') {
    try {
      const path = facultyFilter.trim()
        ? `/students/by-faculty?faculty=${encodeURIComponent(facultyFilter.trim())}`
        : '/students/all';
      setStudents(await api.get(path));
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
      const text = await api.post('/students/save', form);
      setMessage({ type: 'ok', text });
      setForm(empty);
      load(faculty);
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  async function remove(id) {
    if (!window.confirm('Delete this student?')) return;
    try {
      const text = await api.del(`/students/delete/${id}`);
      setMessage({ type: 'ok', text });
      load(faculty);
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  return (
    <section>
      <h2 className="mb-4 text-2xl font-semibold">Students</h2>

      {message && (
        <div
          className={`mb-4 rounded-md px-4 py-3 ${
            message.type === 'ok' ? 'bg-green-100 text-green-800' : 'bg-red-100 text-red-800'
          }`}
        >
          {message.text}
        </div>
      )}

      <div className="mb-5 rounded-xl bg-white p-5 shadow">
        <h3 className="mb-3 font-semibold">Add a student</h3>
        <form className="grid gap-3 sm:grid-cols-2 lg:grid-cols-3" onSubmit={submit}>
          <input className={input} name="firstName" placeholder="First name" value={form.firstName} onChange={change} />
          <input className={input} name="lastName" placeholder="Last name" value={form.lastName} onChange={change} />
          <input className={input} name="studentNumber" placeholder="Student number" value={form.studentNumber} onChange={change} />
          <input className={input} name="faculty" placeholder="Faculty" value={form.faculty} onChange={change} />
          <input className={input} name="phone" placeholder="Phone" value={form.phone} onChange={change} />
          <button className={primary} type="submit">Save student</button>
        </form>
      </div>

      <div className="mb-5 rounded-xl bg-white p-5 shadow">
        <h3 className="mb-3 font-semibold">Search by faculty</h3>
        <div className="flex flex-wrap gap-2">
          <input
            className={`${input} max-w-xs`}
            placeholder="e.g. IT"
            value={faculty}
            onChange={(e) => setFaculty(e.target.value)}
          />
          <button className={primary} onClick={() => load(faculty)}>Search</button>
          <button
            className={plain}
            onClick={() => {
              setFaculty('');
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
              <th className="px-4 py-3">Student number</th>
              <th className="px-4 py-3">Name</th>
              <th className="px-4 py-3">Faculty</th>
              <th className="px-4 py-3">Phone</th>
              <th className="px-4 py-3"></th>
            </tr>
          </thead>
          <tbody>
            {students.map((s) => (
              <tr key={s.id} className="border-t border-slate-200">
                <td className="px-4 py-3">{s.studentNumber}</td>
                <td className="px-4 py-3">{s.firstName} {s.lastName}</td>
                <td className="px-4 py-3">{s.faculty}</td>
                <td className="px-4 py-3">{s.phone}</td>
                <td className="px-4 py-3 text-right">
                  <button className={danger} onClick={() => remove(s.id)}>Delete</button>
                </td>
              </tr>
            ))}
            {students.length === 0 && !(message && message.type === 'error') && (
              <tr>
                <td className="px-4 py-3 text-slate-500" colSpan="5">No students found.</td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </section>
  );
}