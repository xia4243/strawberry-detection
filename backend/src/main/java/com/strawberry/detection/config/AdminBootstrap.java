package com.strawberry.detection.config;

import com.strawberry.detection.entity.User;
import com.strawberry.detection.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * 起動時に「ADMIN ロールのユーザーが 1 人もいない」場合、
 * 最初に登録されたユーザーを自動で ADMIN に昇格させる。
 * 開発／デモ環境で「demo アカウントを ADMIN にしたい」ケースを救う。
 *
 * On startup, if no ADMIN exists, promote the very first registered user to ADMIN.
 * Convenience for dev/demo so the first signed-up account can access /admin.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class AdminBootstrap implements CommandLineRunner {

    private final UserRepository userRepository;

    @Override
    public void run(String... args) {
        long adminCount = userRepository.findAll().stream()
                .filter(u -> u.getRole() == User.Role.ADMIN)
                .count();

        if (adminCount > 0) {
            log.info("[AdminBootstrap] {} admin(s) already exist — no action.", adminCount);
            return;
        }

        userRepository.findAll().stream()
                .min((a, b) -> Long.compare(a.getId(), b.getId()))
                .ifPresent(first -> {
                    first.setRole(User.Role.ADMIN);
                    userRepository.save(first);
                    log.info("[AdminBootstrap] No admin found — promoted user id={} ({}) to ADMIN",
                            first.getId(), first.getUsername());
                });
    }
}
