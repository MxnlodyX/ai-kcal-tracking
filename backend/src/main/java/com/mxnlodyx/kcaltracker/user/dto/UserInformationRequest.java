package com.mxnlodyx.kcaltracker.user.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

import com.mxnlodyx.kcaltracker.user.enums.ActivityLevel;
import com.mxnlodyx.kcaltracker.user.enums.DietMode;
import com.mxnlodyx.kcaltracker.user.enums.Sex;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Positive;

public record UserInformationRequest(
		@NotNull @Past LocalDate dateOfBirth,
		@NotNull Sex sex,
		@NotNull @Positive @Digits(integer = 3, fraction = 2) BigDecimal weight,
		@NotNull @Positive @Digits(integer = 3, fraction = 2) BigDecimal height,
		@NotNull ActivityLevel activityLevel,
		@NotNull DietMode dietMode
) {}
