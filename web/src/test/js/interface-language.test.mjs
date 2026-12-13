import assert from 'node:assert/strict';
import { readFileSync, readdirSync } from 'node:fs';
import { posix } from 'node:path';
import test from 'node:test';
import { runInNewContext } from 'node:vm';

const fragment = readFileSync(new URL('../../main/webapp/WEB-INF/jsp/include/interface-language.jsp', import.meta.url), 'utf8');
const [, script] = fragment.match(/<script[^>]*>([\s\S]*?)<\/script>/);

// Run the script rendered by the JSP against a fake page and an offline preference endpoint.
function page(rendered = 'en', failAt) {
    const requests = [];
    function fail(stage) {
        if (stage === failAt) throw new Error(stage);
    }
    class Request {
        headers = {};
        constructor() { fail('construct'); requests.push(this); }
        open(...args) { fail('open'); this.opened = args; }
        setRequestHeader(name, value) { fail('header'); this.headers[name] = value; }
        send(...args) { fail('send'); this.sent = args; }
        complete(status) {
            this.status = status;
            this.readyState = 4;
            this.onreadystatechange();
        }
    }
    const attributes = {
        'data-rendered': rendered,
        'data-endpoint': '/demo/pages/accounts/interface-language',
        'data-token': 'synthetic-session',
        'data-saved': 'next page',
        'data-failed': 'try again'
    };
    const selector = {
        parentNode: { style: { display: 'none' } },
        value: 'restored by browser',
        getAttribute: key => attributes[key]
    };
    const status = {
        firstChild: null,
        appendChild(node) { assert.equal(this.firstChild, null); this.firstChild = node; },
        removeChild() { this.firstChild = null; }
    };
    const document = {
        documentElement: {},
        createTextNode: text => ({ text }),
        getElementById: id => ({ 'interface-language': selector, 'interface-language-status': status })[id],
        get forms() { assert.fail('Changing language must not read or submit answers'); }
    };
    runInNewContext(script, { document, XMLHttpRequest: Request });
    function change(value) {
        selector.value = value;
        selector.onchange();
        return requests.at(-1);
    }
    return { selector, document, requests, change, message: () => status.firstChild?.text };
}

test('sets only a language preference for the next page and retains the current document language', () => {
    const p = page();
    assert.equal(p.selector.value, 'en');
    assert.equal(p.selector.parentNode.style.display, '');
    const request = p.change('ja');
    assert.deepEqual(request.opened, ['POST', '/demo/pages/accounts/interface-language', true]);
    assert.deepEqual(request.headers, { 'X-Interface-Language': 'ja', 'X-Interface-Token': 'synthetic-session' });
    assert.deepEqual(request.sent, []);
    assert.equal(p.selector.disabled, true);
    assert.ok(request.timeout > 0);
    p.selector.onchange();
    assert.equal(p.requests.length, 1);
    request.complete(204);
    assert.equal(p.selector.disabled, false);
    assert.equal(p.selector.value, 'ja');
    assert.equal(p.message(), 'next page');
    assert.equal(p.document.documentElement.lang, 'en');
    // A later refusal rolls back to the last confirmed preference, even before navigation.
    const second = p.change('en');
    assert.equal(p.message(), undefined);
    second.complete(403);
    assert.equal(p.selector.value, 'ja');
    assert.equal(p.message(), 'try again');
    p.change('en').complete(204);
    assert.equal(p.selector.value, 'en');
});

test('errors, timeouts and delayed replies cannot overwrite a subsequent choice', () => {
    for (const event of ['onerror', 'ontimeout', 'onabort']) {
        const p = page('ja');
        const previous = p.change('en');
        previous[event]();
        assert.equal(p.selector.value, 'ja');
        assert.equal(p.selector.disabled, false);
        assert.equal(p.message(), 'try again');
        const retry = p.change('en');
        previous.complete(204);
        assert.equal(p.selector.disabled, true);
        retry.complete(200); // An HTML login response is not a successful preference update.
        assert.equal(p.selector.value, 'ja');
        assert.equal(p.document.documentElement.lang, 'ja');
        assert.equal(p.message(), 'try again');
    }
});

test('a blocked request restores an enabled, accurately labelled control', () => {
    for (const stage of ['construct', 'open', 'header', 'send']) {
        const p = page('ja', stage);
        p.change('en');
        assert.equal(p.selector.disabled, false);
        assert.equal(p.selector.value, 'ja');
        assert.equal(p.message(), 'try again');
    }
});

test('interactive JSP documents include the shared selector outside forms', () => {
    const base = new URL('../../main/webapp/WEB-INF/jsp/', import.meta.url);
    const files = readdirSync(base, { recursive: true })
        .filter(name => name.endsWith('.jsp')).map(name => name.replaceAll('\\', '/'));
    const pages = new Map(files.map(name => [name, readFileSync(new URL(name, base), 'utf8')
        .replace(/<%--[\s\S]*?--%>|<!--[\s\S]*?-->/g, '')]));
    const chooser = 'include/interface-language.jsp';
    const includes = new Map([...pages].map(([name, source]) => [name, Array.from(
        source.matchAll(/(?:page|url|file)\s*=\s*["']([^"']+\.jsp)["']/g),
        match => posix.join(posix.dirname(name), match[1])
    )]));
    function reachesChooser(name, visited = new Set()) {
        if (name === chooser) return true;
        if (visited.has(name)) return false;
        visited.add(name);
        return (includes.get(name) || []).some(child => reachesChooser(child, visited));
    }
    const excluded = new Set([
        // Automatic submissions, redirects, transient messages and binary responses.
        'access_confirmation.jsp', 'extract/generateMetadataCore.jsp', 'login/logout.jsp',
        'submit/addDiscrepancyNoteSaveDone.jsp', 'submit/downloadAttachedFile.jsp',
        // Printable records must not carry a chooser or session token.
        'managestudy/defaultAllCrfVersionPrint.jsp', 'managestudy/defaultAllSiteCrfVersionPrint.jsp',
        'managestudy/defaultCrfVersionPrint.jsp', 'managestudy/viewGroupSectionsPrint.jsp',
        'managestudy/viewNotesPrint.jsp', 'managestudy/viewSectionDataEntryHtml.jsp',
        'managestudy/viewStudyEventsPrint.jsp', 'printcrf.jsp'
    ]);
    for (const [name, source] of pages) {
        if (/<(?:html|body)\b/i.test(source)) {
            assert.equal(reachesChooser(name), !excluded.has(name), name);
        }
        if (includes.get(name).includes(chooser)) {
            const preceding = source.split('interface-language.jsp')[0];
            assert.ok(preceding.lastIndexOf('<form') <= preceding.lastIndexOf('</form>'), name);
        }
    }
});
