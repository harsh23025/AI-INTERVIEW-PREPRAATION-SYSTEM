package com.interviewprep.config;
import com.interviewprep.repository.UserRepository;
import jakarta.servlet.*;
import jakarta.servlet.http.*;
import java.io.IOException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.web.filter.OncePerRequestFilter;
public class ActiveAccountFilter extends OncePerRequestFilter {
    private final UserRepository users;
    public ActiveAccountFilter(UserRepository users) { this.users=users; }
    @Override protected void doFilterInternal(HttpServletRequest req,HttpServletResponse res,FilterChain chain) throws ServletException,IOException {
        var auth=SecurityContextHolder.getContext().getAuthentication();
        if(auth!=null && auth.isAuthenticated() && !(auth instanceof AnonymousAuthenticationToken)) {
            var u=users.findByEmail(auth.getName());
            if(u.isEmpty() || !u.get().isActive()) {
                SecurityContextHolder.clearContext();
                if(req.getSession(false)!=null) req.getSession(false).invalidate();
                res.setStatus(401);res.setContentType("application/json");
                res.getWriter().write("{\"message\":\"Account unavailable. Please contact the administrator.\"}");return;
            }
        }
        chain.doFilter(req,res);
    }
}
