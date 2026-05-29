package com.strawberry.detection.controller;

import com.strawberry.detection.config.RateLimitConfig;
import com.strawberry.detection.entity.User;
import com.strawberry.detection.repository.DetectionRecordRepository;
import com.strawberry.detection.repository.UserRepository;
import com.strawberry.detection.security.JwtService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Slice test for {@link AdminController}.
 *
 * <p>Uses {@link WebMvcTest} so JPA, Bucket4j and the real JWT filter chain don't need to start.
 * Security filters are disabled with {@code addFilters=false}; we inject the {@link Authentication}
 * via Spring Security's {@code authentication()} {@link RequestPostProcessor}, which is the
 * idiomatic way to pre-populate the security context for a single MockMvc request.</p>
 */
@WebMvcTest(controllers = AdminController.class)
@AutoConfigureMockMvc(addFilters = true) // keep filters so authentication() RPP can populate SecurityContext
@Import(AdminControllerTest.TestSecurityConfig.class)
@ActiveProfiles("test")
class AdminControllerTest {

    /** Permissive security chain: all endpoints permitted; csrf off. The controller's own
     *  {@code isAdmin()} check is what we're testing, not Spring Security's URL gating. */
    @TestConfiguration
    static class TestSecurityConfig {
        @Bean
        @Primary
        SecurityFilterChain permissiveSecurity(HttpSecurity http) throws Exception {
            return http
                    .csrf(AbstractHttpConfigurer::disable)
                    .authorizeHttpRequests(a -> a.anyRequest().permitAll())
                    .build();
        }
    }

    @Autowired private MockMvc mockMvc;

    @MockBean private UserRepository userRepository;
    @MockBean private DetectionRecordRepository recordRepository;

    // JwtAuthFilter / RateLimitFilter / SecurityHeadersFilter are @Component-annotated and get
    // scanned by @WebMvcTest's auto-config — give them dummies so the context can boot.
    @MockBean private JwtService jwtService;
    @MockBean private RateLimitConfig rateLimitConfig;

    private User adminUser;
    private User regularUser;

    @BeforeEach
    void setUp() {
        adminUser = User.builder()
                .id(1L).username("root").email("admin@example.com")
                .passwordHash("$2a$10$dummyhashvalue_should_never_leak")
                .role(User.Role.ADMIN).enabled(true)
                .createdAt(LocalDateTime.now().minusDays(10))
                .build();

        regularUser = User.builder()
                .id(2L).username("alice").email("alice@example.com")
                .passwordHash("$2a$10$another_dummy_hash_value")
                .role(User.Role.USER).enabled(true)
                .createdAt(LocalDateTime.now().minusDays(1))
                .build();
    }

