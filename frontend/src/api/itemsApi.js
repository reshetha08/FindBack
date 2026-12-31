import api from "./client";

export async function searchItems(params) {
  const clean = {};
  Object.entries(params || {}).forEach(([k, v]) => {
    if (v !== undefined && v !== null && v !== "") {
      clean[k] = v;
    }
  });
  const { data } = await api.get("/items", { params: clean });
  return data;
}

export async function getPublicItem(id) {
  const { data } = await api.get(`/items/${id}`);
  return data;
}

export async function createItem(payload) {
  const { data } = await api.post("/items", payload);
  return data;
}

export async function uploadItemPhoto(itemId, type, file) {
  const formData = new FormData();
  formData.append("type", type);
  formData.append("file", file);
  const { data } = await api.post(`/items/${itemId}/photos`, formData);
  return data;
}

export async function getMyItems() {
  const { data } = await api.get("/items/mine");
  return data;
}

export async function cancelMyItem(itemId) {
  const { data } = await api.post(`/items/${itemId}/cancel`);
  return data;
}

export async function getIdCardNotices() {
  const { data } = await api.get("/me/id-card-notice");
  return data;
}
