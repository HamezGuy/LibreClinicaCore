# Japanese interface readiness

The Java web application currently falls back to English for Japanese requests.
Its language is independent of any frontend that connects to the same database.

The default EDC installation leaves the Java web and SOAP applications off.
Its optional `soap` profile packages both. Standalone LibreClinica installations
can also serve the JSP application at `/libreclinica`. Check the actual deployment
and its route mappings before drawing conclusions about which pages users see.

## How the web application selects a locale

* `web/src/main/webapp/WEB-INF/web.xml` maps `LocaleFilter` to every request.
  The filter calls `LocaleResolver.resolveLocale` with the browser's locale list
  and writes the result to the existing session and JSTL. Calling
  `LocaleResolver.getLocale` elsewhere can read a session value, but the next
  request through the filter will overwrite it.
* `core/src/main/java/org/akaza/openclinica/i18n/core/LocaleResolver.java`
  requires a matching language for nine bundle families. The base English
  properties have no locale suffix and cannot qualify as Japanese.
* `ResourceBundleProvider` in the adjacent `i18n/util` package resolves
  `getTextsBundle` to `notes`. The provider also loads `licensing` separately.
  The locale check verifies each bundle's language, without checking that
  every key has a translation. A partial translation can inherit English keys.
* Authentication and logout paths in
  `OpenClinicaUsernamePasswordAuthenticationFilter` and
  `OpenClinicaSessionRegistryImpl` set the provider locale to English.
  Keep audit data separate from the language of its presentation.

## Required work before offering 日本語

At revision `447ea13d`, the web source includes 413 JSP files, including shared
fragments. This is a source count. It does not establish how many screens are
reachable. None of the nine required Japanese families is present in
`core/src/main/resources/org/akaza/openclinica/i18n/`.

| Family | What to verify |
| --- | --- |
| `admin`, `workflow`, `words` | Navigation, controls, role names and workflow actions |
| `exceptions`, `page_messages`, `notes` | Validation, error recovery, placeholders and context-sensitive markup |
| `audit_events`, `terms` | Display terminology, with original event codes, signed wording and historical entries preserved |
| `format` | Date parsing and rendering, calendar assets, validation expressions and export round trips |

1. Check full key and placeholder coverage for each `*_ja.properties` file
   against its base file, independently of Java fallback. Review the licensing
   text separately. Inspect hardcoded JSP and script text, including login and
   each role's header. The current format bundle selects `calendar-en.js`
   and includes regular expressions for English month abbreviations.
2. Support an explicit English or 日本語 selection in the request filter and
   the shared headers. Use English when no choice exists. Keep the selected
   locale consistent in the session, thread, response and JSTL. Verify that
   changing language preserves unsaved entries and never replays a form.
3. Test English and Japanese sessions on reused worker threads, sign-in and
   sign-out, missing keys and incomplete bundles. With synthetic records,
   check the audit view, an entered date and a saved coded answer in both
   languages. Compare original values, timestamps and identifiers.
4. Exercise the enabled paths in a separate test installation. Verify each
   served page and dialog at desktop and phone widths before making a
   deployment-wide coverage claim.
