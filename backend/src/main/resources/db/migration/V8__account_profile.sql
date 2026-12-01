-- 用户上传头像后由服务端生成访问路径，存这里；为空时前端回退到首字色块头像。
alter table users add column avatar_url varchar(200);
