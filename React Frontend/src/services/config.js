export const config = {
  // Empty base URL uses the Vite proxy during local development.
  baseUrl: import.meta.env.VITE_API_BASE_URL || '',
}

export const enums = {
  roles: ['ADMIN', 'USER'],
  contentTypes: ['MOVIE', 'WEB_SERIES', 'DOCUMENTARY', 'TRAILER'],
  contentStatuses: ['DRAFT', 'PUBLISHED', 'REMOVED'],
  ageRatings: ['KIDS', 'TEEN', 'ADULT', 'ALL'],
  commonStatuses: ['ACTIVE', 'INACTIVE'],
  paymentMethods: ['UPI', 'CARD', 'NET_BANKING', 'WALLET', 'CASH'],
  userStatuses: ['ACTIVE', 'BLOCKED', 'DELETED'],
  reviewStatuses: ['VISIBLE', 'HIDDEN'],
  videoQualities: ['SD', 'HD', 'FULL_HD', 'UHD'],
  videoAccessLevels: ['FREE', 'ELITE', 'PREMIUM'],
}
