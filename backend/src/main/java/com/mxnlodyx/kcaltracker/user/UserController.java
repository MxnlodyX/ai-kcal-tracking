package com.mxnlodyx.kcaltracker.user;

import com.mxnlodyx.kcaltracker.user.dto.UserResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UserController {

	@GetMapping({ "/", "/api/me" })
	UserResponse currentUser(@AuthenticationPrincipal OidcUser user) {
		return new UserResponse(user.getSubject(), user.getEmail(), user.getFullName(), user.getPicture());
	}
}
