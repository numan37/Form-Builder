import { useState } from 'react';

export default function ConfirmDialog({ title, message, onConfirm }: {
  title: string;
  message: string;
  onConfirm: () => void;
}) {
  const [open, setOpen] = useState(true);
  if (!open) return null;
  return (
    <div className="dialog-backdrop" role="dialog" aria-modal="true">
      <section className="dialog"><h2>{title}</h2><p>{message}</p>
        <button onClick={() => { onConfirm(); setOpen(false); }}>Confirm</button>
        <button onClick={() => setOpen(false)}>Cancel</button>
      </section>
    </div>
  );
}
