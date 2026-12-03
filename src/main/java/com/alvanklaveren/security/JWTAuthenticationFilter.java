package com.alvanklaveren.security;

import com.fasterxml.jackson.databind.ObjectMapper;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.MediaType;

import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.AbstractAuthenticationProcessingFilter;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;

import java.io.IOException;

public class JWTAuthenticationFilter
		extends AbstractAuthenticationProcessingFilter {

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

		HttpServletRequest request = (HttpServletRequest) req;

		// Only wrap requests that match the login endpoint.
		if (!requiresAuthentication(request, (HttpServletResponse) res)) {
			chain.doFilter(req, res);
			return;
		}

		CachedBodyHttpServletRequest cachedRequest =
				new CachedBodyHttpServletRequest(request);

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

		if (credentials.getUsername() == null
				|| credentials.getPassword() == null) {
			throw new org.springframework.security.authentication
					.BadCredentialsException("Username and password are required");
		}

		UsernamePasswordAuthenticationToken authenticationToken =
				UsernamePasswordAuthenticationToken.unauthenticated(
						credentials.getUsername(),
						credentials.getPassword()
				);

		return getAuthenticationManager().authenticate(authenticationToken);
	}

	@Override
	protected void successfulAuthentication(
			HttpServletRequest request,
			HttpServletResponse response,
			FilterChain chain,
			Authentication authResult)
			throws IOException, ServletException {

		SecurityContext context = SecurityContextHolder.createEmptyContext();
		context.setAuthentication(authResult);
		SecurityContextHolder.setContext(context);

		try {
			tokenAuthenticationService.addAuthentication(
					response,
					authResult.getName()
			);
		} catch (com.fasterxml.jackson.core.JsonProcessingException e) {
			throw new ServletException("Could not generate authentication token", e);
		}

		response.setStatus(HttpServletResponse.SC_OK);
		response.setContentType(MediaType.APPLICATION_JSON_VALUE);
	}

	@Override
	protected void unsuccessfulAuthentication(
			HttpServletRequest request,
			HttpServletResponse response,
			AuthenticationException failed)
			throws IOException, ServletException {

		super.unsuccessfulAuthentication(request, response, failed);
	}
}