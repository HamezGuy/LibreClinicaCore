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

The production resource path contains no Japanese edition. All nine draft
files in `web/src/test/resources/japanese-drafts/` are test resources and
cannot activate the selector. They target the English resources in
`web/src/main/resources` that the WAR packages under `WEB-INF/classes`.
The core JAR and SOAP resources have different keys and English values.
Putting the core JAR first during a manual test checks the wrong catalog.
The three language-selector messages must also be present in the web
module's English workflow bundle for the JSP to find them.

The 13 December 2026 draft inventory covers 3,726 effective web keys.
Java Properties resolves historical duplicate English entries to the
last value. Each Japanese draft contains one entry per effective key.

| Web resource | Keys | Unchanged values |
| --- | ---: | ---: |
| `admin` | 68 | 0 |
| `audit_events` | 229 | 6 |
| `exceptions` | 197 | 0 |
| `format` | 16 | 16 |
| `notes` | 383 | 0 |
| `page_messages` | 675 | 7 |
| `terms` | 219 | 34 |
| `words` | 1,782 | 44 |
| `workflow` | 157 | 1 |

Of these entries, 3,609 contain Japanese characters. Another nine use
abbreviations or punctuation. The 108 unchanged values include codes,
product names, date and file conventions, the English signature statement
(`words.sure_to_sign_subject1`), the email disclaimer and the empty source
value `words.please_consult_the_ODM`. The separate licensing bundle is
unchanged. Keeping the English format rules preserves existing inputs for
this review. It does not establish Japanese calendar support.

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
messages assembled from fragments, hardcoded JSP and script text. Verify
email templates and escaped links with a synthetic recipient and no delivery.
Verify date parsing, calendar assets and exports
against the installation. The current format bundle references
`calendar-en.js` and includes regular expressions for English month names.
Authentication and logout code set an English locale for some operations.
Check signed wording, original event codes, history, timestamps and identifiers
with synthetic records. Inspect the enabled pages and dialogs at desktop and
phone widths before making a deployment-wide coverage claim.
