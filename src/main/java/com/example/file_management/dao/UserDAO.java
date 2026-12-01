package com.example.file_management.dao;
import com.example.file_management.model.User;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;
import java.sql.Timestamp;
import java.util.List;

@Repository
public class UserDAO {

    private static final RowMapper<User> USER_MAPPER=(rs,rowNum) -> {
        User user=new User();
        user.setUserId(rs.getLong("user_id"));
        user.setUsername(rs.getString("username"));
        user.setEmail(rs.getString("email"));
        user.setPassword(rs.getString("password"));
        Timestamp createdAt=rs.getTimestamp("created_at");
        if (createdAt!=null) {
            user.setCreatedAt(createdAt.toLocalDateTime());
        }
        return user;
    };

    private final JdbcTemplate jdbcTemplate;

    //jdbc injection
    public UserDAO(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate=jdbcTemplate;
    }

    public int save(User user) {
        String sql="insert into users (username, email, password) values (?, ?, ?)";
        return jdbcTemplate.update(sql, user.getUsername(), user.getEmail(), user.getPassword());
    }

    public boolean existsByEmail(String email) {
        Integer count=jdbcTemplate.queryForObject("select count(*) from users where email = ?", Integer.class, email);
        return count!=null&&count>0;
    }

    public User findByEmail(String email) {
        return findOne("select * from users where email = ?", email);
    }

    public User findById(Long userId) {
        return findOne("select * from users where user_id = ?", userId);
    }

    public int updatePassword(Long userId,String hashedPassword) 
    {
        return jdbcTemplate.update("update users set password = ? where user_id = ?",hashedPassword,userId);
    }

    public int updateUsername(Long userId,String username) {
        return jdbcTemplate.update("update users set username = ? where user_id = ?",username,userId);
    }

    public List<User> findAllExcept(Long userId) {
        return jdbcTemplate.query("select * from users where user_id <> ? order by username",USER_MAPPER,userId);
    }

    private User findOne(String sql,Object arg)
     {
        List<User> users = jdbcTemplate.query(sql,USER_MAPPER,arg);
        return users.isEmpty() ? null:users.get(0);
    }
}