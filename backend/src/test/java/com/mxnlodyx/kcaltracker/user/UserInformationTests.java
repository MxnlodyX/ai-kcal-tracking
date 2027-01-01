package com.mxnlodyx.kcaltracker.user;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import com.mxnlodyx.kcaltracker.user.dto.UserInformationRequest;
import com.mxnlodyx.kcaltracker.user.dto.UserInformationResponse;
import com.mxnlodyx.kcaltracker.user.enums.ActivityLevel;
import com.mxnlodyx.kcaltracker.user.enums.DietMode;
import com.mxnlodyx.kcaltracker.user.enums.Sex;
import jakarta.validation.Validation;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class UserInformationTests {

	@Test
	void rejectsMissingEnumsFutureBirthDateAndNonPositiveMeasurements() {
		var request = new UserInformationRequest(LocalDate.now().plusDays(1), null,
				BigDecimal.ZERO, BigDecimal.TEN.negate(), null, null);

		try (var factory = Validation.buildDefaultValidatorFactory()) {
			assertThat(factory.getValidator().validate(request))
					.extracting(violation -> violation.getPropertyPath().toString())
					.containsExactlyInAnyOrder("dateOfBirth", "sex", "weight", "height", "activityLevel", "dietMode");
		}
	}

	@Test
	void returnsStoredProfileAndTargetsWithoutRecalculatingThem() {
		var user = new User();
		user.setDateOfBirth(LocalDate.of(1995, 3, 12));
		user.setSex(Sex.FEMALE);
		user.setWeight(new BigDecimal("72.35"));
		user.setHeight(new BigDecimal("175.50"));
		user.setActivityLevel(ActivityLevel.MODERATELY_ACTIVE);
		user.setDietMode(DietMode.MAINTAIN);
		user.setKcalPerDay(2100);
		user.setProteinPerDay(125);
		user.setCarbPerDay(220);
		user.setFatPerDay(80);

		var users = mock(UserRepository.class);
		when(users.findByGoogleSub("owner")).thenReturn(Optional.of(user));

		var response = new UserService(users).getUserInformation("owner");

		assertThat(response).isEqualTo(new UserInformationResponse(
				LocalDate.of(1995, 3, 12), Sex.FEMALE, new BigDecimal("72.35"), new BigDecimal("175.50"),
				ActivityLevel.MODERATELY_ACTIVE, DietMode.MAINTAIN, 2100, 125, 220, 80));
	}
}
