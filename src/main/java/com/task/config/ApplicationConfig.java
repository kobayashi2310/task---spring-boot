package com.task.config;

import com.task.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.dao.DaoAuthenticationProvider;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * Spring Security 用のアプリケーション設定クラス。
 * <p>
 * ユーザー認証に必要な {@link UserDetailsService}, {@link AuthenticationProvider},
 * {@link AuthenticationManager}, {@link PasswordEncoder} を Bean 定義する。
 */
@Configuration
@RequiredArgsConstructor
public class ApplicationConfig {

    private final UserRepository userRepository;

    /**
     * ユーザー情報を取得するサービス。
     * <p>
     * DBからユーザーを検索し、見つからなければ {@link UsernameNotFoundException} を投げる。
     *
     * @return UserDetailsService の実装
     */
    @Bean
    public UserDetailsService userDetailsService() {
        return username -> userRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("User not found"));
    }

    /**
     * Spring Security の認証処理を担当する {@link AuthenticationProvider} を定義。
     * <p>
     * ここでは {@link DaoAuthenticationProvider} を利用し、
     * {@link UserDetailsService} と {@link PasswordEncoder} を組み合わせて認証を行う。
     *
     * @return AuthenticationProvider
     */
    @Bean
    public AuthenticationProvider authenticationProvider() {
        // UserDetailsServiceを設定してDaoAuthenticationProviderを作成
        DaoAuthenticationProvider authProvider = new DaoAuthenticationProvider(userDetailsService());
        authProvider.setPasswordEncoder(passwordEncoder());
        return authProvider;
    }

    /**
     * 認証処理全体を管理する {@link AuthenticationManager} を定義。
     * <p>
     * Spring Boot が提供する {@link AuthenticationConfiguration} から取得する。
     *
     * @param config AuthenticationConfiguration
     * @return AuthenticationManager
     * @throws Exception 認証マネージャの生成エラー
     */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /**
     * パスワードをハッシュ化するエンコーダーを定義。
     * <p>
     * BCrypt を利用して安全にハッシュ化する。
     *
     * @return PasswordEncoder
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

}
