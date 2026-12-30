package com.findback.common.config;

import com.findback.auth.jwt.JwtFilter;
import java.time.Clock;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;
import org.springframework.web.servlet.HandlerExceptionResolver;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

	private final JwtFilter jwtFilter;
	private final HandlerExceptionResolver exceptionResolver;
	private final Clock clock;
	private final String allowedOrigin;
	private final int authRateLimit;
	private final int searchRateLimit;
	private final boolean swaggerEnabled;

	public SecurityConfig(
			JwtFilter jwtFilter,
			@Qualifier("handlerExceptionResolver") HandlerExceptionResolver exceptionResolver,
			Clock clock,
			@Value("${app.cors.allowed-origin}") String allowedOrigin,
			@Value("${app.rate-limit.auth-per-minute:10}") int authRateLimit,
			@Value("${app.rate-limit.search-per-minute:60}") int searchRateLimit,
			@Value("${springdoc.swagger-ui.enabled:false}") boolean swaggerEnabled) {
		this.jwtFilter = jwtFilter;
		this.exceptionResolver = exceptionResolver;
		this.clock = clock;
		this.allowedOrigin = allowedOrigin;
		this.authRateLimit = authRateLimit;
		this.searchRateLimit = searchRateLimit;
		this.swaggerEnabled = swaggerEnabled;
	}

	@Bean
	public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
		// Instantiated here (not as a Spring bean) so it runs only once, after JwtFilter.
		RateLimitFilter rateLimitFilter = new RateLimitFilter(
				exceptionResolver, clock, authRateLimit, searchRateLimit);

		http
				.csrf(AbstractHttpConfigurer::disable)
				.cors(Customizer.withDefaults())
				.sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
				.exceptionHandling(exceptions -> exceptions
						.authenticationEntryPoint((request, response, ex) ->
								exceptionResolver.resolveException(request, response, null, ex))
						.accessDeniedHandler((request, response, ex) ->
								exceptionResolver.resolveException(request, response, null, ex)))
				.authorizeHttpRequests(auth -> {
					auth.requestMatchers("/actuator/health").permitAll()
							.requestMatchers(HttpMethod.POST, "/api/v1/auth/register", "/api/v1/auth/login").permitAll()
							.requestMatchers(HttpMethod.GET, "/api/v1/auth/verify").permitAll();
					if (swaggerEnabled) {
						auth.requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll();
					}
					auth.requestMatchers("/api/v1/admin/**").hasRole("COORDINATOR")
							.requestMatchers("/api/v1/desk/**").hasRole("DESK_STAFF")
							.anyRequest().authenticated();
				})
				.addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class)
				.addFilterAfter(rateLimitFilter, JwtFilter.class);
		return http.build();
	}

	@Bean
	public UserDetailsService userDetailsService() {
		// Auth is JWT-only; prevents Spring Boot from generating a default startup user/password.
		return username -> {
			throw new UsernameNotFoundException("Use JWT authentication");
		};
	}

	@Bean
	public PasswordEncoder passwordEncoder() {
		return new BCryptPasswordEncoder();
	}

	@Bean
	public CorsConfigurationSource corsConfigurationSource() {
		CorsConfiguration config = new CorsConfiguration();
		config.setAllowedOrigins(List.of(allowedOrigin));
		config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
		config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
		config.setAllowCredentials(true);

		UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
		source.registerCorsConfiguration("/**", config);
		return source;
	}
}
