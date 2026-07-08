create table security_rate_limits (
    id bigint not null auto_increment,
    rate_key varchar(190) not null,
    request_count int not null,
    window_started_at timestamp(6) not null,
    locked_until timestamp(6),
    updated_at timestamp(6) not null,
    primary key (id),
    constraint uk_security_rate_limits_rate_key unique (rate_key)
);

create index idx_security_rate_limits_locked_until on security_rate_limits (locked_until);
create index idx_security_rate_limits_updated_at on security_rate_limits (updated_at);