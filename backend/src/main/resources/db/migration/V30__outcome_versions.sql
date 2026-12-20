alter table outcomes add column revision int not null default 1;
alter table review_history add column outcome_revision int;

-- 旧库只保留当前内容。更早的审核仍在审核台展示，不推测其对应的正文。
update review_history h set outcome_revision = 1
where h.kind = 'outcome' and exists (
    select 1 from outcomes o where o.id = h.target_id and o.reviewed_at = h.reviewed_at
    and lower(o.review_status) = h.decision and o.title = h.target_name
);
create index idx_history_outcome_revision on review_history(kind, target_id, outcome_revision);
create index idx_outcome_catalog on outcomes(review_status, reviewed_at, id);

create table outcome_versions (
    outcome_id bigint not null,
    revision int not null,
    restored_from int,
    submitted_at timestamp(6) not null,
    title varchar(120) not null,
    type varchar(32) not null,
    description varchar(2000),
    category_name varchar(80),
    content longtext,
    document_text longtext,
    url varchar(500),
    cover varchar(500),
    resource_storage_key varchar(255),
    cover_storage_key varchar(255),
    resource_original_name varchar(255),
    resource_media_type varchar(100),
    resource_size bigint,
    primary key (outcome_id, revision),
    constraint fk_outcome_version_parent foreign key (outcome_id) references outcomes(id) on delete cascade
);

insert into outcome_versions (outcome_id, revision, submitted_at, title, type, description, category_name,
    content, document_text, url, cover, resource_storage_key, cover_storage_key,
    resource_original_name, resource_media_type, resource_size)
select o.id, o.revision, o.submitted_at, o.title, o.type, o.description, c.name, o.content, o.document_text,
    o.url, o.cover, o.resource_storage_key, o.cover_storage_key, o.resource_original_name,
    o.resource_media_type, o.resource_size
from outcomes o left join outcome_categories c on c.id = o.category_id;
