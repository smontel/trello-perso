const isSecure = typeof window !== 'undefined' && window.location.protocol === 'https:';

export const environment = {
  production: true,
  apiUrl: '/api',
  wsUrl: typeof window !== 'undefined' ? `${isSecure ? 'wss' : 'ws'}://${window.location.host}/ws` : '',
};
