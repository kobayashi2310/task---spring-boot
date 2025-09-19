package com.task.service.jwt;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

/**
 * JWT(Json Web Token)の生成・検証・解析を行うサービスクラス。
 */
@Service
public class JwtService {

    /**
     * JWT署名に使用するシークレットキー (Base64エンコード済み文字列)。
     * application.properties / application.yml から読み込まれる。
     */
    @Value("${jwt.secret-key}")
    private String secureKey;

    /**
     * JWTの有効期限（ミリ秒単位）。
     */
    @Value("${jwt.expiration-ms}")
    private long jwtExpiration;

    /**
     * トークンからユーザー名（サブジェクト）を抽出する。
     *
     * @param token JWTトークン
     * @return ユーザー名（subject）
     */
    public String extractUsername(String token) {
        return extractClaim(token, Claims::getSubject);
    }

    /**
     * トークンから任意のクレームを抽出する。
     *
     * @param token トークン
     * @param claimsResolver クレームから値を取り出す関数
     * @param <T> 戻り値の型
     * @return 指定されたクレームの値
     */
    public <T> T extractClaim(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = extractAllClaims(token);
        return claimsResolver.apply(claims);
    }

    /**
     * 指定されたユーザー情報を基にJWTを生成する。
     *
     * @param userDetails Spring Securityのユーザー情報
     * @return 生成されたJWTトークン
     */
    public String generateToken(UserDetails userDetails) {
        return generateToken(new HashMap<>(), userDetails);
    }

    /**
     * 追加のクレームを含めてJWTを生成する。
     *
     * @param extraClaims 追加クレーム
     * @param userDetails Spring Securityのユーザー情報
     * @return 生成されたJWTトークン
     */
    public String generateToken(Map<String, Objects> extraClaims, UserDetails userDetails) {
        return Jwts.builder()
                .setClaims(extraClaims)
                .setSubject(userDetails.getUsername())
                .setIssuedAt(new Date(System.currentTimeMillis()))
                .setExpiration(new Date(System.currentTimeMillis() + jwtExpiration))
                .signWith(getSignInKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    /**
     * トークンが正しいか検証する。
     *
     * @param token JWTトークン
     * @param userDetails 検証対象のユーザー情報
     * @return トークンが有効かつユーザー名が一致すればtrue
     */
    public boolean isTokenValid(String token, UserDetails userDetails) {
        final String username = extractUsername(token);
        return (username.equals(userDetails.getUsername()) && !isTokenExpired(token));
    }

    /**
     * トークンが期限切れか判定する。
     *
     * @param token JWTトークン
     * @return 期限切れならtrue
     */
    private boolean isTokenExpired(String token) {
        return extractExpiration(token).before(new Date());
    }

    /**
     * トークンから有効期限を抽出する。
     *
     * @param token JWTトークン
     * @return 有効期限
     */
    private Date extractExpiration(String token) {
        return extractClaim(token, Claims::getExpiration);
    }

    /**
     * トークンを解析し、すべてのクレームを抽出する。
     *
     * @param token JWTトークン
     * @return 抽出されたClaims
     */
    private Claims extractAllClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSignInKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    /**
     * 秘密鍵をBase64デコードし、署名用のキーを生成する。
     *
     * @return 署名に使用するKey
     */
    private Key getSignInKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secureKey);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
