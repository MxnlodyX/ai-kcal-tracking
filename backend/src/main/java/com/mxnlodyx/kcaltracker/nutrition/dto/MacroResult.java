package com.mxnlodyx.kcaltracker.nutrition.dto;

/**
 * A record representing the result of a macro calculation.
 */
public record MacroResult(
    double protein,
    double carbs,
    double fat
) {
}