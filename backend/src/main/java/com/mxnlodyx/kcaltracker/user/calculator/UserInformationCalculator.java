package com.mxnlodyx.kcaltracker.user.calculator;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.Period;
import java.util.Objects;

import com.mxnlodyx.kcaltracker.nutrition.dto.MacroResult;
import com.mxnlodyx.kcaltracker.user.dto.UserInformationRequest;

/** Adult estimates using kilograms, centimeters and kcal per day. */
public record UserInformationCalculator(UserInformationRequest userInformation, Clock clock, NutritionSettings settings) {

	// Rejection threshold used by the NIDDK Body Weight Planner.
	private static final int MIN_GOAL_KCAL = 1_000;

	public UserInformationCalculator(UserInformationRequest userInformation) {
		this(userInformation, Clock.systemDefaultZone());
	}

	public UserInformationCalculator(UserInformationRequest userInformation, Clock clock) {
		this(userInformation, clock, NutritionSettings.DEFAULT);
	}

	public UserInformationCalculator {
		Objects.requireNonNull(userInformation, "userInformation");
		Objects.requireNonNull(clock, "clock");
		Objects.requireNonNull(settings, "settings");
		Objects.requireNonNull(userInformation.dateOfBirth(), "dateOfBirth");
		Objects.requireNonNull(userInformation.sex(), "sex");
		Objects.requireNonNull(userInformation.activityLevel(), "activityLevel");
		Objects.requireNonNull(userInformation.dietMode(), "dietMode");
		requirePositive(userInformation.weight(), "weight");
		requirePositive(userInformation.height(), "height");
	}

	private static void requirePositive(BigDecimal value, String field) {
		if (value == null || !Double.isFinite(value.doubleValue()) || value.doubleValue() <= 0) {
			throw new IllegalArgumentException(field + " must be a positive, finite number");
		}
	}

	public int calculateAge() {
		return Period.between(userInformation.dateOfBirth(), LocalDate.now(clock)).getYears();
	}

	public double calculateBMI() {
		double heightInMeters = userInformation.height().doubleValue() / 100.0;
		return userInformation.weight().doubleValue() / (heightInMeters * heightInMeters);
	}

	/** Mifflin-St Jeor estimate of resting energy expenditure. */
	public double calculateBMR() {
		int age = calculateAge();
		if (age < 18) {
			throw new IllegalArgumentException("Energy estimates require an age of at least 18");
		}
		double weightKg = userInformation.weight().doubleValue();
		double heightCm = userInformation.height().doubleValue();
		int adjustment = switch (userInformation.sex()) {
			case MALE -> 5;
			case FEMALE -> -161;
		};
		return 10 * weightKg + 6.25 * heightCm - 5 * age + adjustment;
	}

	public double calculateTDEE() {
		return calculateBMR() * userInformation.activityLevel().getMultiplier();
	}

	public double calculateCalorieGoal() {
		double goal = calculateTDEE() + settings.adjustmentFor(userInformation.dietMode());
		if (!Double.isFinite(goal) || goal < MIN_GOAL_KCAL) {
			throw new IllegalArgumentException("Calorie goal must be finite and at least " + MIN_GOAL_KCAL + " kcal/day");
		}
		return goal;
	}

	/** Returns grams per day, retaining fractional grams until display or persistence. */
	public MacroResult calculateMacros() {
		return calculateDailyTargets().macros();
	}

	public record DailyTargets(double kcal, MacroResult macros) {}

	public DailyTargets calculateDailyTargets() {
		double kcal = calculateCalorieGoal();
		double kcalPerPercent = kcal / 100.0;
		var macros = new MacroResult(
				kcalPerPercent * settings.proteinPercent() / 4,
				kcalPerPercent * settings.carbPercent() / 4,
				kcalPerPercent * settings.fatPercent() / 9);
		return new DailyTargets(kcal, macros);
	}
}
