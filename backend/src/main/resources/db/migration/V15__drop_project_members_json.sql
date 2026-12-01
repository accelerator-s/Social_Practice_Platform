-- 成员改由 project_memberships 承载，申报材料不再存成员快照。
alter table projects drop column members_json;
