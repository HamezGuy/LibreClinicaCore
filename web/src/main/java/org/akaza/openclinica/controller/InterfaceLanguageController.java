/*
 * LibreClinica is distributed under the
 * GNU Lesser General Public License (GNU LGPL).

 * For details see: https://libreclinica.org/license
 * copyright (C) 2003 - 2011 Akaza Research
 * copyright (C) 2003 - 2019 OpenClinica
 * copyright (C) 2020 - 2024 LibreClinica
 */
package org.akaza.openclinica.controller;

import java.util.UUID;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;
import org.akaza.openclinica.i18n.core.LocaleResolver;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

/** Saves only a display preference. This separate POST never submits an open clinical form. */
@Controller
public final class InterfaceLanguageController {
    private static final String TOKEN = InterfaceLanguageController.class.getName() + ".token";

    public static String preferenceToken(HttpSession session) {
        synchronized (session) {
            if (session.getAttribute(TOKEN) == null) {
                session.setAttribute(TOKEN, UUID.randomUUID().toString());
            }
            return (String) session.getAttribute(TOKEN);
        }
    }

    @RequestMapping(value = "/accounts/interface-language", method = RequestMethod.POST)
    public ResponseEntity<Void> choose(HttpServletRequest request) {
        if (!Boolean.TRUE.equals(request.getAttribute("offersJapanese"))) {
            return ResponseEntity.notFound().build();
        }
        HttpSession session = request.getSession(false);
        String token = request.getHeader("X-Interface-Token");
        if (session == null || token == null || !token.equals(session.getAttribute(TOKEN))) {
            return ResponseEntity.status(403).build();
        }
        String choice = request.getHeader("X-Interface-Language");
        if (!"en".equals(choice) && !"ja".equals(choice)) {
            return ResponseEntity.badRequest().build();
        }
        session.setAttribute(LocaleResolver.PREFERENCE, choice);
        return ResponseEntity.noContent().build();
    }
}
