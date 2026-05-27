package com.example.cloudfile.storage;

import com.example.cloudfile.user.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface StoredFileRepository extends JpaRepository<StoredFile, Long> {
    List<StoredFile> findByOwnerAndFolderAndDeletedFalse(UserAccount owner, Folder folder);

    List<StoredFile> findByDeletedFalse();

    @Query("select coalesce(sum(f.sizeBytes), 0) from StoredFile f where f.deleted = false")
    long sumActiveFileSize();

    long countByDeletedFalse();
}
