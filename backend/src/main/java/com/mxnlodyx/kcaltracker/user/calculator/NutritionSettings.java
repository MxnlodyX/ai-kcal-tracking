package com.mxnlodyx.kcaltracker.user.calculator;

import com.mxnlodyx.kcaltracker.user.enums.DietMode;

/** Daily adjustments in kcal and macronutrient shares as whole percentages of energy. */
public record NutritionSettings(int deficitKcal, int surplusKcal, int proteinPercent, int carbPercent, int fatPercent) {

	public static final NutritionSettings DEFAULT = new NutritionSettings(500, 500, 30, 40, 30);

	public NutritionSettings {
		if (deficitKcal < 0 || surplusKcal < 0) {
			throw new IllegalArgumentException("Calorie adjustments must be nonnegative");
		}
		if (proteinPercent < 0 || carbPercent < 0 || fatPercent < 0
				|| (long) proteinPercent + carbPercent + fatPercent != 100) {
			throw new IllegalArgumentException("Macro percentages must be nonnegative and total 100");
		}
	}

	int adjustmentFor(DietMode mode) {
		return switch (mode) {
			case MAINTAIN -> 0;
			case GAIN_WEIGHT -> surplusKcal;
			case LOSE_WEIGHT -> -deficitKcal;
		};
	}
}
