-- 正文图片上传后建立项目归属，不再仅依赖 Markdown 引用反推候选图。
create table project_image_assets (
    id bigint not null auto_increment,
    project_id bigint not null,
    url varchar(500) not null,
    label varchar(255),
    created_at timestamp(6) not null,
    primary key (id),
    constraint fk_project_image_assets_project
        foreign key (project_id) references projects (id) on delete cascade,
    constraint uk_project_image_assets_url unique (url)
);

create index idx_project_image_assets_project_id on project_image_assets (project_id);
