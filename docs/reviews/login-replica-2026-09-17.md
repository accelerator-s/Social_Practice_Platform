# 登录页视觉复刻

登录页按会话中最后确认的暗黑图实现，保留右侧竖向卡片、山水夜景、标题、五个标签、四项介绍和底部题字。文字、图标、输入框和按钮由 Vue / CSS 渲染，背景图不包含表单或文字。卡片、输入框、标签、按钮使用纯色，没有 CSS 渐变。

新布局放在 `LoginScene.vue` 和 `login-scene.css`，现由登录、注册、邮箱验证、找回密码与设置新密码共用。现有主题偏好和系统主题仍生效，右上角可切换亮暗色；英文及窄屏也已适配。

## 对照

- [暗黑参考图](assets/login-replica/reference-dark.png)
- [暗黑实现截图](assets/login-replica/zh-dark-desktop.png)
- [亮色实现截图](assets/login-replica/zh-light-desktop.png)
- [手机端截图](assets/login-replica/zh-dark-mobile.png)

参考图为 1765 × 891，桌面检查视口为 1764 × 892。按相近画布校准了主要元素的位置与尺寸。背景由参考图移除界面元素后生成，局部山水细节有差异；标题和题字采用可嵌入字体近似原图字形。没有将此次实现认定为逐像素相同。

## 字体与素材

字体位于 `frontend/public/fonts/`。标题用 [Adobe Source Han Serif SC Heavy](https://github.com/adobe-fonts/source-han-serif)，题字用 [LXGW WenKai Light](https://github.com/lxgw/LxgwWenKai)。保留各自 OFL 许可，制作 WOFF2 子集并将内部名称改为 Login Serif / Login Hand，两份字体合计约 28.5 KB（已补齐注册和找回密码标题）；正文沿用已有 Noto Sans SC。来源和字符覆盖记录在 `LoginSerif-README.md`。

背景保存在 `frontend/public/img/login-landscape-dark.png` 与 `login-landscape-light.png`。两版已按用户要求，直接以最初上传的原图（本地文件 `ChatGPT_Image_2026年9月16日_09_14_09.png`）分别重新提取、生成，替换此前多轮编辑的背景。亮色输出为 1763 × 892，暗色为 1764 × 892；生成器未输出请求的 4K 尺寸，因此不标为 4K。主要改善树林、山脊、建筑和湖岸细节；没有修改或回退页面布局、字体、控件代码。截图和检查报告已更新，24 组检查及 unauth 构建再次通过。原认证页背景未覆盖。

## 验证

- `npm run build:unauth` 通过。
- `node scripts/inspect-login.mjs` 通过：中英文 × 亮暗色 × 6 种屏幕，共 24 组布局检查，无横向溢出、资源错误、运行时异常或控件渐变。
- 验证密码显隐、主题切换、语言切换及 returnTo 保留、注册与找回密码链接。
- 用模拟登录接口验证请求内容、错误展示、提交中禁用、防重复提交和失败后恢复。没有连接真实后端验证账号认证。
- 详见[检查记录](assets/login-replica/report.json)。脚本使用本地开发入口，运行前需启动 portal 与 unauth。
