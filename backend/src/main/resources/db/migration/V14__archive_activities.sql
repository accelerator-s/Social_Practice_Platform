alter table activities
    add column archived_at timestamp(6) null after description;

create index idx_activities_project_archived
    on activities (project_id, archived_at);
