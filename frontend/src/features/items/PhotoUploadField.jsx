export const ALLOWED_IMAGE_TYPES = ["image/jpeg", "image/png", "image/webp"];
export const MAX_IMAGE_BYTES = 5 * 1024 * 1024;

export function validatePhotoFile(file) {
  if (!file) return null;
  if (!ALLOWED_IMAGE_TYPES.includes(file.type)) {
    return "Only JPEG, PNG, or WebP images are allowed.";
  }
  if (file.size > MAX_IMAGE_BYTES) {
    return "Image must be 5 MB or smaller.";
  }
  return null;
}

export default function PhotoUploadField({
  id,
  label,
  required = false,
  hint,
  file,
  error,
  disabled = false,
  onChange,
}) {
  return (
    <div>
      <label htmlFor={id} className="block text-sm font-medium text-slate-700 mb-1">
        {label} {required ? "*" : "(optional)"}
      </label>
      {hint && <p className="text-xs text-slate-500 mb-1.5">{hint}</p>}
      <input
        id={id}
        type="file"
        accept="image/jpeg,image/png,image/webp"
        disabled={disabled}
        onChange={(e) => onChange(e.target.files?.[0] || null)}
        className="block w-full text-sm text-slate-700 border border-slate-300 rounded-[10px] bg-white min-h-[44px] file:mr-3 file:min-h-[44px] file:px-4 file:border-0 file:bg-[#0b1f3a] file:text-white file:text-sm file:font-semibold hover:file:bg-[#16335b] cursor-pointer disabled:opacity-60"
      />
      {file && !error && (
        <p className="text-xs text-slate-600 mt-1">
          Selected: {file.name} ({(file.size / 1024).toFixed(0)} KB)
        </p>
      )}
      {error && <p className="text-xs text-red-700 font-medium mt-1">{error}</p>}
    </div>
  );
}
