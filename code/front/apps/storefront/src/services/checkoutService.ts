import { createSpaceFitApiClient } from '@space-fit/api-client';

const api = createSpaceFitApiClient();
export const checkoutClient = api.checkout;
export const customerClient = api.customer;
