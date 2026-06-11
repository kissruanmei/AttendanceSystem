package com.example.attendance.dao;

import com.example.attendance.entity.User;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.BeanPropertyRowMapper;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public class UserDao {

    @Autowired
    public JdbcTemplate jdbcTemplate;

    // 新增
    public void insert(User user) {
        String sql = "insert into [user] (username,password,real_name,role) values(?,?,?,?)";
        jdbcTemplate.update(sql,
                user.getUsername(),
                user.getPassword(),
                user.getRealname(),
                user.getRole());
    }

    // 修改
    public void update(User user) {
        String sql = "UPDATE [user] set username=?,password=?,real_name=?,role=? where id=?";
        jdbcTemplate.update(
                sql,
                user.getUsername(),
                user.getPassword(),
                user.getRealname(),
                user.getRole(),
                user.getId()
        );
    }

    // 删除
    public void deleteById(Long id) {
        String sql = "delete from [user] where id=?";
        jdbcTemplate.update(sql, id);
    }

    // 根据ID查询
    public User findById(Long id) {
        String sql = "select * from [user] where id=?";
        return jdbcTemplate.queryForObject(sql, new BeanPropertyRowMapper<>(User.class), id);
    }

    // 查询全部
    public List<User> findAll() {
        String sql = "select * from [user]";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(User.class));
    }

    // 根据用户名查询（修复：查询不到返回null）
    public User findByUsername(String username) {
        String sql = "select * from [user] where username=?";
        try {
            return jdbcTemplate.queryForObject(sql, new BeanPropertyRowMapper<>(User.class), username);
        } catch (EmptyResultDataAccessException e) {
            return null; // 找不到返回null，不报错
        }
    }

    // 查询所有老师
    public List<User> findAllTeachers() {
        String sql = "select * from [user] where role='teacher'";
        return jdbcTemplate.query(sql, new BeanPropertyRowMapper<>(User.class));
    }

}