-- 活动/报名/成果三张表：活动挂在项目下，报名挂在活动下，成果挂在项目下。
create table activities (
    id bigint not null auto_increment,
    project_id bigint not null,
    title varchar(120) not null,
    start_date date not null,
    end_date date,
    place varchar(200) not null,
    capacity int not null default 0,
    description varchar(2000),
    created_at timestamp(6) not null,
    updated_at timestamp(6) not null,
    primary key (id),
    constraint fk_activities_project foreign key (project_id) references projects (id)
);

create index idx_activities_project_id on activities (project_id);

create table registrations (
    id bigint not null auto_increment,
    activity_id bigint not null,
    user_id bigint not null,
    name varchar(80) not null,
    student_id varchar(32) not null,
    contact varchar(80) not null,
    note varchar(500),
    status varchar(32) not null,
    decided_at timestamp(6),
    decided_by bigint,
    created_at timestamp(6) not null,
    updated_at timestamp(6) not null,
    primary key (id),
    constraint fk_registrations_activity foreign key (activity_id) references activities (id),
    constraint fk_registrations_user foreign key (user_id) references users (id),
    constraint fk_registrations_decider foreign key (decided_by) references users (id),
    constraint uk_registrations_activity_user unique (activity_id, user_id)
);

create index idx_registrations_status on registrations (status);

create table outcomes (
    id bigint not null auto_increment,
    project_id bigint not null,
    submitter_id bigint not null,
    title varchar(120) not null,
    type varchar(32) not null,
    url varchar(500) not null,
    cover varchar(500),
    description varchar(2000),
    review_status varchar(32) not null,
    submitted_at timestamp(6) not null,
    reviewed_at timestamp(6),
    reviewer_id bigint,
    review_note varchar(500),
    created_at timestamp(6) not null,
    updated_at timestamp(6) not null,
    primary key (id),
    constraint fk_outcomes_project foreign key (project_id) references projects (id),
    constraint fk_outcomes_submitter foreign key (submitter_id) references users (id),
    constraint fk_outcomes_reviewer foreign key (reviewer_id) references users (id)
);

create index idx_outcomes_project_id on outcomes (project_id);
create index idx_outcomes_review_status on outcomes (review_status);
