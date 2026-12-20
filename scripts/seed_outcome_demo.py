"""仅给本机开发库添加答辩样例。运行方法见 docs/outcome-content.md。"""
import datetime as dt
import json
import os
from pathlib import Path
import secrets
import subprocess

import bcrypt
import imageio_ffmpeg
import pymysql
import requests

ROOT = Path(__file__).resolve().parents[1]
LOCAL = ROOT.parent / ".local" / "outcome-demo"
PROJECT = "【答辩演示】一江两岸 · 滨水公共空间调研"
PEOPLE = ["江澄", "林青", "陈禾", "许舟"]
ACCOUNTS = [f"outcome.demo{i}@sjtu.edu.cn" for i in range(1, 5)]
CATEGORIES = ["实地调研", "影像记录", "传播与反馈"]
BASE = "http://127.0.0.1:8080/api"
ENV = dict(line.split("=", 1) for line in (ROOT / "backend/.env").read_text(encoding="utf-8-sig").splitlines()
           if "=" in line and not line.startswith("#"))


def call(session, method, path, **kwargs):
    response = session.request(method, BASE + path, timeout=45, allow_redirects=False, **kwargs)
    if not response.ok:
        raise RuntimeError(f"{method} {path} {response.status_code}: {response.text[:230]}")
    return response.json()


def login(account, password):
    session = requests.Session()
    session.trust_env = False
    call(session, "POST", "/auth/login", json={"account": account, "password": password})
    return session


def setup(db, password):
    with db.cursor() as cur:
        cur.execute("select id, email from users where email in (%s,%s,%s,%s)", ACCOUNTS)
        found = {email: uid for uid, email in cur.fetchall()}
        if found:
            if set(found) != set(ACCOUNTS):
                raise RuntimeError("演示邮箱已有部分占用，停止导入。")
            cur.execute("select id from projects where name=%s and owner_id=%s", (PROJECT, found[ACCOUNTS[0]]))
            project = cur.fetchone()
            if not project:
                raise RuntimeError("已有账号与演示项目不匹配。")
            return project[0]
        ids = []
        for i, name in enumerate(PEOPLE):
            hashed = bcrypt.hashpw(password.encode(), bcrypt.gensalt(10)).decode()
            cur.execute("""insert into users(name,student_id,email,password_hash,role,status,email_verified,
                phone,college,grade_label,joined_at,created_at,updated_at)
                values (%s,%s,%s,%s,'STUDENT','ACTIVE',1,%s,'设计学院','2024级',curdate(),now(),now())""",
                (name, str(9900310000 + i), ACCOUNTS[i], hashed, str(13800008810 + i)))
            ids.append(cur.lastrowid)
        cur.execute("select id from users where email='admin' and role='SUPERADMIN'")
        admin = cur.fetchone()[0]
        cur.execute("""insert into projects(name,summary,category,owner_id,school,content_markdown,
            outcomes_plan_json,review_status,listing_status,stage,submitted_at,reviewed_at,reviewer_id,
            created_at,updated_at) values (%s,%s,0,%s,'上海交通大学',%s,%s,'APPROVED','ONLINE','ONGOING',
            date_sub(now(),interval 25 day),date_sub(now(),interval 24 day),%s,date_sub(now(),interval 25 day),now())""",
            (PROJECT, "从步行、休憩与无障碍设施三个角度观察上海滨水空间。数据均为课程演示样例。", ids[0],
             "## 走访计划\n沿滨江步道开展定点观察、访谈和公众反馈收集。\n\n本项目为课程答辩模拟案例。",
             json.dumps(CATEGORIES, ensure_ascii=False), admin))
        project = cur.lastrowid
        cur.execute("""insert into project_locations(project_id,seq,province,city,address,lng,lat,created_at)
            values(%s,0,'上海市','上海市','徐汇滨江',121.46,31.18,now())""", (project,))
        cur.execute("""insert into review_history(kind,target_id,target_name,decision,reviewer_id,reviewer_name,reviewed_at,note)
            select 'project',%s,%s,'approved',id,name,date_sub(now(),interval 24 day),'同意开展模拟调研'
            from users where id=%s""", (project, PROJECT, admin))
        for uid in ids[1:]:
            cur.execute("""insert into project_memberships(project_id,user_id,request_type,status,requested_by,
                requested_at,joined_at,created_at,updated_at) values (%s,%s,'INVITATION','ACTIVE',%s,now(),now(),now(),now())""",
                (project, uid, ids[0]))
        db.commit()
        return project


