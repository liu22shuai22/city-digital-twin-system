package com.citydt.config;

import com.citydt.constant.AuthConstants;
import com.citydt.mapper.UserMapper;
import com.citydt.model.entity.User;
import com.citydt.util.JwtUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    private UserMapper userMapper;

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        String authHeader = request.getHeader(AuthConstants.AUTHORIZATION_HEADER);
        String path = request.getRequestURI();
        
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            try {
                String token = jwtUtil.extractTokenFromHeader(authHeader);
                if (token != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                    Long userId = jwtUtil.parseUserId(token);
                    authenticateUser(userId, request);
                }
            } catch (Exception e) {
                logger.debug("JWT Authentication failed: " + e.getMessage());
            }
        }

        // 兼容旧代码：如果未认证且是公共接口，设置默认访客 ID (2L)
        if (SecurityContextHolder.getContext().getAuthentication() == null && path.startsWith("/api/public/")) {
            request.setAttribute(AuthConstants.REQUEST_USER_ID, 2L);
        }

        filterChain.doFilter(request, response);
    }

    private void authenticateUser(Long userId, HttpServletRequest request) {
        User user = userMapper.selectById(userId);
        if (user != null) {
            String role = user.getRole();
            if (role == null || role.isBlank()) {
                role = "user";
            }
            role = role.toUpperCase();
            List<SimpleGrantedAuthority> authorities = Collections.singletonList(
                    new SimpleGrantedAuthority("ROLE_" + role));

            UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(
                    user, null, authorities);
            authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authentication);

            request.setAttribute(AuthConstants.REQUEST_USER_ID, userId);
            if ("ADMIN".equals(role)) {
                String adminName = user.getNickname();
                if (adminName == null || adminName.isBlank()) {
                    adminName = user.getUsername();
                }
                request.setAttribute(AuthConstants.REQUEST_ADMIN_USERNAME, adminName);
            }
        }
    }
}
