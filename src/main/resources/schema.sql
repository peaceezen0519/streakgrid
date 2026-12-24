create table if not exists habit (
    id bigint generated always as identity primary key,
    name varchar(60) not null
);

create table if not exists done (
    habit_id bigint not null references habit (id) on delete cascade,
    on_day date not null,
    primary key (habit_id, on_day)
);
