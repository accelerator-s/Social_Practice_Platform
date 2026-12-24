package com.sjtu.activity.service;

import com.sjtu.activity.domain.*;
import com.sjtu.activity.repository.*;
import com.sjtu.project.domain.*;
import com.sjtu.project.repository.*;
import com.sjtu.project.service.ProjectAccessService;
import com.sjtu.user.domain.User;
import com.sjtu.user.repository.UserRepository;
import com.sjtu.support.exception.BusinessException;
import com.sjtu.notification.domain.NotificationType;
import com.sjtu.notification.service.NotificationService;
import com.sjtu.notification.service.NotificationTemplates;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ActivityPolicyService {
    private final ActivityRepository activities;
    private final RegistrationRepository registrations;
    private final ProjectRepository projects;
    private final ProjectMembershipRepository memberships;
    private final UserRepository users;
    private final ProjectAccessService access;
    private final NotificationService notifications;
    public ActivityPolicyService(ActivityRepository activities, RegistrationRepository registrations,
        ProjectRepository projects, ProjectMembershipRepository memberships, UserRepository users,
        ProjectAccessService access, NotificationService notifications) {
        this.activities=activities; this.registrations=registrations; this.projects=projects;
        this.memberships=memberships; this.users=users; this.access=access; this.notifications=notifications;
    }
    public static BusinessException fail(String code, String text) { return new BusinessException(HttpStatus.CONFLICT, code, text); }
    public Project lockProject(Long id) { return projects.findByIdForUpdate(id).orElseThrow(ProjectAccessService::notFound); }
    public List<Activity> list(Long projectId) { return activities.findByProjectIdAndArchivedAtIsNullOrderByStartDateAsc(projectId); }
    public boolean occupied(Activity a) { return registrations.existsByActivityIdAndStatusIn(a.getId(), ActivityCatalogService.OCCUPYING); }
    public void validate(Activity a, ActivityPolicy p) {
        try {
            if (!List.of("optional", "required", "choice").contains(p.mode())) throw fail("INVALID_ACTIVITY_POLICY", "请选择有效的报名类型");
            if (p.registrationDeadline()==null || p.registrationDeadline().isBlank()) throw fail("INVALID_ACTIVITY_POLICY", "请设置报名截止时间");
            if (p.deadline(a).isAfter(p.starts(a)) || p.cancelUntil(a).isAfter(p.starts(a))) throw fail("INVALID_ACTIVITY_POLICY", "报名和取消截止时间不能晚于活动开始时间");
            if (p.required() && (a.getCapacity()!=0 || p.preventConflict())) throw fail("INVALID_ACTIVITY_POLICY", "必选活动不限制名额，也不能开启时间冲突限制");
            if (p.choice() && (p.group()==null || p.group().isBlank() || p.group().length()>40 || p.choices()<0 || !ActivityPolicy.countModeValid(p.countMode()))) throw fail("INVALID_ACTIVITY_POLICY", "请选择有效的选修组和参加要求");
        } catch (java.time.format.DateTimeParseException e) { throw fail("INVALID_ACTIVITY_POLICY", "规则日期或时间格式无效"); }
    }
    public void checkWindow(Activity a, boolean cancel) {
        ActivityPolicy p=ActivityPolicy.of(a);
        if (cancel && p.required()) throw fail("REQUIRED_ACTIVITY", "必选活动不能自行取消，请联系负责人");
        if (LocalDateTime.now(ActivityPolicy.ZONE).isAfter(cancel ? p.cancelUntil(a) : p.deadline(a)))
            throw fail(cancel ? "CANCELLATION_CLOSED" : "REGISTRATION_CLOSED", cancel ? "已过取消截止时间" : "已过报名截止时间");
    }
    public void checkConflict(Activity a, Long userId) {
        List<Activity> projectActivities=list(a.getProjectId());
        Set<Long> occupiedIds=new HashSet<>();
        registrations.findByUserIdAndActivityIdInAndStatusIn(userId, projectActivities.stream().map(Activity::getId).toList(), ActivityCatalogService.OCCUPYING)
            .forEach(r -> occupiedIds.add(r.getActivityId()));
        for (Activity other: projectActivities) {
            if (other.getId().equals(a.getId()) || !occupiedIds.contains(other.getId())) continue;
            if (!ActivityPolicy.of(a).preventConflict() && !ActivityPolicy.of(other).preventConflict()) continue;
            LocalDate end=a.getEndDate()==null?a.getStartDate():a.getEndDate();
            LocalDate otherEnd=other.getEndDate()==null?other.getStartDate():other.getEndDate();
            if (!a.getStartDate().isAfter(otherEnd) && !other.getStartDate().isAfter(end))
                throw fail("ACTIVITY_TIME_CONFLICT", "活动日期与已报名活动重叠："+other.getTitle());
        }
    }
    public Registration enroll(Activity a, User user, boolean automatic) {
        Optional<Registration> existing=registrations.findByActivityIdAndUserIdForUpdate(a.getId(),user.getId());
        if (existing.isPresent() && ActivityCatalogService.OCCUPYING.contains(existing.get().getStatus())) return existing.get();
        if (!automatic) {
            checkWindow(a,false); checkConflict(a,user.getId());
            if (a.getCapacity()>0 && registrations.countByActivityIdAndStatusIn(a.getId(),ActivityCatalogService.OCCUPYING)>=a.getCapacity()) throw fail("ACTIVITY_FULL","该活动名额已满");
            if (user.getStudentId()==null || user.getStudentId().isBlank()) throw fail("PROFILE_INCOMPLETE","请先在账号资料中补全学号");
        }
        Registration r=existing.orElseGet(Registration::new);
        r.setActivityId(a.getId());r.setUserId(user.getId());r.setName(user.getName());
        r.setStudentId(user.getStudentId()==null?"":user.getStudentId());
        r.setContact(user.getPhone()==null || user.getPhone().isBlank()?user.getEmail():user.getPhone());
        r.setStatus(ActivityPolicy.of(a).reviewRequired()?RegistrationStatus.PENDING:RegistrationStatus.APPROVED);
        r.setNote(null);r.setDecidedAt(r.getStatus()==RegistrationStatus.APPROVED?Instant.now():null);r.setDecidedBy(null);
        return registrations.saveAndFlush(r);
    }
    @Transactional
    public void enrollRequired(Long projectId, Long userId) {
        lockProject(projectId);
        User user=users.findById(userId).orElseThrow();
        for(Activity a:list(projectId)) if(ActivityPolicy.of(a).required() && LocalDateTime.now(ActivityPolicy.ZONE).isBefore(ActivityPolicy.of(a).starts(a))) {
            // 入队自动报名只创建一次，不覆盖负责人的审核结论。
            if(registrations.findByActivityIdAndUserId(a.getId(),userId).isPresent()) continue;
            enroll(a,user,true);
            notify(userId,a,"activity.required","required:"+a.getId()+":"+userId);
        }
    }
    public Set<Long> participants(Project project) {
        Set<Long> ids=new LinkedHashSet<>(); ids.add(project.getOwnerId());
        memberships.findByProjectIdAndStatusInOrderByCreatedAtAsc(project.getId(),ProjectAccessService.PARTICIPATING).forEach(m->ids.add(m.getUserId()));
        return ids;
    }
    public void syncRequired(Activity a) {
        if(!ActivityPolicy.of(a).required()) return;
        Project p=lockProject(a.getProjectId());
        for(Long id:participants(p)) enrollRequired(p.getId(),id);
    }
    @Transactional
    public void configureGroup(Long projectId, Long ownerId, String group, List<Long> ids, int choices, String countMode, String deadline) {
        Project project=lockProject(projectId); if(!project.getOwnerId().equals(ownerId)) throw ProjectAccessService.notFound(); access.requireApproved(project);
        if(group==null || group.isBlank() || group.length()>40 || ids==null || ids.isEmpty() || !ActivityPolicy.countModeValid(countMode) || choices<0 || choices>ids.size() || new HashSet<>(ids).size()!=ids.size()) throw fail("INVALID_CHOICE_GROUP","选修组需要至少一项活动，参加项数不能超过组内活动数，且活动不能重复");
        List<Activity> all=list(projectId); Set<Long> found=new HashSet<>();
        for(Activity a:all) {
            ActivityPolicy p=ActivityPolicy.of(a); boolean selected=ids.contains(a.getId());
            if(!selected && !group.equals(p.group())) continue;
            if(occupied(a)) throw fail("ACTIVITY_POLICY_LOCKED","该组已有报名，不能修改选修规则");
            if(selected && (p.required() || (p.choice() && !group.equals(p.group())))) throw fail("INVALID_CHOICE_GROUP","必选活动或其他选修组的活动不能加入本组");
            ActivityPolicy next=new ActivityPolicy(selected?"choice":"optional",selected?group:"",selected?choices:0,selected?countMode:"",p.reviewRequired(),selected?deadline:p.registrationDeadline(),p.cancelDeadline(),p.startTime(),p.deadlineReminder(),p.startReminder(),p.preventConflict());
            validate(a,next);a.setPolicyJson(next.json()); if(selected) found.add(a.getId());
        }
        if(found.size()!=ids.size()) throw fail("INVALID_CHOICE_GROUP","选修活动不存在或不属于本项目");
        activities.flush();
    }
    @Transactional
    public void select(Long projectId, User user, String group, List<Long> ids) {
        Project project=lockProject(projectId);
        if(project.getReviewStatus()!=ProjectReviewStatus.APPROVED || project.getListingStatus()!=ProjectListingStatus.ONLINE) throw ProjectAccessService.notFound();
        access.requireParticipant(projectId,user.getId());
        List<Activity> options=list(projectId).stream().filter(a->ActivityPolicy.of(a).choice() && Objects.equals(ActivityPolicy.of(a).group(),group)).toList();
        ActivityPolicy rule=options.isEmpty()?null:ActivityPolicy.of(options.get(0));
        if(rule==null || ids==null || !rule.acceptsCount(ids.size()) || new HashSet<>(ids).size()!=ids.size() || !options.stream().map(Activity::getId).toList().containsAll(ids)) throw fail("INVALID_SELECTION","请按该组的参加要求提交活动");
        List<Long> allIds=options.stream().map(Activity::getId).toList();
        List<Registration> current=registrations.findByUserIdAndActivityIdInAndStatusIn(user.getId(),allIds,ActivityCatalogService.OCCUPYING);
        Set<Long> occupiedBefore=new HashSet<>();
        for(Registration r:current) occupiedBefore.add(r.getActivityId());
        for(Activity a:options) checkWindow(a,false);
        for(Registration r:current) if(!ids.contains(r.getActivityId())) {
            Activity a=options.stream().filter(item->item.getId().equals(r.getActivityId())).findFirst().orElseThrow();
            checkWindow(a,true);r.setStatus(RegistrationStatus.CANCELLED);r.setDecidedAt(Instant.now());r.setDecidedBy(user.getId());
        }
        registrations.flush();
        for(Activity a:options) if(ids.contains(a.getId())) {
            Registration saved=enroll(a,user,false);
            // 只有本次新进入待审的报名提醒负责人，重复提交同一已报名项保持静默。
            if(saved.getStatus()==RegistrationStatus.PENDING && !occupiedBefore.contains(a.getId()))
                notifyPendingRegistration(project,a,user);
        }
    }
    // 需要负责人审核的新报名统一发一条待办，负责人点通知可回到项目管理页。
    public void notifyPendingRegistration(Project project, Activity activity, User user) {
        notifications.create(project.getOwnerId(),NotificationType.REGISTRATION,
            NotificationTemplates.REGISTRATION_RECEIVED,
            Map.of("projectName",project.getName(),"activityTitle",activity.getTitle(),"userName",user.getName()),
            "project",project.getId(),
            "registration-received:"+UUID.randomUUID()+":"+project.getOwnerId());
    }
    private void notify(Long id, Activity a, String template, String key) {
        notifications.create(id,NotificationType.REGISTRATION,template,Map.of("activityTitle",a.getTitle()),"project",a.getProjectId(),key);
    }
    @Transactional
    public void remind(Long activityId, LocalDateTime now) {
        Activity initial=activities.findById(activityId).orElse(null); if(initial==null) return;
        Project project=lockProject(initial.getProjectId());
        if(project.getReviewStatus()!=ProjectReviewStatus.APPROVED || project.getListingStatus()!=ProjectListingStatus.ONLINE) return;
        Activity a=activities.findByIdForUpdate(activityId).orElse(null); if(a==null) return;
        ActivityPolicy p=ActivityPolicy.of(a); LocalDateTime deadline=p.deadline(a), start=p.starts(a);
        List<Registration> entries=registrations.findByActivityIdInOrderByCreatedAtAsc(List.of(a.getId()));
        Set<Long> participants=participants(project);
        if(p.deadlineReminder() && !now.isBefore(deadline.minusHours(24)) && now.isBefore(deadline)) {
            Set<Long> signed=new HashSet<>(); entries.stream().filter(r->ActivityCatalogService.OCCUPYING.contains(r.getStatus())).forEach(r->signed.add(r.getUserId()));
            if(p.choice()) {
                // 至多 M 项或 M 为 0 时没有必须完成的项数，不催选。
                if(p.countFloor()>0) { List<Long> ids=list(project.getId()).stream().filter(item->Objects.equals(ActivityPolicy.of(item).group(),p.group())).map(Activity::getId).toList();
                    for(Long id:participants) if(registrations.findByUserIdAndActivityIdInAndStatusIn(id,ids,ActivityCatalogService.OCCUPYING).size()<p.countFloor()) notify(id,a,"activity.deadline","deadline-group:"+project.getId()+":"+p.group()+":"+deadline+":"+id); }
            } else for(Long id:participants) if(!signed.contains(id)) notify(id,a,"activity.deadline","deadline:"+a.getId()+":"+deadline+":"+id);
        }
        if(p.startReminder() && !now.isBefore(start) && now.isBefore(start.plusDays(1))) for(Registration r:entries)
            if(r.getStatus()==RegistrationStatus.APPROVED && participants.contains(r.getUserId())) notify(r.getUserId(),a,"activity.start","start:"+a.getId()+":"+start+":"+r.getUserId());
        if(p.choice() && p.countFloor()>0 && !now.isBefore(deadline) && now.isBefore(deadline.plusDays(1))) {
            List<Long> ids=list(project.getId()).stream().filter(item->Objects.equals(ActivityPolicy.of(item).group(),p.group())).map(Activity::getId).toList();
            for(Long id:participants) if(registrations.findByUserIdAndActivityIdInAndStatusIn(id,ids,ActivityCatalogService.OCCUPYING).size()<p.countFloor()) {
                notify(id,a,"activity.incomplete","incomplete:"+project.getId()+":"+p.group()+":"+deadline+":"+id);
                notify(project.getOwnerId(),a,"activity.incompleteOwner","incomplete-owner:"+project.getId()+":"+p.group()+":"+deadline+":"+id);
            }
        }
    }
}
