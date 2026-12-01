alter table projects add column member_recruitment_enabled boolean not null default false;

create table project_memberships (
    id bigint not null auto_increment,
    project_id bigint not null,
    user_id bigint not null,
    request_type varchar(32) not null,
    status varchar(32) not null,
    note varchar(500),
    requested_by bigint not null,
    requested_at timestamp(6) not null,
    decided_by bigint,
    joined_at timestamp(6),
    leave_requested_at timestamp(6),
    ended_at timestamp(6),
    created_at timestamp(6) not null,
    updated_at timestamp(6) not null,
    primary key (id),
    constraint fk_project_memberships_project foreign key (project_id) references projects (id),
    constraint fk_project_memberships_user foreign key (user_id) references users (id),
    constraint fk_project_memberships_requested_by foreign key (requested_by) references users (id),
    constraint fk_project_memberships_decided_by foreign key (decided_by) references users (id),
    constraint uk_project_memberships_project_user unique (project_id, user_id)
);

create index idx_project_memberships_project_status on project_memberships (project_id, status);
create index idx_project_memberships_user_status on project_memberships (user_id, status);
