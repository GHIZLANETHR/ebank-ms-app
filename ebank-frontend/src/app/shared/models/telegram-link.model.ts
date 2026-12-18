export interface TelegramLinkStatus {
  linked: boolean;
  linkedAt?: string | null;
  code?: string | null;
  codeExpiresAt?: string | null;
  botUsername?: string | null;
}
