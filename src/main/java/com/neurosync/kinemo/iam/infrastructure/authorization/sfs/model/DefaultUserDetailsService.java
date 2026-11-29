package com.neurosync.kinemo.iam.infrastructure.authorization.sfs.model;
import com.neurosync.kinemo.iam.domain.repositories.UserRepository;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;
import org.springframework.security.core.userdetails.*;
import java.util.Locale;
@Service @Profile("!legacy-demo & !public-demo")
public class DefaultUserDetailsService implements UserDetailsService {
    private final UserRepository users;
    public DefaultUserDetailsService(UserRepository users) { this.users = users; }
    public UserDetails loadUserByUsername(String email) {
        var user = users.findByEmail(email.strip().toLowerCase(Locale.ROOT))
            .orElseThrow(() -> new UsernameNotFoundException("Cuenta no encontrada."));
        return org.springframework.security.core.userdetails.User.withUsername(user.getId().toString())
            .password(user.getPasswordHash()).roles(user.getRole().name()).build();
    }
}
