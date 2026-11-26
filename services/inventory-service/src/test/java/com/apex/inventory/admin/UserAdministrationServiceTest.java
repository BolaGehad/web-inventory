package com.apex.inventory.admin;

import com.apex.inventory.branch.BranchRequests;
import com.apex.inventory.branch.BranchService;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import java.util.List;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UserAdministrationServiceTest {
    @Test void hashesInitialPasswordAndAssignsDocumentedRoleAndBranches() {
        var repository=mock(UserAdministrationRepository.class);var branches=mock(BranchService.class);var encoder=mock(PasswordEncoder.class);
        var service=new UserAdministrationService(repository,branches,encoder);UUID admin=UUID.randomUUID(),id=UUID.randomUUID(),branch=UUID.randomUUID();
        var created=new java.util.concurrent.atomic.AtomicReference<UserAccount>();
        when(encoder.encode("strong-initial-password")).thenReturn("{bcrypt}hash");
        doAnswer(call->{created.set(new UserAccount(call.getArgument(0),call.getArgument(1),call.getArgument(2),true,List.of("INVENTORY_MANAGER"),List.of()));return null;}).when(repository).create(any(UUID.class),anyString(),anyString(),anyString());
        when(repository.findAll()).thenAnswer(call->List.of(created.get()));
        var result=service.create(admin,new UserRequests.CreateUser("Asha Manager","Asha@example.test","strong-initial-password","INVENTORY_MANAGER",List.of(branch)));
        assertEquals(created.get(),result);
        verify(repository).create(any(UUID.class),eq("Asha Manager"),eq("asha@example.test"),eq("{bcrypt}hash"));
        verify(repository).replaceRole(any(UUID.class),eq("INVENTORY_MANAGER"));
        verify(branches).replaceUserBranches(any(UUID.class),eq(admin),eq(new BranchRequests.ReplaceUserBranches(List.of(branch))));
    }

    @Test void validatesPasswordAndCanonicalRole() {
        var service=new UserAdministrationService(mock(UserAdministrationRepository.class),mock(BranchService.class),mock(PasswordEncoder.class));
        assertThrows(IllegalArgumentException.class,()->service.create(UUID.randomUUID(),new UserRequests.CreateUser("Asha","asha@example.test","short","INVENTORY_STAFF",List.of(UUID.randomUUID()))));
        assertThrows(IllegalArgumentException.class,()->service.create(UUID.randomUUID(),new UserRequests.CreateUser("Asha","asha@example.test","long-enough-password","ADMIN",List.of())));
    }

    @Test void preventsDemotingTheFinalAdministratorAndSelfLockout() {
        var repository=mock(UserAdministrationRepository.class);var adminId=UUID.randomUUID();
        var administrator=new UserAccount(adminId,"Admin User","admin@example.test",true,List.of("SYSTEM_ADMINISTRATOR"),List.of());
        when(repository.findAll()).thenReturn(List.of(administrator));when(repository.activeAdministratorCount()).thenReturn(1);
        var service=new UserAdministrationService(repository,mock(BranchService.class),mock(PasswordEncoder.class));
        assertThrows(IllegalArgumentException.class,()->service.update(adminId,adminId,new UserRequests.UpdateUser(null,"INVENTORY_MANAGER",null,null)));
        assertThrows(IllegalArgumentException.class,()->service.update(UUID.randomUUID(),adminId,new UserRequests.UpdateUser(null,null,false,null)));
        verify(repository).lockActiveAdministrators();
        verify(repository,never()).replaceRole(any(),anyString());
    }
}
