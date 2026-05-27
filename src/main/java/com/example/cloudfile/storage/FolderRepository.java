package com.example.cloudfile.storage;

import com.example.cloudfile.user.UserAccount;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FolderRepository extends JpaRepository<Folder, Long> {
    List<Folder> findByOwnerAndParent(UserAccount owner, Folder parent);
}
