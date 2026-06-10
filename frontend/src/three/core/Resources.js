// 资源加载 —— name -> source 清单。
// 加载 perlin/paper/clouds 纹理 + 中国省界 GeoJSON；全部就绪后 trigger("ready")。
import * as THREE from "three";
import EventEmitter from "./EventEmitter.js";

const TEXTURES = {
  perlin: "/img/perlin-512.jpg",
  paper: "/img/paper-256.jpg",
  clouds: "/img/clouds.jpg",
};

const GEO_URL = "/geo/china-provinces.geojson";

export default class Resources extends EventEmitter {
  constructor() {
    super();
    this.items = { textures: {}, geo: null };
    this.toLoad = Object.keys(TEXTURES).length + 1;
    this.loaded = 0;
    this._load();
  }

  _load() {
    const loader = new THREE.TextureLoader();
    for (const [key, url] of Object.entries(TEXTURES)) {
      loader.load(
        url,
        (tex) => {
          tex.wrapS = THREE.RepeatWrapping;
          tex.wrapT = THREE.RepeatWrapping;
          this.items.textures[key] = tex;
          this._onItemLoaded();
        },
        undefined,
        () => this._onItemLoaded()
      );
    }

    fetch(GEO_URL)
      .then((r) => r.json())
      .then((geo) => {
        this.items.geo = geo;
        this._onItemLoaded();
      })
      .catch(() => this._onItemLoaded());
  }

  _onItemLoaded() {
    this.loaded += 1;
    if (this.loaded >= this.toLoad) this.trigger("ready");
  }
}
