package com.neurosync.kinemo.iam.interfaces.rest;

import com.neurosync.kinemo.iam.application.commands.SignInCommand;
import com.neurosync.kinemo.iam.application.commandservices.UserCommandService;
import com.neurosync.kinemo.iam.application.internal.outboundservices.tokens.TokenService;
import com.neurosync.kinemo.iam.infrastructure.authorization.sfs.model.IamAuthentication;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.time.Instant;

/** Authenticates accounts and revokes the current bearer session. */
@RestController
@RequestMapping("/api/v1/tokens")
@Tag(name = "Tokens", description = "BC01: authentication and bearer session revocation")
public class TokensController {
    private final UserCommandService users;
    private final TokenService tokens;

    public TokensController(UserCommandService users, TokenService tokens) {
        this.users = users;
        this.tokens = tokens;
    }

    public record SignInResource(
            @NotBlank @Email @Size(max = 254) String email,
            @NotBlank @Size(max = 72) String password) {}
    public record TokenResource(String token, Instant expiresAt, UsersController.UserResource user) {}

    @SecurityRequirements
    @PostMapping
    public TokenResource signIn(@Valid @RequestBody SignInResource request) {
        var result = users.handle(new SignInCommand(request.email(), request.password()));
        return new TokenResource(result.token().token(), result.token().expiresAt(),
                UsersController.UserResource.from(result.user()));
    }

    @DeleteMapping("/current")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void logout(IamAuthentication actor) {
        tokens.revoke(actor.sessionId());
    }
}
