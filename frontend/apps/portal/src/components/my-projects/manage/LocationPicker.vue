<!-- 项目地点选择：高德 JSAPI 搜索 + 点选，回传 centroid[lng,lat] 与全称省份。
     安全密钥不落前端，加载前把 serviceHost 指向后端 /_AMapService 代理，走代理方式。 -->
<template>
  <div class="picker">
    <div v-if="!hasKey" class="picker__fallback">
      {{ $t("portal.myProjectEdit.noAmapKey") }}
    </div>

    <template v-else>
      <div class="picker__search-row">
        <input
          :id="inputId"
          v-model="keyword"
          class="picker__search"
          type="text"
          :placeholder="$t('portal.myProjectEdit.searchPlaceholder')"
          @keydown.enter.prevent="searchKeyword"
        />
        <button
          type="button"
          class="picker__search-button"
          :disabled="searching"
          @click="searchKeyword"
        >
          {{ searching ? $t("portal.myProjectEdit.searching") : $t("portal.myProjectEdit.search") }}
        </button>
      </div>
      <div :id="mapId" ref="map" class="picker__map"></div>
      <p v-if="error" class="picker__err">{{ error }}</p>
      <p class="picker__hint">
        {{ current ? selectedText : $t("portal.myProjectEdit.noLocation") }}
      </p>
    </template>
  </div>
</template>

<script>
import AMapLoader from "@amap/amap-jsapi-loader";

const AMAP_KEY = import.meta.env.VITE_AMAP_KEY || "";

export default {
  name: "LocationPicker",
  props: {
    centroid: { type: Array, default: null },
    province: { type: String, default: "" },
  },
  data() {
    return {
      keyword: "",
      error: "",
      searching: false,
      autoComplete: null,
      placeSearch: null,
      current: this.centroid && this.centroid.length === 2
        ? { lng: this.centroid[0], lat: this.centroid[1], province: this.province }
        : null,
    };
  },
  computed: {
    hasKey() {
      return !!AMAP_KEY;
    },
    inputId() {
      return `amap-search-${this._uid}`;
    },
    mapId() {
      return `amap-map-${this._uid}`;
    },
    selectedText() {
      if (!this.current) return "";
      return this.$t("portal.myProjectEdit.selectedLocation", {
        province: this.current.province || "—",
        lng: this.current.lng.toFixed(4),
        lat: this.current.lat.toFixed(4),
      });
    },
  },
  mounted() {
    if (this.hasKey) this.initMap();
  },
  beforeDestroy() {
    if (this.autoComplete && typeof this.autoComplete.destroy === "function") {
      this.autoComplete.destroy();
    }
    if (this.placeSearch && typeof this.placeSearch.clear === "function") {
      this.placeSearch.clear();
    }
    if (this.map) {
      this.map.destroy();
      this.map = null;
    }
    this.autoComplete = null;
    this.placeSearch = null;
  },
  methods: {
    async initMap() {
      // JSAPI 安全模式要求代理以 _AMapService 作为一级路由，否则 SDK 会告警且部分服务不走代理。
      window._AMapSecurityConfig = { serviceHost: `${window.location.origin}/_AMapService` };
      try {
        const AMap = await AMapLoader.load({
          key: AMAP_KEY,
          version: "2.0",
          plugins: ["AMap.AutoComplete", "AMap.PlaceSearch", "AMap.Geocoder"],
        });
        this.AMap = AMap;
        const center = this.current ? [this.current.lng, this.current.lat] : [105, 35];
        this.map = new AMap.Map(this.$refs.map, {
          zoom: this.current ? 11 : 4,
          center,
        });
        this.geocoder = new AMap.Geocoder();
        this.map.on("click", (e) => this.locate(e.lnglat.getLng(), e.lnglat.getLat()));
        if (this.current) this.placeMarker(this.current.lng, this.current.lat);
        this.setupSearch(AMap);
      } catch (e) {
        this.error = this.$t("portal.myProjectEdit.mapLoadFailed");
      }
    },
    setupSearch(AMap) {
      this.autoComplete = new AMap.AutoComplete({ input: this.inputId });
      this.placeSearch = new AMap.PlaceSearch({ map: null });
      this.autoComplete.on("select", (e) => {
        this.selectPlace(e.poi || {});
      });
    },
    selectPlace(poi) {
      if (!poi || !this.placeSearch) return;
      this.error = "";
      if (poi.name) this.keyword = poi.name;
      if (poi.location) {
        this.locate(poi.location.lng, poi.location.lat);
        return;
      }
      if (poi.name) this.searchPlace(poi.name);
    },
    searchKeyword() {
      const keyword = this.keyword.trim();
      if (!keyword || !this.placeSearch || this.searching) return;
      this.searchPlace(keyword);
    },
    searchPlace(keyword) {
      this.error = "";
      this.searching = true;
      this.placeSearch.search(keyword, (status, result) => {
        this.searching = false;
        if (result && result.info && result.info !== "OK") {
          this.error = this.$t("portal.myProjectEdit.searchServiceFailed");
          return;
        }
        const pois = result && result.poiList && result.poiList.pois;
        const first = status === "complete" && Array.isArray(pois)
          ? pois.find((poi) => poi && poi.location)
          : null;
        if (first) {
          this.selectPlace(first);
        } else {
          this.error = this.$t("portal.myProjectEdit.noSearchResult");
        }
      });
    },
    placeMarker(lng, lat) {
      if (!this.map) return;
      if (this.marker) {
        this.marker.setPosition([lng, lat]);
      } else {
        this.marker = new this.AMap.Marker({ position: [lng, lat], draggable: true, map: this.map });
        this.marker.on("dragend", (e) => this.locate(e.lnglat.getLng(), e.lnglat.getLat()));
      }
    },
    locate(lng, lat) {
      this.map.setZoomAndCenter(11, [lng, lat]);
      this.placeMarker(lng, lat);
      this.geocoder.getAddress([lng, lat], (status, result) => {
        const comp = status === "complete" && result.regeocode && result.regeocode.addressComponent;
        const province = comp ? comp.province : "";
        const address = status === "complete" ? result.regeocode.formattedAddress : "";
        // 逆地理返回区县级 adcode，前两位补零得省码、前四位补零得市码。
        const rawAdcode = comp && comp.adcode ? String(comp.adcode) : "";
        const adcode = rawAdcode.length === 6 ? Number(rawAdcode.slice(0, 2) + "0000") : null;
        const cityAdcode = rawAdcode.length === 6 ? Number(rawAdcode.slice(0, 4) + "00") : null;
        // 直辖市时 comp.city 为空数组，回退用省份名。
        const city = comp && typeof comp.city === "string" && comp.city ? comp.city : province;
        this.current = { lng, lat, province };
        this.$emit("change", { centroid: [lng, lat], province, address, adcode, city, cityAdcode });
      });
    },
  },
};
</script>

