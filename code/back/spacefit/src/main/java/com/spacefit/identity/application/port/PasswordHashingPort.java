package com.spacefit.identity.application.port;

import com.spacefit.identity.domain.user.PasswordHash;

public interface PasswordHashingPort {

	PasswordHash encode(char[] rawPassword);
}
