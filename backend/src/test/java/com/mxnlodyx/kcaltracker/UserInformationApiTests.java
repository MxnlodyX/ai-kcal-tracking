package com.mxnlodyx.kcaltracker;

import java.time.LocalDate;

import com.jayway.jsonpath.JsonPath;
import com.mxnlodyx.kcaltracker.user.User;
import com.mxnlodyx.kcaltracker.user.UserRepository;
import com.mxnlodyx.kcaltracker.user.enums.ActivityLevel;
import com.mxnlodyx.kcaltracker.user.enums.DietMode;
import com.mxnlodyx.kcaltracker.user.enums.Sex;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.support.TransactionTemplate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class UserInformationApiTests {

	private static final String PATH = "/api/me/information";
	private final LocalDate birthday = LocalDate.now().minusYears(30).minusMonths(6);
	private final String profile = """
			{"dateOfBirth":"%s","sex":"MALE","weight":70,"height":175,
			 "activityLevel":"MODERATELY_ACTIVE","dietMode":"MAINTAIN"}
			""".formatted(birthday);
	private final String savedProfile = """
			{"dateOfBirth":"%s","sex":"MALE","weight":70,"height":175,
			 "activityLevel":"MODERATELY_ACTIVE","dietMode":"MAINTAIN",
			 "kcalPerDay":2556,"proteinPerDay":192,"carbPerDay":256,"fatPerDay":85}
			""".formatted(birthday);

	@Autowired
	MockMvc mvc;

	@Autowired
	UserRepository users;

	@Autowired
	TransactionTemplate transactions;

	@Test
	void newAccountHasAnEmptyProfile() throws Exception {
		createUser("new-user");

		mvc.perform(read("new-user"))
				.andExpect(status().isOk())
				.andExpect(content().json("""
						{"dateOfBirth":null,"sex":null,"weight":null,"height":null,
						 "activityLevel":null,"dietMode":null,"kcalPerDay":null,
						 "proteinPerDay":null,"carbPerDay":null,"fatPerDay":null}
						""", JsonCompareMode.STRICT));
	}

	@Test
	void readRequiresAnAuthenticatedLocalAccount() throws Exception {
		mvc.perform(get(PATH)).andExpect(status().isUnauthorized());
		mvc.perform(read("missing")).andExpect(status().isNotFound());
	}

	@Test
	void savesAndReadsOnlyTheSignedInUsersProfileAndTargets() throws Exception {
		createUser("owner");
		createUser("other");

		mvc.perform(update("owner", profile).param("googleSub", "other"))
				.andExpect(status().isOk())
				.andExpect(content().json(savedProfile, JsonCompareMode.STRICT));

		mvc.perform(read("owner").param("googleSub", "other"))
				.andExpect(status().isOk())
				.andExpect(content().json(savedProfile, JsonCompareMode.STRICT));

		User user = users.findByGoogleSub("owner").orElseThrow();
		assertThat(user.getDateOfBirth()).isEqualTo(birthday);
		assertThat(user.getSex()).isEqualTo(Sex.MALE);
		assertThat(user.getWeight()).isEqualByComparingTo("70");
		assertThat(user.getHeight()).isEqualByComparingTo("175");
		assertThat(user.getActivityLevel()).isEqualTo(ActivityLevel.MODERATELY_ACTIVE);
		assertThat(user.getDietMode()).isEqualTo(DietMode.MAINTAIN);
		assertThat(user.getKcalPerDay()).isEqualTo(2556);
		assertThat(user.getProteinPerDay()).isEqualTo(192);
		assertThat(user.getCarbPerDay()).isEqualTo(256);
		assertThat(user.getFatPerDay()).isEqualTo(85);

		User other = users.findByGoogleSub("other").orElseThrow();
		assertThat(other.getWeight()).isNull();
		assertThat(other.getKcalPerDay()).isNull();
	}

	@Test
	void invalidUpdateLeavesPreviouslySavedProfileAndTargetsIntact() throws Exception {
		createUser("existing");
		mvc.perform(update("existing", profile)).andExpect(status().isOk());

		String underage = profile.replace(birthday.toString(), LocalDate.now().minusYears(16).toString());
		mvc.perform(update("existing", underage)).andExpect(status().isBadRequest());
		mvc.perform(update("existing", profile.replace("175", "175.123"))).andExpect(status().isBadRequest());
		mvc.perform(update("existing", "{}")).andExpect(status().isBadRequest());

		User unchanged = users.findByGoogleSub("existing").orElseThrow();
		assertThat(unchanged.getDateOfBirth()).isEqualTo(birthday);
		assertThat(unchanged.getHeight()).isEqualByComparingTo("175");
		assertThat(unchanged.getKcalPerDay()).isEqualTo(2556);
	}

	@Test
	void rejectsMissingAccount() throws Exception {
		mvc.perform(update("missing", profile)).andExpect(status().isNotFound());
	}

	@Test
	void requiresAuthenticationAndCsrf() throws Exception {
		mvc.perform(put(PATH).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(profile))
				.andExpect(status().isUnauthorized());
		mvc.perform(put(PATH).with(oidcLogin()).contentType(MediaType.APPLICATION_JSON).content(profile))
				.andExpect(status().isForbidden());
	}

	@Test
	void csrfTokenIsAuthenticatedAndBoundToTheRequestingSession() throws Exception {
		mvc.perform(get("/api/csrf")).andExpect(status().isUnauthorized());
		createUser("bruno");
		var session = new MockHttpSession();
		var login = oidcLogin().idToken(token -> token.subject("bruno"));
		String body = mvc.perform(get("/api/csrf").session(session).with(login))
				.andExpect(status().isOk())
				.andReturn().getResponse().getContentAsString();
		String token = JsonPath.read(body, "$.token");
		String header = JsonPath.read(body, "$.headerName");
		assertThat(header).isEqualTo("X-CSRF-TOKEN");
		assertThat(token).isNotBlank();

		mvc.perform(put(PATH).with(login).header(header, token)
				.contentType(MediaType.APPLICATION_JSON).content(profile))
				.andExpect(status().isForbidden());
		mvc.perform(put(PATH).session(session).with(login).header(header, token)
				.contentType(MediaType.APPLICATION_JSON).content(profile))
				.andExpect(status().isOk());
	}

	private void createUser(String subject) {
		transactions.executeWithoutResult(status ->
				users.upsertGoogleUser(subject, subject + "@example.org", "Test", null));
	}

	private MockHttpServletRequestBuilder read(String subject) {
		return get(PATH).with(oidcLogin().idToken(token -> token.subject(subject)));
	}

	private MockHttpServletRequestBuilder update(String subject, String body) {
		return put(PATH).with(oidcLogin().idToken(token -> token.subject(subject))).with(csrf())
				.contentType(MediaType.APPLICATION_JSON).content(body);
	}
}
