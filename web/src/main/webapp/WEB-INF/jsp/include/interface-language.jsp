<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/fmt" prefix="fmt" %>
<%@ page import="org.akaza.openclinica.controller.InterfaceLanguageController" %>
<c:if test="${requestScope.offersJapanese and empty requestScope.interfaceLanguageShown}">
    <%-- Some independent dialogs are also included in a larger page. --%>
    <c:set var="interfaceLanguageShown" value="true" scope="request"/>
    <fmt:setBundle basename="org.akaza.openclinica.i18n.workflow" var="languageMessages"/>
    <fmt:message key="interface_language_saved" bundle="${languageMessages}" var="languageSaved"/>
    <fmt:message key="interface_language_failed" bundle="${languageMessages}" var="languageFailed"/>
    <div class="interface-language" style="display: none">
        <label for="interface-language"><fmt:message key="interface_language" bundle="${languageMessages}"/></label>
        <select id="interface-language" autocomplete="off" aria-describedby="interface-language-status"
                data-rendered="<c:out value='${requestScope.interfaceLanguage}'/>"
                data-endpoint="<c:url value='/pages/accounts/interface-language'/>"
                data-token="<%=InterfaceLanguageController.preferenceToken(session)%>"
                data-saved="<c:out value='${languageSaved}'/>"
                data-failed="<c:out value='${languageFailed}'/>">
            <option value="en" lang="en" <c:if test="${requestScope.interfaceLanguage == 'en'}">selected="selected"</c:if>>English</option>
            <option value="ja" lang="ja" <c:if test="${requestScope.interfaceLanguage == 'ja'}">selected="selected"</c:if>>&#26085;&#26412;&#35486;</option>
        </select>
        <span id="interface-language-status" role="status" aria-live="polite"></span>
    </div>
    <script type="text/javascript">
        (function () {
            var selector = document.getElementById('interface-language');
            var status = document.getElementById('interface-language-status');
            var saved = selector.getAttribute('data-rendered');
            // The open page and its answers stay in their original language until navigation.
            document.documentElement.lang = saved;
            selector.value = saved;
            selector.parentNode.style.display = '';
            selector.onchange = function () {
                if (selector.disabled) return;
                var value = selector.value;
                var finished = false;
                selector.disabled = true;
                while (status.firstChild) status.removeChild(status.firstChild);
                function finish(ok) {
                    if (finished) return;
                    finished = true;
                    if (ok) saved = value;
                    selector.value = saved;
                    selector.disabled = false;
                    status.appendChild(document.createTextNode(selector.getAttribute(ok ? 'data-saved' : 'data-failed')));
                }
                try {
                    var request = new XMLHttpRequest();
                    request.open('POST', selector.getAttribute('data-endpoint'), true);
                    request.timeout = 10000;
                    request.setRequestHeader('X-Interface-Token', selector.getAttribute('data-token'));
                    request.setRequestHeader('X-Interface-Language', value);
                    request.onreadystatechange = function () {
                        if (request.readyState === 4) {
                            try { finish(request.status === 204); }
                            catch (error) { finish(false); }
                        }
                    };
                    request.onerror = request.onabort = request.ontimeout = function () { finish(false); };
                    request.send();
                } catch (error) {
                    finish(false);
                }
            };
        }());
    </script>
</c:if>
