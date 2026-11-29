package com.neurosync.kinemo.iam.application.commands;

public record UpdateProfileCommand(Long accountId, String firstName, String lastName, String phone) {}
