package com.election.apigateway;

import com.election.apigateway.filter.AuthenticationFilter;
import com.election.apigateway.util.JwtUtil;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockitoAnnotations;
import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.mock.http.server.reactive.MockServerHttpRequest;
import org.springframework.mock.web.server.MockServerWebExchange;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AuthenticationFilterTest {

    private AuthenticationFilter authenticationFilter;
    private JwtUtil jwtUtil;

    @Mock
    private GatewayFilterChain filterChain;

    private static final String SECRET = "404E635266556A586E3272357538782F413F4428472B4B6250655368566D5970";

    @BeforeEach
    void setUp() {
        MockitoAnnotations.openMocks(this);
        jwtUtil = new JwtUtil();
        ReflectionTestUtils.setField(jwtUtil, "secret", SECRET);
        authenticationFilter = new AuthenticationFilter(jwtUtil);

        when(filterChain.filter(any())).thenReturn(Mono.empty());
    }

    @Test
    void testEveryRouteMissingToken_Returns401BeforeDownstream() {
        String[] routes = {"/elections/create", "/votes/cast", "/results/1", "/auth/me"};
        for (String route : routes) {
            MockServerHttpRequest request = MockServerHttpRequest.get("http://localhost:8080" + route).build();
            MockServerWebExchange exchange = MockServerWebExchange.from(request);

            authenticationFilter.filter(exchange, filterChain);

            assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode(),
                    "Missing token on route " + route + " must be rejected with 401");
        }
        verify(filterChain, never()).filter(any());
    }

    @Test
    void testEveryRouteExpiredToken_Returns401() {
        String expiredToken = io.jsonwebtoken.Jwts.builder()
                .claim("role", "VOTER")
                .claim("userId", 10L)
                .setSubject("voterUser")
                .setIssuedAt(new Date(System.currentTimeMillis() - 10000))
                .setExpiration(new Date(System.currentTimeMillis() - 1000))
                .signWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(io.jsonwebtoken.io.Decoders.BASE64.decode(SECRET)), io.jsonwebtoken.SignatureAlgorithm.HS256)
                .compact();

        MockServerHttpRequest request = MockServerHttpRequest.post("http://localhost:8080/votes/cast")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + expiredToken)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        authenticationFilter.filter(exchange, filterChain);

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        verify(filterChain, never()).filter(any());
    }

    @Test
    void testEveryRouteTamperedTokenSignature_Returns401() {
        String validToken = io.jsonwebtoken.Jwts.builder()
                .claim("role", "VOTER")
                .claim("userId", 10L)
                .setSubject("voterUser")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 3600000))
                .signWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(io.jsonwebtoken.io.Decoders.BASE64.decode(SECRET)), io.jsonwebtoken.SignatureAlgorithm.HS256)
                .compact();

        String tamperedToken = validToken.substring(0, validToken.length() - 4) + "XXXX";

        MockServerHttpRequest request = MockServerHttpRequest.get("http://localhost:8080/results/1")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + tamperedToken)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        authenticationFilter.filter(exchange, filterChain);

        assertEquals(HttpStatus.UNAUTHORIZED, exchange.getResponse().getStatusCode());
        verify(filterChain, never()).filter(any());
    }

    @Test
    void testLoginAndRegisterBypassFilter_ReachesAuthService() {
        String[] openRoutes = {"/auth/login", "/auth/register"};
        for (String route : openRoutes) {
            MockServerHttpRequest request = MockServerHttpRequest.post("http://localhost:8080" + route).build();
            MockServerWebExchange exchange = MockServerWebExchange.from(request);

            authenticationFilter.filter(exchange, filterChain);
        }

        verify(filterChain, times(2)).filter(any());
    }

    @Test
    void testHeadersForwardedDownstreamMatchingClaims() {
        String token = io.jsonwebtoken.Jwts.builder()
                .claim("role", "ADMIN")
                .claim("userId", 42L)
                .setSubject("adminUser")
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + 3600000))
                .signWith(io.jsonwebtoken.security.Keys.hmacShaKeyFor(io.jsonwebtoken.io.Decoders.BASE64.decode(SECRET)), io.jsonwebtoken.SignatureAlgorithm.HS256)
                .compact();

        MockServerHttpRequest request = MockServerHttpRequest.post("http://localhost:8080/elections/create")
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                .build();
        MockServerWebExchange exchange = MockServerWebExchange.from(request);

        authenticationFilter.filter(exchange, filterChain);

        ArgumentCaptor<ServerWebExchange> captor = ArgumentCaptor.forClass(ServerWebExchange.class);
        verify(filterChain, times(1)).filter(captor.capture());

        HttpHeaders headers = captor.getValue().getRequest().getHeaders();
        assertEquals("ADMIN", headers.getFirst("X-User-Role"));
        assertEquals("adminUser", headers.getFirst("X-User-Name"));
        assertEquals("42", headers.getFirst("X-User-Id"));
    }
}
