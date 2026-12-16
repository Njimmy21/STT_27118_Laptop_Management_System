import { useEffect, useState } from 'react';
import { api } from '../api';
import { input, primary, plain, danger, Message } from './ui';

const empty = { loanId: '', issue: '', remarks: '', penaltyAmount: '' };

export default function ConditionReports() {
  const [reports, setReports] = useState([]);
  const [returnedLoans, setReturnedLoans] = useState([]);
  const [form, setForm] = useState(empty);
  const [studentNumber, setStudentNumber] = useState('');
  const [message, setMessage] = useState(null);

  async function load(number = '') {
    try {
      const path = number.trim()
        ? `/condition-reports/student/${encodeURIComponent(number.trim())}`
        : '/condition-reports/all';
      setReports(await api.get(path));
    } catch (e) {
      setMessage({ type: 'error', text: e.message });
    }
  }

  async function loadReturnedLoans() {
    try {
      setReturnedLoans(await api.get('/loans/by-status?status=RETURNED'));
    } catch {
      
    }
  }

  useEffect(() => {
    load();
    loadReturnedLoans();
  }, []);

  function change(e) {
    setForm({ ...form, [e.target.name]: e.target.value });
  }

  async function submit(e) {
    e.preventDefault();
    if (!form.loanId) {
      setMessage({ type: 'error', text: 'Choose a returned loan first' });
      return;
    }
    try {
      const text = await api.post(`/condition-reports/save?loanId=${form.loanId}`, {
        issue: form.issue,
        remarks: form.remarks,
        penaltyAmount: Number(form.penaltyAmount || 0),
      });
      setMessage({ type: 'ok', text });
      setForm(empty);
      load(studentNumber);
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  async function remove(id) {
    if (!window.confirm('Delete this condition report?')) return;
    try {
      const text = await api.del(`/condition-reports/delete/${id}`);
      setMessage({ type: 'ok', text });
      load(studentNumber);
    } catch (err) {
      setMessage({ type: 'error', text: err.message });
    }
  }

  return (
    <section>
      <h2 className="mb-4 text-2xl font-semibold">Condition reports</h2>
      <Message message={message} />

      <div className="mb-5 rounded-xl bg-white p-5 shadow">
        <h3 className="mb-3 font-semibold">New report (for a returned loan)</h3>
        <form className="grid gap-3 sm:grid-cols-2" onSubmit={submit}>
          <select className={input} name="loanId" value={form.loanId} onChange={change}>
            <option value="">Choose a returned loan</option>
            {returnedLoans.map((l) => (
              <option key={l.id} value={l.id}>
                {l.serialNumber} - {l.student ? `${l.student.firstName} ${l.student.lastName}` : 'no student'}
              </option>
            ))}
          </select>
          <input className={input} name="issue" placeholder="Issue (e.g. Cracked screen)" value={form.issue} onChange={change} />
          <input className={input} name="remarks" placeholder="Remarks" value={form.remarks} onChange={change} />
          <input className={input} type="number" name="penaltyAmount" placeholder="Penalty amount" value={form.penaltyAmount} onChange={change} />
          <button className={primary} type="submit">Save report</button>
        </form>
      </div>

      <div className="mb-5 rounded-xl bg-white p-5 shadow">
        <h3 className="mb-3 font-semibold">History of a student</h3>
        <div className="flex flex-wrap gap-2">
          <input
            className={`${input} max-w-xs`}
            placeholder="Student number, e.g. 27118"
            value={studentNumber}
            onChange={(e) => setStudentNumber(e.target.value)}
          />
          <button className={primary} onClick={() => load(studentNumber)}>Search</button>
          <button
            className={plain}
            onClick={() => {
              setStudentNumber('');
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
              <th className="px-4 py-3">Date</th>
              <th className="px-4 py-3">Laptop</th>
              <th className="px-4 py-3">Student</th>
              <th className="px-4 py-3">Issue</th>
              <th className="px-4 py-3">Remarks</th>
              <th className="px-4 py-3">Penalty</th>
              <th className="px-4 py-3"></th>
            </tr>
          </thead>
          <tbody>
            {reports.map((r) => (
              <tr key={r.id} className="border-t border-slate-200">
                <td className="px-4 py-3">{r.inspectedDate}</td>
                <td className="px-4 py-3">{r.loan ? r.loan.serialNumber : '-'}</td>
                <td className="px-4 py-3">
                  {r.loan && r.loan.student
                    ? `${r.loan.student.firstName} ${r.loan.student.lastName}`
                    : '-'}
                </td>
                <td className="px-4 py-3">{r.issue}</td>
                <td className="px-4 py-3">{r.remarks}</td>
                <td className="px-4 py-3">{r.penaltyAmount}</td>
                <td className="px-4 py-3 text-right">
                  <button className={danger} onClick={() => remove(r.id)}>Delete</button>
                </td>
              </tr>
            ))}
            {reports.length === 0 && (
              <tr>
                <td className="px-4 py-3 text-slate-500" colSpan="7">No reports found.</td>
              </tr>
            )}
          </tbody>
        </table>
      </div>
    </section>
  );
}