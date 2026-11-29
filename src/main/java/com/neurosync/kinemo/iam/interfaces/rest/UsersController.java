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
@RestController @RequestMapping("/api/v1/users") @Tag(name = "Users", description = "BC01: user registration and account profiles")
public class UsersController {
    private final UserCommandService users;
    public UsersController(UserCommandService users) { this.users = users; }
    public record SignUpResource(@NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 10, max = 72) String password, @NotNull User.Role role,
        @NotBlank @Size(max = 80) String firstName, @NotBlank @Size(max = 80) String lastName, @Size(max = 30) String phone) {}
    public record UserResource(String id, String email, User.Role role, String firstName, String lastName, String phone, Instant createdAt) {
        public static UserResource from(User user) { return new UserResource(user.getId().toString(), user.getEmail(), user.getRole(),
            user.getFirstName(), user.getLastName(), user.getPhone(), user.getCreatedAt()); }
    }
    @io.swagger.v3.oas.annotations.security.SecurityRequirements
    @PostMapping public ResponseEntity<UserResource> register(@Valid @RequestBody SignUpResource r) {
        var user = users.handle(new SignUpCommand(r.email(), r.password(), r.role(), r.firstName(), r.lastName(), r.phone()));
        return ResponseEntity.status(HttpStatus.CREATED).body(UserResource.from(user));
    }
    @GetMapping("/me") public UserResource me(IamAuthentication actor) { return UserResource.from(actor.account()); }
    public record UpdateProfileResource(@NotBlank @Size(max = 80) String firstName,
        @NotBlank @Size(max = 80) String lastName, @Size(max = 30) String phone) {}
    @PutMapping("/me")
    public UserResource update(IamAuthentication actor, @Valid @RequestBody UpdateProfileResource request) {
        return UserResource.from(users.handle(new UpdateProfileCommand(actor.account().getId(),
            request.firstName(), request.lastName(), request.phone())));
    }
}
