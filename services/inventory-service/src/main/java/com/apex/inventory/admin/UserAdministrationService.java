package com.apex.inventory.admin;

import com.apex.inventory.branch.BranchRequests;
import com.apex.inventory.branch.BranchService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class UserAdministrationService {
    private static final Set<String> ROLES=Set.of("INVENTORY_STAFF","INVENTORY_MANAGER","SYSTEM_ADMINISTRATOR");
    private final UserAdministrationRepository repository;
    private final BranchService branches;
    private final PasswordEncoder passwords;
    public UserAdministrationService(UserAdministrationRepository repository,BranchService branches,PasswordEncoder passwords){this.repository=repository;this.branches=branches;this.passwords=passwords;}

    @Transactional(readOnly=true) public List<UserAccount> list(){return repository.findAll();}

    @Transactional public UserAccount create(UUID adminId,UserRequests.CreateUser request){
        if(request==null)throw new IllegalArgumentException("User details are required");
        String name=normalizeName(request.displayName());String email=normalizeEmail(request.email());String password=validatePassword(request.password());String role=validateRole(request.role());UUID id=UUID.randomUUID();
        try{repository.create(id,name,email,passwords.encode(password));repository.replaceRole(id,role);}catch(DataIntegrityViolationException error){throw new ResponseStatusException(HttpStatus.CONFLICT,"An account already uses this email",error);}
        branches.replaceUserBranches(id,adminId,new BranchRequests.ReplaceUserBranches(request.branchIds()==null?List.of():request.branchIds()));
        return find(id);
    }

    @Transactional public UserAccount update(UUID adminId,UUID targetId,UserRequests.UpdateUser request){
        if(request==null||(request.displayName()==null&&request.role()==null&&request.enabled()==null&&request.branchIds()==null))throw new IllegalArgumentException("At least one user field must be provided");
        UserAccount current=find(targetId);String name=request.displayName()==null?current.displayName():normalizeName(request.displayName());String role=request.role()==null?singleRole(current):validateRole(request.role());boolean enabled=request.enabled()==null?current.enabled():request.enabled();
        boolean wasAdministrator=current.roles().contains("SYSTEM_ADMINISTRATOR"),willBeAdministrator=role.equals("SYSTEM_ADMINISTRATOR");
        if(adminId.equals(targetId)&&(!enabled||!willBeAdministrator))throw new IllegalArgumentException("You cannot deactivate or demote your own administrator account");
        if(wasAdministrator&&current.enabled()&&(!enabled||!willBeAdministrator)){
            repository.lockActiveAdministrators();
            if(repository.activeAdministratorCount()<=1)throw new IllegalArgumentException("At least one active system administrator must remain");
        }
        repository.update(targetId,name,enabled);if(!role.equals(singleRole(current)))repository.replaceRole(targetId,role);
        if(request.branchIds()!=null)branches.replaceUserBranches(targetId,adminId,new BranchRequests.ReplaceUserBranches(request.branchIds()));
        return find(targetId);
    }

    private UserAccount find(UUID id){return repository.findAll().stream().filter(user->user.id().equals(id)).findFirst().orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"User not found"));}
    private static String singleRole(UserAccount user){if(user.roles().size()!=1)throw new IllegalStateException("User must have exactly one canonical role");return user.roles().getFirst();}
    private static String validateRole(String value){if(value==null||!ROLES.contains(value))throw new IllegalArgumentException("Role must be one of the documented inventory roles");return value;}
    private static String normalizeName(String value){if(value==null||value.isBlank()||value.trim().length()>120)throw new IllegalArgumentException("Display name must contain 1–120 characters");return value.trim();}
    private static String normalizeEmail(String value){if(value==null||value.isBlank())throw new IllegalArgumentException("Email is required");String email=value.trim().toLowerCase(Locale.ROOT);if(email.length()>254||!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))throw new IllegalArgumentException("A valid email address is required");return email;}
    private static String validatePassword(String value){if(value==null||value.length()<12||value.length()>72)throw new IllegalArgumentException("Initial password must contain 12–72 characters");return value;}
}
