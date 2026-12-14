/*
 * LibreClinica is distributed under the
 * GNU Lesser General Public License (GNU LGPL).

 * For details see: https://libreclinica.org/license
 * copyright (C) 2003 - 2011 Akaza Research
 * copyright (C) 2003 - 2019 OpenClinica
 * copyright (C) 2020 - 2024 LibreClinica
 */
package org.akaza.openclinica.web.filter;

import static org.junit.Assert.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.Properties;
import javax.servlet.ServletException;
import javax.servlet.http.HttpSession;
import javax.servlet.jsp.jstl.core.Config;
import org.akaza.openclinica.controller.InterfaceLanguageController;
import org.akaza.openclinica.i18n.core.InterfaceLanguages;
import org.akaza.openclinica.i18n.core.LocaleResolver;
import org.akaza.openclinica.i18n.util.ResourceBundleProvider;
import org.junit.Test;
import org.springframework.format.support.FormattingConversionService;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

public class InterfaceLanguageTest {
    private final InterfaceLanguageController controller = new InterfaceLanguageController();

    private static InputStream synthetic(String file) {
        String text = file.endsWith("_ja.properties")
                ? "title=試験 {1} の記録 {0}\nhelp=ヘルプ\n"
                : "title=Record {0} of study {1}\nhelp=Help\n";
        return bytes(text);
    }

    private static InputStream bytes(String text) {
        return new ByteArrayInputStream(text.getBytes(StandardCharsets.UTF_8));
    }

    @Test
    public void checksDirectFilesWithoutInheritedKeys() {
        InterfaceLanguages complete = new InterfaceLanguages(InterfaceLanguageTest::synthetic);
        assertTrue(complete.offersJapanese());
        assertEquals(Locale.ENGLISH, complete.resolve(null));
        assertEquals(Locale.JAPANESE, complete.resolve("ja"));
        assertEquals(Locale.ENGLISH, complete.resolve("ja-JP"));
        for (String invalid : Arrays.asList(null, "", "title=項目 {0} {1}",
                "title=項目 {0} {1}\nhelp=   ", "title=項目 {0} {1}\nhelp=　", "title=項目 {0}\nhelp=ヘルプ",
                "title=項目 {0} {1} {1}\nhelp=ヘルプ", "title=項目 {0} {1}\nhelp=手順\nhelp=説明",
                "title=項目 {0} {1}\nhelp=手順\nextra=項目", "title=項目 {0} {1}\nhelp=${name}", "title=\\uXY\nhelp=手順")) {
            InterfaceLanguages partial = new InterfaceLanguages(file ->
                    file.equals("notes_ja.properties") ? (invalid == null ? null : bytes(invalid)) : synthetic(file));
            assertEquals(Arrays.asList("notes"), partial.incompleteFamilies());
            assertEquals(Locale.ENGLISH, partial.resolve("ja"));
        }
        InterfaceLanguages unreadable = new InterfaceLanguages(file -> {
            if (file.startsWith("format")) throw new IOException("test");
            return synthetic(file);
        });
        assertFalse(unreadable.offersJapanese());
    }

    @Test
    public void draftFilesMatchRealEnglishWithoutMakingTheApplicationJapanese() {
        InterfaceLanguages draft = new InterfaceLanguages(file -> {
            if (file.endsWith("_ja.properties")) {
                return getClass().getResourceAsStream("/japanese-drafts/" + file);
            }
            return getClass().getResourceAsStream("/org/akaza/openclinica/i18n/" + file);
        });
        // Test the web module's bundles. Its WAR resources differ from the core
        // JAR (including validation and migration messages and date formats).
        assertTrue(draft.incompleteFamilies().toString(), draft.incompleteFamilies().isEmpty());
        assertEquals(Locale.JAPANESE, draft.resolve("ja"));
        assertFalse(InterfaceLanguages.INSTALLED.offersJapanese());
        assertEquals(Locale.ENGLISH, InterfaceLanguages.INSTALLED.resolve("ja"));
    }

    @Test
    public void webDraftPreservesOriginalStatementsAndInputFormats() throws Exception {
        assertEquals(webResource("format", false), webResource("format", true));
        for (String key : Arrays.asList("disclaimer", "email_footer")) {
            assertOriginal("page_messages", key);
        }
        assertOriginal("words", "sure_to_sign_subject1");
        assertEquals("Language", webResource("workflow", false).getProperty("interface_language"));
        assertEquals("表示言語", webResource("workflow", true).getProperty("interface_language"));
    }

    private void assertOriginal(String family, String key) throws IOException {
        String source = webResource(family, false).getProperty(key);
        assertNotNull(key, source);
        assertEquals(key, source, webResource(family, true).getProperty(key));
    }

    private Properties webResource(String family, boolean draft) throws IOException {
        String path = draft ? "/japanese-drafts/" + family + "_ja.properties"
                : "/org/akaza/openclinica/i18n/" + family + ".properties";
        Properties values = new Properties();
        try (InputStream stream = getClass().getResourceAsStream(path)) {
            assertNotNull(path, stream);
            values.load(new InputStreamReader(stream, StandardCharsets.UTF_8));
        }
        return values;
    }