<style scoped>
.picker__search-row {
  display: flex;
  align-items: stretch;
  gap: 0.8rem;
  margin-bottom: 0.6rem;
}
.picker__search {
  font-family: inherit;
  font-size: 16px;
  flex: 1 1 auto;
  min-width: 0;
  padding: 0.6rem 0.8rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  background: var(--surface);
  color: var(--ink);
}
.picker__search:focus {
  outline: none;
  border-color: var(--pencil);
}
.picker__search-button {
  flex: 0 0 auto;
  min-width: 4.4rem;
  padding: 0.45rem 0.9rem;
  border: 1px solid var(--pencil);
  border-radius: var(--radius-sm);
  background: var(--pencil);
  color: var(--on-accent);
  font: inherit;
  font-size: 0.9rem;
  cursor: pointer;
  transition: opacity 0.2s, transform 0.2s;
}
.picker__search-button:hover:not(:disabled) {
  opacity: 0.86;
  transform: translateY(-1px);
}
.picker__search-button:active:not(:disabled) {
  transform: translateY(1px);
}
.picker__search-button:disabled {
  cursor: wait;
  opacity: 0.55;
}
.picker__map {
  width: 100%;
  height: 18rem;
  border: 1px solid var(--border);
  border-radius: var(--radius-sm);
  overflow: hidden;
  /* 高德把 amap-container 挂在本元素上，注入的版权/控件是浅底，
     暗色主题的浅色文字继承进去会看不清，固定为深灰。 */
  color: #333;
}
.picker__fallback {
  padding: 1rem;
  border: 1px dashed var(--border);
  border-radius: var(--radius-sm);
  font-size: 0.85rem;
  opacity: 0.7;
}
.picker__hint {
  margin-top: 0.5rem;
  font-size: 0.82rem;
  opacity: 0.7;
}
.picker__err {
  margin-top: 0.5rem;
  font-size: 0.82rem;
  color: var(--danger);
}
@media (max-width: 30rem) {
  .picker__search-row {
    flex-direction: column;
  }
  .picker__search-button {
    width: 100%;
  }
}
</style>
