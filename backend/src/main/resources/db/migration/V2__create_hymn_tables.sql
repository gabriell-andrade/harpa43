-- Hinos e seus blocos (estrofes e coros) na ordem de exibicao.

create table hymn (
    id     bigint generated always as identity primary key,
    number integer not null,
    title  text    not null,
    constraint uq_hymn_number unique (number),
    constraint ck_hymn_number_positive check (number > 0),
    constraint ck_hymn_title_not_blank check (btrim(title) <> '')
);

create table hymn_block (
    id       bigint generated always as identity primary key,
    hymn_id  bigint      not null references hymn (id) on delete cascade,
    position integer     not null,
    type     varchar(10) not null,
    lines    text[]      not null,
    -- o unique cria o indice usado na leitura (hymn_id, position) e cobre a FK hymn_id
    constraint uq_hymn_block_position unique (hymn_id, position),
    constraint ck_hymn_block_position check (position >= 1),
    constraint ck_hymn_block_type check (type in ('VERSE', 'CHORUS')),
    constraint ck_hymn_block_lines check (
        cardinality(lines) >= 1 and array_position(lines, null) is null
    )
);