    /** Returns a request post-processor that authenticates as the given user. */
    private static RequestPostProcessor authedAs(User u) {
        Authentication a = new UsernamePasswordAuthenticationToken(
                u, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + u.getRole().name()))
        );
        return authentication(a);
    }

    // ---------------------------------------------------------------------
    //                              GET /users
    // ---------------------------------------------------------------------

    @Test
    @DisplayName("非 admin が /admin/users を叩くと 403")
    void listUsers_asNonAdmin_returns403() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/v1/admin/users").with(authedAs(regularUser)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("admin が /admin/users を叩くと 200 + passwordHash 非含有")
    void listUsers_asAdmin_returns200_andHidesPasswordHash() throws Exception {
        when(userRepository.findAll()).thenReturn(List.of(adminUser, regularUser));

        mockMvc.perform(MockMvcRequestBuilders.get("/v1/admin/users").with(authedAs(adminUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].username").value("root"))
                .andExpect(jsonPath("$[0].passwordHash").doesNotExist())
                .andExpect(jsonPath("$[1].username").value("alice"))
                .andExpect(jsonPath("$[1].passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("未認証 (anonymous) で /admin/users を叩くと 403")
    void listUsers_unauthenticated_returns403() throws Exception {
        // No login → no Authentication → controller's isAdmin() = false → 403
        mockMvc.perform(MockMvcRequestBuilders.get("/v1/admin/users"))
                .andExpect(status().isForbidden());
    }

    // ---------------------------------------------------------------------
    //                       POST /users/{id}/enable
    // ---------------------------------------------------------------------

    @Test
    @DisplayName("admin が disable 済ユーザーを enable → 200 + enabled=true")
    void enableUser_asAdmin_works() throws Exception {
        regularUser.setEnabled(false);
        when(userRepository.findById(2L)).thenReturn(Optional.of(regularUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(MockMvcRequestBuilders.post("/v1/admin/users/2/enable").with(authedAs(adminUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(true))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    @DisplayName("存在しないユーザー id を enable しようとすると 404")
    void enableUser_notFound_returns404() throws Exception {
        when(userRepository.findById(999L)).thenReturn(Optional.empty());

        mockMvc.perform(MockMvcRequestBuilders.post("/v1/admin/users/999/enable").with(authedAs(adminUser)))
                .andExpect(status().isNotFound());
    }

    // ---------------------------------------------------------------------
    //                       POST /users/{id}/disable
    // ---------------------------------------------------------------------

    @Test
    @DisplayName("自分自身を disable しようとすると 400 (cannot_disable_self)")
    void disableSelf_returns400() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/v1/admin/users/1/disable").with(authedAs(adminUser)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("cannot_disable_self"));
    }

    @Test
    @DisplayName("最後の有効 admin を disable しようとすると 400 (last_admin)")
    void disableLastAdmin_returns400() throws Exception {
        // Caller has admin role (passes isAdmin gate) but is a DIFFERENT user than the target.
        User otherAdminCaller = User.builder()
                .id(3L).username("caller").role(User.Role.ADMIN).enabled(true)
                .createdAt(LocalDateTime.now()).passwordHash("h").build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));
        // findAll counts only adminUser as an active admin (other caller is excluded from the DB view).
        when(userRepository.findAll()).thenReturn(List.of(adminUser, regularUser));

        mockMvc.perform(MockMvcRequestBuilders.post("/v1/admin/users/1/disable").with(authedAs(otherAdminCaller)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("last_admin"));
    }

    @Test
    @DisplayName("通常ユーザーを disable → 200 + enabled=false")
    void disableRegularUser_works() throws Exception {
        when(userRepository.findById(2L)).thenReturn(Optional.of(regularUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(MockMvcRequestBuilders.post("/v1/admin/users/2/disable").with(authedAs(adminUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.enabled").value(false));
    }

    // ---------------------------------------------------------------------
    //                       POST /users/{id}/role
    // ---------------------------------------------------------------------

    @Test
    @DisplayName("自分自身のロール変更は 400 (cannot_change_own_role)")
    void changeOwnRole_returns400() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/v1/admin/users/1/role")
                        .with(authedAs(adminUser))
                        .contentType("application/json")
                        .content("{\"role\":\"USER\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("cannot_change_own_role"));
    }

    @Test
    @DisplayName("不正な role 値は 400 (invalid_role)")
    void invalidRoleValue_returns400() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.post("/v1/admin/users/2/role")
                        .with(authedAs(adminUser))
                        .contentType("application/json")
                        .content("{\"role\":\"GOD\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("invalid_role"));
    }

    @Test
    @DisplayName("最後の admin を USER に降格しようとすると 400 (last_admin)")
    void demoteLastAdmin_returns400() throws Exception {
        User otherAdminCaller = User.builder()
                .id(99L).username("caller_admin").role(User.Role.ADMIN).enabled(true)
                .createdAt(LocalDateTime.now()).passwordHash("h").build();
        when(userRepository.findById(1L)).thenReturn(Optional.of(adminUser));
        when(userRepository.findAll()).thenReturn(List.of(adminUser, regularUser));

        mockMvc.perform(MockMvcRequestBuilders.post("/v1/admin/users/1/role")
                        .with(authedAs(otherAdminCaller))
                        .contentType("application/json")
                        .content("{\"role\":\"USER\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("last_admin"));
    }

    @Test
    @DisplayName("通常ユーザーを ADMIN に昇格 → 200")
    void promoteUserToAdmin_works() throws Exception {
        when(userRepository.findById(2L)).thenReturn(Optional.of(regularUser));
        when(userRepository.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        mockMvc.perform(MockMvcRequestBuilders.post("/v1/admin/users/2/role")
                        .with(authedAs(adminUser))
                        .contentType("application/json")
                        .content("{\"role\":\"ADMIN\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("ADMIN"))
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    // ---------------------------------------------------------------------
    //                       /stats (smoke, ensures admin gate still works)
    // ---------------------------------------------------------------------

    @Test
    @DisplayName("非 admin が /admin/stats を叩くと 403")
    void stats_asNonAdmin_returns403() throws Exception {
        mockMvc.perform(MockMvcRequestBuilders.get("/v1/admin/stats").with(authedAs(regularUser)))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("admin が /admin/stats を叩くと 200")
    void stats_asAdmin_returns200() throws Exception {
        when(userRepository.count()).thenReturn(2L);
        when(recordRepository.count()).thenReturn(0L);
        Page<?> empty = new PageImpl<>(List.of(), Pageable.unpaged(), 0);
        doReturn(empty).when(recordRepository).findAllByOrderByCreatedAtDesc(any(Pageable.class));

        mockMvc.perform(MockMvcRequestBuilders.get("/v1/admin/stats").with(authedAs(adminUser)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalUsers").value(2));
    }
}
