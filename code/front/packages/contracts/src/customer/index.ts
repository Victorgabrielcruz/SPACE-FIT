import type { InstantString, UUID } from '../common';

export interface CustomerProfileResponse {
  id: UUID;
  fullName: string;
  phone: string | null;
  active: boolean;
  createdAt: InstantString;
  updatedAt: InstantString;
  version: number;
}

export interface UpdateCustomerProfileRequest {
  fullName: string;
  phone: string | null;
}

export interface AddressResponse {
  id: UUID;
  label: string | null;
  recipientName: string;
  postalCode: string;
  street: string;
  number: string;
  complement: string | null;
  neighborhood: string;
  city: string;
  state: string;
  country: string;
  primary: boolean;
  createdAt: InstantString;
  updatedAt: InstantString;
}

export interface CreateAddressRequest {
  label: string | null;
  recipientName: string;
  postalCode: string;
  street: string;
  number: string;
  complement: string | null;
  neighborhood: string;
  city: string;
  state: string;
  country: string;
  primary: boolean;
}

export type UpdateAddressRequest = Omit<CreateAddressRequest, 'primary'>;
