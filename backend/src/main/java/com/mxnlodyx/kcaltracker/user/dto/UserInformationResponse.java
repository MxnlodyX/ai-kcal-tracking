package com.mxnlodyx.kcaltracker.user.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.mxnlodyx.kcaltracker.user.User;
import com.mxnlodyx.kcaltracker.user.enums.ActivityLevel;
import com.mxnlodyx.kcaltracker.user.enums.DietMode;
import com.mxnlodyx.kcaltracker.user.enums.Sex;

public record UserInformationResponse(
		LocalDate dateOfBirth,
		Sex sex,
		BigDecimal weight,
		BigDecimal height,
		ActivityLevel activityLevel,
		DietMode dietMode,
		Integer kcalPerDay,
		Integer proteinPerDay,
		Integer carbPerDay,
		Integer fatPerDay

) {
	public static UserInformationResponse from(User user) {
		return new UserInformationResponse(user.getDateOfBirth(), user.getSex(), user.getWeight(),
				user.getHeight(), user.getActivityLevel(), user.getDietMode(), user.getKcalPerDay(),
				user.getProteinPerDay(), user.getCarbPerDay(), user.getFatPerDay());
	}
}
