export const input =
  'w-full rounded-md border border-slate-300 px-3 py-2 text-sm focus:outline-none focus:ring-2 focus:ring-blue-500';
export const primary =
  'rounded-md bg-slate-800 px-4 py-2 text-sm font-medium text-white hover:bg-slate-700';
export const plain =
  'rounded-md border border-slate-300 bg-white px-4 py-2 text-sm hover:bg-slate-50';
export const small =
  'rounded-md border border-slate-300 bg-white px-3 py-1.5 text-xs hover:bg-slate-50';
export const danger =
  'rounded-md bg-red-600 px-3 py-1.5 text-xs text-white hover:bg-red-700';

export function Message({ message }) {
  if (!message) return null;
  return (
    <div
      className={`mb-4 rounded-md px-4 py-3 ${
        message.type === 'ok' ? 'bg-green-100 text-green-800' : 'bg-red-100 text-red-800'
      }`}
    >
      {message.text}
    </div>
  );
}