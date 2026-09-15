// 数据层：类型定义与工厂/校验函数（社会实践平台）
//
// 这些结构既是前端 3D 地图 / 页面的数据契约，也是「管理面板 + 后端路由」
// 写入与返回的数据形状，后端按相同形状返回 JSON（见 api.js）。
//
// content 为 Markdown 原文，详情页经 shared/markdown/render.js 渲染。

/**
 * 项目地点。province 必须与 GeoJSON feature 的 properties.name 完全一致，
 * 以便 3D 引擎把地点 join 到对应省界几何上。
 * @typedef {Object} ProjectLocation
 * @property {string} province     省名，对齐 GeoJSON properties.name
 * @property {number} [adcode]     行政区划编码，更稳定的 join key（可选）
 * @property {string} [city]       市/州/盟名称
 * @property {number} [cityAdcode] 市级行政区划编码（可选）
 * @property {string} [address]    详细地址（同城多点用于区分）
 * @property {string} [image]      管理员配置的地点展示图（挑选或上传）
 * @property {[number,number]} centroid  [lng, lat]
 */

/**
 * 项目。一个项目可有多个地点，地图按坐标点聚合建针。
 * @typedef {Object} Location
 * @property {string} id           路由参数 + 后端主键
 * @property {string} name         中文名（地图标签 + 卡片标题）
 * @property {ProjectLocation[]} locations 项目地点列表（可为空，空则不在地图上建针）
 * @property {string} mapLabel     地图针上的短地名（取首地点，优先市，再省）
 * @property {number} category     分类编号（决定铅笔色组 + hover 联动）
 * @property {string} [pencilColor] 覆盖该地点的铅笔色（hex）
 * @property {string} [paperColor]  覆盖该地点的纸色（hex）
 * @property {number} [cameraRotationY] 点击后相机水平旋转（弧度）
 * @property {number} [cameraRotationX] 点击后相机俯仰（弧度）
 * @property {number} [cameraElevation] 点击后相机抬升
 * @property {boolean} hasResults       是否有成果库
 * @property {boolean} hasRegistration  是否开放活动报名
 * @property {string} summary           项目库卡片简介
 * @property {string} content           详情页正文（Markdown 原文）
 * @property {string} [cover]           封面图地址
 */

/**
 * 活动（报名）。
 * @typedef {Object} Activity
 * @property {string} id
 * @property {string} projectId         外键 -> Location.id（项目）
 * @property {string} title
 * @property {string} date              ISO 日期
 * @property {string} [endDate]
 * @property {string} place
 * @property {number[]} locationSeqs   绑定的项目地点下标，空数组表示未绑定（不上针）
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
 * @property {string} projectId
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

/**
 * 用默认值补全一个 Location，缺字段不会让 3D 引擎 / 页面崩溃。
 * @param {Partial<Location>} raw
 * @returns {Location}
 */
export function shortAdministrativeName(value = "") {
  const name = String(value || "").trim();
  if (!name) return "";
  return (
    name.replace(/(?:特别行政区|自治州|地区|市|盟|省|自治区)$/u, "") || name
  );
}

function normalizeProjectLocation(raw) {
  if (!raw || !Array.isArray(raw.centroid) || raw.centroid.length < 2) return null;
  const lng = Number(raw.centroid[0]);
  const lat = Number(raw.centroid[1]);
  if (!Number.isFinite(lng) || !Number.isFinite(lat)) return null;
  return {
    province: raw.province || "",
    adcode: raw.adcode,
    city: raw.city || "",
    cityAdcode: raw.cityAdcode,
    address: raw.address || "",
    image: raw.image || "",
    centroid: [lng, lat],
  };
}

/**
 * 地点列表摘要：首地点 + 其余地点数，供「等N地」文案。
 * @param {ProjectLocation[]} locations
 */
export function formatLocationSummary(locations = []) {
  const list = Array.isArray(locations) ? locations : [];
  const first = list[0];
  return {
    province: first ? first.province || "" : "",
    city: first ? first.city || "" : "",
    extraCount: Math.max(0, list.length - 1),
  };
}

/**
 * 「首地点省份 · 等N地」的展示行；translate 传组件的 $t。
 * @param {ProjectLocation[]} locations
 * @param {(key: string, params?: Object) => string} translate
 */
export function locationLineLabel(locations, translate) {
  const { province, city, extraCount } = formatLocationSummary(locations);
  const base = province || city;
  if (!base) return "";
  if (extraCount > 0) {
    return `${base} · ${translate("common.location.more", { count: extraCount })}`;
  }
  return base;
}

export function createLocation(raw = {}) {
  const locations = (Array.isArray(raw.locations) ? raw.locations : [])
    .map(normalizeProjectLocation)
    .filter(Boolean);
  const first = locations[0];
  const placeName = first ? first.city || first.province : "";
  return {
    id: raw.id || "",
    name: raw.name || "",
    locations,
    mapLabel: raw.mapLabel || shortAdministrativeName(placeName),
    category: typeof raw.category === "number" ? raw.category : 0,
    categoryName: typeof raw.categoryName === "string" ? raw.categoryName : "",
    pencilColor: raw.pencilColor,
    paperColor: raw.paperColor,
    cameraRotationY: raw.cameraRotationY ?? 0,
    cameraRotationX: raw.cameraRotationX ?? -0.2,
    cameraElevation: raw.cameraElevation ?? 0.08,
    hasResults: !!raw.hasResults,
    hasRegistration: !!raw.hasRegistration,
    memberRecruitmentEnabled: !!raw.memberRecruitmentEnabled,
    summary: raw.summary || "",
    content: typeof raw.content === "string" ? raw.content : "",
    cover: raw.cover,
  };
}

/**
 * @param {Partial<Activity>} raw
 * @returns {Activity}
 */
export function createActivity(raw = {}) {
  return {
    id: raw.id || "",
    projectId: raw.projectId || "",
    title: raw.title || "",
    date: raw.date || "",
    endDate: raw.endDate,
    place: raw.place || "",
    locationSeqs: Array.isArray(raw.locationSeqs)
      ? raw.locationSeqs
          .map((n) => Number(n))
          .filter((n) => Number.isInteger(n) && n >= 0)
      : [],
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
    projectId: raw.projectId || "",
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
