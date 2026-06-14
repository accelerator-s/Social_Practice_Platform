export default {
  computed: {
    hoverPreviewStyle() {
      if (!this.hoverPreview || typeof window === "undefined") return {};
      const vw = window.innerWidth;
      const vh = window.innerHeight;
      const isMobile = vw <= 768;
      const margin = isMobile ? 14 : 24;
      const availableWidth = Math.max(160, vw - margin * 2);
      const width = Math.min(availableWidth, isMobile ? 230 : 258);
      const estimatedHeight = isMobile ? 174 : 196;
      const offset = isMobile ? 6 : 9;
      const topLimit = isMobile ? 68 : 76;
      const minLeft = margin;
      const maxLeft = vw - margin - width;
      const maxTop = vh - margin - estimatedHeight;
      const focusSafeRect = this.focusLabelSafeRect(20);
      const anchor = focusSafeRect || this.pointSafeRect(
        this.hoverPreview.x,
        this.hoverPreview.y,
        isMobile ? 44 : 56
      );
      const obstacles = this.previewObstacleRects(isMobile, vw, vh, 14);
      const candidates = this.hoverPreviewPositionCandidates(
        anchor,
        width,
        estimatedHeight,
        offset,
        isMobile,
        vw,
        vh,
        margin
      );
      const best = candidates
        .map((candidate) => {
          const left = this.clamp(candidate.left, minLeft, maxLeft);
          const top = this.clamp(candidate.top, topLimit, maxTop);
          const rect = {
            left,
            top,
            right: left + width,
            bottom: top + estimatedHeight,
          };
          const labelOverlap = focusSafeRect
            ? this.overlapArea(rect, focusSafeRect)
            : 0;
          const panelOverlap = obstacles.reduce(
            (sum, obstacle) => sum + this.overlapArea(rect, obstacle),
            0
          );
          const distance =
            Math.abs(left - candidate.left) +
            Math.abs(top - candidate.top);
          return {
            left,
            top,
            score:
              panelOverlap * 50000 +
              labelOverlap * 50000 +
              candidate.rank * 100000 +
              distance,
          };
        })
        .sort((a, b) => a.score - b.score)[0] || {
        left: this.clamp(anchor.x - width / 2, minLeft, maxLeft),
        top: this.clamp(anchor.top - estimatedHeight - offset, topLimit, maxTop),
      };

      return {
        left: `${best.left}px`,
        top: `${best.top}px`,
        width: `${width}px`,
      };
    },
  },
  methods: {
    clamp(value, min, max) {
      return Math.min(Math.max(value, min), Math.max(min, max));
    },
    focusLabelSafeRect(padding = 16) {
      const box = this.hoverPreview && this.hoverPreview.focusLabelBox;
      if (!box) return null;
      return {
        x: box.x,
        y: box.y,
        width: box.width + padding * 2,
        height: box.height + padding * 2,
        left: box.left - padding,
        top: box.top - padding,
        right: box.right + padding,
        bottom: box.bottom + padding,
      };
    },
    pointSafeRect(x, y, size = 48) {
      const half = size / 2;
      return {
        x,
        y,
        width: size,
        height: size,
        left: x - half,
        top: y - half,
        right: x + half,
        bottom: y + half,
      };
    },
    rectFromBounds(left, top, width, height) {
      return {
        left,
        top,
        width,
        height,
        right: left + width,
        bottom: top + height,
        x: left + width / 2,
        y: top + height / 2,
      };
    },
    inflateRect(rect, padding = 0) {
      return {
        left: rect.left - padding,
        top: rect.top - padding,
        right: rect.right + padding,
        bottom: rect.bottom + padding,
        width: rect.width + padding * 2,
        height: rect.height + padding * 2,
        x: rect.left + rect.width / 2,
        y: rect.top + rect.height / 2,
      };
    },
    overlapArea(a, b) {
      if (!a || !b) return 0;
      const width = Math.max(
        0,
        Math.min(a.right, b.right) - Math.max(a.left, b.left)
      );
      const height = Math.max(
        0,
        Math.min(a.bottom, b.bottom) - Math.max(a.top, b.top)
      );
      return width * height;
    },
    previewObstacleRects(isMobile, vw, vh, padding = 12) {
      return this.estimatedPanelRects(isMobile, vw, vh, padding);
    },
    estimatedPanelRects(isMobile, vw, vh, padding = 12) {
      if (isMobile) {
        const height = this.clamp(vh * 0.44, 250, 360);
        return [
          this.inflateRect(this.rectFromBounds(0, vh - height, vw, height), padding),
        ];
      }
      const rem = 16;
      const leftX = this.clamp(vw * 0.038, 1.2 * rem, 3.8 * rem);
      const leftW = this.clamp(vw * 0.16, 13.5 * rem, 18 * rem);
      const leftH = 300;
      const leftTop = vh * 0.44 - leftH * 0.35;
      const rightGap = this.clamp(vw * 0.04, 1.2 * rem, 4 * rem);
      const rightW = this.clamp(vw * 0.22, 19 * rem, 25 * rem);
      const rightX = vw - rightGap - rightW;
      const topTop = this.clamp(vh * 0.1, 5.6 * rem, 7.2 * rem);
      const middleTop = vh * 0.42;
      const bottomGap = this.clamp(vh * 0.06, 2 * rem, 4.4 * rem);
      const bottomH = 180;
      return [
        this.rectFromBounds(leftX, leftTop, leftW, leftH),
        this.rectFromBounds(rightX, topTop, rightW, 112),
        this.rectFromBounds(rightX, middleTop, rightW, 176),
        this.rectFromBounds(rightX, vh - bottomGap - bottomH, rightW, bottomH),
      ].map((rect) => this.inflateRect(rect, padding));
    },
    hoverPreviewPositionCandidates(
      anchor,
      width,
      height,
      offset,
      isMobile,
      vw,
      vh,
      margin
    ) {
      const aboveTop = anchor.top - height - offset;
      const sideTop = anchor.y - height / 2;
      const belowTop = anchor.bottom + offset;
      const centerLeft = anchor.x - width / 2;
      const candidates = [
        { left: centerLeft, top: aboveTop, rank: 0 },
        { left: anchor.left - width - offset, top: aboveTop, rank: 0.3 },
        { left: anchor.right + offset, top: aboveTop, rank: 0.35 },
      ];
      if (!isMobile) {
        candidates.push(
          { left: anchor.left - width - offset, top: sideTop, rank: 3 },
          { left: anchor.right + offset, top: sideTop, rank: 3.2 },
          { left: vw / 2 - width / 2, top: margin + 72, rank: 8 },
          { left: vw / 2 - width / 2, top: vh / 2 - height / 2, rank: 8.4 },
          { left: vw / 2 - width / 2, top: vh - margin - height, rank: 8.8 }
        );
      }
      candidates.push(
        { left: centerLeft, top: belowTop, rank: 5 },
        { left: anchor.left - width - offset, top: belowTop, rank: 5.25 },
        { left: anchor.right + offset, top: belowTop, rank: 5.35 }
      );
      return candidates;
    },
  },
};
