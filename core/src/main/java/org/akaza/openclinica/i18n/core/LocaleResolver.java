/*
 * LibreClinica is distributed under the
 * GNU Lesser General Public License (GNU LGPL).

 * For details see: https://libreclinica.org/license
 * copyright (C) 2003 - 2011 Akaza Research
 * copyright (C) 2003 - 2019 OpenClinica
 * copyright (C) 2020 - 2024 LibreClinica
 */
package org.akaza.openclinica.i18n.core;

import java.util.Locale;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import org.springframework.web.servlet.i18n.SessionLocaleResolver;

/** UI language is an explicit session choice, separate from a study's content language. */
public final class LocaleResolver {
    public static final String PREFERENCE = LocaleResolver.class.getName() + ".preference";
    private static final String CURRENT = LocaleResolver.class.getName() + ".current";

    private LocaleResolver() {}

    public static Locale resolveLocale(HttpServletRequest request) {
        return resolveLocale(request, InterfaceLanguages.INSTALLED);
    }

    public static Locale resolveLocale(HttpServletRequest request, InterfaceLanguages languages) {
        HttpSession session = request == null ? null : request.getSession(false);
        Locale locale = languages.resolve(session == null ? null : session.getAttribute(PREFERENCE));
        // A second tab may change the choice while a page is being rendered.
        if (request != null) request.setAttribute(CURRENT, locale);
        return locale;
    }

    public static Locale getLocale(HttpServletRequest request) {
        Object current = request == null ? null : request.getAttribute(CURRENT);
        return current instanceof Locale ? (Locale) current : resolveLocale(request);
    }

    public static String getLocaleSessionAttributeName() {
        return SessionLocaleResolver.LOCALE_SESSION_ATTRIBUTE_NAME;
    }

    public static Locale getDefaultLocale() {
        return Locale.ENGLISH;
    }
}
