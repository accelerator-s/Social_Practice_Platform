// 数据层 —— 类型定义与工厂/校验函数（社会实践平台）
//
// 这些结构既是前端 3D 地图 / 页面的数据契约，也是「管理面板 + 后端路由」
// 写入与返回的数据形状，后端按相同形状返回 JSON（见 api.js）。
//
// content 块用于项目详情页富文本渲染。

/**
 * @typedef {Object} Block
 * @property {"block-paragraph"|"block-column"|"block-image"|"block-highlight"} type
 * @property {string} [text]     段落 / 高亮 / 列文本（可含 HTML）
 * @property {string} [heading]  block-column 的小标题（可含 HTML）
 * @property {string} [url]      block-image 的图片地址
 * @property {"left"|"right"|"full"} [layout]
 */

/**
 * 地点 / 项目。province 必须与 GeoJSON feature 的 properties.name 完全一致，
 * 以便 3D 引擎把地点 join 到对应省界几何上。
 * @typedef {Object} Location
 * @property {string} id           路由参数 + 后端主键
 * @property {string} name         中文名（地图标签 + 卡片标题）
 * @property {string} province     省名，对齐 GeoJSON properties.name
 * @property {number} [adcode]     行政区划编码，更稳定的 join key（可选）
 * @property {string} [city]       市/州/盟名称；同市多活动共用一个 Location
 * @property {number} [cityAdcode] 市级行政区划编码（可选）
 * @property {[number,number]} centroid  [lng, lat]，标签锚点 + 相机取景
 * @property {number} category     分类编号（决定铅笔色组 + hover 联动）
 * @property {string} [pencilColor] 覆盖该地点的铅笔色（hex）
 * @property {string} [paperColor]  覆盖该地点的纸色（hex）
 * @property {number} [cameraRotationY] 点击后相机水平旋转（弧度）
 * @property {number} [cameraRotationX] 点击后相机俯仰（弧度）
 * @property {number} [cameraElevation] 点击后相机抬升
 * @property {boolean} hasResults       是否有成果库
 * @property {boolean} hasRegistration  是否开放活动报名
 * @property {string} summary           项目库卡片简介
 * @property {Block[]} content          详情页内容块
 * @property {string} [cover]           封面图地址
 */

/**
 * 活动（报名）。
 * @typedef {Object} Activity
 * @property {string} id
 * @property {string} locationId        外键 -> Location.id
 * @property {string} title
 * @property {string} date              ISO 日期
 * @property {string} [endDate]
 * @property {string} place
 * @property {number} capacity
 * @property {number} enrolled
 * @property {"pending"|"approved"|null} registrationStatus 当前用户的有效报名状态
 * @property {string} [image]             活动预览图（地图 hover 优先使用）
 * @property {string} [imageUrl]          活动预览图别名
 * @property {string} [cover]             活动封面图别名
 * @property {string} [thumbnail]         活动缩略图别名
 * @property {string} [poster]            活动海报图别名
 * @property {string} [photo]             活动照片别名
 * @property {string} [picture]           活动图片别名
 * @property {string} [mediaUrl]          资源图片 URL 别名
 * @property {any} [media]                资源对象/数组，地图 hover 会自动提取图片
 * @property {any[]} [images]             图片资源列表
 * @property {any[]} [gallery]            图集资源列表
 * @property {any[]} [resources]          资源列表
 * @property {any[]} [assets]             资源列表
 * @property {string} description       可含 HTML
 * @property {RegisterField[]} registerFields
 */

/**
 * @typedef {Object} RegisterField
 * @property {string} key
 * @property {string} label
 * @property {"text"|"tel"|"email"|"textarea"|"number"} type
 * @property {boolean} required
 */

/**
 * 成果。
 * @typedef {Object} Result
 * @property {string} id
 * @property {string} locationId
 * @property {"image"|"video"|"article"} type
 * @property {string} title
 * @property {string} thumbnail
 * @property {string} url
 * @property {string} description
 * @property {string} originalFileName
 * @property {string} mediaType
 * @property {number} fileSize
 * @property {string} date
 */

