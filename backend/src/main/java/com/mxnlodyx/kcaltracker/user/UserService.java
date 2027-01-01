package com.mxnlodyx.kcaltracker.user;

import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

	private final UserRepository users;

	public UserService(UserRepository users) {
		this.users = users;
	}

	@Transactional
	public void syncGoogleUser(OidcUser user) {
		users.upsertGoogleUser(user.getSubject(), user.getEmail(), user.getFullName(), user.getPicture());
	}
}
