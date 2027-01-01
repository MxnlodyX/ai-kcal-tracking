package com.mxnlodyx.kcaltracker.user;

import com.mxnlodyx.kcaltracker.user.dto.UserInformationRequest;
import com.mxnlodyx.kcaltracker.user.dto.UserInformationResponse;
import com.mxnlodyx.kcaltracker.user.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class UserController {

	private final UserService userService;

	public UserController(UserService userService) {
		this.userService = userService;
	}

	@GetMapping({ "/", "/api/me" })
	UserResponse currentUser(@AuthenticationPrincipal OidcUser user) {
		return new UserResponse(user.getSubject(), user.getEmail(), user.getFullName(), user.getPicture());
	}

	@GetMapping("/api/me/information")
	UserInformationResponse getUserInformation(@AuthenticationPrincipal OidcUser user) {
		return userService.getUserInformation(user.getSubject());
	}

	@PutMapping("/api/me/information")
	public UserInformationResponse updateUserInformation(@AuthenticationPrincipal OidcUser user,
			@Valid @RequestBody UserInformationRequest request) {
		return userService.updateUserInformation(user.getSubject(), request);
	}
}
