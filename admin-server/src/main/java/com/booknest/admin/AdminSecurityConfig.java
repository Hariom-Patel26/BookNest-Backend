package com.booknest.admin;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.SavedRequestAwareAuthenticationSuccessHandler;
import org.springframework.security.web.csrf.CookieCsrfTokenRepository;
import org.springframework.security.web.util.matcher.AntPathRequestMatcher;

import de.codecentric.boot.admin.server.config.AdminServerProperties;

@Configuration
@EnableWebSecurity
public class AdminSecurityConfig {

	private final AdminServerProperties adminServer;

	public AdminSecurityConfig(AdminServerProperties adminServer) {
		this.adminServer = adminServer;
	}

	@Bean
	SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
		SavedRequestAwareAuthenticationSuccessHandler successHandler = new SavedRequestAwareAuthenticationSuccessHandler();
		successHandler.setTargetUrlParameter("redirectTo");
		successHandler.setDefaultTargetUrl(adminServer.path("/"));

		http.authorizeHttpRequests(auth -> auth.requestMatchers(adminServer.path("/assets/**")).permitAll()
				.requestMatchers(adminServer.path("/login")).permitAll().requestMatchers("/actuator/**").permitAll()
				.anyRequest().authenticated())
				.formLogin(form -> form.loginPage(adminServer.path("/login")).successHandler(successHandler))
				.logout(logout -> logout.logoutUrl(adminServer.path("/logout"))).httpBasic(httpBasic -> {
				})
				.csrf(csrf -> csrf.csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
						.ignoringRequestMatchers(new AntPathRequestMatcher(adminServer.path("/instances"), "POST"),
								new AntPathRequestMatcher(adminServer.path("/instances/*"), "DELETE"),
								new AntPathRequestMatcher(adminServer.path("/actuator/**"))));
		return http.build();
	}
}
