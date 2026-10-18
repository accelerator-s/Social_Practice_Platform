<template>
  <section class="activity-panel" :aria-label="$t('portal.registrationList.title')">
    <BaseLoading v-if="loading" :text="$t('portal.common.loading')" />
    <p v-if="profileIncomplete"><router-link class="text-link" :to="$loc({ name: $routes.portal.account.edit })">{{ $t('portal.registrationList.completeProfile') }}</router-link></p>
    <BaseEmpty v-if="!loading && !activities.length" :text="$t('common.map.noActivities')" />
    <div v-for="group in groups" :key="group.key" class="activity-panel__group">
      <h3 v-if="group.choice">{{ group.key }} · {{ requirementText(group) }}</h3>
      <ul class="activity-panel__list">
        <li v-for="a in group.items" :key="a.id">
          <div class="activity-panel__info">
            <div class="activity-panel__heading">
              <h4>{{ a.title }}</h4>
              <span v-if="hasRegistration(a)" class="activity-panel__status">{{ $t(a.registrationStatus === 'approved' ? 'portal.projectActivities.approved' : 'portal.projectActivities.pending') }}</span>
            </div>
            <div class="activity-panel__meta">
              <span>{{ dateRange(a) }}<template v-if="policy(a).startTime"> {{ policy(a).startTime }}</template></span>
              <span v-if="a.place">{{ a.place }}</span>
              <span>{{ a.capacity > 0 ? $t('common.map.activityQuota', { enrolled: a.enrolled, capacity: a.capacity }) : $t('common.map.unlimitedCapacity', { count: a.enrolled }) }}</span>
              <span v-if="policy(a).registrationDeadline">{{ $t('portal.activityRules.shortDeadline') }} {{ policy(a).registrationDeadline.replace('T', ' ') }}</span>
            </div>
            <ExpandableText v-if="a.description" :text="a.description" class="activity-panel__description" preview-height="1.75em" />
          </div>
          <div v-if="participant" class="activity-panel__actions">
            <span v-if="policy(a).mode === 'required'">{{ $t('portal.activityRules.requiredLabel') }}</span>
            <label v-else-if="group.choice && participant" class="activity-panel__choice"><input type="checkbox" :checked="selectionsOf(group).includes(a.id)" :disabled="busy || closed(a) || (full(a) && !hasRegistration(a)) || capped(group, a.id)" @change="toggle(group.key, a.id, $event.target.checked)" />{{ $t('portal.activityRules.select') }}</label>
            <template v-else-if="participant && !group.choice">
              <BaseButton v-if="hasRegistration(a)" size="sm" variant="outline" :disabled="busy || cancellationClosed(a)" @click="act(a, true)">{{ $t('portal.projectActivities.withdraw') }}</BaseButton>
              <BaseButton v-else size="sm" :disabled="busy || closed(a) || full(a)" @click="act(a, false)">{{ closed(a) ? $t('portal.activityRules.closed') : full(a) ? $t('portal.projectActivities.full') : $t('portal.projectActivities.signup') }}</BaseButton>
            </template>
          </div>
        </li>
      </ul>
      <div v-if="group.choice && participant" class="activity-panel__group-actions">
        <span>{{ selectionText(group) }}</span>
        <BaseButton size="sm" :disabled="busy || !withinLimit(group) || group.items.some(closed)" @click="submitGroup(group)">{{ $t('portal.activityRules.submitSelection') }}</BaseButton>
      </div>
    </div>
  </section>
