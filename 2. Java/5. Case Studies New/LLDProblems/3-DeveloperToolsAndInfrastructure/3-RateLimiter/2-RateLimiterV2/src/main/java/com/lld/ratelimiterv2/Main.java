package com.lld.ratelimiterv2;

import com.lld.ratelimiterv2.entities.*;
import com.lld.ratelimiterv2.enums.*;

public class Main {
    public static void main(String[] args) {
        RuleStore ruleStore = new RuleStore();
        RateLimiterService service = new RateLimiterService(ruleStore);

        // Scenario 1: Free User (Token Bucket, 5 reqs)
        ClientIdentity freeUser = new ClientIdentity("user_123", ClientType.USER, TierType.FREE);
        System.out.println("Free User: " + service.isAllowed(freeUser)); // true

        // Scenario 2: Premium User (Token Bucket, 1000 reqs)
        ClientIdentity premiumUser = new ClientIdentity("user_999", ClientType.USER, TierType.PREMIUM);
        System.out.println("Premium User: " + service.isAllowed(premiumUser)); // true

        // Scenario 3: IP Address (Fixed Window, 10 reqs)
        ClientIdentity ipClient = new ClientIdentity("192.168.1.1", ClientType.IP, TierType.FREE);
        System.out.println("IP Address: " + service.isAllowed(ipClient)); // true
    }
}
