create table users (
    id bigint not null auto_increment,
    name varchar(80) not null,
    student_id varchar(32) not null,
    email varchar(160) not null,
    password_hash varchar(100) not null,
    role varchar(32) not null,
    status varchar(32) not null,
    email_verified boolean not null default false,
    phone varchar(32),
    college varchar(120),
    grade_label varchar(40),
    avatar_color varchar(16),
    bio varchar(500),
    joined_at date not null,
    created_at timestamp(6) not null,
    updated_at timestamp(6) not null,
    primary key (id),
    constraint uk_users_student_id unique (student_id),
    constraint uk_users_email unique (email)
);

create table auth_sessions (
    id bigint not null auto_increment,
    user_id bigint not null,
    token_hash char(64) not null,
    expires_at timestamp(6) not null,
    revoked_at timestamp(6),
    created_at timestamp(6) not null,
    last_seen_at timestamp(6),
    ip_address varchar(64),
    user_agent varchar(300),
    primary key (id),
    constraint uk_auth_sessions_token_hash unique (token_hash),
    constraint fk_auth_sessions_user foreign key (user_id) references users (id)
);

create index idx_auth_sessions_user_id on auth_sessions (user_id);
create index idx_auth_sessions_expires_at on auth_sessions (expires_at);