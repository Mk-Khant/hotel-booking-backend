package org.example.hotelmanagementbackend.security;

import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.List;

@Configuration
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtService jwtService;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {

        // Basic Auth ပိတ်၊ CSRF ပိတ် (token သုံးလို့ cookie session မရှိတော့)
        http.httpBasic(AbstractHttpConfigurer::disable);
        http.csrf(AbstractHttpConfigurer::disable);

        // Session မဆောက်ဘူး (stateless)
        http.sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS));

        http.cors(c -> c.configurationSource(request -> {
            CorsConfiguration config = new CorsConfiguration();
            config.setAllowCredentials(true);
            config.setAllowedHeaders(List.of("*"));
            config.setAllowedMethods(List.of("*"));
            config.setAllowedOrigins(List.of("http://localhost:5173"));
            config.setExposedHeaders(List.of("*"));
            return config;
        }));

        // 401 = login မဝင်ထား / token မှား   403 = ဝင်ထားပေမဲ့ ခွင့်မရှိ
        http.exceptionHandling(e -> e
                .authenticationEntryPoint((request, response, ex) ->
                        writeError(response, 401, "Authentication required: token is missing, invalid or expired"))
                .accessDeniedHandler((request, response, ex) ->
                        writeError(response, 403, "You do not have permission to access this resource")));

        http.authorizeHttpRequests(c -> c
                .requestMatchers("/api/auth/**", "/error").permitAll()
                // Room ကြည့်တာ လူတိုင်း (public)
                .requestMatchers(HttpMethod.GET, "/api/rooms", "/api/rooms/**").permitAll()
                // Room ဆောက်/ပြင်/ဖျက် = ADMIN ပဲ
                .requestMatchers("/api/rooms", "/api/rooms/**").hasRole("ADMIN")
                // Booking ဆောက်/ကြည့် = login ဝင်ထားသူ အားလုံး (ဘယ်လောက်ကြည့်ရမလဲက controller မှာ ဆုံးဖြတ်တယ်)
                .requestMatchers(HttpMethod.POST, "/api/bookings").authenticated()
                .requestMatchers(HttpMethod.GET, "/api/bookings").authenticated()
                // Booking status ပြောင်း = ADMIN နဲ့ RECEPTIONIST
                .requestMatchers(HttpMethod.PUT, "/api/bookings/*/status").hasAnyRole("ADMIN", "RECEPTIONIST")
                // Staff စီမံခန့်ခွဲမှု = ADMIN ပဲ
                .requestMatchers("/api/admin/**").hasRole("ADMIN")
                // ကျန် booking လုပ်ငန်း (ဖျက်ခြင်း စသည်) = ADMIN ပဲ
                .requestMatchers("/api/bookings/**").hasRole("ADMIN")
                .anyRequest().authenticated());

        // ကိုယ့် filter ကို Spring ရဲ့ login filter မတိုင်ခင် ချိတ်
        http.addFilterBefore(new JwtAuthenticationFilter(jwtService),
                UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    private static void writeError(HttpServletResponse response, int status, String message)
            throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(
                "{\"message\":\"%s\",\"code\":%d,\"timestamp\":\"%s\"}"
                        .formatted(message, status, LocalDateTime.now()));
    }
}
