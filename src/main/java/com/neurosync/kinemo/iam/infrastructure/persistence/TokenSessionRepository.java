package com.neurosync.kinemo.iam.infrastructure.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
public interface TokenSessionRepository extends JpaRepository<TokenSession, String> {}
