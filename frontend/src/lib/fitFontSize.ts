export interface FitOptions {
  max: number
  min: number
  step: number
  fits: (size: number) => boolean
}

/** Primeiro tamanho de max, max - step, ... em que fits é verdadeiro; senão min. */
export function fitFontSize({ max, min, step, fits }: FitOptions): number {
  for (let i = 0; ; i++) {
    const size = Math.round((max - i * step) * 100) / 100
    if (size <= min) return min
    if (fits(size)) return size
  }
}
