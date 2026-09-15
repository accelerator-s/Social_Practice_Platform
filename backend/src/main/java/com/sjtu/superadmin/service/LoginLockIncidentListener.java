package com.sjtu.superadmin.service;

import com.sjtu.support.security.LoginAccountLockedEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class LoginLockIncidentListener {

    private final AlertRuleService alerts;
    private final GovernanceScanService governance;

    public LoginLockIncidentListener(AlertRuleService alerts, GovernanceScanService governance) {
        this.alerts = alerts;
        this.governance = governance;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void onLoginAccountLocked(LoginAccountLockedEvent event) {
        alerts.fireLoginLock(event.account());
        governance.recordLoginLock(event.account());
    }
}
