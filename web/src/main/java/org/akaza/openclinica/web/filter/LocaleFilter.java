/*
 * LibreClinica is distributed under the
 * GNU Lesser General Public License (GNU LGPL).

 * For details see: https://libreclinica.org/license
 * copyright (C) 2003 - 2011 Akaza Research
 * copyright (C) 2003 - 2019 OpenClinica
 * copyright (C) 2020 - 2024 LibreClinica
 */
package org.akaza.openclinica.web.filter;

import java.io.IOException;
import java.util.Locale;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import javax.servlet.jsp.jstl.core.Config;

import org.akaza.openclinica.i18n.core.LocaleResolver;
import org.akaza.openclinica.i18n.core.InterfaceLanguages;
import org.akaza.openclinica.i18n.util.ResourceBundleProvider;

/** Sets a single rendering locale for the servlet, JSTL, and the request worker. */
public final class LocaleFilter implements Filter {
    private final InterfaceLanguages languages;

    public LocaleFilter() {
        this(InterfaceLanguages.INSTALLED);
    }

    LocaleFilter(InterfaceLanguages languages) {
        this.languages = languages;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;
        Locale locale = LocaleResolver.resolveLocale(req, languages);
        req.setAttribute("offersJapanese", languages.offersJapanese());
        req.setAttribute("interfaceLanguage", locale.getLanguage());
        Config.set(req, Config.FMT_LOCALE, locale);
        resp.setLocale(locale);
        HttpSession session = req.getSession(false);
        if (session != null) {
            session.setAttribute(LocaleResolver.getLocaleSessionAttributeName(), locale);
            Config.set(session, Config.FMT_LOCALE, locale);
        }

        try {
            ResourceBundleProvider.updateLocale(locale);
            chain.doFilter(request, response);
        } finally {
            ResourceBundleProvider.localeMap.remove(Thread.currentThread());
        }
    }

    @Override public void init(FilterConfig config) {}
    @Override public void destroy() {}
}
