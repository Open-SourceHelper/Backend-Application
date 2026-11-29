package com.neurosync.kinemo.iam.application.commands;
import com.neurosync.kinemo.iam.domain.model.aggregates.User.Role;
public record SignUpCommand(String email, String password, Role role, String firstName, String lastName, String phone) {}
