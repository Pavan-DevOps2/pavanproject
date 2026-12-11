package com.hospital.management.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hospital.management.repository.AppUserRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    @Value("${app.cors.allowed-origin-patterns:http://localhost:5173,http://127.0.0.1:5173,https://*.trycloudflare.com}")
    private String allowedOriginPatterns;

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthPrincipalCache authPrincipalCache() {
        return new AuthPrincipalCache();
    }

    @Bean
    public JwtAuthenticationFilter jwtAuthenticationFilter(
        JwtService jwtService,
        AppUserRepository userRepository,
        AuthPrincipalCache authPrincipalCache
    ) {
        return new JwtAuthenticationFilter(jwtService, userRepository, authPrincipalCache);
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration cfg = new CorsConfiguration();
        List<String> patterns = Arrays.stream(allowedOriginPatterns.split(","))
            .map(String::trim)
            .filter(s -> !s.isEmpty())
            .toList();
        cfg.setAllowedOriginPatterns(patterns);
        cfg.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        cfg.setAllowedHeaders(List.of("*"));
        cfg.setExposedHeaders(List.of("Authorization"));
        cfg.setAllowCredentials(true);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", cfg);
        return source;
    }

    @Bean
    public SecurityFilterChain securityFilterChain(
        HttpSecurity http,
        JwtAuthenticationFilter jwtFilter,
        ObjectMapper objectMapper
    ) throws Exception {
        http
            .csrf(AbstractHttpConfigurer::disable)
            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
            .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                .requestMatchers("/api/health", "/api/auth/login", "/error").permitAll()
                .requestMatchers("/api/auth/**").authenticated()

                // Reports & OP Dashboard
                .requestMatchers("/api/reports/registrations").hasAuthority("OP_REPORTS")
                .requestMatchers(HttpMethod.GET, "/api/op/dashboard").hasAuthority("OP_REPORTS")
                .requestMatchers("/api/reports/billing/**").hasAuthority("BILLING_REPORTS")
                .requestMatchers("/api/reports/lab/**").hasAuthority("LAB_REPORTS")
                .requestMatchers(HttpMethod.GET, "/api/ip/reports").hasAuthority("IP_REPORTS")
                .requestMatchers(HttpMethod.GET, "/api/ip/dashboard").hasAnyAuthority("IP_ADMIT", "IP_VIEW", "IP_REPORTS")

                // Bulk operations
                .requestMatchers(
                    "/api/bulk-patients/**",
                    "/api/ip/bulk-admissions/**",
                    "/api/ip/auto-schedules/**",
                    "/api/ip/model-case-sheets/**",
                    "/api/bulk-investigations/**",
                    "/api/bulk-radiology/**",
                    "/api/diagnostic-auto-schedules/**"
                ).hasAuthority("BULK_OPERATIONS")

                // Administration & User Security
                .requestMatchers("/api/admin/**").hasAuthority("ADMIN_USERS")
                .requestMatchers(HttpMethod.GET, "/api/op/departments/**", "/api/addresses/**", "/api/ip/management/**").authenticated()
                .requestMatchers("/api/op/departments/**", "/api/addresses/**", "/api/ip/management/**").hasAuthority("ADMIN_MASTER")

                // OP Registration & Patients
                .requestMatchers(HttpMethod.GET, "/api/patients/**").hasAnyAuthority(
                    "OP_REG", "OP_VIEW", "OP_CONSULTATION", "DOCTOR_WORKBENCH",
                    "IP_ADMIT", "IP_VIEW", "IP_DISCHARGE_SUMMARY", "IP_ROUNDS", "IP_DIET_SERVICES",
                    "NURSING_VIEW", "NURSING_CARE", "NURSING_MAR", "NURSING_REPORTS",
                    "BILLING_OP", "BILLING_IP", "LAB_WORKBENCH", "LAB_VERIFY",
                    "OP_REPORTS", "IP_REPORTS", "BILLING_REPORTS", "LAB_REPORTS", "BULK_OPERATIONS",
                    "BB_VIEW", "BB_DONOR_COLLECTION", "BB_CROSSMATCH_ISSUE", "BB_TRANSFUSION_NURSE",
                    "MRD_VIEW", "MRD_FILES", "MRD_CODING", "MRD_STATUTORY", "MRD_REPORTS",
                    "OT_VIEW", "OT_SCHEDULE", "OT_PREOP_PAC", "OT_INTRAOP_NURSE", "OT_SURGEON_NOTES", "OT_ANESTHESIA"
                )
                .requestMatchers("/api/patients/**").hasAuthority("OP_REG")

                // Doctor Workbench & OP Clinical Consultations
                .requestMatchers(HttpMethod.GET, "/api/doctor/op/admission-advised").hasAnyAuthority(
                    "DOCTOR_WORKBENCH", "OP_CONSULTATION", "IP_ADMIT", "IP_VIEW"
                )
                .requestMatchers("/api/doctor/**").hasAnyAuthority(
                    "DOCTOR_WORKBENCH", "OP_CONSULTATION", "DOCTOR_ORDERS", "IP_ROUNDS", "IP_DISCHARGE_SUMMARY"
                )

                // IP Clinical, Discharge Summary, Rounds, Diet/Services & Beds
                .requestMatchers(HttpMethod.GET, "/api/ip/discharge-summary/**").hasAnyAuthority(
                    "IP_DISCHARGE_SUMMARY", "IP_ADMIT", "IP_VIEW", "IP_REPORTS", "DOCTOR_WORKBENCH", "NURSING_VIEW", "NURSING_CARE",
                    "MRD_VIEW", "MRD_FILES", "MRD_CODING", "MRD_STATUTORY", "MRD_REPORTS"
                )
                .requestMatchers("/api/ip/discharge-summary/**").hasAnyAuthority("IP_DISCHARGE_SUMMARY", "DOCTOR_WORKBENCH")
                .requestMatchers(HttpMethod.GET, "/api/ip/rounds/**").hasAnyAuthority(
                    "IP_ROUNDS", "IP_ADMIT", "IP_VIEW", "NURSING_VIEW", "NURSING_CARE", "DOCTOR_WORKBENCH"
                )
                .requestMatchers("/api/ip/rounds/**").hasAnyAuthority("IP_ROUNDS", "DOCTOR_WORKBENCH", "DOCTOR_ORDERS")
                .requestMatchers("/api/ip/diet-orders/meals/**").hasAnyAuthority("IP_DIET_SERVICES", "NURSING_VIEW", "NURSING_CARE", "DOCTOR_WORKBENCH")
                .requestMatchers(HttpMethod.GET, "/api/ip/diet-orders/**").hasAnyAuthority(
                    "IP_DIET_SERVICES", "IP_ADMIT", "IP_VIEW", "NURSING_VIEW", "NURSING_CARE", "DOCTOR_WORKBENCH", "DOCTOR_ORDERS"
                )
                .requestMatchers("/api/ip/diet-orders/**").hasAnyAuthority("IP_DIET_SERVICES", "DOCTOR_ORDERS")
                .requestMatchers(HttpMethod.GET, "/api/ip/service-orders/**").hasAnyAuthority(
                    "IP_DIET_SERVICES", "IP_ADMIT", "IP_VIEW", "NURSING_VIEW", "NURSING_CARE", "BILLING_IP", "DOCTOR_WORKBENCH", "DOCTOR_ORDERS"
                )
                .requestMatchers("/api/ip/service-orders/**").hasAnyAuthority("IP_DIET_SERVICES", "NURSING_CARE", "DOCTOR_ORDERS")
                .requestMatchers(HttpMethod.GET, "/api/ip/**").hasAnyAuthority(
                    "IP_ADMIT", "IP_VIEW", "IP_DISCHARGE_SUMMARY", "IP_ROUNDS", "IP_DIET_SERVICES", "IP_REPORTS",
                    "DOCTOR_WORKBENCH", "OP_CONSULTATION", "DOCTOR_ORDERS",
                    "NURSING_VIEW", "NURSING_CARE", "NURSING_MAR", "NURSING_REPORTS",
                    "BILLING_IP", "BILLING_REPORTS",
                    "LAB_WORKBENCH", "LAB_VERIFY", "LAB_REPORTS", "BULK_OPERATIONS",
                    "BB_VIEW", "BB_CROSSMATCH_ISSUE", "BB_TRANSFUSION_NURSE",
                    "MRD_VIEW", "MRD_FILES", "MRD_CODING", "MRD_STATUTORY", "MRD_REPORTS",
                    "OT_VIEW", "OT_SCHEDULE", "OT_PREOP_PAC", "OT_INTRAOP_NURSE", "OT_SURGEON_NOTES", "OT_ANESTHESIA"
                )
                .requestMatchers("/api/ip/**").hasAnyAuthority("IP_ADMIT", "DOCTOR_WORKBENCH", "DOCTOR_ORDERS")

                // Nursing Station Management & Doctor Medication Orders
                .requestMatchers(HttpMethod.POST, "/api/nursing/medications/orders").hasAnyAuthority("NURSING_MAR", "DOCTOR_ORDERS")
                .requestMatchers(HttpMethod.PATCH, "/api/nursing/medications/orders/*/status").hasAnyAuthority("NURSING_MAR", "DOCTOR_ORDERS")
                .requestMatchers(HttpMethod.GET, "/api/nursing/**").hasAnyAuthority(
                    "NURSING_VIEW", "NURSING_CARE", "NURSING_MAR", "NURSING_REPORTS", "DOCTOR_WORKBENCH", "DOCTOR_ORDERS"
                )
                .requestMatchers("/api/nursing/**").hasAnyAuthority(
                    "NURSING_VIEW", "NURSING_CARE", "NURSING_MAR", "NURSING_REPORTS"
                )

                // OP & IP Billing & Tariffs (specific cancel paths before wildcard)
                .requestMatchers(HttpMethod.POST, "/api/billing/op/bills/*/cancel", "/api/billing/ip/charges/*/cancel")
                    .hasAuthority("BILLING_CANCEL")
                .requestMatchers(HttpMethod.GET, "/api/billing/op/bills/**").hasAnyAuthority("BILLING_OP", "BILLING_REPORTS")
                .requestMatchers("/api/billing/op/bills/**").hasAuthority("BILLING_OP")
                .requestMatchers(HttpMethod.GET, "/api/billing/ip/**").hasAnyAuthority("BILLING_IP", "BILLING_REPORTS")
                .requestMatchers("/api/billing/ip/**").hasAuthority("BILLING_IP")
                .requestMatchers(HttpMethod.GET, "/api/billing/services/**").authenticated()
                .requestMatchers("/api/billing/services/**").hasAuthority("BILLING_TARIFF")

                // Laboratory Operations & Central Lab Masters (verify before generic lab order actions)
                .requestMatchers(HttpMethod.POST, "/api/lab/orders/tests/*/verify").hasAuthority("LAB_VERIFY")
                .requestMatchers(HttpMethod.GET, "/api/lab/orders/**").hasAnyAuthority(
                    "LAB_WORKBENCH", "LAB_VERIFY", "LAB_REPORTS", "BULK_OPERATIONS",
                    "DOCTOR_WORKBENCH", "DOCTOR_ORDERS", "OP_CONSULTATION", "NURSING_VIEW", "NURSING_CARE"
                )
                .requestMatchers("/api/lab/orders/**").hasAnyAuthority(
                    "LAB_WORKBENCH", "LAB_VERIFY", "BILLING_OP", "BILLING_IP", "DOCTOR_WORKBENCH", "DOCTOR_ORDERS", "OP_CONSULTATION"
                )
                .requestMatchers(HttpMethod.GET, "/api/lab/**").authenticated()
                .requestMatchers("/api/lab/**").hasAuthority("LAB_MASTERS")
                // Pharmacy Multi-Location Store (Nursing, OT, Lab, Radiology - NOT MRD)
                .requestMatchers(HttpMethod.GET, "/api/pharmacy/store/**").hasAnyAuthority(
                    "PHARMACY_MASTER", "PHARMACY_STOCK", "PHARMACY_DISPENSE", "PHARMACY_REPORTS",
                    "NURSING_VIEW", "NURSING_CARE", "OT_VIEW", "OT_INTRAOP_NURSE",
                    "LAB_WORKBENCH", "RAD_VIEW", "RAD_WORKBENCH"
                )
                .requestMatchers("/api/pharmacy/store/**").hasAnyAuthority(
                    "PHARMACY_MASTER", "PHARMACY_STOCK", "PHARMACY_DISPENSE",
                    "NURSING_CARE", "OT_INTRAOP_NURSE", "LAB_WORKBENCH", "RAD_WORKBENCH"
                )
                .requestMatchers(HttpMethod.GET, "/api/pharmacy/**").hasAnyAuthority(
                    "PHARMACY_MASTER", "PHARMACY_STOCK", "PHARMACY_DISPENSE", "PHARMACY_REPORTS",
                    "DOCTOR_WORKBENCH", "OP_CONSULTATION", "DOCTOR_ORDERS",
                    "OT_VIEW", "OT_INTRAOP_NURSE", "OT_ANESTHESIA"
                )
                .requestMatchers("/api/pharmacy/**").hasAnyAuthority("PHARMACY_MASTER", "PHARMACY_STOCK", "PHARMACY_DISPENSE")

                // Blood Centre Management
                .requestMatchers(HttpMethod.GET, "/api/blood-bank/**").hasAnyAuthority(
                    "BB_VIEW", "BB_DONOR_COLLECTION", "BB_LAB_COMPONENT", "BB_CROSSMATCH_ISSUE", "BB_TRANSFUSION_NURSE", "BB_REPORTS",
                    "NURSING_VIEW", "NURSING_CARE"
                )
                .requestMatchers("/api/blood-bank/**").hasAnyAuthority(
                    "BB_DONOR_COLLECTION", "BB_LAB_COMPONENT", "BB_CROSSMATCH_ISSUE", "BB_TRANSFUSION_NURSE", "NURSING_CARE"
                )

                // Medical Records Department (MRD)
                .requestMatchers(HttpMethod.GET, "/api/mrd/**").hasAnyAuthority(
                    "MRD_VIEW", "MRD_FILES", "MRD_CODING", "MRD_STATUTORY", "MRD_MASTERS", "MRD_REPORTS",
                    "DOCTOR_WORKBENCH", "OP_CONSULTATION"
                )
                .requestMatchers("/api/mrd/racks/**", "/api/mrd/deficiency-templates/**").hasAuthority("MRD_MASTERS")
                .requestMatchers("/api/mrd/icd-codes/**").hasAnyAuthority("MRD_MASTERS", "MRD_CODING")
                .requestMatchers("/api/mrd/diagnoses/**", "/api/mrd/files/*/diagnoses/**", "/api/mrd/files/*/mark-coded")
                    .hasAuthority("MRD_CODING")
                .requestMatchers("/api/mrd/mlc/**", "/api/mrd/births/**", "/api/mrd/deaths/**", "/api/mrd/release-requests/**")
                    .hasAuthority("MRD_STATUTORY")
                .requestMatchers("/api/mrd/**").hasAnyAuthority("MRD_FILES", "MRD_CODING", "MRD_STATUTORY", "MRD_MASTERS")

                // Operation Theater Management
                .requestMatchers(HttpMethod.GET, "/api/ot/**").hasAnyAuthority(
                    "OT_VIEW", "OT_SCHEDULE", "OT_PREOP_PAC", "OT_INTRAOP_NURSE", "OT_SURGEON_NOTES",
                    "OT_ANESTHESIA", "OT_MASTERS", "OT_REPORTS", "DOCTOR_WORKBENCH", "NURSING_VIEW", "NURSING_CARE", "IP_VIEW", "BILLING_TARIFF"
                )
                .requestMatchers("/api/ot/**").hasAnyAuthority(
                    "OT_SCHEDULE", "OT_PREOP_PAC", "OT_INTRAOP_NURSE", "OT_SURGEON_NOTES",
                    "OT_ANESTHESIA", "OT_MASTERS", "DOCTOR_WORKBENCH", "DOCTOR_ORDERS", "OP_CONSULTATION", "NURSING_CARE", "BILLING_IP", "BILLING_OP"
                )

                // Central Store & Ward-Wise Inventory (General Items Only; includes Nursing, OT, Lab, Radiology, MRD)
                .requestMatchers(HttpMethod.GET, "/api/central-store/**").hasAnyAuthority(
                    "STORE_VIEW", "STORE_MASTER", "STORE_PROCUREMENT", "STORE_ISSUE", "STORE_INDENT", "STORE_REPORTS",
                    "NURSING_VIEW", "NURSING_CARE", "OT_VIEW", "OT_INTRAOP_NURSE", "LAB_WORKBENCH",
                    "RAD_VIEW", "RAD_WORKBENCH", "MRD_VIEW", "MRD_FILES", "MRD_MASTERS"
                )
                .requestMatchers("/api/central-store/**").hasAnyAuthority(
                    "STORE_MASTER", "STORE_PROCUREMENT", "STORE_ISSUE", "STORE_INDENT",
                    "NURSING_CARE", "OT_INTRAOP_NURSE", "LAB_WORKBENCH",
                    "RAD_WORKBENCH", "MRD_FILES", "MRD_MASTERS"
                )

                .anyRequest().authenticated()
            )
            .exceptionHandling(ex -> ex
                .authenticationEntryPoint((req, res, authEx) -> {
                    res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    objectMapper.writeValue(res.getWriter(), Map.of("message", "Authentication required. Please log in."));
                })
                .accessDeniedHandler((req, res, deniedEx) -> {
                    res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    res.setContentType(MediaType.APPLICATION_JSON_VALUE);
                    objectMapper.writeValue(res.getWriter(), Map.of("message", "Access denied: you do not have permission for this action."));
                })
            )
            .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }
}
