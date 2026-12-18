// Configuration publique du frontend (aucun secret : le client Keycloak est public + PKCE).
export const environment = {
  gatewayUrl: 'http://localhost:9999',
  keycloak: {
    url: 'http://localhost:8080',
    realm: 'ebank-realm',
    clientId: 'ebank-frontend'
  }
};
