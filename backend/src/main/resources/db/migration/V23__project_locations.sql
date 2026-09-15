-- 项目支持多地点，地点从 projects 标量列迁到独立表。
create table project_locations (
    id bigint not null auto_increment,
    project_id bigint not null,
    seq int not null,
    province varchar(60),
    adcode int,
    city varchar(60),
    city_adcode int,
    address varchar(200),
    lng double not null,
    lat double not null,
    created_at timestamp(6) not null,
    primary key (id),
    constraint fk_project_locations_project
        foreign key (project_id) references projects (id) on delete cascade
);

create index idx_project_locations_project on project_locations (project_id, seq);

insert into project_locations (project_id, seq, province, adcode, city, city_adcode, address, lng, lat, created_at)
select id, 0, province, adcode, city, city_adcode, null, centroid_lng, centroid_lat, created_at
from projects
where centroid_lng is not null and centroid_lat is not null;

alter table projects drop column province;
alter table projects drop column adcode;
alter table projects drop column city;
alter table projects drop column city_adcode;
alter table projects drop column centroid_lng;
alter table projects drop column centroid_lat;
