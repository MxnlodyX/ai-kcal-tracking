package com.mxnlodyx.kcaltracker.auth;

import com.mxnlodyx.kcaltracker.config.SecurityConfig;
import com.mxnlodyx.kcaltracker.user.UserController;
import com.mxnlodyx.kcaltracker.user.UserService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.json.JsonCompareMode;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.util.UriComponentsBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ActiveProfiles("test")
@WebMvcTest(UserController.class)
@Import(SecurityConfig.class)
class GoogleLoginTests {

	@MockitoBean
	GoogleOidcUserService googleUsers;

	@MockitoBean
	UserService userService;

	@Autowired
	MockMvc mvc;

	@Test
	void offersGoogleLoginAndStartsAuthorizationCodeFlow() throws Exception {
		mvc.perform(get("/login"))
				.andExpect(status().isOk())
				.andExpect(content().string(containsString("/oauth2/authorization/google")));

		String location = mvc.perform(get("http://localhost:8080/oauth2/authorization/google"))
				.andExpect(status().is3xxRedirection())
				.andReturn().getResponse().getRedirectedUrl();

		var uri = UriComponentsBuilder.fromUriString(location).build(true);
		assertThat(uri.getScheme()).isEqualTo("https");
		assertThat(uri.getHost()).isEqualTo("accounts.google.com");
		var params = uri.getQueryParams();
		assertThat(params.getFirst("client_id")).isEqualTo("test-client");
		assertThat(params.getFirst("response_type")).isEqualTo("code");
		assertThat(params.getFirst("redirect_uri")).isEqualTo("http://localhost:8080/login/oauth2/code/google");
		assertThat(params.getFirst("scope")).contains("openid", "profile", "email");
		assertThat(params.getFirst("state")).isNotBlank();
		assertThat(params.getFirst("nonce")).isNotBlank();
		assertThat(params).doesNotContainKey("client_secret");
	}

	@Test
	void rejectsCallbackWithoutMatchingSession() throws Exception {
		mvc.perform(get("/login/oauth2/code/google").param("code", "invalid").param("state", "unknown"))
				.andExpect(redirectedUrl("/login?error"));
	}

	@Test
	void redirectsBrowsersButReturnsUnauthorizedForAnonymousApiRequests() throws Exception {
		mvc.perform(get("/").accept(MediaType.TEXT_HTML)).andExpect(status().is3xxRedirection());
		mvc.perform(get("/api/me")).andExpect(status().isUnauthorized());
	}

	@ParameterizedTest
	@ValueSource(strings = { "/", "/api/me" })
	void returnsOnlyProfileFields(String path) throws Exception {
		mvc.perform(get(path).with(oidcLogin().idToken(token -> token
						.subject("123").claim("email", "alex@example.org")
						.claim("name", "Alex").claim("picture", "https://example.org/alex.jpg"))))
				.andExpect(status().isOk())
				.andExpect(content().json("""
						{"sub":"123","email":"alex@example.org","name":"Alex","picture":"https://example.org/alex.jpg"}
						""", JsonCompareMode.STRICT));
	}

	@Test
	void logoutRequiresCsrfToken() throws Exception {
		mvc.perform(get("/logout").with(oidcLogin())).andExpect(status().isOk());
		mvc.perform(post("/logout").with(oidcLogin())).andExpect(status().isForbidden());
		mvc.perform(post("/logout").with(oidcLogin()).with(csrf())).andExpect(redirectedUrl("/login?logout"));
	}
}
