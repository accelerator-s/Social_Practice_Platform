alter table outcomes modify column url varchar(500) null;

alter table outcomes add column resource_storage_key varchar(255);
alter table outcomes add column resource_original_name varchar(255);
alter table outcomes add column resource_media_type varchar(100);
alter table outcomes add column resource_size bigint;
alter table outcomes add column cover_storage_key varchar(255);

create unique index uk_outcomes_resource_storage_key on outcomes (resource_storage_key);
create unique index uk_outcomes_cover_storage_key on outcomes (cover_storage_key);
