import api from "./client";

export async function getItemQuestions(itemId) {
  const { data } = await api.get(`/items/${itemId}/questions`);
  return data;
}

export async function createClaim(itemId, answers) {
  const { data } = await api.post(`/items/${itemId}/claims`, { answers });
  return data;
}

export async function getMyClaims() {
  const { data } = await api.get("/claims/mine");
  return data;
}

export async function withdrawClaim(claimId) {
  const { data } = await api.post(`/claims/${claimId}/withdraw`);
  return data;
}
