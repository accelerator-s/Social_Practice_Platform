alter table users add column status_reason varchar(200);
alter table users add column status_changed_at timestamp(6);
alter table users add column status_changed_by bigint;

create index idx_users_role_status on users (role, status);
create index idx_users_status_changed_by on users (status_changed_by);
