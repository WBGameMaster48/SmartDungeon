/** Erreur renvoyée par le back (ou simulée par les bouchons), avec son code HTTP. */
export class ErreurApi extends Error {
  readonly status: number

  constructor(message: string, status: number) {
    super(message)
    this.name = 'ErreurApi'
    this.status = status
  }
}

/** Message lisible pour n'importe quelle erreur attrapée dans un catch. */
export function messageErreur(e: unknown): string {
  if (e instanceof Error) return e.message
  return 'Une erreur inattendue est survenue.'
}
