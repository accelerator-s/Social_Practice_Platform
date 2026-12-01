-- 项目运营：上下架状态 + 首页地图策展（是否上图 + 展示覆盖字段）。
alter table projects add column listing_status varchar(32) not null default 'ONLINE';
alter table projects add column on_homepage boolean not null default false;
alter table projects add column display_title varchar(120);
alter table projects add column display_summary varchar(500);
alter table projects add column display_text longtext;
alter table projects add column display_image_id varchar(64);

create index idx_projects_on_homepage on projects (on_homepage);
