package com.apex.inventory.admin;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Repository
public class UserAdministrationRepository {
    private final JdbcTemplate jdbc;
    public UserAdministrationRepository(JdbcTemplate jdbc) { this.jdbc=jdbc; }

    public List<UserAccount> findAll() {
        var rows=jdbc.queryForList("SELECT u.id,u.display_name,u.email,u.enabled,r.name role_name,b.id branch_id,b.code branch_code,b.name branch_name FROM users u LEFT JOIN user_roles ur ON ur.user_id=u.id LEFT JOIN roles r ON r.id=ur.role_id LEFT JOIN user_branches ub ON ub.user_id=u.id LEFT JOIN branches b ON b.id=ub.branch_id ORDER BY LOWER(u.display_name),u.id,r.name,b.code");
        Map<UUID,Accumulator> users=new LinkedHashMap<>();
        for(Map<String,Object> row:rows){
            UUID id=(UUID)row.get("id");
            Accumulator user=users.computeIfAbsent(id,key->new Accumulator(id,(String)row.get("display_name"),(String)row.get("email"),(Boolean)row.get("enabled")));
            if(row.get("role_name")!=null)user.roles.add((String)row.get("role_name"));
            if(row.get("branch_id")!=null){UUID branchId=(UUID)row.get("branch_id");user.branches.putIfAbsent(branchId,new UserAccount.BranchAssignment(branchId,(String)row.get("branch_code"),(String)row.get("branch_name")));}
        }
        return users.values().stream().map(Accumulator::toAccount).toList();
    }

    public boolean exists(UUID id){return Boolean.TRUE.equals(jdbc.queryForObject("SELECT EXISTS(SELECT 1 FROM users WHERE id=?)",Boolean.class,id));}
    public void lockActiveAdministrators(){jdbc.query("SELECT u.id FROM users u JOIN user_roles ur ON ur.user_id=u.id JOIN roles r ON r.id=ur.role_id WHERE u.enabled AND r.name='SYSTEM_ADMINISTRATOR' ORDER BY u.id FOR UPDATE OF u",(rs,row)->rs.getObject(1,UUID.class));}
    public int activeAdministratorCount(){return jdbc.queryForObject("SELECT COUNT(DISTINCT u.id) FROM users u JOIN user_roles ur ON ur.user_id=u.id JOIN roles r ON r.id=ur.role_id WHERE u.enabled AND r.name='SYSTEM_ADMINISTRATOR'",Integer.class);}
    public UUID create(UUID id,String name,String email,String passwordHash){jdbc.update("INSERT INTO users(id,display_name,email,password_hash) VALUES(?,?,?,?)",id,name,email,passwordHash);return id;}
    public void replaceRole(UUID userId,String role){jdbc.update("DELETE FROM user_roles WHERE user_id=?",userId);int count=jdbc.update("INSERT INTO user_roles(user_id,role_id) SELECT ?,id FROM roles WHERE name=?",userId,role);if(count!=1)throw new IllegalArgumentException("Unknown role");}
    public void update(UUID id,String name,boolean enabled){jdbc.update("UPDATE users SET display_name=?,enabled=?,updated_at=CURRENT_TIMESTAMP WHERE id=?",name,enabled,id);}
    private static final class Accumulator{
        final UUID id;final String name,email;final boolean enabled;final List<String> roles=new ArrayList<>();final Map<UUID,UserAccount.BranchAssignment> branches=new LinkedHashMap<>();
        Accumulator(UUID id,String name,String email,boolean enabled){this.id=id;this.name=name;this.email=email;this.enabled=enabled;}
        UserAccount toAccount(){return new UserAccount(id,name,email,enabled,List.copyOf(roles),List.copyOf(branches.values()));}
    }
}
