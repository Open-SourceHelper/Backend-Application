package com.neurosync.kinemo.iam.interfaces.rest;
import com.neurosync.kinemo.iam.application.commands.*;
import com.neurosync.kinemo.iam.application.commandservices.UserCommandService;
import com.neurosync.kinemo.iam.application.internal.outboundservices.tokens.TokenService;
import com.neurosync.kinemo.iam.domain.model.aggregates.User;
import com.neurosync.kinemo.iam.infrastructure.authorization.sfs.model.IamAuthentication;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;
import io.swagger.v3.oas.annotations.tags.Tag;
@RestController @RequestMapping("/api/v1") @Tag(name = "IAM", description = "Registro, autenticación y cierre de sesión")
public class UsersController {
    private final UserCommandService users; private final TokenService tokens;
    public UsersController(UserCommandService users, TokenService tokens) { this.users = users; this.tokens = tokens; }
    public record SignUpResource(@NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 10, max = 72) String password, @NotNull User.Role role,
        @NotBlank @Size(max = 80) String firstName, @NotBlank @Size(max = 80) String lastName, @Size(max = 30) String phone) {}
    public record SignInResource(@NotBlank @Email @Size(max = 254) String email, @NotBlank @Size(max = 72) String password) {}
    public record UserResource(String id, String email, User.Role role, String firstName, String lastName, String phone, Instant createdAt) {
        public static UserResource from(User user) { return new UserResource(user.getId().toString(), user.getEmail(), user.getRole(),
            user.getFirstName(), user.getLastName(), user.getPhone(), user.getCreatedAt()); }
    }
    public record TokenResource(String token, Instant expiresAt, UserResource user) {}
    @io.swagger.v3.oas.annotations.security.SecurityRequirements
    @PostMapping("/users") public ResponseEntity<UserResource> register(@Valid @RequestBody SignUpResource r) {
        var user = users.handle(new SignUpCommand(r.email(), r.password(), r.role(), r.firstName(), r.lastName(), r.phone()));
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResource.from(user));
    }
    @io.swagger.v3.oas.annotations.security.SecurityRequirements
    @PostMapping("/tokens") public TokenResource signIn(@Valid @RequestBody SignInResource r) {
        var result = users.handle(new SignInCommand(r.email(), r.password()));
        return new TokenResource(result.token().token(), result.token().expiresAt(), UserResource.from(result.user()));
    }
    @GetMapping("/users/me") public UserResource me(IamAuthentication actor) { return UserResource.from(actor.account()); }
    public record UpdateProfileResource(@NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName, @Size(max = 30) String phone) {}
    @PutMapping("/users/me")
    public UserResource update(IamAuthentication actor, @Valid @RequestBody UpdateProfileResource request) {
        return UserResource.from(users.handle(new UpdateProfileCommand(actor.account().getId(),
            request.firstName(), request.lastName(), request.phone())));
    }
    @DeleteMapping("/tokens/current") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(IamAuthentication actor) { tokens.revoke(actor.sessionId()); }
}
