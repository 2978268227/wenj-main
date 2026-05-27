package com.example.cloudfile.share;

import org.springframework.data.jpa.repository.JpaRepository;

import com.example.cloudfile.user.UserAccount;
import java.util.Optional;
import java.util.List;

public interface FileShareRepository extends JpaRepository<FileShare, Long> {
    Optional<FileShare> findByShareToken(String shareToken);

    List<FileShare> findByOwnerOrderByCreatedAtDesc(UserAccount owner);
}
