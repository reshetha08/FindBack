package com.findback.auth.jwt;

import com.findback.user.User;
import com.findback.user.UserRepository;
import com.findback.user.UserStatus;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtFilter extends OncePerRequestFilter {

	private final JwtService jwtService;
	private final UserRepository userRepository;

	public JwtFilter(JwtService jwtService, UserRepository userRepository) {
		this.jwtService = jwtService;
		this.userRepository = userRepository;
	}

	@Override
	protected void doFilterInternal(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain filterChain) throws ServletException, IOException {
		String header = request.getHeader("Authorization");
		if (header == null || !header.startsWith("Bearer ")) {
			filterChain.doFilter(request, response);
			return;
		}

		String token = header.substring(7).trim();
		try {
			AuthUser tokenUser = jwtService.parseToken(token);
			// Re-load from DB so blocking or role/desk changes apply immediately.
			User user = userRepository.findByIdWithDesk(tokenUser.id()).orElse(null);
			if (user != null && user.getStatus() == UserStatus.ACTIVE) {
				Long deskId = user.getDesk() != null ? user.getDesk().getId() : null;
				AuthUser principal = new AuthUser(user.getId(), user.getEmail(), user.getRole(), deskId);
				var authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
				var auth = new UsernamePasswordAuthenticationToken(principal, null, authorities);
				auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
				SecurityContextHolder.getContext().setAuthentication(auth);
			}
		} catch (JwtException | IllegalArgumentException ex) {
			SecurityContextHolder.clearContext();
		}

		filterChain.doFilter(request, response);
	}
}
