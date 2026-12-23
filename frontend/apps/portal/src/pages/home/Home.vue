<template>
  <div
    class="home page-layer-inner"
    :class="{ leaving: leaving, unlocked: unlocked, 'map-only': mapOnly }"
    ref="home"
  >
    <div class="home-veil" ref="veil" aria-hidden="true"></div>
    <div class="hero" ref="hero" :inert="mapOnly || leaving ? '' : null" :aria-hidden="mapOnly || leaving ? 'true' : null">
      <p class="eyebrow">{{ $t("ui.home.eyebrow") }}</p>
      <h1 class="title" :class="{ 'title--latin': isLatinTitle }" :aria-label="homeTitle">
        <template v-if="titleParts.length > 1">
          <span class="title-line title-line--lead" aria-hidden="true">
            {{ titleParts[0] }}<span class="title-dot">·</span>
          </span>
          <span class="title-line" aria-hidden="true">{{ titleParts[1] }}</span>
        </template>
        <span v-else class="title-line">{{ homeTitle }}</span>
      </h1>
      <p class="subtitle">{{ $t("ui.home.subtitle") }}</p>
      <button class="enter-cta" type="button" @click="enterMap">
        {{ $t("ui.home.enter") }}
      </button>
    </div>
    <p class="hint" ref="hint">{{ $t("ui.home.hint") }}</p>
  </div>
</template>

<script>
import gsap from "gsap";

function wantsMapOnly(route) {
  return !!(route && route.query && route.query.map === "1");
}

export default {
  name: "Home",
  data() {
    const mapOnly = wantsMapOnly(this.$route);
    return {
      leaving: false,
      navigating: false,
      unlocked: mapOnly,
      mapOnly,
    };
  },
  computed: {
    homeTitle() {
      return String(this.$t("ui.home.title"));
    },
    titleParts() {
      const parts = this.homeTitle.split("·");
      if (parts.length < 2) return [this.homeTitle];
      return [parts[0], parts.slice(1).join("·")];
    },
    // 拉丁标题（英文）比中文长得多，单行大字会溢出，需换行并缩字号。
    isLatinTitle() {
      return !/[\u4e00-\u9fff]/.test(this.homeTitle);
    },
  },
  mounted() {
    if (this.mapOnly) {
      this.showMapOnly();
      return;
    }
    this.playIntro();
  },
  beforeDestroy() {
    this._intro?.kill();
  },
  watch: {
    $route(to) {
      this.mapOnly = wantsMapOnly(to);
      if (this.mapOnly) {
        this.unlocked = true;
        this.$nextTick(this.showMapOnly);
      }
    },
  },
  methods: {
    showMapOnly() {
      this._intro?.kill();
      const home = this.$refs.home;
      const veil = this.$refs.veil;
      const hero = this.$refs.hero;
      const hint = this.$refs.hint;
      if (home) {
        gsap.set(home, {
          "--home-blur": "0px",
          "--veil-opacity": 0,
        });
      }
      if (veil) gsap.set(veil, { opacity: 0 });
      if (hero) {
        gsap.set(hero, {
          opacity: 0,
          y: -56,
          scale: 0.88,
          filter: "blur(10px)",
        });
      }
      if (hint) gsap.set(hint, { opacity: 0, y: 0 });
    },
    playIntro() {
      const home = this.$refs.home;
      const veil = this.$refs.veil;
      const hero = this.$refs.hero;
      const hint = this.$refs.hint;
      if (!home || !hero || !veil) return;

      gsap.set(home, {
        "--home-blur": "7px",
        "--veil-opacity": 0.24,
      });
      gsap.set(veil, { opacity: 0.001, force3D: true });
      gsap.set(hero, { opacity: 0, y: 34, scale: 0.94 });
      if (hint) gsap.set(hint, { opacity: 0, y: 10 });

      requestAnimationFrame(() => {
        requestAnimationFrame(() => {
          if (this.leaving || this.mapOnly || !this.$refs.home) return;
          this._intro = gsap.timeline({
            defaults: { ease: "power3.out" },
            onComplete: () => this.$emit("home-intro-ready"),
          });
          this._intro.to(veil, {
            opacity: 1,
            duration: 1.35,
          })
            .to(
              hero,
              {
                opacity: 1,
                y: 0,
                scale: 1,
                duration: 1.05,
              },
              0.16
            )
            .to(
              hint,
              {
                opacity: 0.62,
                y: 0,
                duration: 0.55,
              },
              0.84
            );
        });
      });
    },
    enterMap() {
      if (this.navigating) return;
      // 提前进入地图时，停止仍在淡入的标题和遮罩。
      this._intro?.kill();
      this.navigating = true;
      this.leaving = true;
      const home = this.$refs.home;
      const veil = this.$refs.veil;
      const hero = this.$refs.hero;
      const hint = this.$refs.hint;
      const tl = gsap.timeline({
        defaults: { ease: "power3.inOut" },
        onComplete: () => {
          this.unlocked = true;
          this.$emit("enter-map");
        },
      });
      tl.to(hero, {
        opacity: 0,
        y: -56,
        scale: 0.88,
        filter: "blur(10px)",
        duration: 0.56,
      })
        .to(
          veil,
          {
            opacity: 0,
            duration: 0.5,
          },
          0.08
        )
        .to(
          home,
          {
            "--home-blur": "0px",
            "--veil-opacity": 0,
            duration: 0.5,
          },
          0.08
        )
        .to(
          hint,
          {
            opacity: 0,
            y: -4,
            duration: 0.3,
          },
          0.14
        );
    },
  },
};
</script>

