package com.spacefit.identity.application.port;

import com.spacefit.identity.domain.user.NormalizedEmail;

public interface AuthenticationPort {

	boolean authenticate(NormalizedEmail email, char[] rawPassword);
}
