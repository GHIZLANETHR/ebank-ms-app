import { HttpErrorResponse } from '@angular/common/http';

/** Message lisible à partir d'une erreur HTTP (ProblemDetail renvoyé par les services). */
export function errorMessage(error: unknown): string {
  if (error instanceof HttpErrorResponse) {
    if (error.status === 0) {
      return 'Service indisponible. Vérifiez que la Gateway et les microservices sont démarrés.';
    }
    if (error.status === 403) {
      return 'Accès refusé.';
    }
    return error.error?.detail ?? `Erreur ${error.status}`;
  }
  return 'Une erreur inattendue est survenue.';
}
