package com.mxnlodyx.kcaltracker;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import com.mxnlodyx.kcaltracker.auth.GoogleOidcUserService;
import com.mxnlodyx.kcaltracker.user.User;
import com.mxnlodyx.kcaltracker.user.UserRepository;
import com.mxnlodyx.kcaltracker.user.enums.ActivityLevel;
import com.mxnlodyx.kcaltracker.user.enums.DietMode;
import com.mxnlodyx.kcaltracker.user.enums.Sex;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.oidc.userinfo.OidcUserRequest;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.OAuth2AccessToken;
import org.springframework.security.oauth2.core.oidc.OidcIdToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@Transactional
class GoogleUserPersistenceTests {

	@Autowired
	GoogleOidcUserService googleUsers;

	@Autowired
	ClientRegistrationRepository registrations;

	@Autowired
	UserRepository users;

	@Test
	void returningUserKeepsLocalIdWhenGoogleProfileChanges() {
		signIn(Map.of("sub", "123", "email", "old@example.org", "name", "Alex"));
		User first = users.findByGoogleSub("123").orElseThrow();
		assertThat(first.getId()).isNotNull();
		assertThat(first.getEmail()).isEqualTo("old@example.org");
		assertThat(first.getCreatedAt()).isNotNull();

		signIn(Map.of("sub", "123", "email", "new@example.org", "name", "Sam",
				"picture", "https://example.org/sam.jpg"));

		User updated = users.findByGoogleSub("123").orElseThrow();
		assertThat(updated.getId()).isEqualTo(first.getId());
		assertThat(updated.getCreatedAt()).isEqualTo(first.getCreatedAt());
		assertThat(updated.getLastLoginAt()).isAfterOrEqualTo(first.getLastLoginAt());
		assertThat(updated.getEmail()).isEqualTo("new@example.org");
		assertThat(updated.getDisplayName()).isEqualTo("Sam");
		assertThat(updated.getPictureUrl()).isEqualTo("https://example.org/sam.jpg");
	}

	@Test
	void signInPreservesUserTrackingFields() {
		signIn(Map.of("sub", "123"));
		User user = users.findByGoogleSub("123").orElseThrow();
		assertThat(user.getDateOfBirth()).isNull();
		assertThat(user.getSex()).isNull();
		assertThat(user.getActivityLevel()).isNull();
		assertThat(user.getWeight()).isNull();
		assertThat(user.getHeight()).isNull();
		assertThat(user.getDietMode()).isNull();
		assertThat(user.getKcalPerDay()).isNull();
		assertThat(user.getProteinPerDay()).isNull();
		assertThat(user.getCarbPerDay()).isNull();
		assertThat(user.getFatPerDay()).isNull();

		user.setWeight(new BigDecimal("72.35"));
		user.setHeight(new BigDecimal("175.50"));
		user.setDateOfBirth(LocalDate.of(1995, 3, 12));
		user.setSex(Sex.FEMALE);
		user.setActivityLevel(ActivityLevel.MODERATELY_ACTIVE);
		user.setDietMode(DietMode.MAINTAIN);
		user.setKcalPerDay(2100);
		user.setProteinPerDay(125);
		user.setCarbPerDay(220);
		user.setFatPerDay(80);
		users.saveAndFlush(user);

		signIn(Map.of("sub", "123", "name", "Updated name"));
		User reloaded = users.findByGoogleSub("123").orElseThrow();
		assertThat(reloaded.getDisplayName()).isEqualTo("Updated name");
		assertThat(reloaded.getWeight()).isEqualByComparingTo("72.35");
		assertThat(reloaded.getHeight()).isEqualByComparingTo("175.50");
		assertThat(reloaded.getDateOfBirth()).isEqualTo(LocalDate.of(1995, 3, 12));
		assertThat(reloaded.getSex()).isEqualTo(Sex.FEMALE);
		assertThat(reloaded.getActivityLevel()).isEqualTo(ActivityLevel.MODERATELY_ACTIVE);
		assertThat(reloaded.getDietMode()).isEqualTo(DietMode.MAINTAIN);
		assertThat(reloaded.getKcalPerDay()).isEqualTo(2100);
		assertThat(reloaded.getProteinPerDay()).isEqualTo(125);
		assertThat(reloaded.getCarbPerDay()).isEqualTo(220);
		assertThat(reloaded.getFatPerDay()).isEqualTo(80);
	}

	@Test
	void differentSubjectsWithTheSameEmailHaveSeparateAccounts() {
		signIn(Map.of("sub", "123", "email", "shared@example.org"));
		signIn(Map.of("sub", "456", "email", "shared@example.org"));

		User first = users.findByGoogleSub("123").orElseThrow();
		User second = users.findByGoogleSub("456").orElseThrow();
		assertThat(second.getId()).isNotEqualTo(first.getId());
		assertThat(second.getEmail()).isEqualTo(first.getEmail());
	}

	@Test
	@Transactional(propagation = Propagation.NOT_SUPPORTED)
	void concurrentFirstSignInsBothSucceedWithOneLocalAccount() throws Exception {
		var start = new CyclicBarrier(2);
		String subject = "concurrent-login";
		try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
			Callable<Long> attempt = () -> {
				start.await(10, TimeUnit.SECONDS);
				signIn(Map.of("sub", subject, "email", "concurrent@example.org"));
				return users.findByGoogleSub(subject).orElseThrow().getId();
			};
			var first = executor.submit(attempt);
			var second = executor.submit(attempt);
			assertThat(first.get(15, TimeUnit.SECONDS)).isEqualTo(second.get(15, TimeUnit.SECONDS));
		}
		finally {
			users.findByGoogleSub(subject).ifPresent(users::delete);
		}
	}

	private void signIn(Map<String, Object> claims) {
		// Use only the supplied ID token claims so this test never calls Google.
		var google = ClientRegistration.withClientRegistration(registrations.findByRegistrationId("google"))
				.userInfoUri("").build();
		Instant now = Instant.now();
		var accessToken = new OAuth2AccessToken(OAuth2AccessToken.TokenType.BEARER, "test", now, now.plusSeconds(60));
		var idToken = new OidcIdToken("test-id", now, now.plusSeconds(60), claims);
		var user = googleUsers.loadUser(new OidcUserRequest(google, accessToken, idToken));
		assertThat(user.getSubject()).isEqualTo(claims.get("sub"));
	}
}
