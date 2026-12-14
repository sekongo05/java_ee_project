package com.entreprise.erp.achats.socle.config;

import java.io.IOException;

import com.entreprise.erp.achats.admin.utilisateur.controller.SessionController;
import com.entreprise.erp.achats.socle.entity.enums.Role;

import jakarta.inject.Inject;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

@WebFilter(urlPatterns = { "/dashboard.xhtml", "/pages/*" })
public class AuthFilter implements Filter {

    @Inject
    private SessionController sessionController;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        String uri = req.getRequestURI();
        boolean isResource = uri.contains("jakarta.faces.resource");
        boolean isLoggedIn = sessionController != null && sessionController.isConnecte();

        if (!isResource && !isLoggedIn) {
            res.sendRedirect(req.getContextPath() + "/login.xhtml");
            return;
        }

        if (!isResource && uri.contains("/pages/admin/")
                && !sessionController.hasRole(Role.ADMINISTRATEUR)) {
            res.sendError(HttpServletResponse.SC_FORBIDDEN);
            return;
        }

        chain.doFilter(request, response);
    }
}
