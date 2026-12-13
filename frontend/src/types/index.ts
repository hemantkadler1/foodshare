export type RoleName =
  | 'ROLE_STUDENT'
  | 'ROLE_WARDEN'
  | 'ROLE_CANTEEN_MANAGER'
  | 'ROLE_ORGANISATION'
  | 'ROLE_SUPER_ADMIN';

export interface UserInfo {
  id: number;
  collegeId: number | null;
  email: string;
  fullName: string;
  phone: string | null;
  roles: RoleName[];
}

export interface AuthResponse {
  accessToken: string;
  expiresInMs: number;
  user: UserInfo;
}

export interface PagedResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  last: boolean;
}

export interface NotificationItem {
  id: number;
  title: string;
  message: string;
  type: string;
  referenceType: string | null;
  referenceId: number | null;
  read: boolean;
  createdAt: string;
}

export interface NotificationPreference {
  inAppEnabled: boolean;
  pushEnabled: boolean;
  emailEnabled: boolean;
  bookingReminders: boolean;
  surplusAlerts: boolean;
}

export interface MenuItemView {
  id: number;
  itemName: string;
  category: string;
  dietaryInfo: string;
  allergens: string | null;
  calories: number | null;
  available: boolean;
}

export interface MealSlot {
  mealDate: string;
  mealTypeCode: string;
  mealTypeName: string;
  startTime: string;
  endTime: string;
  cutoffTime: string;
  locked: boolean;
  bookingId: number | null;
  bookingStatus: 'HAVING' | 'NOT_HAVING' | 'PENDING';
  menuTitle: string | null;
  menuItems: MenuItemView[];
}

export interface BookingDto {
  id: number;
  mealDate: string;
  mealTypeCode: string;
  mealTypeName: string;
  status: 'HAVING' | 'NOT_HAVING';
  locked: boolean;
  bookedAt: string;
  updatedAt: string;
  overrideReason: string | null;
}

export interface StudentProfile {
  id: number;
  studentCode: string;
  fullName: string;
  email: string;
  phone: string;
  collegeName: string;
  hostelName: string;
  roomNumber: string;
  department: string;
  yearOfStudy: number;
  dietaryPreference: string;
  allergies: string | null;
}

export interface StudentDashboard {
  profile: StudentProfile;
  today: string;
  todayMeals: MealSlot[];
  pendingSelectionsCount: number;
  unreadNotificationsCount: number;
  upcomingBookings: BookingDto[];
}

export interface BookingExceptionDto {
  id: number;
  studentId: number;
  studentCode: string;
  studentName: string;
  hostelId: number;
  mealDate: string;
  mealTypeCode: string;
  requestedStatus: 'HAVING' | 'NOT_HAVING';
  studentReason: string;
  approvalStatus: 'PENDING' | 'APPROVED' | 'REJECTED';
  reviewReason: string | null;
  reviewedAt: string | null;
  createdAt: string;
}

export interface MealCountSummary {
  mealTypeCode: string;
  mealTypeName: string;
  totalStudents: number;
  havingCount: number;
  notHavingCount: number;
  noResponseCount: number;
  completionPercent: number;
  summaryStatus: string;
  submittedAt: string | null;
}

export interface WardenDashboard {
  hostelId: number;
  hostelName: string;
  date: string;
  totalStudents: number;
  overallCompletionPercent: number;
  pendingExceptionsCount: number;
  mealSummaries: MealCountSummary[];
}

export interface WardenStudentRow {
  studentId: number;
  studentCode: string;
  fullName: string;
  email: string;
  roomNumber: string;
  department: string;
  yearOfStudy: number;
  breakfastStatus: string;
  lunchStatus: string;
  dinnerStatus: string;
}

export interface DemandEstimate {
  id: number;
  mealDate: string;
  mealTypeCode: string;
  mealTypeName: string;
  totalStudents: number;
  confirmedHaving: number;
  confirmedNotHaving: number;
  noResponseCount: number;
  nonResponderRate: number;
  estimatedAdditionalDemand: number;
  totalEstimatedDemand: number;
  bufferPercent: number;
  suggestedPreparationQty: number;
  overriddenQty: number | null;
  overrideReason: string | null;
  confidenceScore: number;
  formulaExplanation: string;
  historicalAvgServed: number;
}

export interface CanteenDashboard {
  canteenId: number;
  canteenName: string;
  date: string;
  totalConfirmedBookings: number;
  totalEstimatedDemand: number;
  totalSuggestedPrep: number;
  totalActualPrepared: number;
  totalMealsServed: number;
  totalRemainingFood: number;
  activeSurplusListings: number;
  mealDemands: DemandEstimate[];
}

export interface SurplusView {
  id: number;
  collegeId: number;
  canteenId: number;
  canteenName: string;
  collegeName: string;
  foodName: string;
  foodCategory: string;
  totalPortions: number;
  availablePortions: number;
  quantityDescription: string;
  preparedAt: string;
  storageConditions: string;
  packagingDetails: string;
  collectionLocation: string;
  pickupDeadline: string;
  dietaryInfo: string;
  responsibleStaff: string;
  safetyVerified: boolean;
  safetyNotes: string | null;
  status: string;
  createdAt: string;
}

export interface NearbySurplus {
  surplusId: number;
  collegeId: number;
  collegeName: string;
  canteenName: string;
  foodName: string;
  foodCategory: string;
  totalPortions: number;
  availablePortions: number;
  quantityDescription: string;
  preparedAt: string;
  pickupDeadline: string;
  storageConditions: string;
  packagingDetails: string;
  collectionLocation: string;
  dietaryInfo: string;
  distanceKm: number;
  safetyVerified: boolean;
}

export interface OrganisationProfile {
  id: number;
  name: string;
  category: string;
  contactPerson: string;
  mobileNumber: string;
  email: string;
  fullAddress: string;
  latitude: number;
  longitude: number;
  registrationNumber: string;
  peopleServed: number;
  operatingHours: string;
  verificationStatus: 'PENDING' | 'VERIFIED' | 'REJECTED';
  rejectionReason: string | null;
  verifiedAt: string | null;
}

export interface DonationItem {
  requestId: number;
  surplusId: number;
  foodName: string;
  collegeName: string;
  canteenName: string;
  collectionLocation: string;
  requestedPortions: number;
  status: 'ACCEPTED' | 'REJECTED' | 'COMPLETED';
  pickupDeadline: string | null;
  scheduledPickupTime: string | null;
  handoverTime: string | null;
  receivedBy: string | null;
  createdAt: string;
}

export interface OrganisationDashboard {
  profile: OrganisationProfile;
  nearbyDonationsCount: number;
  acceptedCount: number;
  completedCount: number;
  totalPortionsReceived: number;
  nearbyDonations: NearbySurplus[];
  recentDonations: DonationItem[];
}
