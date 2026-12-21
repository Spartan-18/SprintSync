export default function Avatar({ name, small = false }) {
  const initials = (name || '?')
    .split(/\s+/).filter(Boolean).slice(0, 2).map((p) => p[0].toUpperCase()).join('');
  return (
    <span className={`avatar raised-sm${small ? ' avatar-sm' : ''}`} title={name} aria-label={name}>
      {initials}
    </span>
  );
}
