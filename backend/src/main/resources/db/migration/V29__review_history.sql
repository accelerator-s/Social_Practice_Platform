create table review_history (
    id bigint not null auto_increment primary key,
    kind varchar(16) not null,
    target_id bigint not null,
    target_name varchar(255) not null,
    decision varchar(16) not null,
    reviewer_id bigint,
    reviewer_name varchar(255),
    reviewed_at timestamp(6) not null,
    note varchar(500)
);
create index idx_review_history_time on review_history (reviewed_at, id);
create index idx_review_history_target on review_history (kind, target_id);

-- 只迁移仍然存在的审核结论；后续重提、改名或删除不改变历史快照。
insert into review_history (kind, target_id, target_name, decision, reviewer_id, reviewer_name, reviewed_at, note)
select 'project', p.id, p.name, lower(p.review_status), p.reviewer_id, u.name, p.reviewed_at, p.review_note
from projects p left join users u on u.id = p.reviewer_id
where p.reviewed_at is not null and p.review_status in ('APPROVED', 'REJECTED');

insert into review_history (kind, target_id, target_name, decision, reviewer_id, reviewer_name, reviewed_at, note)
select 'outcome', o.id, o.title, lower(o.review_status), o.reviewer_id, u.name, o.reviewed_at, o.review_note
from outcomes o left join users u on u.id = o.reviewer_id
where o.reviewed_at is not null and o.review_status in ('APPROVED', 'REJECTED');
