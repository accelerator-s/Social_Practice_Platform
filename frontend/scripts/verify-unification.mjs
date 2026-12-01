import { chromium } from "playwright";
import assert from "node:assert/strict";
import fs from "node:fs";

const OUT_DIR = "/home/accelerator-s/.gemini/antigravity/brain/6dc5da6f-86d4-4f8f-a617-1539911c17a4/screenshots";
fs.mkdirSync(OUT_DIR, { recursive: true });

async function main() {
  const browser = await chromium.launch({ headless: true });
  const context = await browser.newContext({ viewport: { width: 1440, height: 900 } });

  await context.addCookies([
    { name: "social-practice-auth-token", value: "test-token", domain: "localhost", path: "/" },
    { name: "social-practice-role", value: "admin", domain: "localhost", path: "/" },
  ]);

  const page = await context.newPage();

  // Mock API routes
  await page.route("**/api/**", r => {
    const u = r.request().url();
    if (u.includes("/account/notifications/unread-count")) {
      return r.fulfill({ status: 200, contentType: "application/json", body: JSON.stringify({ count: 0 }) });
    }
    if (u.includes("/account/me")) {
      return r.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          id: "u1",
          role: "admin",
          name: "测试用户",
          email: "test@sjtu.edu.cn",
          studentId: "5200000001",
          phone: "13800000000",
          college: "电院",
          grade: "2024",
        })
      });
    }
    if (u.includes("/admin/projects/managed")) {
      return r.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify([
          { id: "p1", name: "乡村支教实践项目", owner: "张三", status: "online", locations: [{ province: "湖南省", city: "长沙市" }] },
          { id: "p2", name: "绿色低碳生活调研", owner: "李四", status: "offline", locations: [{ province: "上海市", city: "上海市" }] }
        ])
      });
    }
    if (u.includes("/workspace/projects/p1/activities")) {
      return r.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify([
          {
            id: "act1",
            title: "开营第一课",
            date: "2026-07-06",
            endDate: "2026-07-06",
            place: "希望小学多媒体教室",
            enrolled: 5,
            capacity: 20,
            description: "介绍支教活动安排与纪律要求",
            policy: { mode: "optional", startTime: "09:00" }
          },
          {
            id: "act2",
            title: "分组兴趣教学",
            date: "2026-07-07",
            endDate: "2026-07-07",
            place: "各班教室",
            enrolled: 15,
            capacity: 15,
            description: "分科普、艺术、体育三组",
            policy: { mode: "choice", group: "兴趣分组", choices: 1, registrationDeadline: "2026-07-06T18:00" }
          }
        ])
      });
    }
    if (u.includes("/workspace/projects/p1/membership-applications")) {
      return r.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify([
          { id: "ma1", userName: "孙七", email: "sunqi@sjtu.edu.cn", note: "希望加入支教团队摄影组" }
        ])
      });
    }
    if (u.includes("/workspace/projects/p1")) {
      return r.fulfill({
        status: 200,
        contentType: "application/json",
        body: JSON.stringify({
          id: "p1",
          name: "乡村支教实践项目",
          summary: "这是一个大学生暑期乡村教育支持实践项目",
          reviewStatus: "approved",
          memberRole: "owner",
          status: "ongoing",
          locations: [{ province: "湖南省", city: "长沙市" }],
          schedule: [
            { phase: "前期准备", date: "2026-07-01", endDate: "2026-07-05", done: true },
            { phase: "实地调研与支教", date: "2026-07-06", endDate: "2026-07-20", done: false },
          ],
          members: [
            { id: "m1", name: "张三", role: "owner", status: "active", email: "zhangsan@sjtu.edu.cn" },
            { id: "m2", name: "李四", role: "member", status: "active", email: "lisi@sjtu.edu.cn" },
            { id: "m3", name: "王五", role: "member", status: "leave_requested", email: "wangwu@sjtu.edu.cn", membershipId: "ms3" },
          ],
          outcomes: [
            { id: "o1", title: "支教调研报告", type: "article", status: "approved", canResubmit: false },
            { id: "o2", title: "实践纪录片", type: "video", status: "rejected", canResubmit: true, reviewNote: "时长过短" },
          ],
          applications: [
            { id: "app1", name: "赵六", studentId: "5200000001", contact: "13800000000", status: "pending", requestedAt: "2026-07-01T10:00:00" },
          ],
          memberRecruitmentEnabled: true,
          memberLimit: 10,
        })
      });
    }
    r.fulfill({ status: 200, contentType: "application/json", body: "{}" });
  });

  console.log("==========================================");
  console.log("1. 验证 Admin 项目管理页 (/admin/zh/manage/projects)");
  console.log("==========================================");
  await page.goto("http://localhost:5175/admin/zh/manage/projects", { waitUntil: "networkidle" });
  await page.waitForTimeout(500);

  const adminBtns = await page.$$eval(".pm__row button", els => els.map(el => ({
    text: (el.innerText || "").trim(),
    classes: el.className,
    fontSize: window.getComputedStyle(el).fontSize,
    height: window.getComputedStyle(el).height,
    padding: window.getComputedStyle(el).padding,
    borderRadius: window.getComputedStyle(el).borderRadius,
  })));
  console.log("Admin Row Buttons:", JSON.stringify(adminBtns, null, 2));

  assert.equal(adminBtns.length >= 2, true);
  const firstAdminBtn = adminBtns[0];
  const secondAdminBtn = adminBtns[1];
  assert.equal(firstAdminBtn.fontSize, "14px", "Admin 按钮字体必须为 14px (0.875rem)");
  assert.equal(firstAdminBtn.height, "36px", "Admin 按钮高度必须为 36px (2.25rem)");
  assert.equal(firstAdminBtn.fontSize, secondAdminBtn.fontSize, "Admin 按钮字体必须一致");
  assert.equal(firstAdminBtn.height, secondAdminBtn.height, "Admin 按钮高度必须一致");
  assert.equal(firstAdminBtn.borderRadius, secondAdminBtn.borderRadius, "Admin 按钮圆角必须一致");
  assert.equal(firstAdminBtn.padding, secondAdminBtn.padding, "Admin 按钮内边距必须一致");
  console.log("✓ Admin 操作按钮尺寸与变体完全统一！");

  await page.screenshot({ path: `${OUT_DIR}/admin-pm-unified.png` });

  console.log("\n==========================================");
  console.log("2. 验证 Portal 项目管理页 (/zh/workspace/projects/p1)");
  console.log("==========================================");
  await page.goto("http://localhost:5173/zh/workspace/projects/p1", { waitUntil: "networkidle" });
  await page.waitForTimeout(500);

  const tabs = await page.$$(".manage__tab");
  const tabNames = ["schedule", "activities", "members", "outcomes"];

  for (let i = 0; i < tabs.length; i++) {
    await tabs[i].click();
    await page.waitForTimeout(300);

    const panelBtns = await page.$$eval(".manage__panel button, .manage__panel .base-btn", els => els.filter(e => e.offsetParent !== null && !e.classList.contains("base-switch")).map(el => ({
      text: (el.innerText || "").trim().replace(/\n/g, " "),
      classes: el.className,
      fontSize: window.getComputedStyle(el).fontSize,
      height: window.getComputedStyle(el).height,
      minHeight: window.getComputedStyle(el).minHeight,
      padding: window.getComputedStyle(el).padding,
      borderRadius: window.getComputedStyle(el).borderRadius,
    })));

    console.log(`Tab [${tabNames[i]}] Buttons:`, JSON.stringify(panelBtns, null, 2));

    for (const btn of panelBtns) {
      assert.equal(btn.fontSize, "14px", `[${tabNames[i]}] 按钮 "${btn.text}" 字号必须为统一的 14px (0.875rem)`);
      assert.equal(btn.minHeight, "36px", `[${tabNames[i]}] 按钮 "${btn.text}" 最小高度必须统一为 36px (2.25rem)`);
      assert.equal(btn.borderRadius, "6px", `[${tabNames[i]}] 按钮 "${btn.text}" 圆角必须统一为 6px`);
    }

    await page.screenshot({ path: `${OUT_DIR}/portal-pm-${tabNames[i]}-unified.png` });

    // 针对活动面板测试打开新建表单并验证输入框、选择器、复选框与按钮尺寸
    if (tabNames[i] === "activities") {
      await page.click(".acts__add");
      await page.waitForTimeout(300);

      // 验证表单文本框、日期选择器等控件高度与字号
      const inputInfo = await page.$eval("#act-title", el => ({
        height: window.getComputedStyle(el).height,
        minHeight: window.getComputedStyle(el).minHeight,
        fontSize: window.getComputedStyle(el).fontSize,
      }));
      console.log("Activity Form Input (#act-title):", inputInfo);
      assert.equal(inputInfo.minHeight, "36px", "表单文本框最小高度应为 36px (2.25rem)");
      assert.equal(inputInfo.fontSize, "14px", "表单文本框字号应为 14px (0.875rem)");

      // 验证复选框控件尺寸
      const checkboxInfo = await page.$eval(".activity-rules__toggle input", el => ({
        width: window.getComputedStyle(el).width,
        height: window.getComputedStyle(el).height,
      }));
      console.log("Activity Policy Checkbox:", checkboxInfo);
      assert.equal(Math.round(parseFloat(checkboxInfo.width)), 15, "复选框宽度应精致协调为约 15px (0.95rem)");

      const formBtns = await page.$$eval(".acts__form-actions button", els => els.map(el => ({
        text: (el.innerText || "").trim(),
        fontSize: window.getComputedStyle(el).fontSize,
        height: window.getComputedStyle(el).height,
        minHeight: window.getComputedStyle(el).minHeight,
        padding: window.getComputedStyle(el).padding,
      })));
      console.log("Activity Form Buttons:", JSON.stringify(formBtns, null, 2));
      for (const btn of formBtns) {
        assert.equal(btn.fontSize, "14px", `活动表单按钮 "${btn.text}" 字号应为 14px`);
        assert.equal(btn.minHeight, "36px", `活动表单按钮 "${btn.text}" 最小高度应为 36px`);
      }
      await page.locator(".acts__form-actions").scrollIntoViewIfNeeded();
      await page.waitForTimeout(200);
      await page.screenshot({ path: `${OUT_DIR}/portal-pm-activity-form.png` });
      await page.click(".acts__form-actions button:has-text('取消')");
      await page.waitForTimeout(200);
    }

    // 针对成果面板测试打开提交表单
    if (tabNames[i] === "outcomes") {
      await page.click(".outcomes button:has-text('提交成果')");
      await page.waitForTimeout(300);
      const outcomeFormBtns = await page.$$eval(".outcomes__form-actions button, .file-picker__button", els => els.map(el => ({
        text: (el.innerText || "").trim(),
        fontSize: window.getComputedStyle(el).fontSize,
        height: window.getComputedStyle(el).height,
        minHeight: window.getComputedStyle(el).minHeight,
        padding: window.getComputedStyle(el).padding,
      })));
      console.log("Outcome Form Buttons:", JSON.stringify(outcomeFormBtns, null, 2));
      for (const btn of outcomeFormBtns) {
        assert.equal(btn.fontSize, "14px", `成果表单按钮 "${btn.text}" 字号应为 14px`);
        assert.equal(btn.minHeight, "36px", `成果表单按钮 "${btn.text}" 最小高度应为 36px`);
      }
      await page.screenshot({ path: `${OUT_DIR}/portal-pm-outcome-form.png` });
      await page.click(".outcomes__form-actions button:has-text('取消')");
      await page.waitForTimeout(200);
    }
  }
  console.log("✓ Portal 项目管理页所有面板及表单操作按钮尺寸完全统一！");

  console.log("\n==========================================");
  console.log("3. 验证全局弹窗按钮大小 (BaseDialog: $notify vs $confirm)");
  console.log("==========================================");

  // 3.1 单按钮弹窗 ($notify)
  await page.evaluate(() => {
    document.querySelector("#shell").__vue__.$notify("这是统一大小后的通知弹窗测试。");
  });
  await page.waitForSelector(".feedback-dialog", { state: "visible" });
  await page.waitForTimeout(400);

  const notifyBtn = await page.$eval(".feedback-dialog .base-dialog__footer .base-btn", el => ({
    text: (el.innerText || "").trim(),
    fontSize: window.getComputedStyle(el).fontSize,
    height: window.getComputedStyle(el).height,
    minHeight: window.getComputedStyle(el).minHeight,
    padding: window.getComputedStyle(el).padding,
    borderRadius: window.getComputedStyle(el).borderRadius,
  }));
  console.log("单按钮弹窗 ($notify) 按钮样式:", JSON.stringify(notifyBtn, null, 2));
  assert.equal(notifyBtn.fontSize, "14px");
  assert.equal(notifyBtn.minHeight, "36px");
  await page.screenshot({ path: `${OUT_DIR}/dialog-single-btn.png` });

  await page.click(".feedback-dialog .base-dialog__footer .base-btn");
  await page.waitForTimeout(400);

  // 3.2 双按钮弹窗 ($confirm)
  await page.evaluate(() => {
    document.querySelector("#shell").__vue__.$confirm("是否确认执行此项操作？此操作不可撤销。");
  });
  await page.waitForSelector(".feedback-dialog", { state: "visible" });
  await page.waitForTimeout(400);

  const confirmBtns = await page.$$eval(".feedback-dialog .base-dialog__footer .base-btn", els => els.map(el => ({
    text: (el.innerText || "").trim(),
    fontSize: window.getComputedStyle(el).fontSize,
    height: window.getComputedStyle(el).height,
    minHeight: window.getComputedStyle(el).minHeight,
    padding: window.getComputedStyle(el).padding,
    borderRadius: window.getComputedStyle(el).borderRadius,
  })));
  console.log("双按钮弹窗 ($confirm) 按钮样式:", JSON.stringify(confirmBtns, null, 2));
  await page.screenshot({ path: `${OUT_DIR}/dialog-double-btn.png` });

  assert.equal(notifyBtn.fontSize, confirmBtns[0].fontSize, "单双按钮弹窗字体大小必须完全一致");
  assert.equal(notifyBtn.height, confirmBtns[0].height, "单双按钮弹窗高度必须完全一致");
  assert.equal(notifyBtn.minHeight, confirmBtns[0].minHeight, "单双按钮弹窗最小高度必须完全一致");
  assert.equal(notifyBtn.padding, confirmBtns[0].padding, "单双按钮弹窗内边距必须完全一致");
  assert.equal(notifyBtn.borderRadius, confirmBtns[0].borderRadius, "单双按钮弹窗圆角必须完全一致");
  console.log("✓ 全局弹窗单按钮与双按钮尺寸完全统一！");

  console.log("\n==========================================");
  console.log("4. 验证移动端响应式 (Viewport 375x667)");
  console.log("==========================================");
  await page.setViewportSize({ width: 375, height: 667 });
  await page.goto("http://localhost:5173/zh/workspace/projects/p1", { waitUntil: "networkidle" });
  await page.waitForTimeout(400);
  await page.screenshot({ path: `${OUT_DIR}/portal-pm-mobile-schedule.png` });

  // 移动端弹窗
  await page.evaluate(() => {
    document.querySelector("#shell").__vue__.$confirm("确认要在移动端执行操作吗？");
  });
  await page.waitForSelector(".feedback-dialog", { state: "visible" });
  await page.waitForTimeout(300);
  await page.screenshot({ path: `${OUT_DIR}/dialog-mobile.png` });
  await page.click(".feedback-dialog .base-dialog__footer .base-btn:last-child");
  await page.waitForTimeout(300);
  console.log("✓ 移动端响应式与弹窗截图完成！");

  await browser.close();
  console.log("\n>>> 全部验证通过！截图保存在:", OUT_DIR);
}

main();
