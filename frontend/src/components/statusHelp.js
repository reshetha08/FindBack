export const ITEM_NEXT_STEP = {
  PENDING_DROP: "Carry this item to the selected desk. If not dropped off within 3 days, it is cancelled automatically.",
  OPEN: "Item is at the desk and searchable. If nobody claims it within 30 days, it expires automatically.",
  CLAIM_ACCEPTED: "A claim was accepted. The owner must visit the desk with a college ID card (reminder at 7 days, reopened at 14 days).",
  RETURNED: "Handed back to the owner. Private details are removed 30 days after closing.",
  CANCELLED: "Report closed and no longer searchable. Private details are removed 30 days after closing.",
  EXPIRED: "No claim was accepted within 30 days. Private details are removed 30 days after closing.",
};

export const CLAIM_NEXT_STEP = {
  PENDING: "Waiting for desk staff at the holding desk to review your claim.",
  ACCEPTED: "Accepted! Visit the holding desk with your college ID card (reminder at 7 days; reopened at 14 days if not collected).",
  DECLINED: "This claim was declined. Check the reason below.",
  NOT_SELECTED: "Another claim was accepted or the item was cancelled.",
  WITHDRAWN: "You withdrew this claim. You cannot submit a second claim for the same item.",
};

export function itemStatusLabel(status) {
  const map = {
    PENDING_DROP: "Pending drop-off",
    OPEN: "Open",
    CLAIM_ACCEPTED: "Claim accepted",
    RETURNED: "Returned",
    CANCELLED: "Cancelled",
    EXPIRED: "Expired",
  };
  return map[status] || status;
}

export function claimStatusLabel(status) {
  const map = {
    PENDING: "Pending",
    ACCEPTED: "Accepted",
    DECLINED: "Declined",
    NOT_SELECTED: "Not selected",
    WITHDRAWN: "Withdrawn",
  };
  return map[status] || status;
}

export function riskLabel(riskLevel) {
  const map = {
    LOW: "Low risk",
    MEDIUM: "Medium risk",
    HIGH: "High risk",
  };
  return map[riskLevel] || riskLevel;
}
