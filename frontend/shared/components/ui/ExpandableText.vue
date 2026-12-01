<template>
  <div class="expandable">
    <div ref="content" class="expandable__content" :class="{ 'is-collapsed': !expanded, 'has-fade': !expanded && overflow }" :style="{ '--preview-height': previewHeight }"><slot>{{ text }}</slot></div>
    <button v-if="overflow || expanded" type="button" class="expandable__link" :aria-expanded="expanded" @click="expanded = !expanded">{{ $t(expanded ? 'portal.activityRules.collapse' : 'portal.activityRules.expand') }}</button>
  </div>
</template>
<script>
export default {
  props:{text:{type:String,default:''},previewHeight:{type:String,default:'3.5em'}},
  data(){return{expanded:false,overflow:false}},
  mounted(){this.measure();this.observer=new ResizeObserver(()=>this.measure());this.observer.observe(this.$refs.content)},
  beforeDestroy(){this.observer?.disconnect()},
  watch:{text(){this.expanded=false;this.$nextTick(this.measure)},expanded(){this.$nextTick(this.measure)}},
  methods:{measure(){if(this.expanded)return;const el=this.$refs.content;if(el)this.overflow=el.scrollHeight>el.clientHeight+1}},
};
</script>
<style scoped>
.expandable { min-width:0;line-height:1.75; }
.expandable__content { overflow-wrap:anywhere; }
.expandable__content.is-collapsed { max-height:var(--preview-height);overflow:hidden; }
.expandable__content.has-fade { mask-image:linear-gradient(#000 40%,transparent);-webkit-mask-image:linear-gradient(#000 40%,transparent); }
.expandable__link { display:inline-block;padding:0;margin-top:0.5rem;border:0;background:none;color:var(--pencil);font:inherit;font-size:0.8rem;text-decoration:underline;text-underline-offset:0.2em;cursor:pointer; }
.expandable__link:focus-visible { outline:2px solid var(--pencil);outline-offset:3px; }
</style>
