package com.apex.inventory.admin;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/users")
@PreAuthorize("hasRole('SYSTEM_ADMINISTRATOR')")
public class UserAdministrationController {
    private final UserAdministrationService service;
    public UserAdministrationController(UserAdministrationService service){this.service=service;}
    @GetMapping public List<UserAccount> list(){return service.list();}
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public UserAccount create(@AuthenticationPrincipal Jwt principal,@RequestBody UserRequests.CreateUser request){return service.create(userId(principal),request);}
    @PatchMapping("/{id}") public UserAccount update(@AuthenticationPrincipal Jwt principal,@PathVariable UUID id,@RequestBody UserRequests.UpdateUser request){return service.update(userId(principal),id,request);}
    private UUID userId(Jwt jwt){return UUID.fromString(jwt.getSubject());}
}
