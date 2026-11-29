package com.neurosync.kinemo.iam.application.commandservices;
import com.neurosync.kinemo.iam.application.commands.*;
import com.neurosync.kinemo.iam.domain.model.aggregates.User;
import com.neurosync.kinemo.iam.application.internal.outboundservices.tokens.TokenService.IssuedToken;
public interface UserCommandService {
    record SignedIn(User user, IssuedToken token) {}
    User handle(SignUpCommand command);
    User handle(UpdateProfileCommand command);
    SignedIn handle(SignInCommand command);
}
