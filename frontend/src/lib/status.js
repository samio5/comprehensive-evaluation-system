export const APPLICATION_REFRESH_MS = 4000

/** Display names of the application statuses. */
export const STATUS_LABELS = {
  DRAFT: 'Draft',
  PENDING_REP: 'Pending class rep',
  PENDING_ADVISOR: 'Pending advisor',
  APPROVED: 'Approved',
  REJECTED: 'Rejected',
  RETURNED: 'Returned',
}

/** Whether the owner can still edit and submit an application in this status. */
export function isEditable(status) {
  return status === 'DRAFT' || status === 'RETURNED'
}
