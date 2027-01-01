package com.mxnlodyx.kcaltracker.config;

import com.mxnlodyx.kcaltracker.auth.GoogleOidcUserService;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpStatus;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

@Configuration(proxyBeanMethods = false)
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, GoogleOidcUserService googleUsers) {
		return http
				.authorizeHttpRequests(requests -> requests
						.requestMatchers("/error", "/actuator/health").permitAll()
						.anyRequest().authenticated())
				.exceptionHandling(exceptions -> exceptions.defaultAuthenticationEntryPointFor(
						new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED),
						PathPatternRequestMatcher.withDefaults().matcher("/api/**")))
				.oauth2Login(login -> login.userInfoEndpoint(info -> info.oidcUserService(googleUsers)))
				.build();
	}
}
