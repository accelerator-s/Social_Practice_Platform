<!-- 通用图表容器：只管 echarts 实例的生命周期，不含任何 option 知识。 -->
<template>
  <div class="chart-panel" :style="{ height }"></div>
</template>

<script>
import echarts from "./echarts.js";

export default {
  name: "ChartPanel",
  props: {
    option: { type: Object, required: true },
    height: { type: String, default: "16rem" },
  },
  watch: {
    option(value) {
      // 只替换数据系列，轮询时保留用户在图例中隐藏的项目。
      if (this._chart) this._chart.setOption(value, { replaceMerge: ["series"] });
    },
  },
  mounted() {
    // 实例挂非响应式属性，Vue 2 对 data 的深度侦测会拖垮 echarts。
    this._chart = echarts.init(this.$el);
    this._chart.setOption(this.option);
    this._onResize = () => {
      if (this._chart) this._chart.resize();
    };
    window.addEventListener("resize", this._onResize);
    if (typeof ResizeObserver !== "undefined") {
      this._observer = new ResizeObserver(this._onResize);
      this._observer.observe(this.$el);
    }
  },
  beforeDestroy() {
    window.removeEventListener("resize", this._onResize);
    if (this._observer) this._observer.disconnect();
    if (this._chart) this._chart.dispose();
    this._chart = null;
  },
};
</script>

<style scoped>
.chart-panel {
  width: 100%;
}
</style>
