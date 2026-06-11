package com.example.attendance.dao;

import com.example.attendance.entity.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {

    // 只要继承了 JpaRepository，基本的增删改查就已经自动实现了
    User findByUsername(String username);

    // 【新增】按用户名或真实姓名模糊搜索（分页）
    Page<User> findByUsernameContainingOrRealnameContaining(String username, String realname, Pageable pageable);
}
