-- Seed dos hinos 7 e 467, blocos na ordem de exibicao: V1, C, V2, C, V3, C, V4, C.

insert into hymn (number, title) values
    (7, 'Cristo Cura Sim!'),
    (467, 'Sobre as Ondas do Mar');

insert into hymn_block (hymn_id, position, type, lines) values
    ((select id from hymn where number = 7), 1, 'VERSE', array[
        'Contra os males deste mundo',
        'Deus nos vale só',
        'Não há mal que Deus não cure',
        'Pois de nós tem dó']),
    ((select id from hymn where number = 7), 2, 'CHORUS', array[
        'Cristo cura, sim',
        'Cristo cura, sim',
        'Seu amor por nós é imenso',
        'Ele cura, sim!']),
    ((select id from hymn where number = 7), 3, 'VERSE', array[
        'Derramou seu sangue puro',
        'Pra remir a mim',
        'Quando ungido sou de azeite',
        'Sou curado, enfim!']),
    ((select id from hymn where number = 7), 4, 'CHORUS', array[
        'Cristo cura, sim',
        'Cristo cura, sim',
        'Seu amor por nós é imenso',
        'Ele cura, sim!']),
    ((select id from hymn where number = 7), 5, 'VERSE', array[
        'Só nossa alma é bem segura',
        'Oculta em Jesus',
        'Ele, o bálsamo da vida',
        'Derramou na cruz']),
    ((select id from hymn where number = 7), 6, 'CHORUS', array[
        'Cristo cura, sim',
        'Cristo cura, sim',
        'Seu amor por nós é imenso',
        'Ele cura, sim!']),
    ((select id from hymn where number = 7), 7, 'VERSE', array[
        'Glória a Deus! Eterna glória',
        'Demos-Lhe louvor',
        'Glória, cânticos e hosanas',
        'Dai ao Redentor!']),
    ((select id from hymn where number = 7), 8, 'CHORUS', array[
        'Cristo cura, sim',
        'Cristo cura, sim',
        'Seu amor por nós é imenso',
        'Ele cura, sim!']),

    ((select id from hymn where number = 467), 1, 'VERSE', array[
        'Oh! Por que duvidar',
        'Sobre as ondas do mar',
        'Quando Cristo caminho abriu?',
        'Quando forçado és, contra as ondas lutar',
        'Seu amor a ti quer revelar']),
    ((select id from hymn where number = 467), 2, 'CHORUS', array[
        'Solta o cabo da nau',
        'Toma os remos na mão',
        'E navega com fé em Jesus',
        'E então, tu verás que bonança se faz',
        'Pois com Ele, seguro serás']),
    ((select id from hymn where number = 467), 3, 'VERSE', array[
        'Trevas vêm te assustar',
        'Tempestades no mar?',
        'Da montanha o Mestre te vê',
        'E na tribulação',
        'Ele vem socorrer',
        'Sua mão bem te pode suster']),
    ((select id from hymn where number = 467), 4, 'CHORUS', array[
        'Solta o cabo da nau',
        'Toma os remos na mão',
        'E navega com fé em Jesus',
        'E então, tu verás que bonança se faz',
        'Pois com Ele, seguro serás']),
    ((select id from hymn where number = 467), 5, 'VERSE', array[
        'Podes tu recordar',
        'Maravilhas, sem par?',
        'No deserto ao povo fartou',
        'E o mesmo poder',
        'Ele sempre terá',
        'Pois não muda e não falhará']),
    ((select id from hymn where number = 467), 6, 'CHORUS', array[
        'Solta o cabo da nau',
        'Toma os remos na mão',
        'E navega com fé em Jesus',
        'E então, tu verás que bonança se faz',
        'Pois com Ele, seguro serás']),
    ((select id from hymn where number = 467), 7, 'VERSE', array[
        'Quando pedes mais fé',
        'Ele ouve, ó crê!',
        'Mesmo sendo em tribulação',
        'Quando a mão de poder o teu ego tirar',
        'Sobre as ondas poderás andar']),
    ((select id from hymn where number = 467), 8, 'CHORUS', array[
        'Solta o cabo da nau',
        'Toma os remos na mão',
        'E navega com fé em Jesus',
        'E então, tu verás que bonança se faz',
        'Pois com Ele, seguro serás']);
