package com.neurosync.kinemo.iam.infrastructure.hashing.bcrypt;
import com.neurosync.kinemo.iam.application.internal.outboundservices.hashing.HashingService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
@Service
public class BCryptHashingService implements HashingService {
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(12);
    public String encode(String password) { return encoder.encode(password); }
    public boolean matches(String password, String hash) { return encoder.matches(password, hash); }
}
