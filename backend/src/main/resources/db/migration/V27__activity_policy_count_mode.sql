-- 选修组新增「恰好 / 至少 / 至多」三种参加要求（count_mode），
-- 之前保存的策略只有数量没有比较方式，按当时的语义「恰好 M 项」补齐。
update activities
set policy_json = replace(policy_json, '"choices":', '"countMode":"exact","choices":')
where policy_json like '%"mode":"choice"%'
  and policy_json not like '%"countMode"%';
