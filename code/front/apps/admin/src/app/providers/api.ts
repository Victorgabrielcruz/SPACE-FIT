import { createSpaceFitApiClient } from '@space-fit/api-client';
export const api = createSpaceFitApiClient({
  // Keep the browser-native receiver instead of exposing fetch as an object method.
  fetchFn: (input, init) => fetch(input, init),
});
