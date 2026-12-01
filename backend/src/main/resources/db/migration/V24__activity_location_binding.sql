-- 活动绑定项目地点（逗号分隔的地点下标，最多 10 个地点故 120 足够）；
-- 地点展示图由管理员在地图配置里指定，存 src 或上传后的 URL。
alter table activities add column location_seqs varchar(120);
alter table project_locations add column image varchar(300);
