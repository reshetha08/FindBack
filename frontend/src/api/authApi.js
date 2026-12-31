import api from "./client";

export async function register(payload) {
  const { data } = await api.post("/auth/register", payload);
  return data;
}

export async function verifyEmail(token) {
  const { data } = await api.get("/auth/verify", { params: { token } });
  return data;
}

export async function login(payload) {
  const { data } = await api.post("/auth/login", payload);
  return data;
}

export async function getMe() {
  const { data } = await api.get("/me");
  return data;
}

export async function changePassword(payload) {
  const { data } = await api.post("/me/password", payload);
  return data;
}
