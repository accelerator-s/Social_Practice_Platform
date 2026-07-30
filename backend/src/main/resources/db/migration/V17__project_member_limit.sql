alter table projects add column member_limit int not null default 50;

alter table projects add constraint chk_projects_member_limit
    check (member_limit between 1 and 500);
