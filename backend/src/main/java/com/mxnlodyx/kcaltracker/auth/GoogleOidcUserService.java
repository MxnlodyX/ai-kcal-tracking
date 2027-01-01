package com.mxnlodyx.kcaltracker.auth;

import com.mxnlodyx.kcaltracker.user.UserService;
import org.springframework.dao.DataAccessException;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserService;
import org.springframework.security.oauth2.core.OAuth2AuthenticationException;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.TransactionException;

@Service
public class GoogleOidcUserService extends OidcUserService {

	private final UserService users;

	public GoogleOidcUserService(UserService users) {
		this.users = users;
	}

	@Override
	public OidcUser loadUser(OidcUserRequest request) {
		OidcUser user = super.loadUser(request);
		if ("google".equals(request.getClientRegistration().getRegistrationId())) {
			try {
				users.syncGoogleUser(user);
			}
			catch (DataAccessException | TransactionException ex) {
				throw new OAuth2AuthenticationException(new OAuth2Error("profile_sync_failed"),
						"Could not save the user profile", ex);
			}
		}
		return user;
	}
}
