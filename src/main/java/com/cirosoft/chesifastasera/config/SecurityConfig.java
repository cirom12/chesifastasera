package com.cirosoft.chesifastasera.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.provisioning.InMemoryUserDetailsManager;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
public class SecurityConfig {

	@Bean
	SecurityFilterChain securityFilterChain(HttpSecurity http, ApiAuthenticationEntryPoint authenticationEntryPoint) throws Exception {
		http
			.csrf(csrf -> csrf.disable())
			.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
			.authorizeHttpRequests(auth -> auth
					.requestMatchers(HttpMethod.POST, "/api/events/**").hasRole("ADMIN")
					.requestMatchers(HttpMethod.PUT, "/api/events/**").hasRole("ADMIN")
					.requestMatchers(HttpMethod.DELETE, "/api/events/**").hasRole("ADMIN")
					.anyRequest().permitAll())
			.httpBasic(basic -> basic.authenticationEntryPoint(authenticationEntryPoint));
		return http.build();
	}

	@Bean
	PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	UserDetailsService userDetailsService(
			@Value("${app.admin.username}") String username,
			@Value("${app.admin.password}") String password,
			PasswordEncoder passwordEncoder) {
		
		
		if (password.isBlank()) {
			 throw new IllegalStateException("ADMIN_PASSWORD must not be empty");
		}
		
		UserDetails admin = User.withUsername(username)
				.password(passwordEncoder.encode(password))
				.roles("ADMIN")
				.build();
		return new InMemoryUserDetailsManager(admin);
 }
}