def samples():
    images = ROOT / "frontend/public/img"
    light = images / "login-landscape-light.png"
    dark = images / "login-landscape-dark.png"
    doc = ROOT / "backend/src/test/resources/outcome/simple.doc"
    movie = LOCAL / "motion.mp4"
    if not movie.exists():
        subprocess.run([imageio_ffmpeg.get_ffmpeg_exe(), "-loglevel", "error", "-f", "lavfi", "-i",
                        "testsrc2=size=640x360:rate=24:duration=5", "-c:v", "libx264", "-pix_fmt", "yuv420p",
                        "-movflags", "+faststart", str(movie)], check=True)
    (LOCAL / "renamed-demo.png").write_bytes(light.read_bytes())
    # 标题、提交人、分类、距今天数、审核结论、说明、类型、内容
    return [
        ("滨江步行路线观察手记", 0, 0, 13, "approved", "连续步行观察的路线与方法。", "text",
         "## 观察记录\n\n从南段入口出发，沿途记录休息点、坡道与标识。\n\n- 入口设置方向图\n- 每隔一段记录遮阴情况\n- 回程复核无障碍路线"),
        ("沿岸景观 · 日间配色提案", 1, 1, 11, "approved", "取自平台自带插画，演示日间视觉方案。", "image", light),
        ("公共座椅访谈提纲", 0, 0, 10, "approved", "访谈前征得同意，不记录个人身份。", "text",
         "## 三个问题\n1. 你通常在什么时间来散步？\n2. 想休息时是否容易找到座椅？\n3. 希望增加哪些设施？"),
        ("走访材料 · 文档预览示例", 2, 0, 9, "approved", "使用仓库附带的 Apache POI 示例 DOC，展示正文提取和原件下载。", "article", doc),
        ("沿岸景观 · 夜间配色提案", 1, 1, 7, "approved", "平台自带夜景插画，供对比展示。", "image", dark),
        ("上海市政府公开信息入口", 3, 2, 7, "approved", "外部资料查询入口，演示原网页访问。", "link", "https://www.shanghai.gov.cn/"),
        ("运动影像 · 放映设备测试片", 2, 1, 5, "approved", "五秒合成测试视频，供现场演示播放和进度拖动。", "video", movie),
        ("无障碍设施观察清单", 0, 0, 4, "approved", "以使用者视角整理现场问题。", "text",
         "## 路线复核\n\n**通行**：记录高差与路缘坡道。\n\n**导向**：核对标线与入口指引。\n\n**休息**：记录轮椅停靠空间。"),
        ("访谈结论与改进建议", 0, 0, 3, "rejected", "两轮驳回样例，可对比、恢复或继续修订。", "text",
         "## 第一轮访谈\n\n受访者希望增加休息点，建议补充座椅。"),
        ("公众反馈问卷初稿", 3, 2, 2, "rejected", "问卷发布前的审核示例。", "text",
         "## 问卷\n\n你最关注哪些滨水空间服务？\n\n- 夜间照明\n- 遮阳设施\n- 无障碍路线"),
        ("小组复盘与分工记录", 0, 2, 1, "pending", "待审核，仅在工作台与审核台可见。", "text",
         "## 复盘\n\n下一轮将分组补充晚间观察，并复核高峰期人流记录。"),
        ("城市公共空间资料索引", 1, 2, 0, "pending", "等待审核的外部参考资料。", "link", "https://www.sjtu.edu.cn/"),
    ]
def upload(session, path, metadata, attachment):
    parts = {"outcome": (None, json.dumps(metadata, ensure_ascii=False).encode(), "application/json")}
    if isinstance(attachment, Path):
        parts["resource"] = (attachment.name, attachment.read_bytes(), "application/octet-stream")
    return call(session, "POST", path, files=parts)


