package com.neurosync.kinemo.iam.application.internal.outboundservices.hashing;
public interface HashingService {
    String encode(String password);
    boolean matches(String password, String hash);
}
