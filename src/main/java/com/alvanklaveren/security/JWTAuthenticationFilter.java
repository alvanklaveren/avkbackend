
package com.alvanklaveren.security;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AbstractAuthenticationProcessingFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import java.io.IOException;

public class JWTAuthenticationFilter extends AbstractAuthenticationProcessingFilter {

	private final TokenAuthenticationService tokenAuthenticationService;
	private final ObjectMapper objectMapper;

	public JWTAuthenticationFilter(
			String url,
			AuthenticationManager authManager,
			TokenAuthenticationService tokenAuthenticationService) {

		super(PathPatternRequestMatcher.pathPattern(url));

		setAuthenticationManager(authManager);

		this.tokenAuthenticationService = tokenAuthenticationService;
		this.objectMapper = new ObjectMapper();
	}

	@Override
	public void doFilter(
			ServletRequest req,
			ServletResponse res,
			FilterChain chain)
			throws IOException, ServletException {

		CachedBodyHttpServletRequest cachedRequest =
				new CachedBodyHttpServletRequest((HttpServletRequest) req);

		super.doFilter(cachedRequest, res, chain);
	}

	@Override
	public Authentication attemptAuthentication(
			HttpServletRequest req,
			HttpServletResponse res)
			throws AuthenticationException, IOException {

		AccountCredentials credentials = objectMapper.readValue(
				req.getInputStream(),
				AccountCredentials.class
		);

		UsernamePasswordAuthenticationToken authenticationToken =
				new UsernamePasswordAuthenticationToken(
						credentials.getUsername(),
						credentials.getPassword()
				);

		return getAuthenticationManager().authenticate(authenticationToken);
	}

	@Override
	protected void successfulAuthentication(
			HttpServletRequest req,
			HttpServletResponse res,
			FilterChain chain,
			Authentication auth)
			throws IOException, ServletException {

		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(auth);
		SecurityContextHolder.setContext(context);

		tokenAuthenticationService.addAuthentication(res, auth.getName());

		chain.doFilter(req, res);
	}
}