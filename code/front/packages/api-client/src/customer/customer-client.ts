import type {
  AddressResponse,
  CreateAddressRequest,
  CustomerProfileResponse,
  UpdateAddressRequest,
  UpdateCustomerProfileRequest,
  UUID,
} from '@space-fit/contracts';

import type { HttpClient } from '../core/http-client';

const PROFILE_PATH = '/customers/me';
const ADDRESSES_PATH = `${PROFILE_PATH}/addresses`;

export class CustomerClient {
  constructor(private readonly http: HttpClient) {}

  getProfile(signal?: AbortSignal): Promise<CustomerProfileResponse> {
    return this.http.request(PROFILE_PATH, { signal });
  }

  updateProfile(
    body: UpdateCustomerProfileRequest,
    signal?: AbortSignal,
  ): Promise<CustomerProfileResponse> {
    return this.http.request(PROFILE_PATH, { method: 'PUT', body, signal });
  }

  listAddresses(signal?: AbortSignal): Promise<AddressResponse[]> {
    return this.http.request(ADDRESSES_PATH, { signal });
  }

  getAddress(addressId: UUID, signal?: AbortSignal): Promise<AddressResponse> {
    return this.http.request(`${ADDRESSES_PATH}/${encodeURIComponent(addressId)}`, { signal });
  }

  createAddress(body: CreateAddressRequest, signal?: AbortSignal): Promise<AddressResponse> {
    return this.http.request(ADDRESSES_PATH, { method: 'POST', body, signal });
  }

  updateAddress(
    addressId: UUID,
    body: UpdateAddressRequest,
    signal?: AbortSignal,
  ): Promise<AddressResponse> {
    return this.http.request(`${ADDRESSES_PATH}/${encodeURIComponent(addressId)}`, {
      method: 'PUT',
      body,
      signal,
    });
  }

  setPrimaryAddress(addressId: UUID, signal?: AbortSignal): Promise<AddressResponse> {
    return this.http.request(`${ADDRESSES_PATH}/${encodeURIComponent(addressId)}/primary`, {
      method: 'PATCH',
      signal,
    });
  }

  deleteAddress(addressId: UUID, signal?: AbortSignal): Promise<void> {
    return this.http.request(`${ADDRESSES_PATH}/${encodeURIComponent(addressId)}`, {
      method: 'DELETE',
      signal,
    });
  }
}