<style scoped>
.home {
  --home-blur: 10px;
  --veil-opacity: 0.38;
  --atlas-line-opacity: 0.22;
  --atlas-route-opacity: 0.18;
  position: relative;
  width: 100%;
  height: 100%;
  pointer-events: auto;
}
.home-veil {
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: auto;
  opacity: 0;
  will-change: opacity, transform;
  transform: translateZ(0);
  backface-visibility: hidden;
  backdrop-filter: blur(var(--home-blur));
  -webkit-backdrop-filter: blur(var(--home-blur));
  background:
    radial-gradient(circle at 18% 22%, rgba(0, 123, 35, 0.12), transparent 24%),
    radial-gradient(circle at 76% 68%, rgba(115, 184, 92, 0.11), transparent 28%),
    linear-gradient(rgba(0, 123, 35, var(--atlas-line-opacity)) 1px, transparent 1px),
    linear-gradient(90deg, rgba(0, 123, 35, var(--atlas-line-opacity)) 1px, transparent 1px),
    repeating-linear-gradient(115deg, transparent 0 3.7rem, rgba(76, 151, 85, var(--atlas-route-opacity)) 3.76rem 3.84rem, transparent 3.95rem 7.4rem),
    radial-gradient(rgba(23, 51, 33, 0.07) 1px, transparent 1px),
    rgba(241, 245, 232, var(--veil-opacity));
  background-size:
    100% 100%,
    100% 100%,
    7.5rem 7.5rem,
    7.5rem 7.5rem,
    100% 100%,
    0.58rem 0.58rem,
    100% 100%;
  mask-image: radial-gradient(ellipse at center, #000 0%, #000 58%, transparent 100%);
  box-shadow:
    0 1.4rem 3rem rgba(0, 123, 35, 0.1),
    inset 0 -1px 0 rgba(0, 123, 35, 0.24);
  transition: background-color 0.2s;
  contain: paint;
}
:root[data-theme="dark"] .home-veil {
  background:
    radial-gradient(circle at 18% 22%, rgba(126, 189, 106, 0.16), transparent 24%),
    radial-gradient(circle at 76% 68%, rgba(76, 151, 85, 0.12), transparent 28%),
    linear-gradient(rgba(126, 189, 106, 0.15) 1px, transparent 1px),
    linear-gradient(90deg, rgba(126, 189, 106, 0.15) 1px, transparent 1px),
    repeating-linear-gradient(115deg, transparent 0 3.7rem, rgba(115, 184, 92, 0.14) 3.76rem 3.84rem, transparent 3.95rem 7.4rem),
    radial-gradient(rgba(233, 243, 223, 0.07) 1px, transparent 1px),
    rgba(17, 26, 19, var(--veil-opacity));
}
.hero {
  position: absolute;
  z-index: 1;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 5rem 1.4rem 4rem;
  text-align: center;
  transform-origin: center;
  will-change: transform, opacity, filter;
}
.eyebrow {
  margin-bottom: 1.6rem;
  font-size: clamp(0.74rem, 1.05vw, 1rem);
  line-height: 1.2;
  letter-spacing: 0.42em;
  color: var(--pencil);
  opacity: 0.86;
  text-transform: uppercase;
  white-space: nowrap;
}
.title {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 0.02em;
  width: min(90vw, 86rem);
  font-family: "AaLaoFuZi", "Songti SC", serif;
  font-weight: 400;
  font-synthesis: none;
  font-size: clamp(4.8rem, 9.2vw, 10.6rem);
  line-height: 0.9;
  letter-spacing: 0;
  color: var(--ink);
  text-shadow: 0 0.08em 0.35em var(--shadow);
  word-break: keep-all;
  text-wrap: balance;
}
.title-line {
  display: inline-block;
  white-space: nowrap;
}
.title--latin {
  flex-wrap: wrap;
  font-size: clamp(3.2rem, 6.4vw, 6.6rem);
  line-height: 1;
}
.title--latin .title-line {
  white-space: normal;
}
.title-dot {
  display: inline-block;
  margin: 0 -0.04em 0 0.02em;
}
.subtitle {
  width: 100%;
  max-width: 40rem;
  margin: 1.2rem auto 0;
  font-size: clamp(1.1rem, 1.65vw, 1.46rem);
  line-height: 1.55;
  font-weight: 700;
  letter-spacing: 0.04em;
  opacity: 0.84;
  color: var(--ink);
  word-break: normal;
  overflow-wrap: anywhere;
  text-wrap: balance;
}
.enter-cta {
  pointer-events: auto;
  display: inline-block;
  margin-top: 2.15rem;
  padding: 0.76rem 2.35rem;
  border: 1px solid var(--pencil);
  background: color-mix(in srgb, var(--surface) 72%, transparent);
  color: var(--pencil);
  border-radius: 999px;
  letter-spacing: 0.16em;
  font-size: 0.92rem;
  white-space: nowrap;
  transition: background 0.24s, color 0.24s, transform 0.24s, box-shadow 0.24s;
}
.enter-cta:hover {
  background: var(--pencil);
  color: var(--on-accent);
  transform: translateY(-2px);
  box-shadow: 0 0.8rem 2rem var(--shadow);
}
.enter-cta:active {
  transform: translateY(0) scale(0.98);
}
.hint {
  position: absolute;
  z-index: 1;
  bottom: 3.2%;
  left: 50%;
  transform: translateX(-50%);
  font-size: 0.72rem;
  letter-spacing: 0.08em;
  color: var(--ink);
  opacity: 0.62;
  white-space: nowrap;
}
.home.unlocked {
  pointer-events: none;
}
.home.unlocked .home-veil,
.home.unlocked .hero,
.home.unlocked .hint {
  pointer-events: none;
  visibility: hidden;
  opacity: 0;
}
.home.leaving .enter-cta {
  pointer-events: none;
}

@media (max-width: 48rem) {
  /* 移动端 GPU 较弱：缩小遮罩模糊半径，降低全屏 backdrop-filter 合成开销，
     仍由 --home-blur 驱动入场/进入地图的模糊收敛动画。 */
  .home-veil {
    backdrop-filter: blur(calc(var(--home-blur) * 0.6));
    -webkit-backdrop-filter: blur(calc(var(--home-blur) * 0.6));
  }
  .hero {
    padding: 4.8rem 1rem 3.8rem;
  }
  .eyebrow {
    margin-bottom: 1.15rem;
    font-size: clamp(0.58rem, 2.5vw, 0.78rem);
    letter-spacing: 0.28em;
  }
  .title {
    flex-direction: column;
    gap: 0.05em;
    font-size: clamp(2.55rem, 13.2vw, 4.65rem);
    line-height: 0.94;
  }
  .subtitle {
    max-width: 19rem;
    margin-top: 1rem;
    font-size: clamp(0.96rem, 3.7vw, 1.12rem);
    line-height: 1.55;
    letter-spacing: 0.02em;
  }
  .enter-cta {
    margin-top: 1.45rem;
    padding: 0.7rem 1.72rem;
    font-size: 0.86rem;
  }
  .hint {
    bottom: 2.4%;
    max-width: calc(100vw - 2rem);
    overflow: hidden;
    text-overflow: ellipsis;
    font-size: 0.68rem;
    letter-spacing: 0.04em;
  }
}

@media (max-width: 23.5rem) {
  .hero {
    padding: 4.5rem 0.7rem 3.5rem;
  }
  .eyebrow {
    letter-spacing: 0.2em;
  }
  .title {
    font-size: clamp(2.3rem, 12.2vw, 3.2rem);
  }
  .subtitle {
    font-size: 0.9rem;
  }
}
</style>
