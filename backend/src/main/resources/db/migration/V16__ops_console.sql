create table audit_logs (
    id bigint not null auto_increment,
    actor_id bigint,
    actor_name varchar(80) not null,
    action varchar(64) not null,
    target_type varchar(32) not null,
    target_id varchar(64),
    target_label varchar(200),
    detail varchar(500),
    ip varchar(64),
    created_at timestamp(6) not null,
    primary key (id)
);

create index idx_audit_logs_created_at on audit_logs (created_at);
create index idx_audit_logs_target on audit_logs (target_type, target_id);

create table ops_alerts (
    id bigint not null auto_increment,
    level varchar(16) not null,
    title varchar(200) not null,
    source varchar(120) not null,
    dedupe_key varchar(190) not null,
    status varchar(32) not null,
    first_fired_at timestamp(6) not null,
    last_fired_at timestamp(6) not null,
    status_changed_at timestamp(6),
    status_changed_by bigint,
    created_at timestamp(6) not null,
    updated_at timestamp(6) not null,
    primary key (id),
    constraint uk_ops_alerts_dedupe_key unique (dedupe_key)
);

create index idx_ops_alerts_status on ops_alerts (status);

create table request_metrics (
    id bigint not null auto_increment,
    bucket_start timestamp(6) not null,
    path varchar(120) not null,
    request_count int not null,
    error_count int not null,
    total_millis bigint not null,
    p95_millis int not null,
    created_at timestamp(6) not null,
    primary key (id),
    constraint uk_request_metrics_bucket_path unique (bucket_start, path)
);

create index idx_request_metrics_bucket on request_metrics (bucket_start);

create table visit_stats (
    id bigint not null auto_increment,
    stat_date date not null,
    visits bigint not null,
    created_at timestamp(6) not null,
    updated_at timestamp(6) not null,
    primary key (id),
    constraint uk_visit_stats_date unique (stat_date)
);

create table governance_flags (
    id bigint not null auto_increment,
    subject_type varchar(16) not null,
    subject_id bigint not null,
    subject_label varchar(200) not null,
    context_label varchar(200),
    rule_key varchar(64) not null,
    reason varchar(200) not null,
    status varchar(16) not null,
    detected_at timestamp(6) not null,
    handled_at timestamp(6),
    handled_by bigint,
    created_at timestamp(6) not null,
    updated_at timestamp(6) not null,
    primary key (id),
    constraint uk_governance_flags_subject_rule unique (subject_type, subject_id, rule_key)
);

create index idx_governance_flags_status on governance_flags (status);
