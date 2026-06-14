import {
  activityPlaceholderImage,
  hoverImageCandidates,
  isActivityPlaceholder as isActivityPlaceholderImage,
} from "../../data/media.js";

export default {
  computed: {
    hoverDossier() {
      if (!this.hoverPreview) return null;
      return this.buildHoverDossier(this.hoverPreview);
    },
  },
  methods: {
    hoverPreviewImageCandidates(payload) {
      const activity = payload.activity || {};
      return hoverImageCandidates(activity, this.theme);
    },
    resolveHoverPreviewImage(payload) {
      return (
        this.hoverPreviewImageCandidates(payload)[0] ||
        activityPlaceholderImage(this.theme)
      );
    },
    isPlaceholderImage(src) {
      return isActivityPlaceholderImage(src);
    },
    activityDateValue(activity) {
      const value = Date.parse(activity && activity.date);
      return Number.isFinite(value) ? value : Number.POSITIVE_INFINITY;
    },
    sortActivities(activities = []) {
      return activities
        .filter(Boolean)
        .slice()
        .sort((a, b) => {
          const dateDiff = this.activityDateValue(a) - this.activityDateValue(b);
          if (dateDiff !== 0) return dateDiff;
          return String(a.title || "").localeCompare(String(b.title || ""), "zh-CN");
        });
    },
    formatDateShort(value) {
      if (!value) return "待定";
      const date = new Date(value);
      if (Number.isNaN(date.getTime())) return "待定";
      return `${date.getMonth() + 1}.${date.getDate()}`;
    },
    formatDateRange(activity = {}) {
      const start = this.formatDateShort(activity.date);
      const end = activity.endDate ? this.formatDateShort(activity.endDate) : "";
      if (!end || end === start) return start;
      return `${start}-${end}`;
    },
    remainingSeats(activity = {}) {
      const capacity = Number(activity.capacity) || 0;
      const enrolled = Number(activity.enrolled) || 0;
      if (!capacity) return null;
      return Math.max(capacity - enrolled, 0);
    },
    quotaLabel(activity = {}) {
      const capacity = Number(activity.capacity) || 0;
      const enrolled = Number(activity.enrolled) || 0;
      if (!capacity) return "名额待定";
      return `${enrolled}/${capacity} 已报名`;
    },
    remainingLabel(activity = {}) {
      const remaining = this.remainingSeats(activity);
      if (remaining == null) return "待定";
      return remaining > 0 ? `余 ${remaining}` : "已满";
    },
    cleanText(value, maxLength = 72) {
      const text = String(value || "")
        .replace(/<[^>]+>/g, "")
        .replace(/\s+/g, " ")
        .trim();
      if (text.length <= maxLength) return text;
      return `${text.slice(0, maxLength - 1)}…`;
    },
    registerFieldLabels(activity = {}) {
      const fields = Array.isArray(activity.registerFields)
        ? activity.registerFields
        : [];
      const labels = fields
        .filter((field) => field && field.label)
        .slice(0, 4)
        .map((field) => `${field.label}${field.required ? "*" : ""}`);
      return labels.length ? labels : ["姓名*", "学号*", "联系方式*"];
    },
    categoryIcon(location = {}) {
      if (location.category === 1) return "book";
      if (location.category === 2) return "leaf";
      return "flag";
    },
    buildHoverDossier(preview) {
      const location = preview.location || {};
      const activity = preview.activity || {};
      const activities = this.sortActivities(
        preview.activities && preview.activities.length
          ? preview.activities
          : [activity]
      );
      const capacityTotal = activities.reduce(
        (sum, item) => sum + (Number(item.capacity) || 0),
        0
      );
      const enrolledTotal = activities.reduce(
        (sum, item) => sum + (Number(item.enrolled) || 0),
        0
      );
      const remainingTotal = capacityTotal
        ? Math.max(capacityTotal - enrolledTotal, 0)
        : "—";
      const schedule = activities.slice(0, 4).map((item) => ({
        id: item.id,
        title: item.title || "未命名活动",
        dateRange: this.formatDateRange(item),
        remainingLabel: this.remainingLabel(item),
        active: item.id === activity.id,
      }));
      const locationMeta = [location.province, location.city]
        .filter((value, index, arr) => value && arr.indexOf(value) === index)
        .join(" · ");

      return {
        key: preview.key,
        locationName: location.name || "实践地点",
        locationMeta,
        locationSummary: this.cleanText(location.summary, 64),
        activityCount: activities.length || preview.activityCount || 1,
        remainingTotal,
        hiddenActivityCount: Math.max(activities.length - schedule.length, 0),
        schedule,
        categoryIcon: this.categoryIcon(location),
        active: {
          dateRange: this.formatDateRange(activity),
          place: activity.place || locationMeta || "地点待定",
          quota: this.quotaLabel(activity),
          fields: this.registerFieldLabels(activity),
          description: this.cleanText(activity.description, 76),
        },
      };
    },
    setHoverPreview(payload) {
      if (!payload || !payload.activity || !payload.location || !payload.screen) {
        this.hoverPreview = null;
        return;
      }
      const key = `${payload.location.id}:${payload.activity.id}`;
      const image = this.resolveHoverPreviewImage(payload);

      this.hoverPreview = {
        key,
        location: payload.location,
        activity: payload.activity,
        activities: this.sortActivities(payload.activities || [payload.activity]),
        hasMoreActivities: payload.hasMoreActivities,
        activityCount: payload.activityCount,
        image,
        focusLabelBox: payload.focusLabelBox,
        x: payload.screen.x,
        y: payload.screen.y,
      };
    },
    onHoverPreviewImageError() {
      if (!this.hoverPreview || !this.hoverPreview.image) return;
      if (isActivityPlaceholderImage(this.hoverPreview.image)) return;
      this.hoverPreview = {
        ...this.hoverPreview,
        image: activityPlaceholderImage(this.theme),
      };
    },
  },
};
