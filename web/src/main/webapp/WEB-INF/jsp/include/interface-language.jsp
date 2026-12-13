<%@ taglib uri="http://java.sun.com/jsp/jstl/core" prefix="c" %>
<%@ taglib uri="http://java.sun.com/jsp/jstl/fmt" prefix="fmt" %>
<%@ page import="org.akaza.openclinica.controller.InterfaceLanguageController" %>
<c:if test="${requestScope.offersJapanese}">
    <fmt:setBundle basename="org.akaza.openclinica.i18n.workflow" var="languageMessages"/>
    <fmt:message key="interface_language_saved" bundle="${languageMessages}" var="languageSaved"/>
    <fmt:message key="interface_language_failed" bundle="${languageMessages}" var="languageFailed"/>
    <div class="interface-language">
        <label for="interface-language"><fmt:message key="interface_language" bundle="${languageMessages}"/></label>
        <select id="interface-language" autocomplete="off"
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
            var saved = selector.value;
            selector.onchange = function () {
                var value = selector.value;
                var request = new XMLHttpRequest();
                selector.disabled = true;
                status.textContent = '';
                request.open('POST', selector.getAttribute('data-endpoint'));
                request.timeout = 10000;
                request.setRequestHeader('X-Interface-Token', selector.getAttribute('data-token'));
                request.setRequestHeader('X-Interface-Language', value);
                request.onloadend = function () {
                    var ok = request.status === 204;
                    if (ok) saved = value;
                    selector.value = saved;
                    selector.disabled = false;
                    status.textContent = selector.getAttribute(ok ? 'data-saved' : 'data-failed');
                };
                request.send();
            };
        }());
    </script>
</c:if>
