create table retired_project_uploads (
    project_id bigint not null primary key
);
create table retired_outcome_uploads (
    storage_key varchar(255) not null primary key
);
insert into retired_project_uploads (project_id)
select id from projects where review_status = 'DRAFT';
insert into retired_outcome_uploads (storage_key)
select resource_storage_key from outcomes where project_id in (select project_id from retired_project_uploads) and resource_storage_key is not null
union
select cover_storage_key from outcomes where project_id in (select project_id from retired_project_uploads) and cover_storage_key is not null;
delete from registrations where activity_id in (
    select id from activities where project_id in (select project_id from retired_project_uploads)
);
delete from activities where project_id in (select project_id from retired_project_uploads);
delete from outcomes where project_id in (select project_id from retired_project_uploads);
delete from project_memberships where project_id in (select project_id from retired_project_uploads);
delete from projects where id in (select project_id from retired_project_uploads);
