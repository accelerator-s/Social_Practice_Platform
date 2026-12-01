// hover 小卡定位：安全区（视口 − 顶栏 − 停靠面板/底部抽屉 − 边距）内，
// 默认放锚点（针顶标签）上方居中，放不下垂直翻转到下方，最后水平/垂直夹取。
export default {
  computed: {
    hoverPreviewStyle() {
      if (!this.hoverPreview || typeof window === "undefined") return {};
      const vw = window.innerWidth;
      const vh = window.innerHeight;
      const isMobile = vw <= 768;
      const margin = isMobile ? 14 : 24;
      const topLimit = isMobile ? 68 : 76;
      const offset = isMobile ? 6 : 9;
      const width = Math.min(
        Math.max(160, vw - margin * 2),
        isMobile ? 230 : 258
      );

      // 高度按形态确定性估算：多项目 = 头部 + 每行项目名；单项目 = 缩略图 + 标题区。
      const card = this.hoverCard || {};
      const height =
        card.mode === "multi"
          ? 88 + 22 * Math.min(3, (card.names || []).length)
          : 168;

      // 停靠面板打开时从安全区里扣掉：桌面扣右侧面板宽，移动端扣底部抽屉高。
      const dockOpen = !!this.dockPanel;
      const rightLimit =
        vw - margin - (dockOpen && !isMobile ? 352 + 16 : 0);
      const bottomLimit =
        vh - margin - (dockOpen && isMobile ? Math.min(vh * 0.5, 380) : 0);

      const box = this.hoverPreview.focusLabelBox;
      const pad = 14;
      const anchor = box
        ? { x: box.x, top: box.top - pad, bottom: box.bottom + pad }
        : {
            x: this.hoverPreview.x,
            top: this.hoverPreview.y - 30,
            bottom: this.hoverPreview.y + 30,
          };

      let top = anchor.top - height - offset;
      if (top < topLimit) top = anchor.bottom + offset;
      top = Math.min(
        Math.max(top, topLimit),
        Math.max(topLimit, bottomLimit - height)
      );
      const left = Math.min(
        Math.max(anchor.x - width / 2, margin),
        Math.max(margin, rightLimit - width)
      );

      return { left: `${left}px`, top: `${top}px`, width: `${width}px` };
    },
  },
};
