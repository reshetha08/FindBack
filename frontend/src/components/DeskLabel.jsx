export function findDeskNote(desks, deskId, deskName) {
  if (!Array.isArray(desks)) return null;
  if (deskId != null) {
    const byId = desks.find((d) => Number(d.id) === Number(deskId));
    if (byId?.locationNote) return byId.locationNote;
  }
  if (deskName) {
    const byName = desks.find((d) => d.name?.toLowerCase() === deskName.toLowerCase());
    if (byName?.locationNote) return byName.locationNote;
  }
  return null;
}

export default function DeskLabel({ name, deskId, desks, locationNote }) {
  const resolvedNote = locationNote ?? findDeskNote(desks, deskId, name);
  return (
    <span>
      <span className="font-medium text-slate-800">{name}</span>
      {resolvedNote && <span className="text-slate-500"> ({resolvedNote})</span>}
    </span>
  );
}
