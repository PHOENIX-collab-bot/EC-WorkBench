package com.ec.workbench.security;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import com.ec.workbench.module.auth.mapper.RefreshTokenMapper;
import java.io.IOException;
@Component
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {
    private final JwtUtil jwtUtil; private final JwtProperties jwtProperties; private final CustomUserDetailsService userDetailsService;
    private final RefreshTokenMapper refreshTokenMapper;
    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain) throws ServletException, IOException {
        String header=request.getHeader(jwtProperties.getHeaderName());
        if(header==null || !header.startsWith(jwtProperties.getTokenPrefix())){ chain.doFilter(request,response); return; }
        String token=header.substring(jwtProperties.getTokenPrefix().length()).trim();
        try{
            String username=jwtUtil.getUsername(token);
            if(username!=null && SecurityContextHolder.getContext().getAuthentication()==null){
                UserDetails ud=userDetailsService.loadUserByUsername(username);
                Long userId = jwtUtil.getUserId(token);
                Long sessionId = jwtUtil.getSessionId(token);
                if(jwtUtil.isTokenValid(token, ud.getUsername())
                        && ud instanceof LoginUser loginUser
                        && loginUser.getUserId().equals(userId)
                        && sessionId != null
                        && refreshTokenMapper.isActive(sessionId, userId)){
                    UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(ud,null,ud.getAuthorities());
                    auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(auth);
                }
            }
        } catch (JwtException | IllegalArgumentException | AuthenticationException ex){ SecurityContextHolder.clearContext(); }
        chain.doFilter(request,response);
    }
}