    @Test
    public void explicitChoiceIsScopedToTheSessionAndTheNextPage() throws Exception {
        LocaleFilter filter = new LocaleFilter(new InterfaceLanguages(InterfaceLanguageTest::synthetic));
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("draft", "未送信 {id}");
        String token = InterfaceLanguageController.preferenceToken(session);
        assertEquals(token, InterfaceLanguageController.preferenceToken(session));
        render(filter, session, Locale.ENGLISH, true);
        assertEquals(204, choose(filter, session, token, "ja"));
        render(filter, session, Locale.JAPANESE, true);
        assertEquals("未送信 {id}", session.getAttribute("draft"));
        render(filter, new MockHttpSession(), Locale.ENGLISH, true);
        assertEquals(204, choose(filter, session, token, "en"));
        render(filter, session, Locale.ENGLISH, true);
    }

    @Test
    public void rejectsUnavailableChoicesForeignTokensAndUnknownLanguages() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String token = InterfaceLanguageController.preferenceToken(session);
        String other = InterfaceLanguageController.preferenceToken(new MockHttpSession());
        LocaleFilter filter = new LocaleFilter(new InterfaceLanguages(InterfaceLanguageTest::synthetic));
        assertEquals(403, choose(filter, session, other, "ja"));
        assertEquals(400, choose(filter, session, token, "ja-JP"));
        assertNull(session.getAttribute(LocaleResolver.PREFERENCE));
        session.setAttribute(LocaleResolver.PREFERENCE, "ja");
        LocaleFilter partial = new LocaleFilter(new InterfaceLanguages(file ->
                file.equals("words_ja.properties") ? null : synthetic(file)));
        render(partial, session, Locale.ENGLISH, false);
        assertEquals(404, choose(partial, session, token, "ja"));
    }

    @Test
    public void springMapsOnlyAnExplicitPostAndRejectsMissingTokens() throws Exception {
        MockHttpSession session = new MockHttpSession();
        String token = InterfaceLanguageController.preferenceToken(session);
        LocaleFilter filter = new LocaleFilter(new InterfaceLanguages(InterfaceLanguageTest::synthetic));
        // Match pages-servlet.xml's manual handler setup. Spring's default date
        // formatters require YearMonth, which the application's Joda-Time 1.6 lacks.
        MockMvc app = MockMvcBuilders.standaloneSetup(controller)
                .setConversionService(new FormattingConversionService())
                .addFilters(filter).build();
        String route = "/accounts/interface-language";
        app.perform(get(route).session(session).param("language", "ja")).andExpect(status().isMethodNotAllowed());
        app.perform(post(route).session(session).header("X-Interface-Language", "ja")).andExpect(status().isForbidden());
        assertNull(session.getAttribute(LocaleResolver.PREFERENCE));
        app.perform(post(route).session(session).header("X-Interface-Language", "ja")
                .header("X-Interface-Token", token)).andExpect(status().isNoContent());
        assertEquals("ja", session.getAttribute(LocaleResolver.PREFERENCE));
    }

    @Test
    public void failedRequestsReleaseTheWorkerAndNeverCreateASession() throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest();
        try {
            new LocaleFilter().doFilter(req, new MockHttpServletResponse(), (r, s) -> {
                assertEquals(Locale.ENGLISH, ResourceBundleProvider.getLocale());
                throw new ServletException("fixture");
            });
            fail("expected failure");
        } catch (ServletException expected) {
            assertEquals("fixture", expected.getMessage());
        }
        assertNull(ResourceBundleProvider.getLocale());
        assertNull(req.getSession(false));
    }

    private static void render(LocaleFilter filter, HttpSession session, Locale expected, boolean offers)
            throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("GET", "/pages/login/login");
        req.setSession(session);
        req.addPreferredLocale(Locale.JAPANESE);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(req, response, (request, resp) -> {
            assertEquals(offers, req.getAttribute("offersJapanese"));
            assertEquals(expected, LocaleResolver.getLocale(req));
            assertEquals(expected, ResourceBundleProvider.getLocale());
            assertEquals(expected, Config.get(req, Config.FMT_LOCALE));
            assertEquals(expected, Config.get(session, Config.FMT_LOCALE));
            assertEquals(expected, resp.getLocale());
        });
        assertNull(ResourceBundleProvider.getLocale());
    }

    private int choose(LocaleFilter filter, HttpSession session, String token, String language)
            throws Exception {
        MockHttpServletRequest req = new MockHttpServletRequest("POST", "/pages/accounts/interface-language");
        req.setSession(session);
        req.addHeader("X-Interface-Token", token);
        req.addHeader("X-Interface-Language", language);
        MockHttpServletResponse response = new MockHttpServletResponse();
        filter.doFilter(req, response, (request, resp) -> {
            Locale before = LocaleResolver.getLocale(req);
            response.setStatus(controller.choose(req).getStatusCodeValue());
            assertEquals(before, LocaleResolver.getLocale(req));
        });
        return response.getStatus();
    }
}