</template>
<script>
import { fetchActivities, submitRegistration, cancelRegistration } from '@shared/data/api.js';
import { fetchCurrentProjectMembership } from '@shared/data/my-projects.js';
import { apiPath, http } from '@shared/data/http-client.js';
import { getCachedRole } from '@shared/data/role-cache.js';
import ExpandableText from '../ui/ExpandableText.vue';
import BaseButton from '../ui/BaseButton.vue';
import BaseLoading from '../ui/BaseLoading.vue';
import BaseEmpty from '../ui/BaseEmpty.vue';
export default {
  name:'ActivityRegistrationPanel', components:{BaseButton,BaseLoading,BaseEmpty,ExpandableText},
  props:{projectId:{type:String,required:true},initialActivities:{type:Array,default:()=>[]},locationSeqs:{type:Array,default:null}},
  data(){return{activities:[],selections:{},participant:false,signedIn:!!getCachedRole(),loading:false,loaded:false,busy:false,error:'',profileIncomplete:false}},
  computed:{groups(){const groups=[];for(const a of this.activities){const p=this.policy(a);const key=p.mode==='choice'?p.group:'_optional';let group=groups.find(g=>g.key===key);if(!group){group={key,choice:p.mode==='choice',count:p.choices,countMode:p.countMode,items:[]};groups.push(group)}group.items.push(a)}return groups}},
  watch:{projectId:'load',locationSeqs:'load',initialActivities(){if(!this.signedIn)this.activities=this.initialActivities}},
  created(){this.load()},
  methods:{
    policy(a){return a.policy||{mode:'optional',reviewRequired:true}},
    now(){const parts=new Intl.DateTimeFormat('en-CA',{timeZone:'Asia/Shanghai',year:'numeric',month:'2-digit',day:'2-digit',hour:'2-digit',minute:'2-digit',hourCycle:'h23'}).formatToParts(new Date());const get=t=>parts.find(p=>p.type===t).value;return `${get('year')}-${get('month')}-${get('day')}T${get('hour')}:${get('minute')}`},
    closed(a){return this.now()>(this.policy(a).registrationDeadline||`${a.endDate||a.date}T23:59`)},
    cancellationClosed(a){return this.now()>(this.policy(a).cancelDeadline||this.policy(a).registrationDeadline||`${a.endDate||a.date}T23:59`)},
    full(a){return a.capacity>0&&a.enrolled>=a.capacity},hasRegistration(a){return ['pending','approved'].includes(a.registrationStatus)},
    dateRange(a){return a.endDate&&a.endDate!==a.date?`${a.date} — ${a.endDate}`:a.date},
    selectionsOf(group){return this.selections[group.key]||[]},
    // 恰好 M 项、至少 M 项、至多 M 项分别对应不同的可选区间，至多时下限为 0。
    limits(group){const total=group.items.length;if(group.countMode==='min')return{min:group.count,max:total};if(group.countMode==='max')return{min:0,max:group.count};return{min:group.count,max:group.count}},
    withinLimit(group){const n=this.selectionsOf(group).length,{min,max}=this.limits(group);return n>=min&&n<=max},
    capped(group,id){return !this.selectionsOf(group).includes(id)&&this.selectionsOf(group).length>=this.limits(group).max},
    requirementText(group){const key={exact:'chooseExact',min:'chooseMin',max:'chooseMax'}[group.countMode];return this.$t(`portal.activityRules.${key}`,{n:group.items.length,m:group.count})},
    selectionText(group){const key={exact:'selectedExact',min:'selectedMin',max:'selectedMax'}[group.countMode];return this.$t(`portal.activityRules.${key}`,{n:this.selectionsOf(group).length,m:group.count})},
    async load(){const id=this.projectId;this.error='';this.profileIncomplete=false;if(!this.signedIn){this.activities=this.initialActivities;return}this.loading=true;try{const [items,membership]=await Promise.all([fetchActivities(id),fetchCurrentProjectMembership(id)]);if(id!==this.projectId)return;
      // 选修组始终展示全组，不能因地点筛选导致成员无法选满 M 项。
      this.activities=this.locationSeqs?items.filter(a=>this.policy(a).mode==='choice'||(a.locationSeqs||[]).some(n=>this.locationSeqs.includes(n))):items;
      this.participant=['owner','active','leave_requested'].includes(membership.status);this.$emit('membership-change',membership);this.selections={};for(const a of this.activities){const p=this.policy(a);if(p.mode==='choice'&&this.hasRegistration(a)){if(!this.selections[p.group])this.$set(this.selections,p.group,[]);this.selections[p.group].push(a.id)}}this.loaded=true;
    }catch(e){if(id===this.projectId)this.error=this.$notify(e.message)}finally{if(id===this.projectId)this.loading=false}},
    toggle(group,id,checked){const next=[...(this.selections[group]||[])].filter(value=>value!==id);if(checked)next.push(id);this.$set(this.selections,group,next)},
    async perform(action){if(this.busy)return;this.busy=true;this.error='';this.profileIncomplete=false;try{await action();await this.load();this.$emit('changed')}catch(e){this.error=this.$notify(e.message);this.profileIncomplete=e.body?.error==='PROFILE_INCOMPLETE'}finally{this.busy=false}},
    // 取消会立即释放名额，名额紧张时可能再也报不上，先确认。
    async act(a,cancel){if(cancel&&!await this.$confirm(this.$t('portal.projectActivities.withdrawConfirm')))return;return this.perform(()=>cancel?cancelRegistration(a.id):submitRegistration(a.id))},
    submitGroup(group){return this.perform(()=>http(apiPath(`/locations/${encodeURIComponent(this.projectId)}/activity-selection`),{method:'POST',body:JSON.stringify({group:group.key,activityIds:this.selectionsOf(group)})}))},
  },
};
</script>
<style scoped>
.activity-panel { min-width:0; }
.activity-panel__list { list-style:none; padding:0; margin:0; display:grid; gap:0.875rem; }
.activity-panel__list > li { display:flex; align-items:center; gap:1.25rem; padding:1rem 1.25rem; border:1px solid var(--border); border-radius:var(--radius-sm); background:var(--surface); min-width:0; }
.activity-panel__info { flex:1; min-width:0; }
.activity-panel h4 { font-size:0.95rem; line-height:1.5; margin:0; overflow-wrap:anywhere; }
.activity-panel h3 { font-size:0.95rem; margin:1rem 0 0.65rem; }
.activity-panel p,.activity-panel__meta,.activity-panel__status,.activity-panel__actions,.activity-panel__group-actions { font-size:0.8rem; line-height:1.75; color:var(--ink-secondary); overflow-wrap:anywhere; }
.activity-panel__actions { display:flex; flex-wrap:wrap; gap:0.5rem; align-items:center; }
.activity-panel__actions .base-btn,.activity-panel__group-actions .base-btn { flex:none; width:auto; white-space:nowrap; min-width:4.5rem; min-height:32px; }
.activity-panel__group-actions { display:flex; flex-wrap:wrap; gap:0.75rem; align-items:center; justify-content:space-between; margin-top:0.875rem; }
.activity-panel__description { margin-top:0.625rem; font-size:0.8rem; line-height:1.75; }
.activity-panel__heading { display:flex;flex-wrap:wrap;align-items:baseline;gap:0.375rem 0.75rem;margin-bottom:0.375rem; }
.activity-panel__meta { display:flex;flex-wrap:wrap;gap:0.25rem 0.875rem; }
.activity-panel__meta span { min-width:0; }
.activity-panel__status { color:var(--pencil); }
.activity-panel__actions { flex-shrink:0; max-width:42%; }
.activity-panel__group + .activity-panel__group { margin-top:1.25rem; }
.activity-panel p { margin:0; }
.activity-panel__choice { display:flex; gap:0.5rem; align-items:center; min-height:32px; }
.activity-panel input { accent-color:var(--pencil); }
.activity-panel .activity-panel__error { color:var(--danger); margin-bottom:0.65rem; }
.activity-panel__hint { margin-bottom:0.65rem; }
@media (max-width:48rem) {
  .activity-panel__list > li { padding:0.875rem; gap:0.875rem; }
  .activity-panel__meta { column-gap:0.75rem; }
}
</style>
