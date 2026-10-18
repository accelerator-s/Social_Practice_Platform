// SVG 图标 path 数据集：手绘/线性风，统一 24x24 viewBox。
// 由 BaseIcon.vue 按 name 渲染；颜色用 currentColor 随主题。
// 每项：{ paths: [{d, fill?}], viewBox?, stroke? }
// 默认线性描边（stroke=currentColor, fill=none）；个别填充图标设 fill:"currentColor"。

export const ICONS = {
  // 亮/暗切换
  sun: {
    type: "stroke",
    paths: [
      { d: "M12 4V2M12 22v-2M4 12H2M22 12h-2M5.6 5.6 4.2 4.2M19.8 19.8l-1.4-1.4M18.4 5.6l1.4-1.4M4.2 19.8l1.4-1.4" },
      { d: "M12 8a4 4 0 1 0 0 8 4 4 0 0 0 0-8Z" },
    ],
  },
  moon: {
    type: "stroke",
    paths: [{ d: "M21 12.8A8.5 8.5 0 1 1 11.2 3a6.5 6.5 0 0 0 9.8 9.8Z" }],
  },
  // 菜单 / 关闭
  menu: {
    type: "stroke",
    paths: [{ d: "M3 6h18M3 12h18M3 18h18" }],
  },
  close: {
    type: "stroke",
    paths: [{ d: "M6 6l12 12M18 6 6 18" }],
  },
  // 箭头
  "arrow-left": {
    type: "stroke",
    paths: [{ d: "M19 12H5M11 6l-6 6 6 6" }],
  },
  "arrow-right": {
    type: "stroke",
    paths: [{ d: "M5 12h14M13 6l6 6-6 6" }],
  },
  // 编辑 / 修改
  edit: {
    type: "stroke",
    paths: [
      { d: "M4 20h4L19 9l-4-4L4 16v4Z" },
      { d: "M13.5 6.5l4 4M4 20h16" },
    ],
  },
  // 日历 / 排期
  calendar: {
    type: "stroke",
    paths: [
      { d: "M7 3v4M17 3v4M4 9h16" },
      { d: "M5 5h14a1 1 0 0 1 1 1v14H4V6a1 1 0 0 1 1-1Z" },
      { d: "M8 13h2M14 13h2M8 17h2M14 17h2" },
    ],
  },
  // 表单 / 报名
  clipboard: {
    type: "stroke",
    paths: [
      { d: "M9 4h6l1 2h3v15H5V6h3l1-2Z" },
      { d: "M9 4h6v4H9zM8 12h8M8 16h5" },
    ],
  },
  // 人数 / 名额
  "user-plus": {
    type: "stroke",
    paths: [
      { d: "M9 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7ZM3 20v-1a6 6 0 0 1 12 0v1" },
      { d: "M19 8v6M16 11h6" },
    ],
  },
  sliders: {
    type: "stroke",
    paths: [
      { d: "M3 7h4M11 7h10M3 17h10M17 17h4" },
      { d: "M7 4h4v6H7zM13 14h4v6h-4z" },
    ],
  },
  mail: {
    type: "stroke",
    paths: [
      { d: "M5 5h14a2 2 0 0 1 2 2v10a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V7a2 2 0 0 1 2-2Z" },
      { d: "m4 7 8 6 8-6" },
    ],
  },
  users: {
    type: "stroke",
    paths: [
      { d: "M9 11a3 3 0 1 0 0-6 3 3 0 0 0 0 6ZM3.5 20a5.5 5.5 0 0 1 11 0" },
      { d: "M16 11.5a2.5 2.5 0 1 0 0-5M15.5 15c2.7.2 5 2.1 5 5" },
    ],
  },
  // 分类：红色教育（旗帜）
  flag: {
    type: "stroke",
    paths: [{ d: "M5 21V4M5 4h11l-2 4 2 4H5" }],
  },
  // 分类：乡村支教（书本）
  book: {
    type: "stroke",
    paths: [
      { d: "M4 5a2 2 0 0 1 2-2h12v16H6a2 2 0 0 0-2 2V5Z" },
      { d: "M4 19a2 2 0 0 0 2 2h12" },
    ],
  },
  // 成果类型：图片
  image: {
    type: "stroke",
    paths: [
      { d: "M4 5h16v14H4z" },
      { d: "M8 11a2 2 0 1 0 0-4 2 2 0 0 0 0 4ZM4 17l5-5 4 4 3-3 4 4" },
    ],
  },
  // 成果类型：文章
  article: {
    type: "stroke",
    paths: [{ d: "M6 3h9l5 5v13H6zM15 3v5h5M9 13h7M9 17h7M9 9h3" }],
  },
  video: {
    type: "stroke",
    paths: [{ d: "M4 6h12v12H4zM16 10l4-2.5v9L16 14" }],
  },
  text: {
    type: "stroke",
    paths: [{ d: "M5 6h14M5 10h14M5 14h10M5 18h7" }],
  },
  upload: {
    type: "stroke",
    paths: [{ d: "M12 16V4M7 9l5-5 5 5M4 16v4h16v-4" }],
  },
  // 校验通过 / 成功
  check: {
    type: "stroke",
    paths: [{ d: "M5 12.5 10 17.5 19 6.5" }],
  },
  // 新增一项
  plus: {
    type: "stroke",
    paths: [{ d: "M12 5v14M5 12h14" }],
  },
  // 删除一项
  trash: {
    type: "stroke",
    paths: [
      { d: "M4 7h16M9 7V4h6v3" },
      { d: "M6 7l1 14h10l1-14" },
      { d: "M10 11v6M14 11v6" },
    ],
  },
  // 校验失败 / 警示
  alert: {
    type: "stroke",
    paths: [
      { d: "M12 3 22 20H2L12 3Z" },
      { d: "M12 10v4M12 17h.01" },
    ],
  },
  // 搜索
  search: {
    type: "stroke",
    paths: [
      { d: "M11 18a7 7 0 1 0 0-14 7 7 0 0 0 0 14Z" },
      { d: "M16 16l4 4" },
    ],
  },
  // 下拉指示
  "chevron-down": {
    type: "stroke",
    paths: [{ d: "M6 9l6 6 6-6" }],
  },
  // 单个用户 / 账户入口
  "user-circle": {
    type: "stroke",
    paths: [
      { d: "M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18Z" },
      { d: "M12 12a3 3 0 1 0 0-6 3 3 0 0 0 0 6Z" },
      { d: "M6.4 18.2a6 6 0 0 1 11.2 0" },
    ],
  },
  // 铃铛 / 通知
  bell: {
    type: "stroke",
    paths: [
      { d: "M6 9a6 6 0 0 1 12 0c0 5 2 6 2 6H4s2-1 2-6Z" },
      { d: "M10 19a2 2 0 0 0 4 0" },
    ],
  },
  // 语言切换：地球经纬线
  globe: {
    type: "stroke",
    paths: [
      { d: "M12 3a9 9 0 1 0 0 18 9 9 0 0 0 0-18Z" },
      { d: "M3 12h18" },
      { d: "M12 3c2.5 2.4 3.8 5.6 3.8 9s-1.3 6.6-3.8 9c-2.5-2.4-3.8-5.6-3.8-9s1.3-6.6 3.8-9Z" },
    ],
  },
  // Markdown 编辑器工具栏
  bold: {
    type: "stroke",
    paths: [
      { d: "M7 5h6a3.5 3.5 0 0 1 0 7H7V5Z" },
      { d: "M7 12h7a3.5 3.5 0 0 1 0 7H7v-7Z" },
    ],
  },
  italic: {
    type: "stroke",
    paths: [{ d: "M10 5h9M5 19h9M15 5l-6 14" }],
  },
  heading: {
    type: "stroke",
    paths: [{ d: "M6 5v14M18 5v14M6 12h12" }],
  },
  quote: {
    type: "stroke",
    paths: [
      { d: "M4 12.5h5V17H4v-4.5c0-2.8 1.2-4.8 3.4-6" },
      { d: "M14 12.5h5V17h-5v-4.5c0-2.8 1.2-4.8 3.4-6" },
    ],
  },
  "inline-code": {
    type: "stroke",
    paths: [{ d: "m9 8-4 4 4 4M15 8l4 4-4 4" }],
  },
  "code-block": {
    type: "stroke",
    paths: [
      { d: "M8 4H5v16h3M16 4h3v16h-3" },
      { d: "m11 10-1.6 2 1.6 2M13 10l1.6 2-1.6 2" },
    ],
  },
  "list-ul": {
    type: "stroke",
    paths: [{ d: "M4.5 6h.01M4.5 12h.01M4.5 18h.01M9 6h11M9 12h11M9 18h11" }],
  },
  "list-ol": {
    type: "stroke",
    paths: [
      { d: "M5.2 4.5v4M4.2 5.2l1-.7M3.9 8.5h2.6" },
      { d: "M4 13.6c0-1.2 2.6-1.4 2.6 0 0 1.3-2.6 1.7-2.6 3h2.8" },
      { d: "M9.5 6h10.5M9.5 12h10.5M9.5 18h10.5" },
    ],
  },
  link: {
    type: "stroke",
    paths: [
      { d: "M10 13.5a4.6 4.6 0 0 0 6.9.5l2.6-2.6a4.6 4.6 0 0 0-6.5-6.5l-1.5 1.5" },
      { d: "M14 10.5a4.6 4.6 0 0 0-6.9-.5l-2.6 2.6a4.6 4.6 0 0 0 6.5 6.5l1.5-1.5" },
    ],
  },
  // 预览
  eye: {
    type: "stroke",
    paths: [
      { d: "M2.5 12S6 6 12 6s9.5 6 9.5 6-3.5 6-9.5 6-9.5-6-9.5-6Z" },
      { d: "M12 14.6a2.6 2.6 0 1 0 0-5.2 2.6 2.6 0 0 0 0 5.2Z" },
    ],
  },
};
