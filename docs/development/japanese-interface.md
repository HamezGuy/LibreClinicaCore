# Japanese interface readiness

The Java web app defaults to English. The EDC installation leaves the legacy
Java web and SOAP applications off. Its optional `soap` profile packages both.
Standalone installations can serve the JSP application at `/libreclinica`.

## Language selection

`LocaleFilter` maps to all requests. `LocaleResolver` reads an explicit,
session-only preference, independently of the browser language and any study
assignment. The request keeps its rendering locale even if a different tab
changes the preference. The filter sets the servlet and JSTL locale, updates
`ResourceBundleProvider` and removes the worker's mapping when the request
finishes, including on failure.

The login page and the shared navigation used by seven headers include
`WEB-INF/jsp/include/interface-language.jsp`. The choice appears only when
`InterfaceLanguages.INSTALLED.offersJapanese()` is true. The selector sends a
separate POST to `/pages/accounts/interface-language` with a session token and
the language code. The controller accepts only `en` or `ja`. The choice applies
on the **next page** so changing languages neither resubmits an open form nor
discards unsaved answers. A new session starts in English.

## Resource coverage

`core/src/main/java/org/akaza/openclinica/i18n/core/InterfaceLanguages.java`
checks each required family directly at class loading. It reads the base and
`*_ja.properties` files under `org/akaza/openclinica/i18n/` on the classpath
without Java resource inheritance. It rejects missing or unreadable files,
missing or extra keys, duplicate Japanese keys, blank translations of nonblank
text and argument mismatches. `incompleteFamilies()` reports the affected
families. This is a structural check. It cannot certify translation quality,
clinical meaning, calendar behavior or role-specific page layout.

The production resource path contains no Japanese edition. Drafts for
`admin` and `workflow` are in `web/src/test/resources/japanese-drafts/`
and cannot activate the selector. These two families cover 224 effective
source keys. The remaining seven families require translation and testing.
The separate licensing bundle and stored formats are unchanged.

The repository contains 413 JSP files including shared fragments. Deployment
and route mappings determine which pages a particular installation serves.

| Family | What to verify |
| --- | --- |
| `admin`, `workflow`, `words` | Navigation, controls, role names and workflow actions |
| `exceptions`, `page_messages`, `notes` | Validation, error recovery, placeholders and context-sensitive markup |
| `audit_events`, `terms` | Display terminology, with original event codes, signed wording and historical entries preserved |
| `format` | Date parsing and rendering, calendar assets, validation expressions and export round trips |

## Verification

`InterfaceLanguageTest` exercises the actual resolver, filter and Spring
controller against mock HTTP requests, sessions and an in-memory bundle
source. It checks the draft families against the real English properties.
It also exercises unavailable and malformed catalogs, an unsuccessful
request on a reused thread, a foreign session token and an unfinished form.

Before shipping an edition, review the translations in context, including
hardcoded JSP and script text. Verify date parsing, calendar assets and exports
against the installation. The current format bundle references
`calendar-en.js` and includes regular expressions for English month names.
Authentication and logout code set an English locale for some operations.
Check signed wording, original event codes, history, timestamps and identifiers
with synthetic records. Inspect the enabled pages and dialogs at desktop and
phone widths before making a deployment-wide coverage claim.
