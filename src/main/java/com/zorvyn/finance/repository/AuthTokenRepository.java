package com.zorvyn.finance.repository;

import com.zorvyn.finance.domain.AuthToken;
import com.zorvyn.finance.domain.User;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuthTokenRepository extends JpaRepository<AuthToken, String> {

    Optional<AuthToken> findByToken(String token);

    void deleteByUser(User user);
}