def import_rows(db, project, students, admin):
    base = f"/workspace/projects/{project}"
    categories = {c["name"]: c["id"] for c in call(students[0], "GET", base + "/outcome-categories")}
    for name in CATEGORIES:
        if name not in categories:
            categories[name] = call(students[0], "POST", base + "/outcome-categories", json={"name": name})["id"]
    current = call(students[0], "GET", base)["outcomes"]
    existing = {row["title"] for row in current}
    for title, who, group, days, state, description, kind, attachment in samples():
        if title in existing:
            continue
        metadata = dict(title=title, type=kind, categoryId=categories[CATEGORIES[group]], description=description)
        if kind == "link":
            metadata["url"] = attachment
        if kind == "text":
            metadata["content"] = attachment
        row = upload(students[who], base + "/outcomes", metadata, attachment)
        oid = row["id"]
        decision = f"/admin/outcomes/reviews/{oid}/decision"
        revision = 1
        if title == "访谈结论与改进建议":
            call(admin, "POST", decision + "?expected=1", json={"decision": "rejected", "note": "请补充样本量及调查方法。"})
            metadata["content"] = "## 第二轮访谈\n\n采用半结构访谈，共记录 24 份模拟样本，其中 16 人希望增设遮阴座椅。\n\n建议在转角处试点。"
            upload(students[who], base + f"/outcomes/{oid}/resubmit?expected=1", metadata, None)
            revision = 2
        if state != "pending":
            note = "材料完整，审核通过。" if state == "approved" else (
                "请补充不同时间段的样本分布，并标注数据来源。" if revision == 2 else "请增加匿名说明和退出选项。")
            call(admin, "POST", decision + f"?expected={revision}", json={"decision": state, "note": note})
        # 只调整刚导入的样例，保留后续人工操作。
        with db.cursor() as cur:
            at = dt.datetime.now().replace(microsecond=0) - dt.timedelta(days=days, minutes=5)
            for v in range(1, revision + 1):
                submitted = at - dt.timedelta(days=3 * (revision - v))
                cur.execute("update outcome_versions set submitted_at=%s where outcome_id=%s and revision=%s", (submitted, oid, v))
                cur.execute("""update review_history set reviewed_at=%s where kind='outcome'
                    and target_id=%s and outcome_revision=%s""", (submitted + dt.timedelta(minutes=3), oid, v))
            cur.execute("""update outcomes set created_at=%s, submitted_at=%s, reviewed_at=%s where id=%s and project_id=%s""",
                        (at - dt.timedelta(days=3*(revision-1)), at, None if state == "pending" else at+dt.timedelta(minutes=3), oid, project))
            db.commit()
    stats = call(students[0], "GET", base + "/outcomes/stats")
    print("Project", project, "counts", {k: stats[k] for k in ("total", "approved", "pending", "rejected", "fileBytes")})


def main():
    if ENV["DB_URL"].split("?")[0] != "jdbc:mysql://127.0.0.1:3307/social_practice":
        raise RuntimeError("只支持本机 3307 端口的课程开发库")
    LOCAL.mkdir(parents=True, exist_ok=True)
    credentials = LOCAL / "accounts.txt"
    if not credentials.exists():
        password = "River7-" + secrets.token_hex(6)
        with credentials.open("x", encoding="utf-8") as f:
            f.write("演示密码=" + password + "\n")
            for i, account in enumerate(ACCOUNTS):
                f.write(("负责人 " if i == 0 else "成员 ") + PEOPLE[i] + " " + account + "\n")
    password = credentials.read_text(encoding="utf-8").splitlines()[0].split("=", 1)[1]
    db = pymysql.connect(host="127.0.0.1", port=3307, user=ENV["DB_USERNAME"],
                         password=ENV["DB_PASSWORD"], database="social_practice", charset="utf8mb4")
    sessions = []
    try:
        admin = login("admin", os.environ.get("DEMO_ADMIN_PASSWORD", ENV["APP_BOOTSTRAP_PASSWORD"]))
        sessions.append(admin)
        project = setup(db, password)
        for account in ACCOUNTS:
            sessions.append(login(account, password))
        import_rows(db, project, sessions[1:], admin)
        print("Local accounts:", credentials)
    finally:
        db.close()
        for session in sessions:
            session.post(BASE + "/auth/logout", timeout=10)
            session.close()


if __name__ == "__main__":
    main()
