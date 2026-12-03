package com.rms.order.integration.port;

import java.util.Optional;

public interface UserLookup {
    Optional<UserView> findUser(Long id);

    Optional<UserView> findCurrentUser(String accessToken);

    record UserView(Long id, String role, boolean active) {
    }
}
