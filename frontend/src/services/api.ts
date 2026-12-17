// Point d'entrée unique des appels au back : les pages importent `api` depuis ce fichier.
// `npm run demo` (ou VITE_MOCK=true dans un fichier .env) : données factices, pas besoin du back.
import { apiBouchons } from './apiBouchons'
import { apiHttp, type ApiJeu } from './apiHttp'

export const MODE_BOUCHONS = import.meta.env.MODE === 'demo' || import.meta.env.VITE_MOCK === 'true'

export const api: ApiJeu = MODE_BOUCHONS ? apiBouchons : apiHttp

export { definirSurNonAutorise } from './apiHttp'
export { ErreurApi, messageErreur } from './erreurs'
