export type Role = 'CUSTOMER' | 'ADMIN';
export type AccountType = 'SAVINGS' | 'CURRENT';
export type AccountStatus = 'ACTIVE' | 'FROZEN' | 'CLOSED';
export type BeneficiaryStatus = 'ACTIVE' | 'INACTIVE';
export type TransferStatus = 'PENDING' | 'COMPLETED' | 'FAILED';
export type TransactionDirection = 'INCOMING' | 'OUTGOING' | 'ALL';
export type RiskFlagStatus = 'OPEN' | 'REVIEWED';

export interface AuthResponse {
  accessToken: string;
  refreshToken: string;
  tokenType: string;
  expiresInSeconds: number;
  userId: number;
  email: string;
  role: Role;
}

export interface CustomerProfile {
  id: number;
  userId: number;
  email: string;
  fullName: string;
  phone: string;
  address: string | null;
  city: string | null;
  state: string | null;
  postalCode: string | null;
  country: string | null;
  createdAt: string;
  updatedAt: string;
}

export interface Account {
  id: number;
  maskedAccountNumber: string;
  accountType: AccountType;
  currency: string;
  balance: number;
  status: AccountStatus;
  createdAt: string;
  updatedAt: string;
}

export interface Beneficiary {
  id: number;
  nickname: string;
  maskedDestinationAccountNumber: string;
  currency: string;
  status: BeneficiaryStatus;
  createdAt: string;
  updatedAt: string;
}

export interface TransferReceipt {
  transferReference: string;
  maskedSourceAccount: string;
  maskedDestinationAccount: string;
  beneficiaryNickname: string;
  amount: number;
  currency: string;
  description: string | null;
  status: TransferStatus;
  createdAt: string;
}

export interface TransactionHistoryItem {
  transferReference: string;
  direction: TransactionDirection;
  maskedSourceAccount: string;
  maskedDestinationAccount: string;
  amount: number;
  currency: string;
  description: string | null;
  status: TransferStatus;
  createdAt: string;
}

export interface PagedResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
}

export interface NotificationItem {
  id: number;
  title: string;
  message: string;
  read: boolean;
  createdAt: string;
}

export interface AdminDashboard {
  totalAccounts: number;
  totalSimulatedBalance: number;
  totalTransfers: number;
  totalCompletedVolume: number;
  transferStatusCounts: Record<string, number>;
  openRiskFlags: number;
}

export interface RiskFlag {
  id: number;
  transferReference: string;
  customerId: number;
  ruleName: string;
  reason: string;
  status: RiskFlagStatus;
  reviewedBy: string | null;
  reviewedAt: string | null;
  createdAt: string;
}
