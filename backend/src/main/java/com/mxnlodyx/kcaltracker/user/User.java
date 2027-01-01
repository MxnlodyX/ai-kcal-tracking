package com.mxnlodyx.kcaltracker.user;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;

import com.mxnlodyx.kcaltracker.user.enums.ActivityLevel;
import com.mxnlodyx.kcaltracker.user.enums.DietMode;
import com.mxnlodyx.kcaltracker.user.enums.Sex;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "users")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class User {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "google_sub", nullable = false, unique = true, updatable = false)
	private String googleSub;

	private String email;

	@Column(name = "display_name")
	private String displayName;

	@Column(name = "picture_url")
	private String pictureUrl;

	@Setter
	@Past
	@Column(name = "date_of_birth")
	private LocalDate dateOfBirth;

	@Setter
	@Enumerated(EnumType.STRING)
	@Column(length = 10)
	private Sex sex;

	/** Weight in kilograms. */
	@Setter
	@Positive
	@Column(precision = 5, scale = 2)
	private BigDecimal weight;

	/** Height in centimeters. */
	@Setter
	@Positive
	@Column(precision = 5, scale = 2)
	private BigDecimal height;

	@Setter
	@Enumerated(EnumType.STRING)
	@Column(name = "activity_level", length = 30)
	private ActivityLevel activityLevel;

	@Setter
	@Enumerated(EnumType.STRING)
	@Column(name = "diet_mode", length = 50)
	private DietMode dietMode;

	@Setter
	@Positive
	@Column(name = "kcal_per_day")
	private Integer kcalPerDay;

	// Daily macronutrient targets in grams.
	@Setter
	@PositiveOrZero
	@Column(name = "protein_per_day")
	private Integer proteinPerDay;

	@Setter
	@PositiveOrZero
	@Column(name = "carb_per_day")
	private Integer carbPerDay;

	@Setter
	@PositiveOrZero
	@Column(name = "fat_per_day")
	private Integer fatPerDay;

	@Column(name = "created_at", nullable = false, insertable = false, updatable = false)
	private Instant createdAt;

	@Column(name = "last_login_at", nullable = false, insertable = false, updatable = false)
	private Instant lastLoginAt;
}
