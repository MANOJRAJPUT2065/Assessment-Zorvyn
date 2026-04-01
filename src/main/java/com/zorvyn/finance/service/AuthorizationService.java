package com.zorvyn.finance.service;

import com.zorvyn.finance.domain.Role;
import com.zorvyn.finance.exception.ApiException;
import com.zorvyn.finance.security.RequestUser;
import java.util.Arrays;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
/**
 * Central role gate used by controllers before delegating to business services.
 */
public class AuthorizationService {

    public void requireAnyRole(RequestUser user, Role... roles) {
        Set<Role> allowed = Set.copyOf(Arrays.asList(roles));
        if (!allowed.contains(user.role())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You do not have permission to perform this action.");
        }
    }
}
