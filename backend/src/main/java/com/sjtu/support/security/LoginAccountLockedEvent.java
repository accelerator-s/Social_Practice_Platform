package com.sjtu.support.security;

import java.time.Instant;

public record LoginAccountLockedEvent(String account, Instant lockedUntil) {
}
