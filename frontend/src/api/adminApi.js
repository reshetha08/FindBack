import api from "./client";

export async function createDesk(payload) {
  const { data } = await api.post("/admin/desks", payload);
  return data;
}

export async function updateDesk(deskId, payload) {
  const { data } = await api.patch(`/admin/desks/${deskId}`, payload);
  return data;
}

export async function listUsers(role) {
  const params = role ? { role } : {};
  const { data } = await api.get("/admin/users", { params });
  return data;
}

export async function createDeskStaff(payload) {
  const { data } = await api.post("/admin/users", payload);
  return data;
}

export async function assignDesk(userId, role, deskId) {
  const payload = {
    role,
    deskId: role === "DESK_STAFF" ? Number(deskId) : null,
  };
  const { data } = await api.patch(`/admin/users/${userId}/assign-desk`, payload);
  return data;
}

export async function updateUserStatus(userId, status) {
  const { data } = await api.patch(`/admin/users/${userId}/status`, { status });
  return data;
}

export async function runJob(name) {
  const { data } = await api.post(`/admin/jobs/${name}/run`);
  return data;
}
