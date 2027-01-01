package com.mxnlodyx.kcaltracker.user;

import com.mxnlodyx.kcaltracker.user.calculator.UserInformationCalculator;
import com.mxnlodyx.kcaltracker.user.calculator.UserInformationCalculator.DailyTargets;
import com.mxnlodyx.kcaltracker.user.dto.UserInformationRequest;
import com.mxnlodyx.kcaltracker.user.dto.UserInformationResponse;

import org.jspecify.annotations.Nullable;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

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

	@Transactional
	public UserInformationResponse updateUserInformation(String googleSub, UserInformationRequest request) {
		User user = users.findByGoogleSub(googleSub)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

		DailyTargets targets;
		try {
			targets = new UserInformationCalculator(request).calculateDailyTargets();
		}
		catch (IllegalArgumentException ex) {
			throw new ResponseStatusException(HttpStatus.BAD_REQUEST, ex.getMessage(), ex);
		}

		user.setDateOfBirth(request.dateOfBirth());
		user.setSex(request.sex());
		user.setWeight(request.weight());
		user.setHeight(request.height());
		user.setActivityLevel(request.activityLevel());
		user.setDietMode(request.dietMode());
		user.setKcalPerDay(roundTarget(targets.kcal()));
		user.setProteinPerDay(roundTarget(targets.macros().protein()));
		user.setCarbPerDay(roundTarget(targets.macros().carbs()));
		user.setFatPerDay(roundTarget(targets.macros().fat()));

		return UserInformationResponse.from(user);
	}

	private static int roundTarget(double value) {
		return Math.toIntExact(Math.round(value));
	}

	public UserInformationResponse getUserInformation(String userGoogleSub) {
		return users.findByGoogleSub(userGoogleSub)
				.map(UserInformationResponse::from)
				.orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
	}
}
