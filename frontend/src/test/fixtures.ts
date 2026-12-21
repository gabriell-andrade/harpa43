import type { HinoResponse } from '../api/types.ts'

// Copiados do seed V3 do backend, na ordem de exibição (E1, C, E2, C, E3, C, E4, C).

const coro7 = ['Cristo cura, sim', 'Cristo cura, sim', 'Seu amor por nós é imenso', 'Ele cura, sim!']

export const hino7: HinoResponse = {
  numero: 7,
  titulo: 'Cristo Cura Sim!',
  blocos: [
    {
      tipo: 'ESTROFE',
      linhas: ['Contra os males deste mundo', 'Deus nos vale só', 'Não há mal que Deus não cure', 'Pois de nós tem dó'],
    },
    { tipo: 'CORO', linhas: [...coro7] },
    {
      tipo: 'ESTROFE',
      linhas: ['Derramou seu sangue puro', 'Pra remir a mim', 'Quando ungido sou de azeite', 'Sou curado, enfim!'],
    },
    { tipo: 'CORO', linhas: [...coro7] },
    {
      tipo: 'ESTROFE',
      linhas: ['Só nossa alma é bem segura', 'Oculta em Jesus', 'Ele, o bálsamo da vida', 'Derramou na cruz'],
    },
    { tipo: 'CORO', linhas: [...coro7] },
    {
      tipo: 'ESTROFE',
      linhas: ['Glória a Deus! Eterna glória', 'Demos-Lhe louvor', 'Glória, cânticos e hosanas', 'Dai ao Redentor!'],
    },
    { tipo: 'CORO', linhas: [...coro7] },
  ],
}

const fakeLines = (prefix: string, count: number): string[] =>
  Array.from({ length: count }, (_, i) => `${prefix} linha ${i + 1}`)

// Hino fictício longo: estrofe de 17 linhas, coro de 9 e estrofe curta (letras inventadas).
export const hino9999: HinoResponse = {
  numero: 9999,
  titulo: 'Hino Longo de Teste',
  blocos: [
    { tipo: 'ESTROFE', linhas: fakeLines('estrofe um', 17) },
    { tipo: 'CORO', linhas: fakeLines('coro', 9) },
    { tipo: 'ESTROFE', linhas: fakeLines('estrofe dois', 3) },
  ],
}

const coro467 = [
  'Solta o cabo da nau',
  'Toma os remos na mão',
  'E navega com fé em Jesus',
  'E então, tu verás que bonança se faz',
  'Pois com Ele, seguro serás',
]

export const hino467: HinoResponse = {
  numero: 467,
  titulo: 'Sobre as Ondas do Mar',
  blocos: [
    {
      tipo: 'ESTROFE',
      linhas: [
        'Oh! Por que duvidar',
        'Sobre as ondas do mar',
        'Quando Cristo caminho abriu?',
        'Quando forçado és, contra as ondas lutar',
        'Seu amor a ti quer revelar',
      ],
    },
    { tipo: 'CORO', linhas: [...coro467] },
    {
      tipo: 'ESTROFE',
      linhas: [
        'Trevas vêm te assustar',
        'Tempestades no mar?',
        'Da montanha o Mestre te vê',
        'E na tribulação',
        'Ele vem socorrer',
        'Sua mão bem te pode suster',
      ],
    },
    { tipo: 'CORO', linhas: [...coro467] },
    {
      tipo: 'ESTROFE',
      linhas: [
        'Podes tu recordar',
        'Maravilhas, sem par?',
        'No deserto ao povo fartou',
        'E o mesmo poder',
        'Ele sempre terá',
        'Pois não muda e não falhará',
      ],
    },
    { tipo: 'CORO', linhas: [...coro467] },
    {
      tipo: 'ESTROFE',
      linhas: [
        'Quando pedes mais fé',
        'Ele ouve, ó crê!',
        'Mesmo sendo em tribulação',
        'Quando a mão de poder o teu ego tirar',
        'Sobre as ondas poderás andar',
      ],
    },
    { tipo: 'CORO', linhas: [...coro467] },
  ],
}
