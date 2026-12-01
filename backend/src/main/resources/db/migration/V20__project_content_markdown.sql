-- 正文体系切换为 Markdown：存量块 JSON、展示覆盖正文与选图直接清空，不做转换。
update projects set content_json = null, display_text = null, display_image_id = null;
alter table projects rename column content_json to content_markdown;
