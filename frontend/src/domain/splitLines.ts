export const MAX_LINES_PER_SLIDE = 8

const MIN_LIMIT = 3

/**
 * Divide as linhas de um bloco em n = teto(L / maxLines) partes, com as
 * maiores primeiro e a ordem preservada. Se couber no limite, devolve uma
 * parte só. Não altera o array recebido.
 */
export function splitLines(lines: readonly string[], maxLines: number): string[][] {
  if (!Number.isInteger(maxLines) || maxLines < MIN_LIMIT) {
    throw new RangeError(`maxLines must be an integer >= ${MIN_LIMIT}`)
  }
  if (lines.length <= maxLines) {
    return [[...lines]]
  }
  const parts = Math.ceil(lines.length / maxLines)
  const base = Math.floor(lines.length / parts)
  const extra = lines.length % parts
  const result: string[][] = []
  let start = 0
  for (let i = 0; i < parts; i += 1) {
    const size = base + (i < extra ? 1 : 0)
    result.push(lines.slice(start, start + size))
    start += size
  }
  return result
}
