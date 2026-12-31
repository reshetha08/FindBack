import api from "./client";

export async function getDeskItems(status) {
  const params = status ? { status } : {};
  const { data } = await api.get("/desk/items", { params });
  return data;
}

export async function receiveDeskItem(itemId) {
  const { data } = await api.post(`/desk/items/${itemId}/receive`);
  return data;
}

export async function cancelDeskItem(itemId, reason) {
  const payload = reason && reason.trim() ? { reason: reason.trim() } : undefined;
  const { data } = await api.post(`/desk/items/${itemId}/cancel`, payload);
  return data;
}

export async function transferDeskItem(itemId, targetDeskId, reason) {
  const payload = { targetDeskId: Number(targetDeskId) };
  if (reason && reason.trim()) {
    payload.reason = reason.trim();
  }
  const { data } = await api.post(`/desk/items/${itemId}/transfer`, payload);
  return data;
}

export async function getDeskClaims(status = "PENDING", page = 0, size = 20) {
  const { data } = await api.get("/desk/claims", {
    params: { status, page, size },
  });
  return data;
}

export async function acceptDeskClaim(claimId) {
  const { data } = await api.post(`/desk/claims/${claimId}/accept`);
  return data;
}

export async function declineDeskClaim(claimId, reason) {
  const { data } = await api.post(`/desk/claims/${claimId}/decline`, { reason });
  return data;
}

export async function lookupHandover(regNo) {
  const { data } = await api.get("/desk/handover", { params: { regNo } });
  return data;
}

export async function returnDeskItem(itemId, payload) {
  const { data } = await api.post(`/desk/items/${itemId}/return`, payload);
  return data;
}