const VALID_BLOCK_TYPES = [
  "block-paragraph",
  "block-column",
  "block-image",
  "block-highlight",
];

/**
 * 用默认值补全一个 Location，缺字段不会让 3D 引擎 / 页面崩溃。
 * @param {Partial<Location>} raw
 * @returns {Location}
 */
export function createLocation(raw = {}) {
  return {
    id: raw.id || "",
    name: raw.name || "",
    province: raw.province || "",
    adcode: raw.adcode,
    city: raw.city || raw.name || "",
    cityAdcode: raw.cityAdcode,
    centroid: Array.isArray(raw.centroid) ? raw.centroid : [104, 35],
    category: typeof raw.category === "number" ? raw.category : 0,
    pencilColor: raw.pencilColor,
    paperColor: raw.paperColor,
    cameraRotationY: raw.cameraRotationY ?? 0,
    cameraRotationX: raw.cameraRotationX ?? -0.2,
    cameraElevation: raw.cameraElevation ?? 0.08,
    hasResults: !!raw.hasResults,
    hasRegistration: !!raw.hasRegistration,
    memberRecruitmentEnabled: !!raw.memberRecruitmentEnabled,
    summary: raw.summary || "",
    content: Array.isArray(raw.content) ? raw.content.filter(isValidBlock) : [],
    cover: raw.cover,
  };
}

/** @param {any} b @returns {boolean} */
export function isValidBlock(b) {
  return !!b && VALID_BLOCK_TYPES.includes(b.type);
}

/**
 * @param {Partial<Activity>} raw
 * @returns {Activity}
 */
export function createActivity(raw = {}) {
  return {
    id: raw.id || "",
    locationId: raw.locationId || "",
    title: raw.title || "",
    date: raw.date || "",
    endDate: raw.endDate,
    place: raw.place || "",
    capacity: typeof raw.capacity === "number" ? raw.capacity : 0,
    enrolled: typeof raw.enrolled === "number" ? raw.enrolled : 0,
    registrationStatus: raw.registrationStatus || null,
    image: raw.image || "",
    imageUrl: raw.imageUrl || "",
    cover: raw.cover || "",
    thumbnail: raw.thumbnail || "",
    poster: raw.poster || "",
    photo: raw.photo || "",
    picture: raw.picture || "",
    mediaUrl: raw.mediaUrl || "",
    media: raw.media,
    images: Array.isArray(raw.images) ? raw.images : raw.images ? [raw.images] : [],
    gallery: Array.isArray(raw.gallery) ? raw.gallery : raw.gallery ? [raw.gallery] : [],
    resources: Array.isArray(raw.resources)
      ? raw.resources
      : raw.resources
        ? [raw.resources]
        : [],
    assets: Array.isArray(raw.assets) ? raw.assets : raw.assets ? [raw.assets] : [],
    description: raw.description || "",
    registerFields:
      Array.isArray(raw.registerFields) && raw.registerFields.length
        ? raw.registerFields
        : DEFAULT_REGISTER_FIELDS(),
  };
}

/** 报名表默认字段：姓名 / 学号 / 联系方式 / 备注 */
export function DEFAULT_REGISTER_FIELDS() {
  return [
    { key: "name", label: "姓名", type: "text", required: true },
    { key: "studentId", label: "学号", type: "text", required: true },
    { key: "contact", label: "联系方式", type: "tel", required: true },
    { key: "note", label: "备注", type: "textarea", required: false },
  ];
}

/**
 * @param {Partial<Result>} raw
 * @returns {Result}
 */
export function createResult(raw = {}) {
  return {
    id: raw.id || "",
    locationId: raw.locationId || "",
    type: raw.type || "image",
    title: raw.title || "",
    thumbnail: raw.thumbnail || "",
    url: raw.url || "",
    description: raw.description || "",
    originalFileName: raw.originalFileName || "",
    mediaType: raw.mediaType || "",
    fileSize: typeof raw.fileSize === "number" ? raw.fileSize : 0,
    date: raw.date || "",
  };
}
