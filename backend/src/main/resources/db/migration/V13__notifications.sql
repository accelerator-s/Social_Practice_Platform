create table notifications (
    id bigint not null auto_increment,
    recipient_user_id bigint not null,
    type varchar(32) not null,
    template_key varchar(120) not null,
    payload_json longtext not null,
    resource_type varchar(32),
    resource_id varchar(64),
    dedupe_key varchar(190) not null,
    read_at timestamp(6),
    created_at timestamp(6) not null,
    primary key (id),
    constraint uk_notifications_dedupe_key unique (dedupe_key),
    constraint fk_notifications_recipient foreign key (recipient_user_id) references users (id) on delete cascade
);

create index idx_notifications_recipient_id on notifications (recipient_user_id, id);
create index idx_notifications_recipient_read on notifications (recipient_user_id, read_at);
create index idx_notifications_created_at on notifications (created_at);
