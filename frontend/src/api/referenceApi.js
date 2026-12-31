import api from "./client";

export async function getCategories() {
  const { data } = await api.get("/categories");
  return data;
}

export async function getPlaces() {
  const { data } = await api.get("/places");
  return data;
}

export async function getDesks() {
  const { data } = await api.get("/desks");
  return data;
}
