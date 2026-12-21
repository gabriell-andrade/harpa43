export type TipoBloco = 'ESTROFE' | 'CORO'
export interface BlocoResponse {
  tipo: TipoBloco
  linhas: string[]
}
export interface HinoResponse {
  numero: number
  titulo: string
  blocos: BlocoResponse[]
}
export interface ProblemDetail {
  type?: string
  title?: string
  status?: number
  detail?: string
  instance?: string
}
