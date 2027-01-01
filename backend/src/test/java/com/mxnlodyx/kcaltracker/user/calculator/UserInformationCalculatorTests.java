package com.mxnlodyx.kcaltracker.user.calculator;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

import com.mxnlodyx.kcaltracker.user.dto.UserInformationRequest;
import com.mxnlodyx.kcaltracker.user.enums.ActivityLevel;
import com.mxnlodyx.kcaltracker.user.enums.DietMode;
import com.mxnlodyx.kcaltracker.user.enums.Sex;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;
import static org.assertj.core.api.Assertions.within;

class UserInformationCalculatorTests {

	private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-07-01T12:00:00Z"), ZoneOffset.UTC);
	private static final LocalDate BIRTHDAY = LocalDate.of(1996, 7, 1);

	private UserInformationRequest profile(DietMode mode) {
		return new UserInformationRequest(BIRTHDAY, Sex.MALE, BigDecimal.valueOf(70), BigDecimal.valueOf(175),
				ActivityLevel.MODERATELY_ACTIVE, mode);
	}

	@Test
	void countsCompletedYearsOnEitherSideOfABirthday() {
		var request = profile(DietMode.MAINTAIN);
		var yesterday = Clock.fixed(Instant.parse("2026-06-30T12:00:00Z"), ZoneOffset.UTC);
		assertThat(new UserInformationCalculator(request, yesterday).calculateAge()).isEqualTo(29);
		assertThat(new UserInformationCalculator(request, CLOCK).calculateAge()).isEqualTo(30);
	}

	@Test
	void convertsCentimetersOnlyForBmi() {
		var calculator = new UserInformationCalculator(profile(DietMode.MAINTAIN), CLOCK);
		assertThat(calculator.calculateBMI()).isCloseTo(22.857142857, within(0.000001));
		assertThat(calculator.calculateBMR()).isEqualTo(1648.75);
	}

	@ParameterizedTest
	@CsvSource({
			"SEDENTARY, 1.2",
			"LIGHTLY_ACTIVE, 1.375",
			"MODERATELY_ACTIVE, 1.55",
			"VERY_ACTIVE, 1.725",
			"EXTRA_ACTIVE, 1.9"
	})
	void appliesActivityFactorToRestingEnergy(ActivityLevel activity, double multiplier) {
		var request = new UserInformationRequest(BIRTHDAY, Sex.FEMALE, BigDecimal.valueOf(70),
				BigDecimal.valueOf(175), activity, DietMode.MAINTAIN);
		var calculator = new UserInformationCalculator(request, CLOCK);
		assertThat(calculator.calculateBMR()).isEqualTo(1482.75);
		assertThat(calculator.calculateTDEE()).isCloseTo(1482.75 * multiplier, within(0.000001));
	}

	@ParameterizedTest
	@CsvSource({"MAINTAIN, 2555.5625", "LOSE_WEIGHT, 2055.5625", "GAIN_WEIGHT, 3055.5625"})
	void adjustsCaloriesAndPreservesTotalEnergyInMacros(DietMode mode, double expected) {
		var calculator = new UserInformationCalculator(profile(mode), CLOCK);
		assertThat(calculator.calculateCalorieGoal()).isCloseTo(expected, within(0.000001));
		var macros = calculator.calculateMacros();
		assertThat(macros.protein() * 4).isCloseTo(expected * 0.30, within(0.000001));
		assertThat(macros.carbs() * 4).isCloseTo(expected * 0.40, within(0.000001));
		assertThat(macros.fat() * 9).isCloseTo(expected * 0.30, within(0.000001));
	}

	@Test
	void supportsCustomAdjustmentsAndMacroShares() {
		var settings = new NutritionSettings(250, 150, 25, 50, 25);
		var loss = new UserInformationCalculator(profile(DietMode.LOSE_WEIGHT), CLOCK, settings);
		var gain = new UserInformationCalculator(profile(DietMode.GAIN_WEIGHT), CLOCK, settings);
		assertThat(loss.calculateCalorieGoal()).isCloseTo(2305.5625, within(0.000001));
		assertThat(gain.calculateCalorieGoal()).isCloseTo(2705.5625, within(0.000001));
		assertThat(loss.calculateMacros().carbs()).isCloseTo(2305.5625 * 0.5 / 4, within(0.000001));
	}

	@Test
	void rejectsInvalidSettings() {
		assertThatIllegalArgumentException().isThrownBy(() -> new NutritionSettings(-1, 0, 30, 40, 30));
		assertThatIllegalArgumentException().isThrownBy(() -> new NutritionSettings(0, 0, 30, 40, 40));
		assertThatIllegalArgumentException().isThrownBy(() -> new NutritionSettings(0, 0, -5, 65, 40));
	}

	@Test
	void rejectsUnderageEnergyTargets() {
		var request = new UserInformationRequest(LocalDate.of(2008, 7, 2), Sex.MALE, BigDecimal.valueOf(70),
				BigDecimal.valueOf(175), ActivityLevel.MODERATELY_ACTIVE, DietMode.MAINTAIN);
		var calculator = new UserInformationCalculator(request, CLOCK);
		assertThatIllegalArgumentException().isThrownBy(calculator::calculateCalorieGoal).withMessageContaining("18");
	}

	@Test
	void rejectsLowTargetsBeforeCalculatingMacros() {
		var request = new UserInformationRequest(LocalDate.of(1961, 7, 1), Sex.FEMALE, BigDecimal.valueOf(55),
				BigDecimal.valueOf(155), ActivityLevel.SEDENTARY, DietMode.LOSE_WEIGHT);
		var calculator = new UserInformationCalculator(request, CLOCK);
		assertThat(calculator.calculateTDEE()).isCloseTo(1239.3, within(0.000001));
		assertThatIllegalArgumentException().isThrownBy(calculator::calculateCalorieGoal).withMessageContaining("1000");
		assertThatIllegalArgumentException().isThrownBy(calculator::calculateMacros);
	}

	@Test
	void rejectsZeroHeightWhenCalledOutsideBeanValidation() {
		var request = new UserInformationRequest(BIRTHDAY, Sex.MALE, BigDecimal.valueOf(70),
				BigDecimal.ZERO, ActivityLevel.SEDENTARY, DietMode.MAINTAIN);
		assertThatIllegalArgumentException().isThrownBy(() -> new UserInformationCalculator(request, CLOCK));
	}
}
