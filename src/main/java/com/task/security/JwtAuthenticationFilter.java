package com.task.security;

import com.task.service.jwt.JwtService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.NonNull;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * JWTを利用した認証処理を行うSpring Securityフィルター。
 * <p>
 * リクエストごとに1回だけ実行され、Authorizationヘッダーに含まれる
 * JWTトークンを検証し、認証情報をSpring Securityのコンテキストに設定する。
 */
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UserDetailsService userDetailsService;

    /**
     * リクエストをフィルタリングし、JWTによる認証処理を行う。
     * <p>
     * - Authorizationヘッダーからトークンを取得<br>
     * - トークンを解析してユーザー名を抽出<br>
     * - トークンが有効であれば認証情報をセキュリティコンテキストに登録<br>
     *
     * @param request  HTTPリクエスト
     * @param response HTTPレスポンス
     * @param filterChain 残りのフィルターチェーン
     * @throws ServletException フィルタ処理中のエラー
     * @throws IOException 入出力エラー
     */
    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {
        final String authHeader = request.getHeader("Authorization");
        final String jwt;
        final String username;

        // Authorizationヘッダーがない、または "Bearer " で始まらない場合は次のフィルタへ
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        // "Bearer " の後の部分をJWTとして扱う
        jwt = authHeader.substring(7);
        username = jwtService.extractUsername(jwt);

        // ユーザー名が存在し、まだ認証されていない場合のみ処理を行う
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            UserDetails userDetails = this.userDetailsService.loadUserByUsername(username);

            // トークンが有効なら認証情報をSecurityContextに設定
            if (jwtService.isTokenValid(jwt, userDetails)) {
                UsernamePasswordAuthenticationToken authToken =
                        new UsernamePasswordAuthenticationToken(
                                userDetails,
                                null,
                                userDetails.getAuthorities()
                        );
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));

                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }

        filterChain.doFilter(request, response);
    }
}
