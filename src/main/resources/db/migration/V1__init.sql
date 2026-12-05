create table users (
    id            bigserial    primary key,
    username      varchar(32)  not null unique,
    password_hash varchar(100) not null,
    role          varchar(16)  not null check (role in ('READER', 'EDITOR', 'ADMIN')),
    created_at    timestamptz  not null default now()
);

-- общая часть всех типов контента (наследование JOINED: у каждого типа своя таблица)
create table content (
    id         bigserial    primary key,
    title      varchar(200) not null,
    created_by bigint       not null references users (id),
    created_at timestamptz  not null,
    updated_at timestamptz  not null
);
create index idx_content_created_at on content (created_at desc);
create index idx_content_created_by on content (created_by);

create table article (
    id           bigint       primary key references content (id) on delete cascade,
    text         text         not null,
    author       varchar(100) not null,
    published_at timestamptz  not null
);

create table video (
    id               bigint       primary key references content (id) on delete cascade,
    url              varchar(500) not null,
    duration_seconds integer      not null check (duration_seconds > 0)
);

create table podcast (
    id        bigint       primary key references content (id) on delete cascade,
    audio_url varchar(500) not null
);

create table podcast_episode (
    id               bigserial    primary key,
    podcast_id       bigint       not null references podcast (id) on delete cascade,
    number           integer      not null check (number > 0),
    title            varchar(200) not null,
    duration_seconds integer      not null check (duration_seconds > 0),
    unique (podcast_id, number)
);
