package com.neurosync.kinemo.iam.application.internal.commandservices;
import com.neurosync.kinemo.iam.application.commands.*;
import com.neurosync.kinemo.iam.application.commandservices.UserCommandService;
import com.neurosync.kinemo.iam.application.internal.outboundservices.hashing.HashingService;
import com.neurosync.kinemo.iam.application.internal.outboundservices.tokens.TokenService;
import com.neurosync.kinemo.iam.domain.model.aggregates.User;
import com.neurosync.kinemo.iam.domain.repositories.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import org.springframework.dao.DataIntegrityViolationException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
@Service
public class UserCommandServiceImpl implements UserCommandService {
    private final UserRepository users; private final HashingService hashing; private final TokenService tokens;
    private final String dummyHash;
    public UserCommandServiceImpl(UserRepository users, HashingService hashing, TokenService tokens) {
        this.users = users; this.hashing = hashing; this.tokens = tokens; dummyHash = hashing.encode(java.util.UUID.randomUUID().toString());
    }
    public static String email(String email) { return email.strip().toLowerCase(Locale.ROOT); }
    @Transactional
    public User handle(SignUpCommand c) {
        if (c.password().getBytes(StandardCharsets.UTF_8).length > 72) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La contraseña supera el máximo de 72 bytes.");
        var address = email(c.email());
        if (users.existsByEmail(address)) throw duplicate();
        try { return users.saveAndFlush(new User(address, hashing.encode(c.password()), c.role(), c.firstName(), c.lastName(), c.phone())); }
        catch (DataIntegrityViolationException exception) { throw duplicate(); }
    }
    @Transactional
    public SignedIn handle(SignInCommand c) {
        var user = users.findByEmail(email(c.email()));
        if (c.password().getBytes(StandardCharsets.UTF_8).length > 72
                || !hashing.matches(c.password(), user.map(User::getPasswordHash).orElse(dummyHash)) || user.isEmpty())
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Correo o contraseña incorrectos.");
        return new SignedIn(user.get(), tokens.issue(user.get()));
    }
    private ResponseStatusException duplicate() { return new ResponseStatusException(HttpStatus.CONFLICT, "Este correo ya está registrado."); }
    @Transactional
    public User handle(UpdateProfileCommand command) {
        var user = users.findById(command.accountId()).orElseThrow(
            () -> new ResponseStatusException(HttpStatus.UNAUTHORIZED));
        user.updateProfile(command.firstName(), command.lastName(), command.phone());
        return users.saveAndFlush(user);
    }
}
