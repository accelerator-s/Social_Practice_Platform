// 地图浮层数据装配：hover 小卡（hoverCard）与点击后的停靠面板（dockData）。
// 宿主组件（AppShell）需提供 data：hoverPreview、dockPanel、theme。
import {
  activityPlaceholderImage,
  hoverImageCandidates,
  isActivityPlaceholder as isActivityPlaceholderImage,
  projectImageCandidates,
  selectPreviewActivity,
} from "../../data/media.js";

export default {
  computed: {
    hoverCard() {
      if (!this.hoverPreview) return null;
      return this.buildHoverCard(this.hoverPreview);
    },
    dockData() {
      if (!this.dockPanel) return null;
      return this.buildDockData(this.dockPanel);
    },
  },
  methods: {
    // 管理员配置的地点图优先于活动图与项目图。
    hoverPreviewImageCandidates(project, activities = [], locationImage = "") {
      const activity = selectPreviewActivity(activities) || {};
      const candidates = [
        ...(locationImage ? [locationImage] : []),
        ...hoverImageCandidates(activity, this.theme),
        ...projectImageCandidates(project || {}, this.theme),
      ];
      const realImages = candidates.filter(
        (src) => !isActivityPlaceholderImage(src)
      );
      return [
        ...new Set([...realImages, activityPlaceholderImage(this.theme)]),
      ];
    },
    isPlaceholderImage(src) {
      return isActivityPlaceholderImage(src);
    },
    pointLocationImage(point, projectId) {
      const meta = point && point.metaByProjectId && point.metaByProjectId[projectId];
      return (meta && meta.image) || "";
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
    quotaLabel(activity = {}) {
      const capacity = Number(activity.capacity) || 0;
      const enrolled = Number(activity.enrolled) || 0;
      if (!capacity) return "名额待定";
      return `${enrolled}/${capacity} 已报名`;
    },
    cleanText(value, maxLength = 72) {
      const text = String(value || "")
        .replace(/<[^>]+>/g, "")
        .replace(/\s+/g, " ")
        .trim();
      if (text.length <= maxLength) return text;
      return `${text.slice(0, maxLength - 1)}…`;
    },
    buildHoverCard(preview) {
      const point = preview.point;
      const projects = preview.projects || [];
      if (projects.length === 1) {
        const project = projects[0];
        return {
          key: preview.key,
          mode: "single",
          title: project.name || "未命名项目",
          city: point.city || point.province || "",
          activityCount: preview.activityCount,
          image: preview.image,
        };
      }
      const names = projects.slice(0, 3).map((p) => p.name || "未命名项目");
      return {
        key: preview.key,
        mode: "multi",
        city: point.city || point.province || point.mapLabel,
        projectCount: projects.length,
        activityCount: preview.activityCount,
        names,
        moreCount: Math.max(0, projects.length - names.length),
      };
    },
    buildDockData(panel) {
      const point = panel.point;
      const projects = point.projects || [];
      const groups = panel.activitiesByProjectId || {};
      const activityCount = Object.values(groups).reduce(
        (sum, list) => sum + (Array.isArray(list) ? list.length : 0),
        0
      );
      const selectedProject =
        projects.find((p) => p.id === panel.selectedProjectId) || null;

      let selected = null;
      if (selectedProject) {
        const all = this.sortActivities(groups[selectedProject.id] || []);
        const activities = all.map((item) => ({
          id: item.id,
          title: item.title || "未命名活动",
          dateRange: this.formatDateRange(item),
          quotaLabel: this.quotaLabel(item),
        }));
        selected = {
          id: selectedProject.id,
          name: selectedProject.name || "未命名项目",
          summary: this.cleanText(selectedProject.summary, 76),
          cover:
            this.hoverPreviewImageCandidates(
              selectedProject,
              all,
              this.pointLocationImage(point, selectedProject.id)
            )[0] || "",
          hasRegistration: all.length > 0 && !!selectedProject.hasRegistration,
          activities,

        };
      }

      return {
        key: point.id,
        point: {
          city: point.city || point.province || "",
          province: point.province || "",
          mapLabel: point.mapLabel,
          address: point.address || "",
          projectCount: projects.length,
          activityCount,
        },
        projects: projects.map((p) => ({
          id: p.id,
          name: p.name || "未命名项目",
          active: p.id === panel.selectedProjectId,
        })),
        selected,
      };
    },
    setHoverPreview(payload) {
      if (!payload || !payload.point || !payload.screen) {
        this.hoverPreview = null;
        return;
      }
      const projects = payload.projects || [];
      const groups = payload.activitiesByProjectId || {};
      // 只有单项目形态展示缩略图，多项目形态是纯文字，不解析图片。
      let image = "";
      if (projects.length === 1) {
        image =
          this.hoverPreviewImageCandidates(
            projects[0],
            groups[projects[0].id] || [],
            this.pointLocationImage(payload.point, projects[0].id)
          )[0] || activityPlaceholderImage(this.theme);
      }

      this.hoverPreview = {
        key: payload.point.id,
        point: payload.point,
        projects,
        activitiesByProjectId: groups,
        activityCount: payload.activityCount || 0,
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
