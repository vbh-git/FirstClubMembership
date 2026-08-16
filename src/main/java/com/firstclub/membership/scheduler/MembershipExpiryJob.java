package com.firstclub.membership.scheduler;

import com.firstclub.membership.infra.TransactionTemplate;
import com.firstclub.membership.repository.MembershipRepository;

import java.time.LocalDateTime;

public final class MembershipExpiryJob implements Runnable {

    private final MembershipRepository memberships;
    private final TransactionTemplate tx;

    public MembershipExpiryJob(MembershipRepository memberships, TransactionTemplate tx) {
        this.memberships = memberships;
        this.tx = tx;
    }

    @Override
    public void run() {
        try {
            tx.execute(() -> memberships.expireOverdue(LocalDateTime.now()));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
