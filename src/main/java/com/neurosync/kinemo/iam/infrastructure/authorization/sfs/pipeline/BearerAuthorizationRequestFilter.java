package com.neurosync.kinemo.iam.infrastructure.authorization.sfs.pipeline;
import com.neurosync.kinemo.iam.application.internal.outboundservices.tokens.TokenService;
import com.neurosync.kinemo.iam.domain.repositories.UserRepository;
import com.neurosync.kinemo.iam.infrastructure.authorization.sfs.model.IamAuthentication;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
public class BearerAuthorizationRequestFilter extends OncePerRequestFilter {
    private final TokenService tokens; private final UserRepository users;
    public BearerAuthorizationRequestFilter(TokenService tokens, UserRepository users) { this.tokens = tokens; this.users = users; }
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        var header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) tokens.validate(header.substring(7))
                .ifPresent(identity -> users.findById(identity.userId()).ifPresent(user ->
                        SecurityContextHolder.getContext().setAuthentication(new IamAuthentication(user, identity.sessionId()))));
        chain.doFilter(request, response);
    }
}
