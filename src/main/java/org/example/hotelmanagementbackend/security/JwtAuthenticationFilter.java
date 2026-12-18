package org.example.hotelmanagementbackend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

// @Component မထည့်ပါဘူး (အကြောင်းရင်း အောက်မှာ)
// Not annotated with @Component on purpose (see the note below)
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {

        String header = request.getHeader("Authorization");

        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7);
            try {
                // Signature နဲ့ သက်တမ်း မှားရင် ဒီမှာ exception ပစ်တယ်
                Claims claims = jwtService.parse(token);

                List<SimpleGrantedAuthority> authorities = jwtService.extractRoles(claims).stream()
                        .map(SimpleGrantedAuthority::new)
                        .toList();

                var authentication = new UsernamePasswordAuthenticationToken(
                        jwtService.extractUsername(claims), null, authorities);
                authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                // "ဒီ request က mary ဆီက" လို့ Spring ကို ပြောလိုက်တာ
                SecurityContextHolder.getContext().setAuthentication(authentication);

            } catch (JwtException | IllegalArgumentException e) {
                // Token မှား/သက်တမ်းကုန်: ဘာမှမသတ်မှတ်ဘူး၊ ဆက်သွားတယ်
                // Spring Security rules က 401 ပေးလိမ့်မယ်
                SecurityContextHolder.clearContext();
            }
        }

        chain.doFilter(request, response);
    }
}