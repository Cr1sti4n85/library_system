package com.soracel.library_system.configurations;

import com.soracel.library_system.model.User;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.Date;
import java.util.HashSet;
import java.util.Set;

@Component
@Getter
@RequiredArgsConstructor
public class JwtUtil {
    private final String JWT_HEADER = "Authorization";

    @Value("${jwt.secret.key}")
    private String SECRET_KEY;

    private SecretKey key;

    private static final long REFRESH_EXPIRATION_TIME_IN_MILLISEC = 1000L * 60L * 60L * 24L; // expires in 1 day
    private static final long ACCESS_EXPIRATION_TIME_IN_MILLISEC = 300000L; // expires in 5 min

    @PostConstruct
    private void init() {
        key = Keys.hmacShaKeyFor(SECRET_KEY.getBytes(StandardCharsets.UTF_8));
    }


    public String generateAccessToken(User user){
        return generateToken(user, ACCESS_EXPIRATION_TIME_IN_MILLISEC);
    }

    public String generateRefreshToken(User user){

        return generateToken(user, REFRESH_EXPIRATION_TIME_IN_MILLISEC);
    }

    public String generateToken(User user, long expiration){
        return Jwts.builder()
                .issuedAt(new Date(System.currentTimeMillis()))
                .expiration(new Date(System.currentTimeMillis() + expiration))
//                .claim("authorities", user.getRole())
                .claim("email", user.getEmail())
                .signWith(key)
                .compact();
    }

    public Claims parseToken(String token){
        try {
            return getClaims(token);
        } catch (JwtException e) {
            return null;
        }
    }

    private Claims getClaims(String token) {
        return Jwts.parser()
                .verifyWith(key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public boolean isExpired(Claims claims){
        return claims.getExpiration().before(new Date());
    }

    private String populateAuthorities(Collection<? extends GrantedAuthority> authorities) {
        Set<String> auths = new HashSet<>();
        for (GrantedAuthority grantedAuthority : authorities) {
            auths.add(grantedAuthority.getAuthority());
        }
        return String.join(",", auths);
    }
}
