package com.neurosync.kinemo.iam.infrastructure.authorization.sfs.model;
import com.neurosync.kinemo.child.application.VerifiedChildAccount;
import com.neurosync.kinemo.iam.domain.model.aggregates.User;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.util.List;
public class IamAuthentication extends AbstractAuthenticationToken implements VerifiedChildAccount {
    private final User user; private final String sessionId;
    public IamAuthentication(User user, String sessionId) {
        super(List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name())));
        this.user = user; this.sessionId = sessionId; setAuthenticated(true);
    }
    public Object getCredentials() { return ""; }
    public Object getPrincipal() { return user.getId().toString(); }
    public String getName() { return user.getId().toString(); }
    public String accountId() { return getName(); }
    public String verifiedEmail() { return user.getEmail(); }
    public String sessionId() { return sessionId; }
    public User account() { return user; }
}
